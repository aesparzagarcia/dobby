package com.ares.ewe.core.pricing

import org.junit.Assert.assertEquals
import org.junit.Test

class DeliveryPricingCalculatorTest {

    private val config = DeliveryPricingSettings.DEFAULT

    @Test
    fun zoneFee_zoneA_isZero() {
        assertEquals(0.0, DeliveryPricingCalculator.zoneFee(2.0, config), 0.001)
    }

    @Test
    fun zoneFee_zoneB_isTen() {
        assertEquals(10.0, DeliveryPricingCalculator.zoneFee(5.0, config), 0.001)
    }

    @Test
    fun zoneFee_zoneD_isFifty() {
        assertEquals(50.0, DeliveryPricingCalculator.zoneFee(15.0, config), 0.001)
    }

    @Test
    fun calculate_8km_matchesSpecExample() {
        val result = DeliveryPricingCalculator.calculate(
            DeliveryPricingInput(distanceKm = 8.0),
            config = config,
        )
        // 25 + (8*7) + 25 = 106
        assertEquals(106.0, result.finalDeliveryFee, 0.001)
        assertEquals(25.0, result.baseFee, 0.001)
        assertEquals(56.0, result.distanceFee, 0.001)
        assertEquals(25.0, result.zoneFee, 0.001)
        assertEquals(0.0, result.weatherFee, 0.001)
    }

    @Test
    fun calculate_withRain_addsWeatherFee() {
        val result = DeliveryPricingCalculator.calculate(
            DeliveryPricingInput(distanceKm = 2.0, isRaining = true),
            config = config,
        )
        // 25 + 14 + 0 + 15 = 54
        assertEquals(54.0, result.finalDeliveryFee, 0.001)
    }

    @Test
    fun calculate_demandMultiplier_appliesToSubtotal() {
        val result = DeliveryPricingCalculator.calculate(
            DeliveryPricingInput(distanceKm = 8.0, demandMultiplier = 1.2),
            config = config,
        )
        // 106 * 1.2 = 127.2, sube a 127.50
        assertEquals(127.5, result.finalDeliveryFee, 0.001)
    }

    @Test
    fun roundUpToHalfPeso_goesToNextHalfOrPeso() {
        assertEquals(30.5, roundUpToHalfPeso(30.29), 0.001)
        assertEquals(27.5, roundUpToHalfPeso(27.34), 0.001)
        assertEquals(28.0, roundUpToHalfPeso(27.67), 0.001)
        assertEquals(27.5, roundUpToHalfPeso(27.50), 0.001)
        assertEquals(27.0, roundUpToHalfPeso(27.0), 0.001)
        assertEquals(0.0, roundUpToHalfPeso(0.0), 0.001)
    }

    @Test
    fun orderPricing_grandTotal_sumsProductsServiceFeeAndDelivery() {
        val delivery = DeliveryPricingCalculator.calculate(
            DeliveryPricingInput(distanceKm = 8.0),
            config = config,
        )
        val order = OrderPricing(productsSubtotal = 220.0, delivery = delivery)
        // 220 * 8% = 17.60, sube a 18
        assertEquals(18.0, order.serviceFee, 0.001)
        assertEquals(0.16, order.ivaRate, 0.001)
        assertEquals(15.52, order.serviceFeeNet, 0.001)
        assertEquals(2.48, order.serviceFeeIva, 0.001)
        assertEquals(order.serviceFee, order.serviceFeeNet + order.serviceFeeIva, 0.001)
        assertEquals(344.0, order.grandTotal, 0.001)
    }

    @Test
    fun orderPricing_serviceFee_respectsCap() {
        val delivery = DeliveryPricingCalculator.waived(0.0)
        fun fee(subtotal: Double, max: Double) =
            OrderPricing(subtotal, delivery, serviceFeeRate = 0.10, serviceFeeMax = max).serviceFee

        assertEquals(12.0, fee(120.0, 25.0), 0.001)
        assertEquals(10.0, fee(99.0, 25.0), 0.001)
        assertEquals(9.5, fee(93.0, 25.0), 0.001)
        assertEquals(25.0, fee(249.0, 25.0), 0.001)
        assertEquals(25.0, fee(250.0, 25.0), 0.001)
        assertEquals(25.0, fee(480.0, 25.0), 0.001)
        assertEquals(48.0, fee(480.0, 0.0), 0.001)
    }
}

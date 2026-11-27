package com.ares.ewe.domain.cart

import com.ares.ewe.domain.model.ProductOption
import com.ares.ewe.domain.model.ProductOptionGroup
import org.json.JSONArray
import org.json.JSONObject

data class ComboChoice(
    val groupName: String,
    val optionName: String,
)

object ComboCart {
    const val PREFIX = "combo:"

    fun isComboLine(variantId: String): Boolean = variantId.startsWith(PREFIX)

    data class DecodedLine(
        val servingId: String?,
        val choices: List<ComboChoice>,
    )

    fun encode(choices: List<ComboChoice>, servingId: String? = null): String {
        val array = JSONArray()
        choices.forEach { choice ->
            array.put(
                JSONObject()
                    .put("groupName", choice.groupName)
                    .put("optionName", choice.optionName)
            )
        }
        val serving = servingId?.trim().orEmpty()
        if (serving.isEmpty()) return PREFIX + array.toString()
        return PREFIX + JSONObject().put("variantId", serving).put("choices", array).toString()
    }

    fun decodeLine(variantId: String): DecodedLine {
        if (!isComboLine(variantId)) return DecodedLine(null, emptyList())
        val raw = variantId.removePrefix(PREFIX).trim()
        if (raw.startsWith("{")) {
            val obj = JSONObject(raw)
            val serving = obj.optString("variantId").trim().ifBlank { null }
            return DecodedLine(serving, readChoices(obj.optJSONArray("choices") ?: JSONArray()))
        }
        return DecodedLine(null, readChoices(JSONArray(raw)))
    }

    fun decode(variantId: String): List<ComboChoice> = decodeLine(variantId).choices

    private fun readChoices(array: JSONArray): List<ComboChoice> = buildList {
        for (i in 0 until array.length()) {
            val item = array.optJSONObject(i) ?: continue
            val group = item.optString("groupName")
            val option = item.optString("optionName")
            if (group.isNotBlank() && option.isNotBlank()) {
                add(ComboChoice(group, option))
            }
        }
    }

    fun summary(choices: List<ComboChoice>): String {
        if (choices.isEmpty()) return ""
        val grouped = linkedMapOf<String, MutableList<String>>()
        choices.forEach { choice ->
            grouped.getOrPut(choice.groupName) { mutableListOf() }.add(choice.optionName)
        }
        return grouped.entries.joinToString(" · ") { (group, options) ->
            "${group}: ${options.joinToString(", ")}"
        }
    }

    fun choicesFor(
        groups: List<ProductOptionGroup>,
        selectedOptionIds: List<String>,
    ): List<ComboChoice> {
        return selectedOptionIds.mapNotNull { id ->
            for (group in groups) {
                val option = group.options.find { it.id == id } ?: continue
                return@mapNotNull ComboChoice(group.name, option.name)
            }
            null
        }
    }

    fun selectionIsComplete(groups: List<ProductOptionGroup>, selectedOptionIds: List<String>): Boolean {
        if (groups.isEmpty()) return true
        return groups.all { group ->
            val count = group.options.count { it.id in selectedOptionIds }
            count in group.minSelect..group.maxSelect
        }
    }

    /** Las primeras `minSelect` van incluidas cuando se puede elegir más. Lo demás suma su extra. */
    fun chargedExtra(groups: List<ProductOptionGroup>, selectedOptionIds: List<String>): Double {
        return groups.sumOf { group ->
            val selected = selectedInGroup(group, selectedOptionIds)
            val included = includedCount(group)
            selected.drop(included).sumOf { it.price }
        }
    }

    fun showsOptionPrice(
        group: ProductOptionGroup,
        option: ProductOption,
        selectedOptionIds: List<String>,
    ): Boolean {
        if (option.price <= 0.0) return false
        if (group.maxSelect <= group.minSelect) return true
        val selectedIds = selectedInGroup(group, selectedOptionIds).map { it.id }
        if (selectedIds.size < group.minSelect) return false
        val index = selectedIds.indexOf(option.id)
        return index < 0 || index >= group.minSelect
    }

    private fun includedCount(group: ProductOptionGroup): Int {
        return if (group.maxSelect > group.minSelect) group.minSelect else 0
    }

    private fun selectedInGroup(
        group: ProductOptionGroup,
        selectedOptionIds: List<String>,
    ): List<ProductOption> {
        return selectedOptionIds.mapNotNull { id -> group.options.find { it.id == id } }
    }
}

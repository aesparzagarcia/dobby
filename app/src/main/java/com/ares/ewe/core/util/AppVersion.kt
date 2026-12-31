package com.ares.ewe.core.util

/** Compara por números: 1.10.0 es más nueva que 1.9.9, y 1.2 es igual a 1.2.0. Ignora sufijos como `-dev`. */
fun isVersionNewer(version: String, than: String): Boolean {
    val a = versionNumbers(version)
    val b = versionNumbers(than)
    for (i in 0 until maxOf(a.size, b.size)) {
        val x = a.getOrElse(i) { 0 }
        val y = b.getOrElse(i) { 0 }
        if (x != y) return x > y
    }
    return false
}

private fun versionNumbers(version: String): List<Int> =
    version.substringBefore('-').split('.').map { it.trim().toIntOrNull() ?: 0 }

package com.prisma.music.ui

/**
 * Utilidades de búsqueda: normaliza texto para comparar sin importar
 * mayúsculas ni acentos.
 */
object SearchUtils {

    fun normalize(text: String): String {
        val lower = text.lowercase()
        val sb = StringBuilder(lower.length)
        for (ch in lower) {
            val normalized = when (ch) {
                'á', 'à', 'ä', 'â', 'ã' -> 'a'
                'é', 'è', 'ë', 'ê' -> 'e'
                'í', 'ì', 'ï', 'î' -> 'i'
                'ó', 'ò', 'ö', 'ô', 'õ' -> 'o'
                'ú', 'ù', 'ü', 'û' -> 'u'
                'ñ' -> 'n'
                'ç' -> 'c'
                else -> ch
            }
            sb.append(normalized)
        }
        return sb.toString()
    }

    fun matches(query: String, text: String): Boolean {
        if (query.isEmpty()) return false
        return normalize(text).contains(normalize(query))
    }
}
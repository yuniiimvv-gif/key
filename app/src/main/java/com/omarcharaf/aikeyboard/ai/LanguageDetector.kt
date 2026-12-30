package com.omarcharaf.aikeyboard.ai

object LanguageDetector {
    fun detect(text: String): String {
        val letters = text.filter { it.isLetter() }
        if (letters.isEmpty()) return "EN"
        val arabic = letters.count { it.code in 0x0600..0x06FF || it.code in 0x0750..0x077F }
        if (arabic.toDouble() / letters.length > 0.35) return "AR"
        val lower = " $text ".lowercase()
        val scores = mapOf(
            "FR" to listOf(" le ", " la ", " les ", " des ", " une ", " et ", " est ", "ç", "é", "à"),
            "ES" to listOf(" el ", " la ", " los ", " las ", " una ", " que ", " y ", "ñ", "¿", "¡"),
            "DE" to listOf(" der ", " die ", " das ", " und ", " ist ", " nicht ", "sch", "ß"),
            "IT" to listOf(" il ", " lo ", " gli ", " che ", " una ", " non ", "zione"),
            "PT" to listOf(" não ", " uma ", " você ", " que ", " os ", "ção", "ã")
        )
        val ranked = scores.mapValues { (_, markers) -> markers.sumOf { marker -> if (lower.contains(marker)) 1 else 0 } }
        val best = ranked.maxByOrNull { it.value }
        if (best != null && best.value >= 2) return best.key
        return "EN"
    }
}

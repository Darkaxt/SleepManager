package com.med.sleepmanager.rules

/** The name printed on the box, not the one the firmware reports. */
object DeviceNames {
    /** Consoles whose model is only a factory code. */
    private val factoryCodes = mapOf("GT78-VN" to "KONKR Pocket Advance")

    private enum class Maker(vararg val names: String) {
        KONKR("konkr"),
        AYANEO("ayaneo"),
        // Retroid names its factory as the maker.
        RETROID("retroid", "moorechip"),
        ANBERNIC("anbernic"),
        AYN("ayn"),
        MANGMI("mangmi"),
        GPD("gpd"),
        POWKIDDY("powkiddy"),
        ABXYLUTE("abxylute")
    }

    private val anbernicModel = Regex("(?i)^rg(\\d.*|ds|cube|rotate|slide|arc)?$")
    private val odinModel = Regex("(?i)^odin(\\d.*)?$")

    /** Words some firmware writes in capitals or in lower case. */
    private val words =
        listOf("Rotate", "Cube", "Slide", "Arc", "Plus", "Pro", "Max", "Mini", "Lite", "Ultra", "Portal", "Thor", "Odin")
            .associateBy(String::lowercase) + mapOf("rg" to "RG", "ds" to "DS")

    /**
     * "Odin 3", not "AYN Odin3". Many consoles report a factory or a chip
     * maker as [maker], so the model counts as much. A device from another
     * maker, such as a phone, keeps the name Android gives.
     */
    fun friendly(maker: String, model: String): String {
        val name = model.trim()
        factoryCodes[name.uppercase()]?.let { return it }
        val parts = split(name)
        val found = makerOf(split(maker) + parts, parts.firstOrNull().orEmpty())
        val shown =
            if (found == null) name else parts.filter { it.lowercase() !in found.names }.joinToString(" ") { written(it, found) }
        return shown.ifBlank { "handheld" }
    }

    private fun split(text: String): List<String> = text.split(' ', '_').filter(String::isNotBlank)

    private fun makerOf(said: List<String>, firstOfModel: String): Maker? {
        val lower = said.map(String::lowercase)
        return Maker.entries.firstOrNull { maker -> maker.names.any(lower::contains) }
            ?: when {
                anbernicModel.matches(firstOfModel) -> Maker.ANBERNIC
                odinModel.matches(firstOfModel) -> Maker.AYN
                else -> null
            }
    }

    private fun written(word: String, maker: Maker): String {
        val lower = word.lowercase()
        words[lower]?.takeIf { maker == Maker.ANBERNIC || maker == Maker.AYN }?.let { return it }
        return when {
            // "RG405M" is "RG 405M" on the box.
            maker == Maker.ANBERNIC && anbernicModel.matches(word) ->
                "RG " + word.drop(2).let { words[it.lowercase()] ?: it.uppercase() }
            maker == Maker.AYN && odinModel.matches(word) -> "Odin " + word.drop(4)
            else -> word
        }
    }
}

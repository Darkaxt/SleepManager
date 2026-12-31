package com.med.sleepmanager.rules

/** Comma-separated package lists kept by the firmware. */
object BackgroundCleaningRules {
    private val SAFE_ENTRY = Regex("[A-Za-z0-9_.]+")

    fun parse(value: String?): List<String> =
        value.orEmpty().trim()
            .takeUnless { it == "null" }
            .orEmpty()
            .split(',')
            .map(String::trim)
            .filter(String::isNotEmpty)

    /** Null when an entry could not be written safely; the list is then left alone. */
    fun format(packages: List<String>): String? =
        packages.takeIf { list -> list.all(SAFE_ENTRY::matches) }?.joinToString(",")
}

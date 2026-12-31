package com.med.sleepmanager.rules

/** Finds the cards a closed app leaves in recent apps. */
object RecentAppsRules {
    /** One line, because some privileged shells only return the first one. */
    const val LIST_COMMAND =
        "dumpsys activity recents | grep -oE 'Recent #.*type=[a-z]+|mActivityComponent=.*' | " +
            "tr '\\n' ' '"

    private val TASK = Regex("^\\d+: Task\\{\\S+ #(\\d+) type=(\\w+)")
    private val COMPONENT = Regex("mActivityComponent=([^/\\s]+)/")

    /** Before Android 12, `am stack remove` may not take the id of a task. */
    fun canRemove(sdk: Int): Boolean = sdk >= 31

    /**
     * Task ids whose first screen belongs to [packageName]. A game opened inside
     * the card of another app, such as a frontend, keeps that card.
     */
    fun taskIds(output: String?, packageName: String): List<Int> =
        output.orEmpty()
            .split("Recent #")
            .drop(1)
            .mapNotNull { entry ->
                val (id, type) = TASK.find(entry)?.destructured ?: return@mapNotNull null
                val owner = COMPONENT.find(entry)?.groupValues?.get(1)
                id.toIntOrNull()?.takeIf { type != "home" && owner == packageName }
            }

    fun removeCommand(taskId: Int): String = "am stack remove $taskId"
}

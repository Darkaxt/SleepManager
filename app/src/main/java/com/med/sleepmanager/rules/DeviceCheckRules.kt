package com.med.sleepmanager.rules

/** What the Device check page needs to know about one device. */
data class DeviceCheckFacts(
    val directAccess: Boolean,
    val helperInstalled: Boolean,
    val helperUnrestricted: Boolean,
    val helperWifiAllowed: Boolean,
    val batteryUnrestricted: Boolean?,
    val notificationsAllowed: Boolean,
    val unusedAppRestrictionsOff: Boolean?,
    /** Null when no selected option uses exact alarms. */
    val exactAlarmsAllowed: Boolean?,
    /** Null when the firmware has no background cleaner. */
    val cleanerProtected: Boolean?,
    /** False while the cleaner is turned off: it is then no threat. */
    val cleanerActive: Boolean,
    /** Null when unknown or absent; see [duraSpeedPresent]. */
    val duraSpeedOff: Boolean?,
    val duraSpeedPresent: Boolean,
    /** Null on devices without a lid. */
    val lidSensorReadable: Boolean?
)

enum class DeviceCheckGroup { PERMISSIONS, FIRMWARE }

enum class DeviceCheckId(val group: DeviceCheckGroup) {
    BATTERY(DeviceCheckGroup.PERMISSIONS),
    NOTIFICATIONS(DeviceCheckGroup.PERMISSIONS),
    EXACT_ALARMS(DeviceCheckGroup.PERMISSIONS),
    UNUSED_APP_RESTRICTIONS(DeviceCheckGroup.PERMISSIONS),
    SYSTEM_ACCESS(DeviceCheckGroup.FIRMWARE),
    HELPER(DeviceCheckGroup.FIRMWARE),
    HELPER_BACKGROUND(DeviceCheckGroup.FIRMWARE),
    HELPER_WIFI(DeviceCheckGroup.FIRMWARE),
    CLEANER(DeviceCheckGroup.FIRMWARE),
    DURASPEED(DeviceCheckGroup.FIRMWARE),
    LID_SENSOR(DeviceCheckGroup.FIRMWARE)
}

enum class DeviceCheckStatus {
    OK,
    FIX,

    /** Worth a look, but SleepManager cannot tell whether it is a problem. */
    CHECK
}

data class DeviceCheckItem(val id: DeviceCheckId, val status: DeviceCheckStatus)

object DeviceCheckRules {
    /** Only lists what exists on this device, problems first within each group. */
    fun items(facts: DeviceCheckFacts): List<DeviceCheckItem> =
        buildList {
            fun add(id: DeviceCheckId, ok: Boolean?) {
                if (ok != null) {
                    add(DeviceCheckItem(id, if (ok) DeviceCheckStatus.OK else DeviceCheckStatus.FIX))
                }
            }
            add(DeviceCheckId.BATTERY, facts.batteryUnrestricted)
            add(DeviceCheckId.NOTIFICATIONS, facts.notificationsAllowed)
            add(DeviceCheckId.EXACT_ALARMS, facts.exactAlarmsAllowed)
            add(DeviceCheckId.UNUSED_APP_RESTRICTIONS, facts.unusedAppRestrictionsOff)

            if (facts.directAccess) {
                add(DeviceCheckId.SYSTEM_ACCESS, true)
                add(DeviceCheckId.CLEANER, facts.cleanerProtected.takeIf { it == true || facts.cleanerActive })
            } else {
                add(DeviceCheckId.HELPER, facts.helperInstalled)
                if (facts.helperInstalled) {
                    add(DeviceCheckId.HELPER_BACKGROUND, facts.helperUnrestricted)
                    add(DeviceCheckId.HELPER_WIFI, facts.helperWifiAllowed)
                }
            }
            if (facts.duraSpeedPresent) {
                if (facts.duraSpeedOff == null) {
                    add(DeviceCheckItem(DeviceCheckId.DURASPEED, DeviceCheckStatus.CHECK))
                } else {
                    add(DeviceCheckId.DURASPEED, facts.duraSpeedOff)
                }
            }
            add(DeviceCheckId.LID_SENSOR, facts.lidSensorReadable)
        }.sortedWith(
            compareBy({ it.id.group }, { it.status == DeviceCheckStatus.OK }, { it.id })
        )

    /** What the page opens on, or null when everything is ready. */
    fun firstProblem(items: List<DeviceCheckItem>): DeviceCheckId? =
        items.firstOrNull { it.status == DeviceCheckStatus.FIX }?.id

    /**
     * Where the focus goes once [focused] is fixed, or null to leave it alone:
     * it is still a problem, it was not one of these, or nothing is left.
     */
    fun nextAfterFix(items: List<DeviceCheckItem>, focused: String?): DeviceCheckId? {
        val item = items.firstOrNull { it.id.name == focused } ?: return null
        return if (item.status == DeviceCheckStatus.OK) firstProblem(items) else null
    }

    fun problems(items: List<DeviceCheckItem>): Int =
        items.count { it.status == DeviceCheckStatus.FIX }
}

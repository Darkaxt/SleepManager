package com.med.sleepmanager.rules

/** The firmware page that runs a script the user picks. Each maker has its own. */
enum class FirmwareScriptPage {
    /** ANBERNIC: "Run Shell" opens by itself. */
    RUN_SHELL,

    /** AYANEO and KONKR: "Root Script" is a line of their Handheld Settings. */
    ROOT_SCRIPT
}

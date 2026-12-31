package com.med.sleepmanager.rules

import org.junit.Assert.assertEquals
import org.junit.Test

class DeviceNamesTest {
    @Test
    fun `a console has the name people know`() = check(
        Triple("ARBOR ARBOR", "GT78-VN", "KONKR Pocket Advance"),
        Triple("", "gt78-vn", "KONKR Pocket Advance"),
        Triple("ayn AYN", "Odin3", "Odin 3"),
        Triple("ayn AYN", "AYN Odin3", "Odin 3"),
        Triple("ayn AYN", "Odin2 Portal", "Odin 2 Portal"),
        Triple("ayn AYN", "Odin 2 Mini", "Odin 2 Mini"),
        Triple("ayn AYN", "AYN Thor Max", "Thor Max"),
        Triple("Moorechip Retroid", "Retroid Pocket Nova", "Pocket Nova"),
        Triple("Moorechip", "Retroid Pocket 3+", "Pocket 3+"),
        Triple("Anbernic", "RG Rotate", "RG Rotate"),
        Triple("Anbernic", "RG405M", "RG 405M"),
        Triple("Anbernic", "RG 47G1", "RG 47G1"),
        Triple("Anbernic", "RGcube", "RG Cube"),
        Triple("Anbernic", "RG DS PLUS", "RG DS Plus"),
        Triple("AYANEO AYANEO", "AYANEO Pocket MICRO 2", "Pocket MICRO 2"),
        Triple("AYANEO AYANEO", "KONKR Pocket BLOCK", "Pocket BLOCK"),
        Triple("MANGMI MANGMI", "AIR X", "AIR X"),
        Triple("GPD GPD", "XP Plus", "XP Plus"),
        Triple("Powkiddy", "POWKIDDY X28", "X28"),
        Triple("abxylute", "abxylute E1", "E1")
    )

    @Test
    fun `the model is enough when Android names a factory`() = check(
        Triple("alps alps", "RG405M", "RG 405M"),
        Triple("unknown", "RG Rotate", "RG Rotate"),
        Triple("QUALCOMM qti", "Odin3", "Odin 3"),
        Triple("QUALCOMM qti", "AYANEO Pocket MICRO 2", "Pocket MICRO 2")
    )

    @Test
    fun `another device keeps the name Android gives`() = check(
        Triple("Google google", "Pixel 9", "Pixel 9"),
        Triple("samsung samsung", "SM-S921B", "SM-S921B"),
        Triple("unknown", "RGB lamp", "RGB lamp"),
        Triple("unknown", "sdk_gphone64_arm64", "sdk_gphone64_arm64"),
        Triple("HUAWEI", "nova 5", "nova 5")
    )

    @Test
    fun `there is always something to show`() = check(
        Triple("", " ", "handheld"),
        Triple("AYN", "AYN", "handheld")
    )

    private fun check(vararg expected: Triple<String, String, String>) =
        expected.forEach { (maker, model, name) ->
            assertEquals("$maker $model", name, DeviceNames.friendly(maker, model))
        }
}

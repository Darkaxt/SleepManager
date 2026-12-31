package com.med.sleepmanager

import android.content.Context
import android.content.ContextWrapper
import android.content.SharedPreferences

/** A Context whose preferences live in memory; nothing else works on it. */
internal class FakeContext : ContextWrapper(null) {
    private val files = mutableMapOf<String, FakePreferences>()

    override fun getApplicationContext(): Context = this

    override fun getPackageName(): String = "com.med.sleepmanager"

    override fun getSharedPreferences(name: String, mode: Int): SharedPreferences =
        files.getOrPut(name) { FakePreferences() }
}

private class FakePreferences : SharedPreferences {
    private val values = linkedMapOf<String, Any?>()

    @Suppress("UNCHECKED_CAST")
    private fun <T> value(key: String?, default: T): T =
        if (key in values) values[key] as T else default

    override fun getAll(): MutableMap<String, *> = LinkedHashMap(values)
    override fun getString(key: String?, defValue: String?): String? = value(key, defValue)
    override fun getStringSet(key: String?, defValues: MutableSet<String>?): MutableSet<String>? =
        value(key, defValues)
    override fun getInt(key: String?, defValue: Int): Int = value(key, defValue)
    override fun getLong(key: String?, defValue: Long): Long = value(key, defValue)
    override fun getFloat(key: String?, defValue: Float): Float = value(key, defValue)
    override fun getBoolean(key: String?, defValue: Boolean): Boolean = value(key, defValue)
    override fun contains(key: String?): Boolean = key in values
    override fun edit(): SharedPreferences.Editor = Editor()
    override fun registerOnSharedPreferenceChangeListener(
        listener: SharedPreferences.OnSharedPreferenceChangeListener?
    ) = Unit
    override fun unregisterOnSharedPreferenceChangeListener(
        listener: SharedPreferences.OnSharedPreferenceChangeListener?
    ) = Unit

    /** As Android does it: clear() goes first, whatever the order of the calls. */
    private inner class Editor : SharedPreferences.Editor {
        private val changes = linkedMapOf<String, Any?>()
        private val removed = mutableSetOf<String>()
        private var clear = false

        private fun put(key: String?, value: Any?) = apply {
            if (value == null) return@apply run { remove(key) }
            removed.remove(key)
            changes[key!!] = value
        }

        override fun putString(key: String?, value: String?) = put(key, value)
        override fun putStringSet(key: String?, values: MutableSet<String>?) = put(key, values)
        override fun putInt(key: String?, value: Int) = put(key, value)
        override fun putLong(key: String?, value: Long) = put(key, value)
        override fun putFloat(key: String?, value: Float) = put(key, value)
        override fun putBoolean(key: String?, value: Boolean) = put(key, value)
        override fun remove(key: String?): Editor = apply {
            changes.remove(key)
            removed += key!!
        }
        override fun clear() = apply { clear = true }
        override fun commit(): Boolean {
            if (clear) values.clear()
            values -= removed
            values += changes
            return true
        }
        override fun apply() {
            commit()
        }
    }
}

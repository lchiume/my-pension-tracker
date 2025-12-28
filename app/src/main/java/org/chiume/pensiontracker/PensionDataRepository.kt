package org.chiume.pensiontracker // Make sure this matches your package name!

import android.content.Context
import androidx.appcompat.app.AppCompatDelegate
import java.util.Calendar

class PensionDataRepository(context: Context) {

    private val prefs = context.getSharedPreferences(PREF_FILE_NAME, Context.MODE_PRIVATE)

    // --- Public Functions to Save and Load Data ---

    /**
     * Saves all the initial settings data.
     * This is called from the SettingsFragment.
     */
    fun saveSettings(
        midnightStartAmount: Double,
        dailyIncrement: Double,
        exchangeRate: Double
    ) {
        val now = System.currentTimeMillis()
        val startOfDay = getStartOfDay(now)

        // *** FIX: Replaced 'with(prefs.edit())' with 'prefs.edit().apply' ***
        prefs.edit().apply {
            putDouble(KEY_MIDNIGHT_START_AMOUNT, midnightStartAmount)
            putDouble(KEY_DAILY_INCREMENT, dailyIncrement)
            putDouble(KEY_EXCHANGE_RATE, exchangeRate)
            putLong(KEY_START_DAY_TIMESTAMP, startOfDay)
            putLong(KEY_LAST_MILESTONE, (midnightStartAmount / MILESTONE_AMOUNT).toLong() * MILESTONE_AMOUNT)
            putBoolean(KEY_DATA_EXISTS, true)
        }.apply() // This second .apply() commits the changes
    }

    /**
     * Adds a deposit to the saved midnight start amount.
     * This is called from the TrackerFragment.
     */
    fun saveDeposit(depositAmount: Double) {
        val currentAmount = getMidnightStartAmount()
        val newAmount = currentAmount + depositAmount
        prefs.edit().apply {
            putDouble(KEY_MIDNIGHT_START_AMOUNT, newAmount)
        }.apply()
    }

    /**
     * Saves the user's theme preference (Dark or Light).
     */
    fun saveTheme(isDark: Boolean) {
        prefs.edit().apply {
            putString(KEY_THEME, if (isDark) "dark" else "light")
        }.apply()
    }

    /**
     * Saves the last celebrated milestone.
     */
    fun saveLastMilestone(milestone: Long) {
        prefs.edit().apply {
            putLong(KEY_LAST_MILESTONE, milestone)
        }.apply()
    }

    // --- Public Functions to Get Data ---

    fun getMidnightStartAmount(): Double = prefs.getDouble(KEY_MIDNIGHT_START_AMOUNT, 0.0)
    fun getDailyIncrement(): Double = prefs.getDouble(KEY_DAILY_INCREMENT, 0.0)
    fun getExchangeRate(): Double = prefs.getDouble(KEY_EXCHANGE_RATE, 0.0)
    fun getStartDayTimestamp(): Long = prefs.getLong(KEY_START_DAY_TIMESTAMP, 0L)
    fun getLastMilestone(): Long = prefs.getLong(KEY_LAST_MILESTONE, 0L)
    fun isDataSaved(): Boolean = prefs.getBoolean(KEY_DATA_EXISTS, false)
    fun getTheme(): String = prefs.getString(KEY_THEME, "dark") ?: "dark"

    /**
     * Applies the saved theme to the entire app.
     */
    fun applyTheme() {
        when (getTheme()) {
            "light" -> AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
            else -> AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES)
        }
    }

    // --- Private Helper Functions ---

    /**
     * Helper to get the timestamp for midnight of the current day.
     */
    private fun getStartOfDay(timestamp: Long): Long {
        return Calendar.getInstance().apply {
            timeInMillis = timestamp
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    /**
     * Helper functions to allow SharedPreferences to save and load Doubles precisely.
     * This fixes the 'toLongBits' and 'fromLongBits' errors.
     */
    private fun android.content.SharedPreferences.Editor.putDouble(key: String, value: Double) {
        putLong(key, java.lang.Double.doubleToLongBits(value))
    }

    private fun android.content.SharedPreferences.getDouble(key: String, default: Double): Double {
        return java.lang.Double.longBitsToDouble(getLong(key, java.lang.Double.doubleToLongBits(default)))
    }

    // --- Constants for our preference keys ---
    companion object {
        private const val PREF_FILE_NAME = "pension_data"
        private const val KEY_MIDNIGHT_START_AMOUNT = "pension_midnightStartAmount"
        private const val KEY_DAILY_INCREMENT = "pension_dailyIncrement"
        private const val KEY_EXCHANGE_RATE = "pension_exchangeRate"
        private const val KEY_START_DAY_TIMESTAMP = "pension_startDayTimestamp"
        private const val KEY_LAST_MILESTONE = "pension_lastMilestone"
        private const val KEY_DATA_EXISTS = "pension_data_exists"
        private const val KEY_THEME = "pension_theme"

        const val MILESTONE_AMOUNT = 5000000L // Public for the tracker
    }
}
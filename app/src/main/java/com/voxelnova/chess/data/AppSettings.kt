package com.voxelnova.chess.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class BoardTheme { WOOD, GREEN, BLUE, MARBLE, WALNUT, CORAL }

enum class AppTheme { SYSTEM, LIGHT, DARK }

data class AppSettings(
    val boardTheme: BoardTheme = BoardTheme.WOOD,
    val appTheme: AppTheme = AppTheme.SYSTEM,
    val sound: Boolean = true,
    val haptics: Boolean = true,
    val showLegalMoves: Boolean = true,
    val showCoordinates: Boolean = true,
    val animations: Boolean = true,
    /** In two-player mode, turn the board after every move. */
    val autoFlip: Boolean = false,
)

data class Stats(
    val wins: Int = 0,
    val draws: Int = 0,
    val losses: Int = 0,
    /** Highest computer level the player has beaten (0 = none). */
    val bestLevelBeaten: Int = 0,
    val currentStreak: Int = 0,
    val bestStreak: Int = 0,
) {
    val games: Int get() = wins + draws + losses
}

/** Settings and statistics stored in SharedPreferences, exposed as StateFlows. */
class SettingsStore(context: Context) {
    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(loadSettings())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    private val _stats = MutableStateFlow(loadStats())
    val stats: StateFlow<Stats> = _stats.asStateFlow()

    fun update(transform: (AppSettings) -> AppSettings) {
        val s = transform(_settings.value)
        _settings.value = s
        prefs.edit()
            .putString("boardTheme", s.boardTheme.name)
            .putString("appTheme", s.appTheme.name)
            .putBoolean("sound", s.sound)
            .putBoolean("haptics", s.haptics)
            .putBoolean("legal", s.showLegalMoves)
            .putBoolean("coords", s.showCoordinates)
            .putBoolean("anim", s.animations)
            .putBoolean("autoFlip", s.autoFlip)
            .apply()
    }

    /** result: 1 win, 0 draw, -1 loss (from the human's point of view). */
    fun recordGame(result: Int, level: Int) {
        val o = _stats.value
        val streak = if (result > 0) o.currentStreak + 1 else 0
        val s = o.copy(
            wins = o.wins + if (result > 0) 1 else 0,
            draws = o.draws + if (result == 0) 1 else 0,
            losses = o.losses + if (result < 0) 1 else 0,
            bestLevelBeaten = if (result > 0) maxOf(o.bestLevelBeaten, level) else o.bestLevelBeaten,
            currentStreak = streak,
            bestStreak = maxOf(o.bestStreak, streak),
        )
        _stats.value = s
        saveStats(s)
    }

    fun resetStats() {
        _stats.value = Stats()
        saveStats(Stats())
    }

    private fun saveStats(s: Stats) {
        prefs.edit()
            .putInt("wins", s.wins).putInt("draws", s.draws).putInt("losses", s.losses)
            .putInt("bestLevel", s.bestLevelBeaten)
            .putInt("streak", s.currentStreak).putInt("bestStreak", s.bestStreak)
            .apply()
    }

    private fun loadSettings() = AppSettings(
        boardTheme = enumOr(prefs.getString("boardTheme", null), BoardTheme.WOOD),
        appTheme = enumOr(prefs.getString("appTheme", null), AppTheme.SYSTEM),
        sound = prefs.getBoolean("sound", true),
        haptics = prefs.getBoolean("haptics", true),
        showLegalMoves = prefs.getBoolean("legal", true),
        showCoordinates = prefs.getBoolean("coords", true),
        animations = prefs.getBoolean("anim", true),
        autoFlip = prefs.getBoolean("autoFlip", false),
    )

    private fun loadStats() = Stats(
        wins = prefs.getInt("wins", 0),
        draws = prefs.getInt("draws", 0),
        losses = prefs.getInt("losses", 0),
        bestLevelBeaten = prefs.getInt("bestLevel", 0),
        currentStreak = prefs.getInt("streak", 0),
        bestStreak = prefs.getInt("bestStreak", 0),
    )

    private inline fun <reified T : Enum<T>> enumOr(name: String?, default: T): T =
        name?.let { n -> enumValues<T>().firstOrNull { it.name == n } } ?: default
}

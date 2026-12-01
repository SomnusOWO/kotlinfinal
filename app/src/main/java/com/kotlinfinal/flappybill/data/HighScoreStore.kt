package com.kotlinfinal.flappybill.data

import android.content.Context
import android.content.SharedPreferences
import com.kotlinfinal.flappybill.game.DifficultyMode
import com.kotlinfinal.flappybill.game.ScoreRepository

/**
 * SharedPreferences-backed persistence for per-difficulty high scores,
 * last selected difficulty mode, and sound mute preference.
 */
class HighScoreStore(context: Context) : ScoreRepository {

    private val prefs: SharedPreferences = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    override fun getBestScore(difficulty: DifficultyMode): Int {
        return prefs.getInt(bestKey(difficulty), 0)
    }

    override fun saveBestScore(difficulty: DifficultyMode, score: Int) {
        val current = getBestScore(difficulty)
        if (score > current) {
            prefs.edit().putInt(bestKey(difficulty), score).apply()
        }
    }

    override fun getLastDifficulty(): DifficultyMode {
        val savedName = prefs.getString(KEY_LAST_DIFFICULTY, DifficultyMode.CLASSIC.name)
        return DifficultyMode.entries.firstOrNull { it.name == savedName } ?: DifficultyMode.CLASSIC
    }

    override fun setLastDifficulty(difficulty: DifficultyMode) {
        prefs.edit().putString(KEY_LAST_DIFFICULTY, difficulty.name).apply()
    }

    fun isMuted(): Boolean = prefs.getBoolean(KEY_IS_MUTED, false)

    fun setMuted(muted: Boolean) {
        prefs.edit().putBoolean(KEY_IS_MUTED, muted).apply()
    }

    private fun bestKey(difficulty: DifficultyMode): String = "best_score_${difficulty.name}"

    private companion object {
        const val PREFS_NAME = "flappy_bill_prefs"
        const val KEY_LAST_DIFFICULTY = "last_difficulty"
        const val KEY_IS_MUTED = "is_muted"
    }
}

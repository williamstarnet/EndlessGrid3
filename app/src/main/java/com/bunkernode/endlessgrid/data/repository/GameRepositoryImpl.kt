package com.bunkernode.endlessgrid.data.repository

import android.content.Context
import android.content.SharedPreferences
import com.bunkernode.endlessgrid.domain.model.GameScore
import com.bunkernode.endlessgrid.domain.repository.GameRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class GameRepositoryImpl(context: Context) : GameRepository {
    private val prefs: SharedPreferences = context.getSharedPreferences("game_prefs", Context.MODE_PRIVATE)

    override suspend fun getHighScore(): Long = withContext(Dispatchers.IO) {
        prefs.getLong("high_score", 0L)
    }

    override suspend fun saveHighScore(score: Long): Unit = withContext(Dispatchers.IO) {
        val current = prefs.getLong("high_score", 0L)
        if (score > current) {
            prefs.edit().putLong("high_score", score).apply()
        }
    }

    override suspend fun getLocalRankings(): List<GameScore> = withContext(Dispatchers.IO) {
        // Por enquanto, retorna apenas o recorde como um ranking simples
        val high = getHighScore()
        if (high > 0) {
            listOf(GameScore(high, System.currentTimeMillis()))
        } else {
            emptyList()
        }
    }

    override suspend fun isAdFreeUnlocked(): Boolean = withContext(Dispatchers.IO) {
        prefs.getBoolean("ad_free", false)
    }

    override suspend fun setAdFreeUnlocked(unlocked: Boolean): Unit = withContext(Dispatchers.IO) {
        prefs.edit().putBoolean("ad_free", unlocked).apply()
    }
}
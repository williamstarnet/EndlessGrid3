package com.bunkernode.endlessgrid.domain.repository

import com.bunkernode.endlessgrid.domain.model.GameScore

interface GameRepository {
    suspend fun getHighScore(): Long
    suspend fun saveHighScore(score: Long)
    suspend fun getLocalRankings(): List<GameScore>
    suspend fun isAdFreeUnlocked(): Boolean
    suspend fun setAdFreeUnlocked(unlocked: Boolean)
}
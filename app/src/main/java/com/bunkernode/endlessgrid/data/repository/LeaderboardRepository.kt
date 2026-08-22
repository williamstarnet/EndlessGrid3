package com.bunkernode.endlessgrid.data.repository

import com.bunkernode.endlessgrid.domain.model.GameScore
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.DataSnapshot
import kotlinx.coroutines.tasks.await

class LeaderboardRepository {
    private val database by lazy {
        try {
            FirebaseDatabase.getInstance().getReference("leaderboard")
        } catch (e: Exception) {
            null
        }
    }

    suspend fun submitScore(playerName: String, score: Long) {
        try {
            val entry = mapOf(
                "playerName" to playerName,
                "score" to score,
                "timestamp" to System.currentTimeMillis()
            )
            database?.push()?.setValue(entry)?.await()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    suspend fun getTopScores(limit: Int = 10): List<GameScore> {
        val db = database ?: return emptyList()
        return try {
            val snapshot: DataSnapshot = db.orderByChild("score").limitToLast(limit).get().await()
            snapshot.children.mapNotNull { child ->
                val name = child.child("playerName").value as? String ?: "Anonymous"
                val scoreValue = child.child("score").value as? Long ?: 0L
                val time = child.child("timestamp").value as? Long ?: 0L
                GameScore(score = scoreValue, playerName = name, date = time)
            }.reversed()
        } catch (e: Exception) {
            emptyList()
        }
    }
}

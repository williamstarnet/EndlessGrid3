package com.bunkernode.endlessgrid.domain.model

data class GameScore(
    val score: Long,
    val date: Long,
    val playerName: String = "Player"
)
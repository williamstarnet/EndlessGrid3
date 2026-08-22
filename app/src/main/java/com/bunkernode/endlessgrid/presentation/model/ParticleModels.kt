package com.bunkernode.endlessgrid.presentation.model

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import kotlin.random.Random

data class Particle(
    var position: Offset,
    var velocity: Offset,
    val color: Color,
    var alpha: Float = 1f,
    var lifeTime: Int = 30 // Frames
) {
    fun update() {
        position += velocity
        alpha -= 1f / lifeTime
        lifeTime--
    }
}

class ParticleSystem {
    private val _particles = mutableListOf<Particle>()
    val particles: List<Particle> get() = _particles

    fun spawnBurst(origin: Offset, color: Color, count: Int = 10) {
        repeat(count) {
            _particles.add(
                Particle(
                    position = origin,
                    velocity = Offset(
                        Random.nextFloat() * 10f - 5f,
                        Random.nextFloat() * 10f - 5f
                    ),
                    color = color,
                    lifeTime = Random.nextInt(20, 40)
                )
            )
        }
    }

    fun update() {
        val iterator = _particles.iterator()
        while (iterator.hasNext()) {
            val p = iterator.next()
            p.update()
            if (p.lifeTime <= 0) {
                iterator.remove()
            }
        }
    }
}

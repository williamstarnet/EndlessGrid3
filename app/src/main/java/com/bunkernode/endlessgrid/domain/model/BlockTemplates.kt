package com.bunkernode.endlessgrid.domain.model


import com.bunkernode.endlessgrid.domain.model.BlockType
import java.util.UUID
import kotlin.random.Random

object BlockTemplates {

    private val COLORS = listOf(
        0xFFE53935.toInt(), // Vermelho
        0xFF1E88E5.toInt(), // Azul
        0xFF43A047.toInt(), // Verde
        0xFFFB8C00.toInt(), // Laranja
        0xFF8E24AA.toInt(), // Roxo
        0xFF00ACC1.toInt()  // Ciano
    )

    // Categoria: Simples (Sempre aparecem)
    private val SHAPES_SIMPLE = listOf(
        arrayOf(booleanArrayOf(true)), // 1x1
        arrayOf(booleanArrayOf(true, true)), // 1x2
        arrayOf(booleanArrayOf(true), booleanArrayOf(true)), // 2x1
        arrayOf(booleanArrayOf(true, true), booleanArrayOf(true, true)) // 2x2
    )

    // Categoria: Médias (Score > 500)
    private val SHAPES_MEDIUM = listOf(
        arrayOf(booleanArrayOf(true, true, true)), // 1x3
        arrayOf(booleanArrayOf(true), booleanArrayOf(true), booleanArrayOf(true)), // 3x1
        arrayOf(booleanArrayOf(true, true), booleanArrayOf(true, false)), // L pequeno
        arrayOf(booleanArrayOf(true, true, true), booleanArrayOf(false, true, false)) // T
    )

    // Categoria: Complexas (Score > 1500)
    private val SHAPES_COMPLEX = listOf(
        arrayOf(booleanArrayOf(true, true, true, true)), // 1x4
        arrayOf(booleanArrayOf(true), booleanArrayOf(true), booleanArrayOf(true), booleanArrayOf(true)), // 4x1
        arrayOf(
            booleanArrayOf(true, true, true),
            booleanArrayOf(true, true, true),
            booleanArrayOf(true, true, true)
        ), // 3x3
        arrayOf(
            booleanArrayOf(true, false),
            booleanArrayOf(true, false),
            booleanArrayOf(true, true)
        ) // L grande
    )

    fun generateBlocks(count: Int = 3, currentScore: Int = 0): List<BlockShape> {
        return List(count) {
            val randomShape = when {
                currentScore > 1500 -> {
                    val r = Random.nextFloat()
                    when {
                        r < 0.3f -> SHAPES_SIMPLE.random()
                        r < 0.7f -> SHAPES_MEDIUM.random()
                        else -> SHAPES_COMPLEX.random()
                    }
                }
                currentScore > 500 -> {
                    if (Random.nextBoolean()) SHAPES_SIMPLE.random() else SHAPES_MEDIUM.random()
                }
                else -> SHAPES_SIMPLE.random()
            }

            val type = when {
                Random.nextFloat() < 0.05f -> BlockType.BOMB
                Random.nextFloat() < 0.03f -> BlockType.CRYSTAL
                else -> BlockType.NORMAL
            }

            val color = if (type != BlockType.NORMAL) {
                if (type == BlockType.BOMB) 0xFF000000.toInt() else 0xFFFFFFFF.toInt()
            } else {
                COLORS.random()
            }

            BlockShape(
                id = UUID.randomUUID().toString(),
                shape = randomShape,
                color = color,
                type = type
            )
        }
    }

    // Mantém compatibilidade com chamadas antigas se houver
    fun generateRandomBlocks(count: Int = 3): List<BlockShape> = generateBlocks(count, 0)
}

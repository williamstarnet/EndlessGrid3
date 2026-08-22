package com.bunkernode.endlessgrid.domain.model

/**
 * Posição na matriz 8x8.
 */
data class CellPoint(
    val row: Int,
    val col: Int
)

/**
 * Tipo de comportamento da peça.
 */
enum class BlockType {
    NORMAL,
    BOMB,    // Explode 3x3
    CRYSTAL  // Limpa linha e coluna completa
}

/**
 * Representa um bloco que o jogador pode arrastar para o tabuleiro.
 */
data class BlockShape(
    val id: String,
    val shape: Array<BooleanArray>,
    val color: Int,
    val type: BlockType = BlockType.NORMAL
) {
    val width: Int get() = shape[0].size
    val height: Int get() = shape.size

    /**
     * Retorna uma nova instância com a matriz rotacionada 90 graus.
     */
    fun rotated(): BlockShape {
        val rows = shape.size
        val cols = shape[0].size
        val newShape = Array(cols) { BooleanArray(rows) }

        for (r in 0 until rows) {
            for (c in 0 until cols) {
                newShape[c][rows - 1 - r] = shape[r][c]
            }
        }
        return this.copy(shape = newShape)
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false
        other as BlockShape
        return id == other.id
    }

    override fun hashCode(): Int = id.hashCode()
}

/**
 * Estado atual do tabuleiro e da partida.
 */
data class GameState(
    val grid: Array<IntArray> = Array(8) { IntArray(8) { 0 } }, // 0 = vazio, >0 = cor ocupada
    val score: Int = 0,
    val highScore: Int = 0,
    val streakCombo: Int = 0,
    val isFeverMode: Boolean = false,
    val availableBlocks: List<BlockShape> = emptyList(),
    val heldBlock: BlockShape? = null,
    val isAdFree: Boolean = false,
    val isGameOver: Boolean = false
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false
        other as GameState
        return grid.contentDeepEquals(other.grid) &&
                score == other.score &&
                highScore == other.highScore &&
                streakCombo == other.streakCombo &&
                isFeverMode == other.isFeverMode &&
                availableBlocks == other.availableBlocks &&
                heldBlock == other.heldBlock &&
                isAdFree == other.isAdFree &&
                isGameOver == other.isGameOver
    }

    override fun hashCode(): Int {
        var result = grid.contentDeepHashCode()
        result = 31 * result + score
        result = 31 * result + highScore
        result = 31 * result + streakCombo
        result = 31 * result + isFeverMode.hashCode()
        result = 31 * result + availableBlocks.hashCode()
        result = 31 * result + (heldBlock?.hashCode() ?: 0)
        result = 31 * result + isAdFree.hashCode()
        result = 31 * result + isGameOver.hashCode()
        return result
    }
}

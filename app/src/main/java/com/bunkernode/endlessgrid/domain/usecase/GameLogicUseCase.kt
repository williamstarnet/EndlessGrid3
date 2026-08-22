package com.bunkernode.endlessgrid.domain.usecase

import com.bunkernode.endlessgrid.domain.model.BlockShape
import com.bunkernode.endlessgrid.domain.model.BlockType
import com.bunkernode.endlessgrid.domain.model.GameState

class GameLogicUseCase {

    companion object {
        const val GRID_SIZE = 8
        const val BASE_POINTS_PER_CELL = 10
        const val LINE_CLEAR_BONUS = 100
        const val SPECIAL_ACTION_BONUS = 250
        const val FEVER_THRESHOLD = 500
    }

    /**
     * Verifica se uma peça pode ser posicionada nas coordenadas (startRow, startCol).
     */
    fun canPlaceBlock(grid: Array<IntArray>, block: BlockShape, startRow: Int, startCol: Int): Boolean {
        for (r in 0 until block.height) {
            for (c in 0 until block.width) {
                if (block.shape[r][c]) {
                    val targetRow = startRow + r
                    val targetCol = startCol + c

                    // Fora dos limites da grade 8x8
                    if ((targetRow !in 0 until GRID_SIZE) || (targetCol !in 0 until GRID_SIZE)) {
                        return false
                    }
                    // Célula já ocupada
                    if (grid[targetRow][targetCol] != 0) {
                        return false
                    }
                }
            }
        }
        return true
    }

    /**
     * Posiciona a peça no tabuleiro, calcula linhas/colunas cheias, pontuação e combo.
     */
    fun placeBlockAndResolve(currentState: GameState, block: BlockShape, startRow: Int, startCol: Int): GameState {
        if (!canPlaceBlock(currentState.grid, block, startRow, startCol)) {
            return currentState
        }

        // 1. Clona a grade e insere a peça
        val newGrid = Array(GRID_SIZE) { r -> currentState.grid[r].clone() }
        var placedCellsCount = 0

        for (r in 0 until block.height) {
            for (c in 0 until block.width) {
                if (block.shape[r][c]) {
                    newGrid[startRow + r][startCol + c] = block.color
                    placedCellsCount++
                }
            }
        }

        // 1.1 Processa Efeitos Especiais (Bomba ou Cristal)
        var specialPoints = 0
        when (block.type) {
            BlockType.BOMB -> {
                // Explode área 3x3 ao redor do ponto de inserção (centro da peça)
                val centerRow = startRow + block.height / 2
                val centerCol = startCol + block.width / 2
                for (r in (centerRow - 1)..(centerRow + 1)) {
                    for (c in (centerCol - 1)..(centerCol + 1)) {
                        if (r in 0 until GRID_SIZE && c in 0 until GRID_SIZE) {
                            if (newGrid[r][c] != 0) {
                                newGrid[r][c] = 0
                                specialPoints += BASE_POINTS_PER_CELL
                            }
                        }
                    }
                }
                specialPoints += SPECIAL_ACTION_BONUS
            }
            BlockType.CRYSTAL -> {
                // Limpa toda a linha e coluna onde a peça tocou
                for (r in 0 until block.height) {
                    val rowToClear = startRow + r
                    if (rowToClear in 0 until GRID_SIZE) {
                        for (c in 0 until GRID_SIZE) {
                            if (newGrid[rowToClear][c] != 0) {
                                newGrid[rowToClear][c] = 0
                                specialPoints += BASE_POINTS_PER_CELL
                            }
                        }
                    }
                }
                for (c in 0 until block.width) {
                    val colToClear = startCol + c
                    if (colToClear in 0 until GRID_SIZE) {
                        for (r in 0 until GRID_SIZE) {
                            if (newGrid[r][colToClear] != 0) {
                                newGrid[r][colToClear] = 0
                                specialPoints += BASE_POINTS_PER_CELL
                            }
                        }
                    }
                }
                specialPoints += SPECIAL_ACTION_BONUS
            }
            else -> {}
        }

        // 2. Identifica linhas e colunas completas
        val fullRows = mutableListOf<Int>()
        val fullCols = mutableListOf<Int>()

        for (r in 0 until GRID_SIZE) {
            if (newGrid[r].all { it != 0 }) fullRows.add(r)
        }

        for (c in 0 until GRID_SIZE) {
            var isColFull = true
            for (r in 0 until GRID_SIZE) {
                if (newGrid[r][c] == 0) {
                    isColFull = false
                    break
                }
            }
            if (isColFull) fullCols.add(c)
        }

        // 3. Limpa as linhas e colunas completas
        for (r in fullRows) {
            for (c in 0 until GRID_SIZE) {
                newGrid[r][c] = 0
            }
        }
        for (c in fullCols) {
            for (r in 0 until GRID_SIZE) {
                newGrid[r][c] = 0
            }
        }

        // 4. Cálculo de Pontuação e Streak Combo
        val linesCleared = fullRows.size + fullCols.size
        val newStreak = if (linesCleared > 0) currentState.streakCombo + linesCleared else 0
        val multiplier = if (currentState.isFeverMode) 2 else 1

        val pointsEarned = (placedCellsCount * BASE_POINTS_PER_CELL +
                linesCleared * LINE_CLEAR_BONUS * (1 + newStreak / 2) + specialPoints) * multiplier

        val newScore = currentState.score + pointsEarned
        val isFever = newStreak >= 3 || (newScore % FEVER_THRESHOLD < 200 && newScore >= FEVER_THRESHOLD)

        // 5. Remove a peça usada da lista de peças disponíveis
        val remainingBlocks = currentState.availableBlocks.filter { it.id != block.id }

        // 6. Verifica se o jogo acabou (Game Over)
        val isGameOver = remainingBlocks.isNotEmpty() && !hasAnyValidMove(newGrid, remainingBlocks)

        return currentState.copy(
            grid = newGrid,
            score = newScore,
            streakCombo = newStreak,
            isFeverMode = isFever,
            availableBlocks = remainingBlocks,
            isGameOver = isGameOver
        )
    }

    /**
     * Verifica se ainda existe pelo menos uma posição válida para qualquer peça restante.
     */
    fun hasAnyValidMove(grid: Array<IntArray>, blocks: List<BlockShape>): Boolean {
        for (block in blocks) {
            for (r in 0 until GRID_SIZE) {
                for (c in 0 until GRID_SIZE) {
                    if (canPlaceBlock(grid, block, r, c)) {
                        return true
                    }
                }
            }
        }
        return false
    }
}
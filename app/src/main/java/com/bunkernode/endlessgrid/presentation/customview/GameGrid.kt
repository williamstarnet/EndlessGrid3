package com.bunkernode.endlessgrid.presentation.customview

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import com.bunkernode.endlessgrid.domain.model.BlockShape
import com.bunkernode.endlessgrid.domain.model.BlockType
import com.bunkernode.endlessgrid.domain.model.GameState
import com.bunkernode.endlessgrid.presentation.model.ParticleSystem

@Composable
fun GameGrid(
    gameState: GameState,
    draggingBlock: BlockShape?,
    onDrop: (row: Int, col: Int) -> Unit
) {
    var touchPosition by remember { mutableStateOf(Offset.Zero) }
    var isDragging by remember { mutableStateOf(false) }
    val particleSystem = remember { ParticleSystem() }
    var frame by remember { mutableStateOf(0) }

    LaunchedEffect(Unit) {
        while (true) {
            withFrameNanos {
                particleSystem.update()
                frame++
            }
        }
    }

    LaunchedEffect(gameState.score) {
        if (gameState.score > 0) {
            particleSystem.spawnBurst(Offset(400f, 400f), Color.Yellow, 20)
        }
    }

    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(draggingBlock) {
                detectDragGestures(
                    onDragStart = { touchPosition = it; isDragging = true },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        touchPosition += dragAmount
                    },
                    onDragEnd = {
                        isDragging = false
                        if (draggingBlock != null) {
                            val cellSize = size.width.toFloat() / 8f
                            val targetCol = (touchPosition.x / cellSize).toInt()
                            val targetRow = ((touchPosition.y - (draggingBlock.height * cellSize)) / cellSize).toInt()
                            onDrop(targetRow, targetCol)
                        }
                    },
                    onDragCancel = { isDragging = false }
                )
            }
    ) {
        val cellSize = size.width / 8f
        val margin = 4f
        val cornerRadius = CornerRadius(8f, 8f)

        // 1. Células
        for (r in 0 until 8) {
            for (c in 0 until 8) {
                val colorHex = gameState.grid[r][c]
                val color = if (colorHex != 0) Color(colorHex) else Color(0xFF2A2A2A)
                drawRoundRect(
                    color = color,
                    topLeft = Offset(c * cellSize + margin, r * cellSize + margin),
                    size = Size(cellSize - 2 * margin, cellSize - 2 * margin),
                    cornerRadius = cornerRadius
                )
            }
        }

        // 2. Partículas
        particleSystem.particles.forEach { p ->
            drawCircle(
                color = p.color.copy(alpha = p.alpha),
                radius = 6f,
                center = p.position
            )
        }

        // 3. Drag Preview
        if (isDragging && draggingBlock != null) {
            val targetCol = (touchPosition.x / cellSize).toInt()
            val targetRow = ((touchPosition.y - (draggingBlock.height * cellSize)) / cellSize).toInt()

            for (r in 0 until draggingBlock.height) {
                for (c in 0 until draggingBlock.width) {
                    if (draggingBlock.shape[r][c]) {
                        val pr = targetRow + r
                        val pc = targetCol + c
                        if (pr in 0 until 8 && pc in 0 until 8) {
                            val rectOffset = Offset(pc * cellSize + margin, pr * cellSize + margin)
                            val rectSize = Size(cellSize - 2 * margin, cellSize - 2 * margin)
                            drawRoundRect(
                                color = Color(draggingBlock.color).copy(alpha = 0.5f),
                                topLeft = rectOffset,
                                size = rectSize,
                                cornerRadius = cornerRadius
                            )
                        }
                    }
                }
            }
        }
    }
}

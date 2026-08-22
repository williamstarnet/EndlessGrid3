package com.bunkernode.endlessgrid.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bunkernode.endlessgrid.domain.model.BlockShape
import com.bunkernode.endlessgrid.domain.model.BlockTemplates
import com.bunkernode.endlessgrid.domain.model.GameState
import com.bunkernode.endlessgrid.domain.repository.GameRepository
import com.bunkernode.endlessgrid.domain.usecase.GameLogicUseCase
import com.bunkernode.endlessgrid.data.repository.LeaderboardRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class GameViewModel(
    private val gameLogic: GameLogicUseCase = GameLogicUseCase(),
    private val repository: GameRepository? = null,
    private val leaderboardRepository: LeaderboardRepository = LeaderboardRepository()
) : ViewModel() {

    private val _gameState = MutableStateFlow(GameState())
    val gameState: StateFlow<GameState> = _gameState.asStateFlow()

    private val _selectedBlock = MutableStateFlow<BlockShape?>(null)
    val selectedBlock: StateFlow<BlockShape?> = _selectedBlock.asStateFlow()

    init {
        loadInitialData()
        startNewGame()
    }

    private fun loadInitialData() {
        viewModelScope.launch {
            repository?.let { repo ->
                val high = repo.getHighScore()
                val adFree = repo.isAdFreeUnlocked()
                _gameState.update { it.copy(
                    highScore = high.toInt(),
                    isAdFree = adFree
                ) }
            }
        }
    }

    fun startNewGame() {
        viewModelScope.launch {
            val initialBlocks = BlockTemplates.generateBlocks(3, 0)
            _gameState.update { state ->
                GameState(
                    availableBlocks = initialBlocks,
                    highScore = state.highScore,
                    isAdFree = state.isAdFree
                )
            }
            _selectedBlock.value = null
        }
    }

    fun selectBlock(block: BlockShape?) {
        _selectedBlock.value = block
    }

    fun rotateSelectedBlock() {
        _selectedBlock.value?.let { block ->
            val rotated = block.rotated()
            _selectedBlock.value = rotated
            _gameState.update { state ->
                val newList = state.availableBlocks.map { if (it.id == block.id) rotated else it }
                state.copy(availableBlocks = newList)
            }
        }
    }

    fun holdSelectedBlock() {
        val blockToHold = _selectedBlock.value ?: return
        _gameState.update { state ->
            val newAvailable = state.availableBlocks.filter { it.id != blockToHold.id }.toMutableList()
            val oldHeld = state.heldBlock
            if (oldHeld != null) newAvailable.add(oldHeld)
            state.copy(availableBlocks = newAvailable, heldBlock = blockToHold)
        }
        _selectedBlock.value = null
    }

    fun tryPlaceBlock(row: Int, col: Int): Boolean {
        val block = _selectedBlock.value ?: return false
        val current = _gameState.value
        if (!gameLogic.canPlaceBlock(current.grid, block, row, col)) return false
        
        var nextState = gameLogic.placeBlockAndResolve(current, block, row, col)
        if (nextState.score > nextState.highScore) {
            nextState = nextState.copy(highScore = nextState.score)
            viewModelScope.launch { repository?.saveHighScore(nextState.score.toLong()) }
        }
        if (nextState.availableBlocks.isEmpty()) {
            val newBlocks = BlockTemplates.generateBlocks(3, nextState.score)
            val isOver = !gameLogic.hasAnyValidMove(nextState.grid, newBlocks)
            nextState = nextState.copy(availableBlocks = newBlocks, isGameOver = isOver)
        }
        _gameState.value = nextState
        _selectedBlock.value = null
        return true
    }

    fun reviveFromAd() {
        val current = _gameState.value
        if (!current.isGameOver) return
        val clearedGrid = Array(GameLogicUseCase.GRID_SIZE) { r ->
            if (r in 2..5) IntArray(GameLogicUseCase.GRID_SIZE) { 0 } else current.grid[r].clone()
        }
        val freshBlocks = BlockTemplates.generateBlocks(3, current.score)
        _gameState.value = current.copy(grid = clearedGrid, availableBlocks = freshBlocks, isGameOver = false)
    }

    fun submitScoreToLeaderboard(playerName: String) {
        viewModelScope.launch {
            leaderboardRepository.submitScore(playerName, _gameState.value.score.toLong())
        }
    }

    fun setAdFreeUnlocked(unlocked: Boolean) {
        _gameState.update { it.copy(isAdFree = unlocked) }
        viewModelScope.launch {
            repository?.setAdFreeUnlocked(unlocked)
        }
    }
}

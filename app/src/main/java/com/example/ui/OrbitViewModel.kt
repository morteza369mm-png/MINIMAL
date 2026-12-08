package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.OrbitSoundEngine
import com.example.data.OrbitRepository
import com.example.game.OrbitGameEngine
import com.example.haptics.OrbitHaptics
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class OrbitScreen {
  MENU,
  GAMEPLAY,
}

data class OrbitUiState(
  val screen: OrbitScreen = OrbitScreen.MENU,
  val currentScore: Int = 0,
  val bestScore: Int = 0,
  val isNewBest: Boolean = false,
  val isPaused: Boolean = false,
  val isGameOver: Boolean = false,
  val soundEnabled: Boolean = true,
  val gameSessionId: Int = 0,
)

class OrbitViewModel(application: Application) : AndroidViewModel(application) {

  private val repository = OrbitRepository(application)
  private val soundEngine = OrbitSoundEngine()
  private val haptics = OrbitHaptics(application)

  val gameEngine = OrbitGameEngine()

  private val _uiState = MutableStateFlow(OrbitUiState())
  val uiState: StateFlow<OrbitUiState> = _uiState.asStateFlow()

  private var sessionInitialBest: Int = 0

  init {
    viewModelScope.launch {
      repository.personalRecordsFlow.collect { records ->
        soundEngine.isSoundEnabled = records.soundEnabled
        _uiState.update { state ->
          state.copy(
            bestScore = maxOf(state.bestScore, records.bestScore),
            soundEnabled = records.soundEnabled,
          )
        }
      }
    }
  }

  fun startGame() {
    sessionInitialBest = _uiState.value.bestScore
    gameEngine.reset()
    _uiState.update { state ->
      state.copy(
        screen = OrbitScreen.GAMEPLAY,
        currentScore = 0,
        isNewBest = false,
        isPaused = false,
        isGameOver = false,
        gameSessionId = state.gameSessionId + 1,
      )
    }
  }

  fun retryGame() {
    sessionInitialBest = _uiState.value.bestScore
    gameEngine.reset()
    _uiState.update { state ->
      state.copy(
        currentScore = 0,
        isNewBest = false,
        isPaused = false,
        isGameOver = false,
        gameSessionId = state.gameSessionId + 1,
      )
    }
  }

  fun goHome() {
    gameEngine.pause()
    _uiState.update { state ->
      state.copy(
        screen = OrbitScreen.MENU,
        isPaused = false,
        isGameOver = false,
      )
    }
  }

  fun pauseGame() {
    gameEngine.pause()
    _uiState.update { state ->
      if (state.screen == OrbitScreen.GAMEPLAY && !state.isGameOver) {
        state.copy(isPaused = true)
      } else {
        state
      }
    }
  }

  fun resumeGame() {
    gameEngine.resume()
    _uiState.update { it.copy(isPaused = false) }
  }

  fun toggleSound() {
    val nextEnabled = !_uiState.value.soundEnabled
    soundEngine.isSoundEnabled = nextEnabled
    _uiState.update { it.copy(soundEnabled = nextEnabled) }
    viewModelScope.launch {
      repository.setSoundEnabled(nextEnabled)
    }
  }

  fun onShotFired() {
    soundEngine.playShoot()
  }

  fun onDotAttached(newScore: Int) {
    soundEngine.playAttach(newScore)
    val beatenBest = newScore > sessionInitialBest && newScore > 0
    _uiState.update { state ->
      val updatedBest = maxOf(state.bestScore, newScore)
      state.copy(
        currentScore = newScore,
        bestScore = updatedBest,
        isNewBest = beatenBest,
      )
    }
    if (newScore > sessionInitialBest) {
      viewModelScope.launch {
        repository.updateBestScoreIfHigher(newScore)
      }
    }
  }

  fun onCollision() {
    soundEngine.playCollision()
    haptics.triggerCollisionFeedback()
  }

  fun onGameOver(finalScore: Int) {
    val beatenBest = finalScore > sessionInitialBest && finalScore > 0
    _uiState.update { state ->
      state.copy(
        currentScore = finalScore,
        bestScore = maxOf(state.bestScore, finalScore),
        isNewBest = beatenBest,
        isGameOver = true,
        isPaused = false,
      )
    }
    viewModelScope.launch {
      repository.recordGameResult(finalScore)
    }
  }

  fun onAppPaused() {
    val state = _uiState.value
    if (state.screen == OrbitScreen.GAMEPLAY && !state.isGameOver && !state.isPaused) {
      gameEngine.pause()
      _uiState.update { it.copy(isPaused = true) }
    }
  }

  override fun onCleared() {
    soundEngine.release()
    super.onCleared()
  }
}

package com.example.ui

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.screens.GameplayScreen
import com.example.ui.screens.MainMenuScreen
import com.example.ui.theme.PureBlack

@Composable
fun OrbitApp(
  viewModel: OrbitViewModel = viewModel(),
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(PureBlack),
  ) {
    Crossfade(
      targetState = uiState.screen,
      animationSpec = tween(durationMillis = 220),
      label = "orbit_screen_transition",
    ) { screen ->
      when (screen) {
        OrbitScreen.MENU -> {
          MainMenuScreen(
            bestScore = uiState.bestScore,
            soundEnabled = uiState.soundEnabled,
            onPlayClick = viewModel::startGame,
            onToggleSound = viewModel::toggleSound,
          )
        }
        OrbitScreen.GAMEPLAY -> {
          GameplayScreen(
            uiState = uiState,
            gameEngine = viewModel.gameEngine,
            onShotFired = viewModel::onShotFired,
            onDotAttached = viewModel::onDotAttached,
            onCollision = viewModel::onCollision,
            onGameOver = viewModel::onGameOver,
            onPauseClick = viewModel::pauseGame,
            onResumeClick = viewModel::resumeGame,
            onRetryClick = viewModel::retryGame,
            onHomeClick = viewModel::goHome,
            onToggleSound = viewModel::toggleSound,
            onAppPaused = viewModel::onAppPaused,
          )
        }
      }
    }
  }
}

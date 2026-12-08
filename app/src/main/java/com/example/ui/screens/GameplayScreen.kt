package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.example.R
import com.example.game.OrbitGameEngine
import com.example.ui.OrbitUiState
import com.example.ui.theme.LightGray
import com.example.ui.theme.PureBlack
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SubtleGray
import com.example.ui.view.OrbitGameView

@Composable
fun GameplayScreen(
  uiState: OrbitUiState,
  gameEngine: OrbitGameEngine,
  onShotFired: () -> Unit,
  onDotAttached: (Int) -> Unit,
  onCollision: () -> Unit,
  onGameOver: (Int) -> Unit,
  onPauseClick: () -> Unit,
  onResumeClick: () -> Unit,
  onRetryClick: () -> Unit,
  onHomeClick: () -> Unit,
  onToggleSound: () -> Unit,
  onAppPaused: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var gameViewRef by remember { mutableStateOf<OrbitGameView?>(null) }

  BackHandler {
    when {
      uiState.isGameOver -> onHomeClick()
      uiState.isPaused -> onResumeClick()
      else -> onPauseClick()
    }
  }

  LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) {
    gameViewRef?.setActive(false)
    onAppPaused()
  }

  LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
    if (!uiState.isPaused && !uiState.isGameOver) {
      gameViewRef?.setActive(true)
    }
  }

  DisposableEffect(Unit) {
    onDispose {
      gameViewRef?.setActive(false)
    }
  }

  LaunchedEffect(uiState.gameSessionId, gameViewRef) {
    gameViewRef?.syncWithEngine()
  }

  LaunchedEffect(uiState.isPaused, uiState.isGameOver, gameViewRef) {
    val view = gameViewRef ?: return@LaunchedEffect
    if (uiState.isPaused) {
      view.pauseGame()
    } else if (!uiState.isGameOver) {
      view.resumeGame()
    }
  }

  val scoreScale = remember { Animatable(1f) }
  LaunchedEffect(uiState.currentScore) {
    if (uiState.currentScore > 0) {
      scoreScale.snapTo(1.18f)
      scoreScale.animateTo(
        targetValue = 1f,
        animationSpec = spring(
          dampingRatio = Spring.DampingRatioMediumBouncy,
          stiffness = Spring.StiffnessMedium,
        ),
      )
    } else {
      scoreScale.snapTo(1f)
    }
  }

  val canvasContentDescription = stringResource(R.string.cd_game_canvas)

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(PureBlack),
  ) {
    // Core Custom View Canvas Renderer
    AndroidView(
      factory = { context ->
        OrbitGameView(context).apply {
          bindEngine(gameEngine)
          setListener(
            object : OrbitGameView.Listener {
              override fun onShotFired() = onShotFired()
              override fun onDotAttached(newScore: Int, milestoneShift: Boolean) =
                onDotAttached(newScore)
              override fun onCollision(finalScore: Int) = onCollision()
              override fun onGameOver(finalScore: Int) = onGameOver(finalScore)
            }
          )
        }.also { gameViewRef = it }
      },
      modifier = Modifier
        .fillMaxSize()
        .semantics { contentDescription = canvasContentDescription }
        .testTag("orbit_game_canvas"),
    )

    // Top HUD: Pause, Score, Sound
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .windowInsetsPadding(WindowInsets.safeDrawing)
        .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
      if (!uiState.isGameOver && !uiState.isPaused) {
        IconButton(
          onClick = onPauseClick,
          modifier = Modifier
            .align(Alignment.TopStart)
            .minimumInteractiveComponentSize()
            .testTag("pause_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.Pause,
            contentDescription = stringResource(R.string.cd_pause),
            tint = PureWhite,
          )
        }
      }

      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
          .align(Alignment.TopCenter)
          .padding(top = 8.dp),
      ) {
        Text(
          text = uiState.currentScore.toString(),
          style = MaterialTheme.typography.displayLarge.copy(
            fontFeatureSettings = "tnum",
          ),
          color = PureWhite,
          modifier = Modifier
            .scale(scoreScale.value)
            .testTag("current_score_text"),
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
          text = "${stringResource(R.string.best_score_label)} ${uiState.bestScore}",
          style = MaterialTheme.typography.labelMedium,
          color = LightGray,
          modifier = Modifier.testTag("hud_best_score_text"),
        )
      }

      IconButton(
        onClick = onToggleSound,
        modifier = Modifier
          .align(Alignment.TopEnd)
          .minimumInteractiveComponentSize()
          .testTag("gameplay_sound_button"),
      ) {
        Icon(
          imageVector = if (uiState.soundEnabled) {
            Icons.AutoMirrored.Rounded.VolumeUp
          } else {
            Icons.AutoMirrored.Rounded.VolumeOff
          },
          contentDescription = stringResource(
            if (uiState.soundEnabled) R.string.cd_sound_on else R.string.cd_sound_off
          ),
          tint = if (uiState.soundEnabled) PureWhite else LightGray,
        )
      }
    }

    // Subtle initial hint before first shot
    AnimatedVisibility(
      visible = uiState.currentScore == 0 && !uiState.isPaused && !uiState.isGameOver,
      enter = fadeIn(tween(250)),
      exit = fadeOut(tween(200)),
      modifier = Modifier
        .align(Alignment.BottomCenter)
        .windowInsetsPadding(WindowInsets.navigationBars)
        .padding(bottom = 24.dp),
    ) {
      Text(
        text = stringResource(R.string.orbit_tagline),
        style = MaterialTheme.typography.labelMedium,
        color = LightGray,
      )
    }

    // Pause Overlay
    AnimatedVisibility(
      visible = uiState.isPaused && !uiState.isGameOver,
      enter = fadeIn(tween(180)),
      exit = fadeOut(tween(160)),
      modifier = Modifier.fillMaxSize(),
    ) {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(PureBlack.copy(alpha = 0.88f))
          .windowInsetsPadding(WindowInsets.safeDrawing)
          .padding(24.dp),
        contentAlignment = Alignment.Center,
      ) {
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          modifier = Modifier
            .widthIn(max = 320.dp)
            .fillMaxWidth()
            .background(PureBlack, RoundedCornerShape(24.dp))
            .border(1.dp, SubtleGray, RoundedCornerShape(24.dp))
            .padding(horizontal = 28.dp, vertical = 32.dp),
        ) {
          Text(
            text = stringResource(R.string.paused),
            style = MaterialTheme.typography.headlineMedium,
            color = PureWhite,
          )
          Spacer(modifier = Modifier.height(28.dp))
          Button(
            onClick = onResumeClick,
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(
              containerColor = PureWhite,
              contentColor = PureBlack,
            ),
            modifier = Modifier
              .fillMaxWidth()
              .height(52.dp)
              .testTag("resume_button"),
          ) {
            Text(
              text = stringResource(R.string.resume),
              style = MaterialTheme.typography.labelLarge,
            )
          }
          Spacer(modifier = Modifier.height(12.dp))
          OutlinedButton(
            onClick = onRetryClick,
            shape = CircleShape,
            border = BorderStroke(1.dp, PureWhite),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = PureWhite),
            modifier = Modifier
              .fillMaxWidth()
              .height(50.dp)
              .testTag("pause_restart_button"),
          ) {
            Text(
              text = stringResource(R.string.restart),
              style = MaterialTheme.typography.labelLarge,
            )
          }
          Spacer(modifier = Modifier.height(8.dp))
          TextButton(
            onClick = onHomeClick,
            colors = ButtonDefaults.textButtonColors(contentColor = LightGray),
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .testTag("pause_home_button"),
          ) {
            Text(
              text = stringResource(R.string.home),
              style = MaterialTheme.typography.labelLarge,
            )
          }
        }
      }
    }

    // Game Over Overlay
    AnimatedVisibility(
      visible = uiState.isGameOver,
      enter = fadeIn(tween(260)) +
        slideInVertically(
          initialOffsetY = { it / 12 },
          animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        ) +
        scaleIn(
          initialScale = 0.94f,
          animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        ),
      exit = fadeOut(tween(150)),
      modifier = Modifier.fillMaxSize(),
    ) {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(PureBlack.copy(alpha = 0.86f))
          .windowInsetsPadding(WindowInsets.safeDrawing)
          .padding(24.dp),
        contentAlignment = Alignment.Center,
      ) {
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          modifier = Modifier
            .widthIn(max = 340.dp)
            .fillMaxWidth()
            .background(PureBlack, RoundedCornerShape(24.dp))
            .border(1.dp, PureWhite, RoundedCornerShape(24.dp))
            .padding(horizontal = 28.dp, vertical = 32.dp),
        ) {
          Text(
            text = stringResource(R.string.game_over),
            style = MaterialTheme.typography.headlineMedium.copy(
              letterSpacing = 3.sp,
            ),
            color = PureWhite,
            modifier = Modifier.testTag("game_over_title"),
          )

          if (uiState.isNewBest) {
            Spacer(modifier = Modifier.height(12.dp))
            Box(
              modifier = Modifier
                .background(PureWhite, CircleShape)
                .padding(horizontal = 14.dp, vertical = 5.dp),
            ) {
              Text(
                text = stringResource(R.string.new_best),
                style = MaterialTheme.typography.labelMedium.copy(
                  fontWeight = FontWeight.Bold,
                  letterSpacing = 2.sp,
                ),
                color = PureBlack,
                modifier = Modifier.testTag("new_best_badge"),
              )
            }
          }

          Spacer(modifier = Modifier.height(28.dp))

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
              Text(
                text = stringResource(R.string.score_label),
                style = MaterialTheme.typography.labelMedium,
                color = LightGray,
              )
              Spacer(modifier = Modifier.height(6.dp))
              Text(
                text = uiState.currentScore.toString(),
                style = MaterialTheme.typography.displayMedium.copy(
                  fontFeatureSettings = "tnum",
                  letterSpacing = 0.sp,
                ),
                color = PureWhite,
                modifier = Modifier.testTag("game_over_score"),
              )
            }

            Box(
              modifier = Modifier
                .width(1.dp)
                .height(44.dp)
                .background(SubtleGray),
            )

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
              Text(
                text = stringResource(R.string.best_score_label),
                style = MaterialTheme.typography.labelMedium,
                color = LightGray,
              )
              Spacer(modifier = Modifier.height(6.dp))
              Text(
                text = uiState.bestScore.toString(),
                style = MaterialTheme.typography.displayMedium.copy(
                  fontFeatureSettings = "tnum",
                  letterSpacing = 0.sp,
                ),
                color = PureWhite,
                modifier = Modifier.testTag("game_over_best_score"),
              )
            }
          }

          Spacer(modifier = Modifier.height(32.dp))

          Button(
            onClick = onRetryClick,
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(
              containerColor = PureWhite,
              contentColor = PureBlack,
            ),
            modifier = Modifier
              .fillMaxWidth()
              .height(54.dp)
              .testTag("retry_button"),
          ) {
            Text(
              text = stringResource(R.string.retry),
              style = MaterialTheme.typography.labelLarge.copy(
                letterSpacing = 3.sp,
              ),
            )
          }

          Spacer(modifier = Modifier.height(12.dp))

          OutlinedButton(
            onClick = onHomeClick,
            shape = CircleShape,
            border = BorderStroke(1.dp, PureWhite),
            colors = ButtonDefaults.outlinedButtonColors(
              contentColor = PureWhite,
            ),
            modifier = Modifier
              .fillMaxWidth()
              .height(50.dp)
              .testTag("home_button"),
          ) {
            Text(
              text = stringResource(R.string.home),
              style = MaterialTheme.typography.labelLarge.copy(
                letterSpacing = 3.sp,
              ),
            )
          }
        }
      }
    }
  }
}

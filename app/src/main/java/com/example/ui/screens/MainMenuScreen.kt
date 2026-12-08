package com.example.ui.screens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import com.example.ui.theme.LightGray
import com.example.ui.theme.PureBlack
import com.example.ui.theme.PureWhite
import com.example.ui.view.OrbitMenuOrbView

@Composable
fun MainMenuScreen(
  bestScore: Int,
  soundEnabled: Boolean,
  onPlayClick: () -> Unit,
  onToggleSound: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var orbViewRef by remember { mutableStateOf<OrbitMenuOrbView?>(null) }

  LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) {
    orbViewRef?.setAnimating(false)
  }
  LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
    orbViewRef?.setAnimating(true)
  }
  DisposableEffect(Unit) {
    onDispose {
      orbViewRef?.setAnimating(false)
    }
  }

  val playInteractionSource = remember { MutableInteractionSource() }
  val isPlayPressed by playInteractionSource.collectIsPressedAsState()
  val playScale by animateFloatAsState(
    targetValue = if (isPlayPressed) 0.94f else 1f,
    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
    label = "play_button_scale",
  )

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(PureBlack)
      .windowInsetsPadding(WindowInsets.safeDrawing),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .widthIn(max = 520.dp)
        .padding(horizontal = 24.dp, vertical = 16.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.SpaceBetween,
    ) {
      // Top sound toggle row
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        IconButton(
          onClick = onToggleSound,
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag("menu_sound_button"),
        ) {
          Icon(
            imageVector = if (soundEnabled) {
              Icons.AutoMirrored.Rounded.VolumeUp
            } else {
              Icons.AutoMirrored.Rounded.VolumeOff
            },
            contentDescription = stringResource(
              if (soundEnabled) R.string.cd_sound_on else R.string.cd_sound_off
            ),
            tint = if (soundEnabled) PureWhite else LightGray,
          )
        }
      }

      // ORBIT Logo
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Text(
          text = stringResource(R.string.orbit_logo),
          style = MaterialTheme.typography.displayMedium.copy(
            fontSize = 46.sp,
            letterSpacing = 12.sp,
          ),
          color = PureWhite,
          modifier = Modifier.testTag("orbit_logo_text"),
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
          text = stringResource(R.string.orbit_tagline),
          style = MaterialTheme.typography.labelMedium,
          color = LightGray,
        )
      }

      // Subtle rotating circle animation (Android Canvas Custom View)
      val menuCanvasCd = stringResource(R.string.cd_menu_canvas)
      AndroidView(
        factory = { context ->
          OrbitMenuOrbView(context).also { orbViewRef = it }
        },
        modifier = Modifier
          .weight(1f, fill = false)
          .sizeIn(minWidth = 140.dp, minHeight = 140.dp, maxWidth = 230.dp, maxHeight = 230.dp)
          .aspectRatio(1f)
          .semantics { contentDescription = menuCanvasCd }
          .testTag("menu_orb_canvas"),
      )

      // PLAY button + Best Score
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.padding(bottom = 28.dp),
      ) {
        Button(
          onClick = onPlayClick,
          interactionSource = playInteractionSource,
          shape = CircleShape,
          colors = ButtonDefaults.buttonColors(
            containerColor = PureWhite,
            contentColor = PureBlack,
          ),
          modifier = Modifier
            .scale(playScale)
            .widthIn(min = 216.dp, max = 260.dp)
            .height(60.dp)
            .testTag("play_button"),
        ) {
          Text(
            text = stringResource(R.string.play),
            style = MaterialTheme.typography.titleMedium.copy(
              fontWeight = FontWeight.Bold,
              letterSpacing = 4.sp,
            ),
          )
        }

        Spacer(modifier = Modifier.height(28.dp))

        Text(
          text = stringResource(R.string.best_score_label),
          style = MaterialTheme.typography.labelMedium,
          color = LightGray,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
          text = bestScore.toString(),
          style = MaterialTheme.typography.headlineMedium.copy(
            fontFeatureSettings = "tnum",
          ),
          color = PureWhite,
          modifier = Modifier.testTag("menu_best_score"),
        )
      }
    }
  }
}

package com.example

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.snap
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.transcription.TranscriptionState
import com.example.ui.AppScreen
import com.example.ui.RecorderViewModel
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.PlaybackScreen
import com.example.ui.screens.RecordScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.ContrastLevel
import com.example.ui.theme.LocalAnimationsEnabled
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.ThemeMode
import com.example.update.UpdateCheckResult
import com.example.update.UpdateChecker

class MainActivity : ComponentActivity() {

  private val viewModel: RecorderViewModel by viewModels()

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge(
      statusBarStyle = SystemBarStyle.auto(
        android.graphics.Color.TRANSPARENT,
        android.graphics.Color.TRANSPARENT
      ),
      navigationBarStyle = SystemBarStyle.auto(
        android.graphics.Color.TRANSPARENT,
        android.graphics.Color.TRANSPARENT
      )
    )
    window.decorView.isSoundEffectsEnabled = false
    setContent {
      val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
      val contrastLevel by viewModel.contrastLevel.collectAsStateWithLifecycle()
      MyApplicationTheme(themeMode = themeMode, contrastLevel = contrastLevel) {
        Surface(
          modifier = Modifier.fillMaxSize(),
          color = MaterialTheme.colorScheme.background
        ) {
          PixelRecorderApp(
            viewModel = viewModel,
            themeMode = themeMode,
            contrastLevel = contrastLevel
          )
        }
      }
    }
  }

  override fun onPause() {
    super.onPause()
    viewModel.pausePlayback()
  }

  override fun onStop() {
    super.onStop()
    viewModel.pausePlayback()
  }
}

@OptIn(ExperimentalSharedTransitionApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun PixelRecorderApp(
  viewModel: RecorderViewModel,
  themeMode: ThemeMode = ThemeMode.SYSTEM,
  contrastLevel: ContrastLevel = ContrastLevel.DEFAULT
) {
  val currentScreen by viewModel.currentScreen.collectAsStateWithLifecycle()
  val animationsEnabled = LocalAnimationsEnabled.current
  val context = LocalContext.current
  val snackbarHostState = remember { SnackbarHostState() }

  // Silent automatic update check once per 24 hours when enabled and GITHUB_REPO is configured
  LaunchedEffect(Unit) {
    if (viewModel.settingsManager.shouldAutoCheckUpdates()) {
      val result = UpdateChecker.checkLatestRelease()
      viewModel.settingsManager.markUpdateChecked()
      if (result is UpdateCheckResult.UpdateAvailable) {
        val action = snackbarHostState.showSnackbar(
          message = "Update available",
          actionLabel = "Update",
          duration = SnackbarDuration.Long
        )
        if (action == SnackbarResult.ActionPerformed) {
          runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(result.downloadUrl)).apply {
              addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
          }
        }
      }
    }
  }

  BackHandler(enabled = currentScreen != AppScreen.LIBRARY) {
    viewModel.pausePlayback()
    when (currentScreen) {
      AppScreen.PLAYBACK -> viewModel.closePlayback()
      AppScreen.RECORDING -> viewModel.cancelRecording()
      AppScreen.SETTINGS -> viewModel.closeSettings()
      AppScreen.LIBRARY -> {}
    }
  }

  val spatialSpec = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
  val effectsSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()

  Box(modifier = Modifier.fillMaxSize()) {
    SharedTransitionLayout {
      AnimatedContent(
        targetState = currentScreen,
        transitionSpec = {
          val isPlaybackTransition =
            (initialState == AppScreen.LIBRARY && targetState == AppScreen.PLAYBACK) ||
              (initialState == AppScreen.PLAYBACK && targetState == AppScreen.LIBRARY)
          if (isPlaybackTransition) {
            fadeIn(animationSpec = effectsSpec) togetherWith
              fadeOut(animationSpec = effectsSpec)
          } else {
            (fadeIn(animationSpec = effectsSpec) +
              scaleIn(initialScale = 0.94f, animationSpec = spatialSpec)) togetherWith
              (fadeOut(animationSpec = effectsSpec) +
                scaleOut(targetScale = 0.97f, animationSpec = spatialSpec))
          }
        },
        label = "ScreenTransition"
      ) { screen ->
        when (screen) {
          AppScreen.LIBRARY -> {
            val recordings by viewModel.recordingsList.collectAsStateWithLifecycle()
            val playingRecordingId by viewModel.playingRecordingId.collectAsStateWithLifecycle()
            val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
            val selectedTag by viewModel.selectedTag.collectAsStateWithLifecycle()
            val storageTreeUri by viewModel.storageTreeUri.collectAsStateWithLifecycle()

            LibraryScreen(
              recordings = recordings,
              playingRecordingId = playingRecordingId,
              searchQuery = searchQuery,
              onSearchQueryChange = { viewModel.setSearchQuery(it) },
              selectedTag = selectedTag,
              onTagSelect = { viewModel.setSelectedTag(it) },
              availableTags = viewModel.availableTags,
              isStorageConfigured = !storageTreeUri.isNullOrBlank() && viewModel.isStorageLocationConfigured(),
              onStorageFolderSelected = { uri -> viewModel.setStorageFolderUri(uri) },
              onRecordClick = { viewModel.startNewRecording() },
              onCardClick = { recording -> viewModel.openRecordingPlayback(recording.id, initialRecording = recording) },
              onPlayPause = { recording -> viewModel.playRecordingInline(recording) },
              onPausePlayback = { viewModel.pausePlayback() },
              onToggleFavorite = { recording -> viewModel.toggleFavorite(recording) },
              onRename = { id, newTitle -> viewModel.updateRecordingTitle(id, newTitle) },
              onTagChange = { id, newTag -> viewModel.updateRecordingTag(id, newTag) },
              onDelete = { id -> viewModel.deleteRecording(id) },
              onBulkDelete = { ids -> viewModel.deleteRecordings(ids) },
              onSettingsClick = { viewModel.openSettings() },
              sharedTransitionScope = this@SharedTransitionLayout,
              animatedVisibilityScope = this@AnimatedContent
            )
          }

          AppScreen.RECORDING -> {
            val recordingState by viewModel.recordingState.collectAsStateWithLifecycle()
            val activeRecordTab by viewModel.activeRecordTab.collectAsStateWithLifecycle()

            RecordScreen(
              recordingState = recordingState,
              selectedTab = activeRecordTab,
              onTabSelected = { viewModel.setActiveRecordTab(it) },
              onPause = { viewModel.pauseRecording() },
              onResume = { viewModel.resumeRecording() },
              onDiscard = { viewModel.cancelRecording() },
              onSave = { customTitle -> viewModel.saveRecording(customTitle) },
              recordingManager = viewModel.recorderManager,
              amplitudeFlow = viewModel.amplitudeFlow,
              onPausePlayback = { viewModel.pausePlayback() }
            )
          }

          AppScreen.PLAYBACK -> {
            val selectedRecording by viewModel.selectedRecording.collectAsStateWithLifecycle()
            val playerState by viewModel.playerState.collectAsStateWithLifecycle()
            val playbackTab by viewModel.recordingDetailTab.collectAsStateWithLifecycle()
            val transcriptionStates by viewModel.transcriptionStates.collectAsStateWithLifecycle()
            val currentLanguage by viewModel.settingsManager.transcriptionLanguage.collectAsStateWithLifecycle()

            val rec = selectedRecording
            if (rec != null) {
              val currentTranscriptionState = transcriptionStates[rec.id] ?: TranscriptionState.Idle

              PlaybackScreen(
                recording = rec,
                playerState = playerState,
                selectedTab = playbackTab,
                onTabSelected = { viewModel.setRecordingDetailTab(it) },
                onBack = {
                  viewModel.pausePlayback()
                  viewModel.closePlayback()
                },
                onPlayPause = { viewModel.togglePlayPauseCurrent() },
                onPausePlayback = { viewModel.pausePlayback() },
                onSeek = { viewModel.seekTo(it) },
                onReplay10 = { viewModel.replay10() },
                onForward30 = { viewModel.forward30() },
                onSpeedCycle = { viewModel.cyclePlaybackSpeed() },
                onSetSpeed = { viewModel.setPlaybackSpeed(it) },
                onToggleFavorite = { viewModel.toggleFavorite(rec) },
                onUpdateTitle = { viewModel.updateRecordingTitle(rec.id, it) },
                onUpdateTag = { viewModel.updateRecordingTag(rec.id, it) },
                onDelete = { viewModel.deleteRecording(rec.id) },
                onSegmentClick = { segment -> viewModel.seekToTranscriptSegment(segment) },
                transcriptionState = currentTranscriptionState,
                onTranscribe = { viewModel.transcribeRecording(rec.id, forceRetry = true) },
                configuredLanguageDisplayName = currentLanguage.displayName,
                sharedTransitionScope = this@SharedTransitionLayout,
                animatedVisibilityScope = this@AnimatedContent
              )
            } else if (viewModel.selectedRecordingId.value == null) {
              viewModel.backToLibrary()
            }
          }

          AppScreen.SETTINGS -> {
            SettingsScreen(
              settingsManager = viewModel.settingsManager,
              themeMode = themeMode,
              onBack = {
                viewModel.pausePlayback()
                viewModel.closeSettings()
              },
              onPausePlayback = { viewModel.pausePlayback() }
            )
          }
        }
      }
    }

    SnackbarHost(
      hostState = snackbarHostState,
      modifier = Modifier
        .align(Alignment.BottomCenter)
        .navigationBarsPadding()
        .padding(horizontal = 16.dp, vertical = 16.dp)
    ) { data ->
      Snackbar(
        snackbarData = data,
        shape = MaterialTheme.shapes.large,
        containerColor = MaterialTheme.colorScheme.inverseSurface,
        contentColor = MaterialTheme.colorScheme.inverseOnSurface,
        actionColor = MaterialTheme.colorScheme.inversePrimary
      )
    }
  }
}

@Composable
fun Greeting(name: String, modifier: Modifier = Modifier) {
  Surface(
    modifier = modifier.fillMaxSize(),
    color = MaterialTheme.colorScheme.background
  ) {
    Box(
      modifier = Modifier.fillMaxSize(),
      contentAlignment = Alignment.Center
    ) {
      Text(
        text = "Hello $name!",
        color = MaterialTheme.colorScheme.onBackground
      )
    }
  }
}

@Preview(showBackground = true)
@Composable
fun GreetingPreview() {
  MyApplicationTheme { Greeting("Recorder") }
}

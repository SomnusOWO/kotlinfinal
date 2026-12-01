package com.kotlinfinal.flappybill.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.kotlinfinal.flappybill.audio.SoundEffect
import com.kotlinfinal.flappybill.audio.SoundSynthesizer
import com.kotlinfinal.flappybill.data.HighScoreStore
import com.kotlinfinal.flappybill.game.FlappyBillEngine
import com.kotlinfinal.flappybill.game.GamePhase
import com.kotlinfinal.flappybill.ui.canvas.FlappyBillCanvas
import com.kotlinfinal.flappybill.ui.screens.GameHudOverlay
import com.kotlinfinal.flappybill.ui.screens.GameOverScreen
import com.kotlinfinal.flappybill.ui.screens.StartScreen
import com.kotlinfinal.flappybill.ui.theme.FlappyBillTheme

@Composable
fun FlappyBillApp() {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val store = remember(context) { HighScoreStore(context) }
    var isMuted by remember { mutableStateOf(store.isMuted()) }
    val synthesizer = remember(store) { SoundSynthesizer(initialMuted = store.isMuted()) }
    val engine = remember(store) { FlappyBillEngine(scoreRepository = store) }

    var snapshot by remember { mutableStateOf(engine.snapshot()) }

    DisposableEffect(lifecycleOwner, synthesizer, engine) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> {
                    engine.setPaused(true)
                    snapshot = engine.snapshot()
                    synthesizer.onPause()
                }
                Lifecycle.Event.ON_RESUME -> {
                    synthesizer.onResume()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            synthesizer.release()
        }
    }

    LaunchedEffect(engine, synthesizer) {
        var lastFrameNanos = withFrameNanos { it }
        while (true) {
            val frameNanos = withFrameNanos { it }
            val dt = ((frameNanos - lastFrameNanos).coerceAtLeast(0L) / 1_000_000_000f)
            lastFrameNanos = frameNanos
            val events = engine.update(dt)
            if (events.isNotEmpty()) {
                synthesizer.playForEvents(events)
            }
            snapshot = engine.snapshot()
        }
    }

    val toggleMute = {
        val next = !isMuted
        isMuted = next
        store.setMuted(next)
        synthesizer.setMuted(next)
        if (!next) {
            synthesizer.play(SoundEffect.BUTTON)
        }
    }

    FlappyBillTheme {
        Box(modifier = Modifier.fillMaxSize()) {
            FlappyBillCanvas(
                snapshot = snapshot,
                onViewportWidthChanged = { width -> engine.setViewportWidth(width) },
                onCanvasTap = {
                    if (snapshot.phase == GamePhase.READY || snapshot.phase == GamePhase.PLAYING) {
                        if (engine.flap()) {
                            snapshot = engine.snapshot()
                        }
                    }
                }
            )

            when (snapshot.phase) {
                GamePhase.TITLE -> {
                    StartScreen(
                        selectedDifficulty = snapshot.difficulty,
                        bestScoreForDifficulty = snapshot.bestScore,
                        isMuted = isMuted,
                        onSelectDifficulty = { mode ->
                            synthesizer.play(SoundEffect.BUTTON)
                            engine.selectDifficulty(mode)
                            snapshot = engine.snapshot()
                        },
                        onStartGame = {
                            synthesizer.play(SoundEffect.BUTTON)
                            engine.startNewGame()
                            snapshot = engine.snapshot()
                        },
                        onToggleMute = toggleMute
                    )
                }

                GamePhase.READY,
                GamePhase.PLAYING,
                GamePhase.FALLING -> {
                    GameHudOverlay(
                        snapshot = snapshot,
                        isMuted = isMuted,
                        onToggleMute = toggleMute,
                        onTogglePause = {
                            synthesizer.play(SoundEffect.BUTTON)
                            engine.togglePause()
                            snapshot = engine.snapshot()
                        },
                        onDash = {
                            if (engine.triggerDash()) {
                                snapshot = engine.snapshot()
                            }
                        },
                        onRestartFromPause = {
                            synthesizer.play(SoundEffect.BUTTON)
                            engine.restartRun()
                            snapshot = engine.snapshot()
                        },
                        onReturnToTitle = {
                            synthesizer.play(SoundEffect.BUTTON)
                            engine.returnToTitle()
                            snapshot = engine.snapshot()
                        }
                    )
                }

                GamePhase.GAME_OVER -> {
                    GameOverScreen(
                        snapshot = snapshot,
                        onPlayAgain = {
                            synthesizer.play(SoundEffect.BUTTON)
                            engine.restartRun()
                            snapshot = engine.snapshot()
                        },
                        onReturnToTitle = {
                            synthesizer.play(SoundEffect.BUTTON)
                            engine.returnToTitle()
                            snapshot = engine.snapshot()
                        }
                    )
                }
            }
        }
    }
}

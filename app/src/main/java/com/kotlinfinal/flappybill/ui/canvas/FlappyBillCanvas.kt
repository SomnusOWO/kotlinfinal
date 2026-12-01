package com.kotlinfinal.flappybill.ui.canvas

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import com.kotlinfinal.flappybill.game.GameConfig
import com.kotlinfinal.flappybill.game.GameSnapshot
import kotlin.math.abs
import kotlin.math.sin

/**
 * Full-screen Jetpack Compose Canvas hosting the National Mall game world.
 * Scales uniformly from virtual world height (640f) and triggers flaps on immediate pointer down.
 */
@Composable
fun FlappyBillCanvas(
    snapshot: GameSnapshot,
    onViewportWidthChanged: (Float) -> Unit,
    onCanvasTap: () -> Unit,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier
            .fillMaxSize()
            // [導覽 4] 即時觸控：使用 awaitFirstDown 在手指按下瞬間拍翅（無放開延遲），並尊重上層 HUD 按鈕消費
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = true)
                    onCanvasTap()
                }
            }
    ) {
        if (size.height <= 0f || size.width <= 0f) return@Canvas
        val scale = size.height / GameConfig.WORLD_HEIGHT
        val adaptiveWidth = (size.width / scale)
            .coerceIn(GameConfig.MIN_WORLD_WIDTH, GameConfig.MAX_WORLD_WIDTH)
        if (abs(adaptiveWidth - snapshot.worldWidth) > 0.5f) {
            onViewportWidthChanged(adaptiveWidth)
        }

        // Center horizontally if the screen is extra wide beyond MAX_WORLD_WIDTH
        val horizontalOffset = (size.width - adaptiveWidth * scale) * 0.5f

        // [導覽 4] 螢幕自適應縮放與撞擊震動 (withTransform)，確保不同手機比例滿版流暢顯示
        val shakeX = if (snapshot.shakeIntensity > 0f) {
            sin(snapshot.elapsedTime * 75f) * snapshot.shakeIntensity
        } else {
            0f
        }
        val shakeY = if (snapshot.shakeIntensity > 0f) {
            sin(snapshot.elapsedTime * 91f + 1.3f) * snapshot.shakeIntensity
        } else {
            0f
        }

        withTransform({
            translate(left = horizontalOffset + shakeX * scale, top = shakeY * scale)
            scale(scaleX = scale, scaleY = scale, pivot = androidx.compose.ui.geometry.Offset.Zero)
        }) {
            renderFlappyBillWorld(snapshot)
        }
    }
}

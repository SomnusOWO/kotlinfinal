package com.kotlinfinal.flappybill.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.HourglassBottom
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kotlinfinal.flappybill.game.GamePhase
import com.kotlinfinal.flappybill.game.GameSnapshot
import com.kotlinfinal.flappybill.game.WindType
import java.util.Locale
import com.kotlinfinal.flappybill.ui.theme.CrimsonRed
import com.kotlinfinal.flappybill.ui.theme.FilibusterViolet
import com.kotlinfinal.flappybill.ui.theme.NavyBorder
import com.kotlinfinal.flappybill.ui.theme.NavyCard
import com.kotlinfinal.flappybill.ui.theme.NavyDark
import com.kotlinfinal.flappybill.ui.theme.ParchmentCream
import com.kotlinfinal.flappybill.ui.theme.PresidentialGold
import com.kotlinfinal.flappybill.ui.theme.SkyCyan

// [導覽 4] 防誤觸設計：HUD 按鈕於 awaitFirstDown 立即消耗觸控，避免事件穿透到底層畫布誤觸拍翅
/**
 * Consumes pointer down immediately so HUD buttons never trigger an accidental bird flap
 * on the underlying FlappyBillCanvas.
 */
private fun Modifier.consumeHudTap(onTap: () -> Unit): Modifier =
    this
        .semantics { role = Role.Button }
        .pointerInput(onTap) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                down.consume()
                val up = waitForUpOrCancellation()
                if (up != null) {
                    up.consume()
                    onTap()
                }
            }
        }

@Composable
fun GameHudOverlay(
    snapshot: GameSnapshot,
    isMuted: Boolean,
    onToggleMute: () -> Unit,
    onTogglePause: () -> Unit,
    onDash: () -> Unit,
    onRestartFromPause: () -> Unit,
    onReturnToTitle: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        // Top HUD Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = NavyCard,
                    border = BorderStroke(1.dp, PresidentialGold.copy(alpha = 0.55f))
                ) {
                    Text(
                        text = "BEST ${snapshot.bestScore}",
                        color = PresidentialGold,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = NavyCard,
                    border = BorderStroke(1.dp, NavyBorder)
                ) {
                    Text(
                        text = snapshot.timeOfDay.displayName,
                        color = ParchmentCream,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    modifier = Modifier
                        .size(40.dp)
                        .consumeHudTap(onToggleMute),
                    shape = CircleShape,
                    color = NavyCard,
                    border = BorderStroke(1.dp, NavyBorder)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = if (isMuted) "開啟音效" else "靜音",
                            tint = ParchmentCream,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                if (snapshot.phase == GamePhase.PLAYING) {
                    Surface(
                        modifier = Modifier
                            .size(40.dp)
                            .consumeHudTap(onTogglePause),
                        shape = CircleShape,
                        color = NavyCard,
                        border = BorderStroke(1.dp, NavyBorder)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Pause,
                                contentDescription = "暫停",
                                tint = ParchmentCream,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }

        // Center Score & Active Effects Column
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .padding(top = 52.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (snapshot.phase != GamePhase.READY) {
                val popScale = 1f + snapshot.scorePopAnim * 0.22f
                Text(
                    text = snapshot.score.toString(),
                    fontSize = 48.sp,
                    fontWeight = FontWeight.Black,
                    color = Color.White,
                    modifier = Modifier.graphicsLayer {
                        scaleX = popScale
                        scaleY = popScale
                    }
                )
            }

            if (snapshot.comboMultiplier >= 2 && snapshot.phase == GamePhase.PLAYING) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = PresidentialGold,
                    border = BorderStroke(1.dp, NavyDark)
                ) {
                    Text(
                        text = "COMBO x${snapshot.comboMultiplier}",
                        color = NavyDark,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Black,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
            }

            // [自創特色 1 & 2] 即時狀態膠囊：顯示氣流預警／吹風倒數、憲法護盾就緒與慢動作剩餘秒數
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (snapshot.pendingWind != WindType.CALM) {
                    StatusPill(
                        icon = Icons.Rounded.Air,
                        label = "氣流預警 ${snapshot.pendingWind.arrowSymbol} ${snapshot.pendingWind.displayName}",
                        tint = PresidentialGold
                    )
                } else if (snapshot.activeWind != WindType.CALM) {
                    StatusPill(
                        icon = Icons.Rounded.Air,
                        label = "${snapshot.activeWind.arrowSymbol} ${snapshot.activeWind.displayName} ${String.format(Locale.US, "%.1fs", snapshot.windRemaining)}",
                        tint = SkyCyan
                    )
                }

                if (snapshot.hasShield) {
                    StatusPill(
                        icon = Icons.Rounded.Shield,
                        label = "護盾就緒",
                        tint = SkyCyan
                    )
                }

                if (snapshot.slowMoRemaining > 0f) {
                    StatusPill(
                        icon = Icons.Rounded.HourglassBottom,
                        label = "慢動作 ${String.format(Locale.US, "%.1fs", snapshot.slowMoRemaining)}",
                        tint = FilibusterViolet
                    )
                }
            }
        }

        // Ready-to-fly prompt
        AnimatedVisibility(
            visible = snapshot.phase == GamePhase.READY,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.Center)
                .padding(top = 135.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = NavyCard,
                border = BorderStroke(1.5.dp, PresidentialGold)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "點擊螢幕任意處拍翅起飛",
                        color = PresidentialGold,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 16.sp,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "穿過柱縫中央可累積 Combo ・ 集滿右下「衝刺」可無敵突破",
                        color = ParchmentCream.copy(alpha = 0.85f),
                        fontSize = 11.sp,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        // Bottom-Right Thumb-Friendly Dash Button
        if (snapshot.phase == GamePhase.PLAYING || snapshot.phase == GamePhase.READY) {
            DashAbilityButton(
                charge = snapshot.dashCharge,
                isDashing = snapshot.dashRemaining > 0f,
                enabled = snapshot.phase == GamePhase.PLAYING && !snapshot.isPaused,
                onDash = onDash,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(bottom = 18.dp, end = 6.dp)
            )
        }

        // Pause Overlay
        if (snapshot.isPaused) {
            PauseOverlayDialog(
                onResume = onTogglePause,
                onRestart = onRestartFromPause,
                onReturnToTitle = onReturnToTitle
            )
        }
    }
}

@Composable
private fun StatusPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = NavyCard,
        border = BorderStroke(1.dp, tint.copy(alpha = 0.7f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(14.dp))
            Spacer(modifier = Modifier.width(5.dp))
            Text(text = label, color = tint, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }
    }
}

// [自創特色 3] 右下角老鷹衝刺技能鈕：圓環顯示充能進度，滿 100% 按下立即無敵衝刺
@Composable
private fun DashAbilityButton(
    charge: Float,
    isDashing: Boolean,
    enabled: Boolean,
    onDash: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isReady = charge >= 1f && !isDashing
    val ringColor = when {
        isDashing -> SkyCyan
        isReady -> PresidentialGold
        else -> ParchmentCream.copy(alpha = 0.55f)
    }

    Surface(
        modifier = modifier
            .size(76.dp)
            .pointerInput(enabled, isReady) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    if (enabled && isReady) {
                        onDash()
                    }
                }
            },
        shape = CircleShape,
        color = if (isReady) CrimsonRed else NavyCard,
        border = BorderStroke(2.dp, if (isReady) PresidentialGold else NavyBorder),
        shadowElevation = if (isReady) 10.dp else 4.dp
    ) {
        Box(contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.fillMaxSize().padding(5.dp)) {
                drawArc(
                    color = NavyDark.copy(alpha = 0.5f),
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    style = Stroke(width = 4.dp.toPx())
                )
                val progress = if (isDashing) 1f else charge.coerceIn(0f, 1f)
                drawArc(
                    color = ringColor,
                    startAngle = -90f,
                    sweepAngle = 360f * progress,
                    useCenter = false,
                    style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = Icons.Rounded.Bolt,
                    contentDescription = "老鷹衝刺",
                    tint = if (isReady || isDashing) PresidentialGold else ParchmentCream.copy(alpha = 0.7f),
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = when {
                        isDashing -> "衝刺中"
                        isReady -> "DASH"
                        else -> "${(charge * 100).toInt()}%"
                    },
                    color = if (isReady) ParchmentCream else ParchmentCream.copy(alpha = 0.78f),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Black
                )
            }
        }
    }
}

// [導覽 4] 暫停選單遮罩：支援繼續飛行、重新開始與返回開始畫面
@Composable
private fun PauseOverlayDialog(
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onReturnToTitle: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false).consume()
                }
            },
        color = NavyDark.copy(alpha = 0.68f)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(24.dp)) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = NavyCard,
                border = BorderStroke(2.dp, PresidentialGold)
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "遊戲暫停 PAUSED",
                        color = PresidentialGold,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Black
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Button(
                        onClick = onResume,
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PresidentialGold,
                            contentColor = NavyDark
                        )
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("繼續飛行", fontWeight = FontWeight.ExtraBold)
                    }
                    OutlinedButton(
                        onClick = onRestart,
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, ParchmentCream.copy(alpha = 0.6f))
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, tint = ParchmentCream)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("重新開始", color = ParchmentCream, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = onReturnToTitle,
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, NavyBorder)
                    ) {
                        Icon(Icons.Rounded.Home, contentDescription = null, tint = ParchmentCream)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("返回開始畫面", color = ParchmentCream, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

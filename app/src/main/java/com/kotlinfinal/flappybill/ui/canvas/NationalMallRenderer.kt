package com.kotlinfinal.flappybill.ui.canvas

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativeCanvas
import com.kotlinfinal.flappybill.game.ColumnObstacle
import com.kotlinfinal.flappybill.game.GameConfig
import com.kotlinfinal.flappybill.game.GamePhase
import com.kotlinfinal.flappybill.game.GameSnapshot
import com.kotlinfinal.flappybill.game.ParticleKind
import com.kotlinfinal.flappybill.game.PowerUpType
import com.kotlinfinal.flappybill.game.TimeOfDayPhase
import com.kotlinfinal.flappybill.game.WindType
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private data class SkyPalette(
    val top: Color,
    val mid: Color,
    val horizon: Color,
    val celestialColor: Color,
    val celestialGlow: Color,
    val cloudTint: Color,
    val hazeAlpha: Float,
    val nightStrength: Float
)

private val DawnPalette = SkyPalette(
    top = Color(0xFF1A3A6E),
    mid = Color(0xFF5A7FB5),
    horizon = Color(0xFFF3B88C),
    celestialColor = Color(0xFFFFEAB3),
    celestialGlow = Color(0x77FFC978),
    cloudTint = Color(0xFFFFEFE2),
    hazeAlpha = 0.24f,
    nightStrength = 0f
)

private val NoonPalette = SkyPalette(
    top = Color(0xFF12417C),
    mid = Color(0xFF4F8EC9),
    horizon = Color(0xFFC6DFEF),
    celestialColor = Color(0xFFFFF6D8),
    celestialGlow = Color(0x78FFF4D6),
    cloudTint = Color(0xFFFFFFFF),
    hazeAlpha = 0.18f,
    nightStrength = 0f
)

private val SunsetPalette = SkyPalette(
    top = Color(0xFF281F54),
    mid = Color(0xFF9C4768),
    horizon = Color(0xFFF49A56),
    celestialColor = Color(0xFFFFB74D),
    celestialGlow = Color(0x88FF7043),
    cloudTint = Color(0xFFFFCBB8),
    hazeAlpha = 0.28f,
    nightStrength = 0.25f
)

private val NightPalette = SkyPalette(
    top = Color(0xFF070F22),
    mid = Color(0xFF102246),
    horizon = Color(0xFF223C6B),
    celestialColor = Color(0xFFF7F2DC),
    celestialGlow = Color(0x50CCE3FF),
    cloudTint = Color(0xFF5D76A3),
    hazeAlpha = 0.15f,
    nightStrength = 1f
)

private fun paletteFor(phase: TimeOfDayPhase): SkyPalette = when (phase) {
    TimeOfDayPhase.DAWN -> DawnPalette
    TimeOfDayPhase.NOON -> NoonPalette
    TimeOfDayPhase.SUNSET -> SunsetPalette
    TimeOfDayPhase.NIGHT -> NightPalette
}

private object PopupPaintCache {
    val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        textSize = 15f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        textSize = 15f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        style = Paint.Style.STROKE
        strokeWidth = 3.5f
    }
}

private object MallColors {
    val marbleOutline = Color(0xFF2B2F3A)
    val marbleLight = Color(0xFFFFFDF6)
    val marbleFace = Color(0xFFECE5D4)
    val marbleShade = Color(0xFFC3B79C)
    val marbleFlute = Color(0xFFD3C8AE)
    val marbleGold = Color(0xFFD8A930)
    val castleBrick = Color(0xFF9C5241)
    val castleShade = Color(0xFF6D3629)
    val castleRoof = Color(0xFF3B201A)
    val treeDark = Color(0xFF123320)
    val treeMid = Color(0xFF1D5C31)
    val treeLight = Color(0xFF2C8440)
    val cherryPink = Color(0xFFF0A8BD)
    val cherryDeep = Color(0xFFD97F9C)
    val trunk = Color(0xFF4A3A24)
    val sand = Color(0xFFCFC4A8)
    val sandSpeck = Color(0xFFA89C80)
    val grassDark = Color(0xFF3C6A33)
    val grassLight = Color(0xFF4A7D3E)
    val grassBottom = Color(0xFF2C5026)
}

private data class CloudSpec(val baseX: Float, val y: Float, val scale: Float, val speed: Float, val alpha: Float)
private data class StarSpec(val xRatio: Float, val y: Float, val radius: Float, val phase: Float)

private val CloudSpecs = listOf(
    CloudSpec(0.08f, 68f, 1.0f, 7f, 0.88f),
    CloudSpec(0.36f, 118f, 0.78f, 10f, 0.72f),
    CloudSpec(0.62f, 52f, 1.25f, 5.5f, 0.82f),
    CloudSpec(0.86f, 134f, 0.85f, 8.5f, 0.68f)
)

private val StarSpecs = List(26) { i ->
    StarSpec(
        xRatio = ((i * 73 + 19) % 100) / 100f,
        y = 26f + ((i * 47 + 11) % 210),
        radius = if (i % 4 == 0) 1.8f else 1.15f,
        phase = i * 0.9f
    )
}

private const val FAR_STRIP_WIDTH = 280f
private const val NEAR_STRIP_WIDTH = 620f
private const val TREE_STRIP_WIDTH = 240f

// [導覽 4] 100% 原創 Compose Canvas 繪圖（零外部圖檔版權疑慮）：由遠至近依序繪製四層視差場景與角色
/** Renders the complete National Mall scene in virtual world coordinates. */
fun DrawScope.renderFlappyBillWorld(snapshot: GameSnapshot) {
    val prevPal = paletteFor(snapshot.previousTimeOfDay)
    val currPal = paletteFor(snapshot.timeOfDay)
    val blend = snapshot.phaseBlend
    val sky = SkyPalette(
        top = lerp(prevPal.top, currPal.top, blend),
        mid = lerp(prevPal.mid, currPal.mid, blend),
        horizon = lerp(prevPal.horizon, currPal.horizon, blend),
        celestialColor = lerp(prevPal.celestialColor, currPal.celestialColor, blend),
        celestialGlow = lerp(prevPal.celestialGlow, currPal.celestialGlow, blend),
        cloudTint = lerp(prevPal.cloudTint, currPal.cloudTint, blend),
        hazeAlpha = prevPal.hazeAlpha + (currPal.hazeAlpha - prevPal.hazeAlpha) * blend,
        nightStrength = prevPal.nightStrength + (currPal.nightStrength - prevPal.nightStrength) * blend
    )

    drawDynamicSky(snapshot, sky)
    drawClouds(snapshot, sky)
    drawFarFederalSkyline(snapshot, sky)
    drawNationalMallLandmarks(snapshot, sky)
    drawMallTrees(snapshot)

    for (col in snapshot.columns) {
        drawMarbleColumn(col, showSweetSpot = snapshot.comboMultiplier >= 2 || snapshot.phase == GamePhase.READY, time = snapshot.elapsedTime)
    }

    drawWindStreaks(snapshot)
    drawCollectibles(snapshot)
    drawNationalMallGround(snapshot)
    drawEagleWithBill(snapshot)
    drawParticles(snapshot)
    drawFloatingPopups(snapshot)
}

// [導覽 4 & 特色 1] 動態天空漸層插值 (lerp)：隨晝夜切換太陽／彎月與夜晚閃爍星群
private fun DrawScope.drawDynamicSky(snapshot: GameSnapshot, sky: SkyPalette) {
    val w = snapshot.worldWidth
    val h = GameConfig.GROUND_Y
    drawRect(
        brush = Brush.verticalGradient(
            0.0f to sky.top,
            0.56f to sky.mid,
            1.0f to sky.horizon,
            startY = 0f,
            endY = h
        ),
        size = Size(w, h)
    )

    // Twinkling stars appear at Sunset & Night
    if (sky.nightStrength > 0.1f) {
        for (star in StarSpecs) {
            val twinkle = 0.55f + 0.45f * sin(snapshot.elapsedTime * 2.6f + star.phase)
            drawCircle(
                color = Color(0xFFFFF8DC).copy(alpha = sky.nightStrength * twinkle * 0.9f),
                radius = star.radius,
                center = Offset(star.xRatio * w, star.y)
            )
        }
    }

    // Sun or Moon
    val celestialCenter = Offset(w * 0.78f, 108f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(sky.celestialGlow, Color.Transparent),
            center = celestialCenter,
            radius = 74f
        ),
        radius = 74f,
        center = celestialCenter
    )
    drawCircle(
        color = sky.celestialColor,
        radius = if (sky.nightStrength > 0.6f) 16f else 18f,
        center = celestialCenter
    )
    if (sky.nightStrength > 0.6f) {
        // Crescent cutout tinted to sky top
        drawCircle(
            color = sky.top.copy(alpha = 0.85f),
            radius = 14f,
            center = Offset(celestialCenter.x + 6f, celestialCenter.y - 4f)
        )
    }
}

private fun DrawScope.drawClouds(snapshot: GameSnapshot, sky: SkyPalette) {
    val w = snapshot.worldWidth
    for (spec in CloudSpecs) {
        val span = w + 120f
        val offset = (spec.baseX * span + snapshot.elapsedTime * spec.speed) % span
        val cx = w + 50f - offset
        val cy = spec.y
        val r = 18f * spec.scale
        val c = sky.cloudTint.copy(alpha = spec.alpha)
        val shadow = sky.horizon.copy(alpha = spec.alpha * 0.35f)

        drawRoundRect(
            color = shadow,
            topLeft = Offset(cx - r * 1.45f, cy + r * 0.15f),
            size = Size(r * 2.9f, r * 0.75f),
            cornerRadius = CornerRadius(r * 0.4f, r * 0.4f)
        )
        drawCircle(color = c, radius = r * 0.75f, center = Offset(cx - r * 0.85f, cy))
        drawCircle(color = c, radius = r * 1.0f, center = Offset(cx, cy - r * 0.28f))
        drawCircle(color = c, radius = r * 0.78f, center = Offset(cx + r * 0.88f, cy))
        drawRoundRect(
            color = c,
            topLeft = Offset(cx - r * 1.4f, cy - r * 0.12f),
            size = Size(r * 2.8f, r * 0.8f),
            cornerRadius = CornerRadius(r * 0.4f, r * 0.4f)
        )
    }
}

private fun DrawScope.drawFarFederalSkyline(snapshot: GameSnapshot, sky: SkyPalette) {
    val groundY = GameConfig.GROUND_Y
    val scroll = snapshot.scrollDistance * 0.16f
    val startX = -((scroll % FAR_STRIP_WIDTH + FAR_STRIP_WIDTH) % FAR_STRIP_WIDTH)
    val baseColor = lerp(Color(0xFF7B9AB8), Color(0xFF1D3258), sky.nightStrength)
        .copy(alpha = 0.65f)
    val heights = floatArrayOf(42f, 56f, 38f, 64f, 46f, 52f, 36f)
    val blockW = FAR_STRIP_WIDTH / heights.size

    var tileX = startX
    while (tileX < snapshot.worldWidth + FAR_STRIP_WIDTH) {
        heights.forEachIndexed { idx, bh ->
            val bx = tileX + idx * blockW
            drawRect(
                color = baseColor,
                topLeft = Offset(bx + 2f, groundY - bh),
                size = Size(blockW - 4f, bh)
            )
            // Tiny dome or roof cap on alternating buildings
            if (idx % 3 == 1) {
                drawArc(
                    color = baseColor,
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = true,
                    topLeft = Offset(bx + 8f, groundY - bh - 10f),
                    size = Size(blockW - 16f, 20f)
                )
            }
        }
        tileX += FAR_STRIP_WIDTH
    }
}

// [導覽 4] 0.42x 中景華府五大地標：林肯紀念堂、華盛頓紀念碑(夜閃紅燈)、史密森尼城堡、白宮(夜亮窗燈)、國會大廈與波浪星條旗
private fun DrawScope.drawNationalMallLandmarks(snapshot: GameSnapshot, sky: SkyPalette) {
    val groundY = GameConfig.GROUND_Y
    val scroll = snapshot.scrollDistance * 0.42f
    val startX = -((scroll % NEAR_STRIP_WIDTH + NEAR_STRIP_WIDTH) % NEAR_STRIP_WIDTH)
    val stoneLight = lerp(Color(0xFFECE5D4), Color(0xFF7C8CA8), sky.nightStrength * 0.72f)
    val stoneShade = lerp(Color(0xFFC3B79C), Color(0xFF4F5E7C), sky.nightStrength * 0.75f)
    val windowColor = if (sky.nightStrength > 0.45f) Color(0xFFFFD56B) else Color(0xFF394B63)
    val windowGlowAlpha = if (sky.nightStrength > 0.45f) 0.95f else 0.7f

    var tileX = startX
    while (tileX < snapshot.worldWidth + NEAR_STRIP_WIDTH) {
        // 1. Lincoln Memorial (left)
        val linX = tileX + 20f
        drawRect(color = stoneShade, topLeft = Offset(linX, groundY - 8f), size = Size(72f, 8f))
        drawRect(color = stoneLight, topLeft = Offset(linX + 4f, groundY - 40f), size = Size(64f, 32f))
        for (c in 0 until 6) {
            drawRect(
                color = stoneShade,
                topLeft = Offset(linX + 9f + c * 9.5f, groundY - 36f),
                size = Size(4f, 28f)
            )
        }
        drawRect(color = stoneShade, topLeft = Offset(linX + 2f, groundY - 45f), size = Size(68f, 6f))
        drawRect(color = stoneLight, topLeft = Offset(linX + 10f, groundY - 51f), size = Size(52f, 6f))

        // 2. Washington Monument (tall shaded obelisk)
        val monX = tileX + 148f
        val monHeight = 166f
        val monTop = groundY - monHeight
        drawRect(color = stoneLight, topLeft = Offset(monX, monTop + 18f), size = Size(9f, monHeight - 18f))
        drawRect(color = stoneShade, topLeft = Offset(monX + 9f, monTop + 18f), size = Size(9f, monHeight - 18f))
        val tipPath = Path().apply {
            moveTo(monX, monTop + 18f)
            lineTo(monX + 9f, monTop)
            lineTo(monX + 18f, monTop + 18f)
            close()
        }
        drawPath(tipPath, color = stoneLight)
        if (sky.nightStrength > 0.35f) {
            val blink = 0.45f + 0.55f * sin(snapshot.elapsedTime * 5f)
            drawCircle(
                color = Color(0xFFFF3D3D).copy(alpha = blink * sky.nightStrength),
                radius = 3.2f,
                center = Offset(monX + 9f, monTop + 2f)
            )
        }

        // 3. Smithsonian Castle (warm terracotta)
        val casX = tileX + 216f
        val brick = lerp(MallColors.castleBrick, Color(0xFF603737), sky.nightStrength * 0.6f)
        val brickShade = lerp(MallColors.castleShade, Color(0xFF3E2424), sky.nightStrength * 0.65f)
        drawRect(color = brick, topLeft = Offset(casX, groundY - 40f), size = Size(64f, 40f))
        drawRect(color = brickShade, topLeft = Offset(casX + 10f, groundY - 62f), size = Size(14f, 62f))
        drawRect(color = brickShade, topLeft = Offset(casX + 40f, groundY - 58f), size = Size(14f, 58f))
        drawWavingFlag(casX + 32f, groundY - 40f, 22f, snapshot.elapsedTime, phase = 0.2f)

        // 4. The White House (central portico + illuminated windows)
        val whX = tileX + 326f
        drawRect(color = stoneLight, topLeft = Offset(whX, groundY - 46f), size = Size(106f, 46f))
        drawRect(color = stoneShade, topLeft = Offset(whX, groundY - 50f), size = Size(106f, 5f))
        // Portico pediment
        val pediment = Path().apply {
            moveTo(whX + 31f, groundY - 48f)
            lineTo(whX + 53f, groundY - 63f)
            lineTo(whX + 75f, groundY - 48f)
            close()
        }
        drawPath(pediment, color = stoneLight)
        drawRect(color = stoneShade, topLeft = Offset(whX + 35f, groundY - 46f), size = Size(36f, 46f))
        for (c in 0 until 4) {
            drawRect(
                color = stoneLight,
                topLeft = Offset(whX + 38f + c * 9f, groundY - 45f),
                size = Size(4.5f, 45f)
            )
        }
        // Windows
        for (row in 0..1) {
            for (col in 0..2) {
                val wxL = whX + 7f + col * 8f
                val wxR = whX + 78f + col * 8f
                val wy = groundY - 37f + row * 17f
                drawRect(color = windowColor.copy(alpha = windowGlowAlpha), topLeft = Offset(wxL, wy), size = Size(4.5f, 8f))
                drawRect(color = windowColor.copy(alpha = windowGlowAlpha), topLeft = Offset(wxR, wy), size = Size(4.5f, 8f))
            }
        }
        drawWavingFlag(whX + 53f, groundY - 63f, 26f, snapshot.elapsedTime, phase = 1.4f)

        // 5. U.S. Capitol Dome
        val capX = tileX + 474f
        drawRect(color = stoneLight, topLeft = Offset(capX, groundY - 38f), size = Size(108f, 38f))
        drawRect(color = stoneShade, topLeft = Offset(capX + 26f, groundY - 58f), size = Size(56f, 20f))
        drawRect(color = stoneLight, topLeft = Offset(capX + 32f, groundY - 76f), size = Size(44f, 18f))
        drawArc(
            color = stoneLight,
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = true,
            topLeft = Offset(capX + 32f, groundY - 102f),
            size = Size(44f, 52f)
        )
        drawRect(color = stoneShade, topLeft = Offset(capX + 49f, groundY - 114f), size = Size(10f, 14f))
        if (sky.nightStrength > 0.35f) {
            drawCircle(
                color = Color(0xFFFFE082).copy(alpha = 0.55f * sky.nightStrength),
                radius = 18f,
                center = Offset(capX + 54f, groundY - 104f)
            )
        }
        drawWavingFlag(capX + 54f, groundY - 114f, 20f, snapshot.elapsedTime, phase = 2.6f)

        tileX += NEAR_STRIP_WIDTH
    }
}

private fun DrawScope.drawWavingFlag(
    poleX: Float,
    baseY: Float,
    poleHeight: Float,
    elapsedTime: Float,
    phase: Float
) {
    val topY = baseY - poleHeight
    drawLine(
        color = Color(0xFFDFE4EC),
        start = Offset(poleX, baseY),
        end = Offset(poleX, topY),
        strokeWidth = 2f
    )
    drawCircle(color = MallColors.marbleGold, radius = 2.2f, center = Offset(poleX, topY))

    val flagW = 16f
    val flagH = 10f
    val slices = 8
    val sliceW = flagW / slices
    for (i in 0 until slices) {
        val ratio = i.toFloat() / slices
        val waveY = sin(ratio * 4.5f - elapsedTime * 5.2f + phase) * ratio * 2.2f
        val sx = poleX + 1.5f + i * sliceW
        val sy = topY + 1f + waveY
        // Stripes
        for (s in 0 until 5) {
            drawRect(
                color = if (s % 2 == 0) Color(0xFFB22234) else Color.White,
                topLeft = Offset(sx, sy + s * (flagH / 5f)),
                size = Size(sliceW + 0.4f, flagH / 5f + 0.3f)
            )
        }
        if (i < 3) {
            drawRect(
                color = Color(0xFF3C3B6E),
                topLeft = Offset(sx, sy),
                size = Size(sliceW + 0.4f, flagH * 0.55f)
            )
        }
    }
}

private fun DrawScope.drawMallTrees(snapshot: GameSnapshot) {
    val groundY = GameConfig.GROUND_Y
    val scroll = snapshot.scrollDistance * 0.78f
    val startX = -((scroll % TREE_STRIP_WIDTH + TREE_STRIP_WIDTH) % TREE_STRIP_WIDTH)
    var tileX = startX
    while (tileX < snapshot.worldWidth + TREE_STRIP_WIDTH) {
        for (i in 0 until 6) {
            val tx = tileX + i * 40f + 12f
            val isCherry = i % 3 == 1
            drawRect(
                color = MallColors.trunk,
                topLeft = Offset(tx - 2.5f, groundY - 14f),
                size = Size(5f, 14f)
            )
            if (isCherry) {
                drawCircle(color = MallColors.cherryDeep, radius = 13f, center = Offset(tx, groundY - 22f))
                drawCircle(color = MallColors.cherryPink, radius = 10f, center = Offset(tx - 2f, groundY - 24f))
            } else {
                drawCircle(color = MallColors.treeDark, radius = 14f, center = Offset(tx, groundY - 22f))
                drawCircle(color = MallColors.treeMid, radius = 11f, center = Offset(tx - 1f, groundY - 24f))
                drawCircle(color = MallColors.treeLight, radius = 7f, center = Offset(tx - 3f, groundY - 26f))
            }
        }
        tileX += TREE_STRIP_WIDTH
    }
}

// [導覽 4 & 特色 3] 3D 凹槽大理石柱與金色柱頭；連擊中於柱縫中央顯示金色甜區引導
private fun DrawScope.drawMarbleColumn(
    col: ColumnObstacle,
    showSweetSpot: Boolean,
    time: Float
) {
    val x = col.x
    val w = GameConfig.COLUMN_WIDTH
    val capH = GameConfig.COLUMN_CAP_HEIGHT

    // Sweet spot guide in gap center (Feature 3 visual cue)
    if (showSweetSpot) {
        val pulse = 0.22f + 0.14f * sin(time * 5f + col.id)
        val bandH = col.gapHeight * GameConfig.PERFECT_CENTER_TOLERANCE_RATIO * 2f
        drawRect(
            brush = Brush.verticalGradient(
                0f to Color.Transparent,
                0.5f to Color(0xFFFFD54F).copy(alpha = pulse),
                1f to Color.Transparent,
                startY = col.gapCenterY - bandH * 0.5f,
                endY = col.gapCenterY + bandH * 0.5f
            ),
            topLeft = Offset(x + 4f, col.gapCenterY - bandH * 0.5f),
            size = Size(w - 8f, bandH)
        )
    }

    // Top shaft + cap
    val topShaftH = (col.gapTop - capH).coerceAtLeast(0f)
    if (topShaftH > 0f) {
        drawFlutedShaft(x + 4f, 0f, w - 8f, topShaftH)
    }
    drawColumnCapital(x, col.gapTop - capH, w, capH, isTopCap = true)

    // Bottom cap + shaft
    drawColumnCapital(x, col.gapBottom, w, capH, isTopCap = false)
    val bottomShaftY = col.gapBottom + capH
    val bottomShaftH = (GameConfig.GROUND_Y - bottomShaftY).coerceAtLeast(0f)
    if (bottomShaftH > 0f) {
        drawFlutedShaft(x + 4f, bottomShaftY, w - 8f, bottomShaftH)
    }
}

private fun DrawScope.drawFlutedShaft(x: Float, y: Float, w: Float, h: Float) {
    drawRect(color = MallColors.marbleOutline, topLeft = Offset(x, y), size = Size(w, h))
    val innerX = x + 2f
    val innerW = w - 4f
    drawRect(color = MallColors.marbleLight, topLeft = Offset(innerX, y), size = Size(innerW * 0.28f, h))
    drawRect(color = MallColors.marbleFace, topLeft = Offset(innerX + innerW * 0.28f, y), size = Size(innerW * 0.42f, h))
    drawRect(color = MallColors.marbleShade, topLeft = Offset(innerX + innerW * 0.70f, y), size = Size(innerW * 0.30f, h))
    for (fluteRatio in floatArrayOf(0.22f, 0.45f, 0.68f, 0.85f)) {
        drawRect(
            color = MallColors.marbleFlute,
            topLeft = Offset(innerX + innerW * fluteRatio, y),
            size = Size(2f, h)
        )
    }
}

private fun DrawScope.drawColumnCapital(
    x: Float,
    y: Float,
    w: Float,
    h: Float,
    isTopCap: Boolean
) {
    drawRoundRect(
        color = MallColors.marbleOutline,
        topLeft = Offset(x, y),
        size = Size(w, h),
        cornerRadius = CornerRadius(3f, 3f)
    )
    drawRoundRect(
        color = MallColors.marbleLight,
        topLeft = Offset(x + 2f, y + 2f),
        size = Size(w - 4f, h - 4f),
        cornerRadius = CornerRadius(2f, 2f)
    )
    val goldY = if (isTopCap) y + 4f else y + h - 7f
    drawRect(
        color = MallColors.marbleGold,
        topLeft = Offset(x + 3f, goldY),
        size = Size(w - 6f, 3f)
    )
}

private fun DrawScope.drawNationalMallGround(snapshot: GameSnapshot) {
    val groundY = GameConfig.GROUND_Y
    val w = snapshot.worldWidth
    val totalH = GameConfig.WORLD_HEIGHT - groundY

    // Sandstone promenade
    drawRect(color = MallColors.sand, topLeft = Offset(0f, groundY), size = Size(w, 12f))
    drawRect(color = MallColors.sandSpeck, topLeft = Offset(0f, groundY + 12f), size = Size(w, 2f))

    val speckSpacing = 18f
    val speckStart = -((snapshot.scrollDistance % speckSpacing + speckSpacing) % speckSpacing)
    var sx = speckStart
    while (sx < w + speckSpacing) {
        drawRect(color = MallColors.sandSpeck, topLeft = Offset(sx, groundY + 4f), size = Size(2f, 2f))
        drawRect(color = MallColors.sandSpeck, topLeft = Offset(sx + 8f, groundY + 8f), size = Size(2f, 2f))
        sx += speckSpacing
    }

    // Mowed National Mall lawn
    val grassY = groundY + 14f
    val grassH = totalH - 14f
    drawRect(color = MallColors.grassDark, topLeft = Offset(0f, grassY), size = Size(w, grassH))

    val stripeSpacing = 44f
    val stripeStart = -((snapshot.scrollDistance % stripeSpacing + stripeSpacing) % stripeSpacing)
    var gx = stripeStart
    while (gx < w + stripeSpacing) {
        drawRect(
            color = MallColors.grassLight,
            topLeft = Offset(gx, grassY),
            size = Size(stripeSpacing * 0.5f, grassH)
        )
        gx += stripeSpacing
    }
    drawRect(
        color = MallColors.grassBottom,
        topLeft = Offset(0f, GameConfig.WORLD_HEIGHT - 8f),
        size = Size(w, 8f)
    )
}

// [自創特色 1] 依風向繪製天空動態氣流線（上升／下沉／順風／逆風）
private fun DrawScope.drawWindStreaks(snapshot: GameSnapshot) {
    val wind = snapshot.activeWind
    if (wind == WindType.CALM) return
    val w = snapshot.worldWidth
    val t = snapshot.elapsedTime

    for (i in 0 until 9) {
        val baseSeed = i * 87f
        val x: Float
        val y: Float
        val dx: Float
        val dy: Float
        when (wind) {
            WindType.UPDRAFT -> {
                x = ((baseSeed + i * 31f) % (w - 40f)) + 20f
                y = GameConfig.GROUND_Y - ((t * 170f + i * 70f) % (GameConfig.GROUND_Y - 50f))
                dx = 0f
                dy = -34f
            }
            WindType.DOWNDRAFT -> {
                x = ((baseSeed + i * 37f) % (w - 40f)) + 20f
                y = 40f + ((t * 170f + i * 70f) % (GameConfig.GROUND_Y - 60f))
                dx = 0f
                dy = 34f
            }
            WindType.TAILWIND -> {
                x = ((t * 240f + baseSeed) % (w + 60f)) - 30f
                y = 75f + (i * 51f) % (GameConfig.GROUND_Y - 120f)
                dx = 44f
                dy = 0f
            }
            WindType.HEADWIND -> {
                x = w + 30f - ((t * 240f + baseSeed) % (w + 60f))
                y = 75f + (i * 51f) % (GameConfig.GROUND_Y - 120f)
                dx = -44f
                dy = 0f
            }
            WindType.CALM -> continue
        }
        drawLine(
            color = Color.White.copy(alpha = 0.34f),
            start = Offset(x, y),
            end = Offset(x + dx, y + dy),
            strokeWidth = 2.4f,
            cap = StrokeCap.Round
        )
    }
}

private fun DrawScope.drawCollectibles(snapshot: GameSnapshot) {
    for (item in snapshot.collectibles) {
        val center = Offset(item.x, item.y)
        val r = GameConfig.POWERUP_RADIUS
        val (glow, fill, rim) = when (item.type) {
            PowerUpType.SHIELD -> Triple(Color(0x6664D8FF), Color(0xFF1E78C8), Color(0xFFB3EEFF))
            PowerUpType.FILIBUSTER_SLOW -> Triple(Color(0x66D09CFF), Color(0xFF6B3FA0), Color(0xFFF0DCFF))
            PowerUpType.GOLDEN_SEAL -> Triple(Color(0x77FFD54F), Color(0xFFE09F1F), Color(0xFFFFF4B8))
        }

        drawCircle(color = glow, radius = r + 6f, center = center)
        drawCircle(color = fill, radius = r, center = center)
        drawCircle(color = rim, radius = r, center = center, style = Stroke(width = 2.4f))

        when (item.type) {
            PowerUpType.SHIELD -> {
                val shieldPath = Path().apply {
                    moveTo(center.x, center.y - 8f)
                    lineTo(center.x + 7f, center.y - 5f)
                    lineTo(center.x + 6f, center.y + 3f)
                    lineTo(center.x, center.y + 9f)
                    lineTo(center.x - 6f, center.y + 3f)
                    lineTo(center.x - 7f, center.y - 5f)
                    close()
                }
                drawPath(shieldPath, color = Color.White)
            }
            PowerUpType.FILIBUSTER_SLOW -> {
                val glass = Path().apply {
                    moveTo(center.x - 6f, center.y - 7f)
                    lineTo(center.x + 6f, center.y - 7f)
                    lineTo(center.x, center.y)
                    lineTo(center.x + 6f, center.y + 7f)
                    lineTo(center.x - 6f, center.y + 7f)
                    lineTo(center.x, center.y)
                    close()
                }
                drawPath(glass, color = Color.White)
            }
            PowerUpType.GOLDEN_SEAL -> {
                drawStar(center = center, outerRadius = 8.5f, innerRadius = 4f, color = Color.White)
            }
        }
    }
}

private fun DrawScope.drawStar(
    center: Offset,
    outerRadius: Float,
    innerRadius: Float,
    color: Color
) {
    val path = Path()
    for (i in 0 until 10) {
        val radius = if (i % 2 == 0) outerRadius else innerRadius
        val angle = -PI / 2.0 + i * (PI / 5.0)
        val px = center.x + (cos(angle) * radius).toFloat()
        val py = center.y + (sin(angle) * radius).toFloat()
        if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
    }
    path.close()
    drawPath(path, color = color)
}

// [導覽 4] 繪製銜著紅緞帶立法法案的白頭海鵰：含三段拍翅姿勢、速度傾角、護盾光罩與衝刺金色風錐
private fun DrawScope.drawEagleWithBill(snapshot: GameSnapshot) {
    val hoverBob = if (snapshot.phase == GamePhase.TITLE || snapshot.phase == GamePhase.READY) {
        sin(snapshot.elapsedTime * 3.2f) * 4.5f
    } else {
        0f
    }
    val x = snapshot.eagleX
    val y = snapshot.eagleY + hoverBob
    val w = GameConfig.EAGLE_WIDTH
    val h = GameConfig.EAGLE_HEIGHT
    val center = Offset(x + w * 0.5f, y + h * 0.5f)

    // Blink softly during post-shield invulnerability
    val alpha = if (snapshot.invulnRemaining > 0f && snapshot.dashRemaining <= 0f) {
        if (((snapshot.elapsedTime * 18f).toInt() % 2) == 0) 0.45f else 1f
    } else {
        1f
    }

    // Active Dash wind-cone aura
    if (snapshot.dashRemaining > 0f) {
        val cone = Path().apply {
            moveTo(center.x + 30f, center.y)
            lineTo(center.x - 24f, center.y - 22f)
            lineTo(center.x - 16f, center.y)
            lineTo(center.x - 24f, center.y + 22f)
            close()
        }
        drawPath(cone, color = Color(0x99FFD54F))
    }

    // Shield bubble
    if (snapshot.hasShield) {
        val pulse = 28f + sin(snapshot.elapsedTime * 6f) * 2f
        drawCircle(
            color = Color(0x3664D8FF),
            radius = pulse,
            center = center
        )
        drawCircle(
            color = Color(0xCC90EAFF),
            radius = pulse,
            center = center,
            style = Stroke(width = 2.4f)
        )
    }

    rotate(degrees = snapshot.eagleRotationDeg, pivot = center) {
        // Rolled Legislative Bill held by eagle talons
        val billTop = y + h * 0.78f
        drawRoundRect(
            color = Color(0xFFFAF4E4).copy(alpha = alpha),
            topLeft = Offset(x + 6f, billTop),
            size = Size(30f, 9f),
            cornerRadius = CornerRadius(4f, 4f)
        )
        drawRoundRect(
            color = Color(0xFF4A5260).copy(alpha = alpha),
            topLeft = Offset(x + 6f, billTop),
            size = Size(30f, 9f),
            cornerRadius = CornerRadius(4f, 4f),
            style = Stroke(width = 1.4f)
        )
        // Crimson ribbon & golden seal on the bill
        drawRect(
            color = Color(0xFFA83232).copy(alpha = alpha),
            topLeft = Offset(x + 19f, billTop - 0.5f),
            size = Size(5f, 10f)
        )
        drawCircle(
            color = Color(0xFFE8B93A).copy(alpha = alpha),
            radius = 2.6f,
            center = Offset(x + 21.5f, billTop + 4.5f)
        )

        // Tail feathers
        val tail = Path().apply {
            moveTo(x + 8f, y + h * 0.44f)
            lineTo(x - 6f, y + h * 0.25f)
            lineTo(x - 3f, y + h * 0.52f)
            lineTo(x - 6f, y + h * 0.72f)
            lineTo(x + 8f, y + h * 0.66f)
            close()
        }
        drawPath(tail, color = Color(0xFFF7F4EC).copy(alpha = alpha))

        // Torso
        drawOval(
            color = Color(0xFF7B542A).copy(alpha = alpha),
            topLeft = Offset(x + 6f, y + h * 0.24f),
            size = Size(w * 0.66f, h * 0.56f)
        )

        // Talons holding the bill
        drawLine(
            color = Color(0xFFF2B729).copy(alpha = alpha),
            start = Offset(x + 16f, y + h * 0.72f),
            end = Offset(x + 14f, billTop + 1f),
            strokeWidth = 2.4f
        )
        drawLine(
            color = Color(0xFFF2B729).copy(alpha = alpha),
            start = Offset(x + 25f, y + h * 0.72f),
            end = Offset(x + 27f, billTop + 1f),
            strokeWidth = 2.4f
        )

        // Animated wing (3 poses matching Flappy Bill's crisp flap rhythm)
        val wingProgress = if (snapshot.flapAnimTimer > 0f) {
            1f - (snapshot.flapAnimTimer / GameConfig.FLAP_ANIM_DURATION)
        } else {
            if (snapshot.eagleVy > 150f) 0.9f else 0.5f
        }
        val wingOffsetY = when {
            wingProgress < 0.35f -> 6f   // downstroke
            wingProgress < 0.7f -> 0f    // mid
            else -> -9f                  // upstroke
        }
        val wing = Path().apply {
            moveTo(x + 12f, y + h * 0.46f)
            lineTo(x + 28f, y + h * 0.42f)
            lineTo(x + 22f, y + h * 0.42f + wingOffsetY - 6f)
            lineTo(x + 11f, y + h * 0.45f + wingOffsetY - 4f)
            close()
        }
        drawPath(wing, color = Color(0xFF5D3C1C).copy(alpha = alpha))

        // White bald eagle head
        drawCircle(
            color = Color(0xFFFCF9F0).copy(alpha = alpha),
            radius = 9.5f,
            center = Offset(x + w * 0.72f, y + h * 0.36f)
        )
        // Hooked golden beak
        val beak = Path().apply {
            moveTo(x + w * 0.85f, y + h * 0.28f)
            lineTo(x + w + 5f, y + h * 0.38f)
            lineTo(x + w * 0.86f, y + h * 0.50f)
            close()
        }
        drawPath(beak, color = Color(0xFFF2B729).copy(alpha = alpha))

        // Fierce eye + glint
        drawCircle(
            color = Color(0xFF1B202C).copy(alpha = alpha),
            radius = 2.1f,
            center = Offset(x + w * 0.77f, y + h * 0.33f)
        )
        drawCircle(
            color = Color.White.copy(alpha = alpha),
            radius = 0.8f,
            center = Offset(x + w * 0.78f, y + h * 0.31f)
        )
    }
}

private fun DrawScope.drawParticles(snapshot: GameSnapshot) {
    for (p in snapshot.particles) {
        val alpha = (p.life / p.maxLife).coerceIn(0f, 1f)
        val color = when (p.kind) {
            ParticleKind.FEATHER -> Color(0xFFF7F4EC).copy(alpha = alpha)
            ParticleKind.BILL_PAPER -> Color(0xFFFAF4E4).copy(alpha = alpha)
            ParticleKind.SHIELD_SHARD -> Color(0xFF7AE2FF).copy(alpha = alpha)
            ParticleKind.GOLD_SPARK -> Color(0xFFFFD54F).copy(alpha = alpha)
            ParticleKind.DASH_TRAIL -> Color(0xFFFFDF73).copy(alpha = alpha * 0.85f)
            ParticleKind.DUST -> Color(0xFFCFC4A8).copy(alpha = alpha)
            ParticleKind.CHERRY_PETAL -> Color(0xFFF2A7BF).copy(alpha = alpha * 0.85f)
        }
        val center = Offset(p.x, p.y)
        if (p.kind == ParticleKind.BILL_PAPER || p.kind == ParticleKind.FEATHER || p.kind == ParticleKind.CHERRY_PETAL) {
            rotate(degrees = p.rotationDeg, pivot = center) {
                drawRect(
                    color = color,
                    topLeft = Offset(p.x - p.size * 0.6f, p.y - p.size * 0.35f),
                    size = Size(p.size * 1.2f, p.size * 0.7f)
                )
            }
        } else {
            drawCircle(color = color, radius = p.size * 0.6f, center = center)
        }
    }
}

private fun DrawScope.drawFloatingPopups(snapshot: GameSnapshot) {
    val nativeCanvas = drawContext.canvas.nativeCanvas
    for (pop in snapshot.popups) {
        val alphaInt = ((pop.life / pop.maxLife).coerceIn(0f, 1f) * 255f).toInt()
        val rgb = (pop.accentHex and 0x00FFFFFFL).toInt()
        PopupPaintCache.strokePaint.color = (alphaInt shl 24) or 0x000B1C38
        PopupPaintCache.fillPaint.color = (alphaInt shl 24) or rgb
        nativeCanvas.drawText(pop.text, pop.x, pop.y, PopupPaintCache.strokePaint)
        nativeCanvas.drawText(pop.text, pop.x, pop.y, PopupPaintCache.fillPaint)
    }
}

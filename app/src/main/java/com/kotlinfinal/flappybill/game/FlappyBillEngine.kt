package com.kotlinfinal.flappybill.game

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/**
 * Pure-Kotlin simulation engine for Flappy Bill.
 * Drives core Flappy flight physics alongside four custom extensions:
 * 1) Dynamic Day-Night National Mall cycle + Washington wind gusts,
 * 2) Presidential Power-Ups (Shield, Filibuster Slow-Mo, Golden Seal),
 * 3) Precision Center Combo Multiplier & Eagle Dash ability,
 * 4) Three Difficulty Modes with per-mode persistent records & Medals.
 */
class FlappyBillEngine(
    private val scoreRepository: ScoreRepository,
    private val random: Random = Random.Default
) {
    private var phase: GamePhase = GamePhase.TITLE
    private var isPaused: Boolean = false
    private var difficulty: DifficultyMode = scoreRepository.getLastDifficulty()

    private var worldWidth: Float = GameConfig.DEFAULT_WORLD_WIDTH
    private var eagleY: Float = GameConfig.EAGLE_START_Y
    private var eagleVy: Float = 0f

    private var score: Int = 0
    private var bestScore: Int = scoreRepository.getBestScore(difficulty)
    private var isNewBest: Boolean = false

    private var scrollDistance: Float = 0f
    private var elapsedTime: Float = 0f
    private var phaseTimer: Float = 0f
    private var flapAnimTimer: Float = 0f
    private var scorePopAnim: Float = 0f
    private var shakeIntensity: Float = 0f

    // Feature 1: Day-Night & Wind state
    private var timeOfDay: TimeOfDayPhase = TimeOfDayPhase.DAWN
    private var previousTimeOfDay: TimeOfDayPhase = TimeOfDayPhase.DAWN
    private var phaseBlend: Float = 1f
    private var activeWind: WindType = WindType.CALM
    private var pendingWind: WindType = WindType.CALM
    private var windCooldown: Float = 6.0f
    private var windWarningRemaining: Float = 0f
    private var windRemaining: Float = 0f

    // Feature 2: Power-ups
    private var hasShield: Boolean = false
    private var invulnRemaining: Float = 0f
    private var slowMoRemaining: Float = 0f

    // Feature 3: Precision Combo & Eagle Dash
    private var dashCharge: Float = 1f
    private var dashRemaining: Float = 0f
    private var comboStreak: Int = 0

    // Stats & world entities
    private var stats: RunStats = RunStats()
    private val columns = mutableListOf<ColumnObstacle>()
    private val collectibles = mutableListOf<CollectibleItem>()
    private val particles = mutableListOf<Particle>()
    private val popups = mutableListOf<FloatingPopup>()
    private val frameEvents = mutableListOf<GameEvent>()

    private var nextColumnId: Int = 1
    private var nextCollectibleId: Int = 1
    private var petalSpawnTimer: Float = 0f

    private val eagleX: Float
        get() = worldWidth * GameConfig.EAGLE_X_RATIO

    fun setViewportWidth(width: Float) {
        if (width.isFinite() && width > 0f) {
            worldWidth = width.coerceIn(GameConfig.MIN_WORLD_WIDTH, GameConfig.MAX_WORLD_WIDTH)
        }
    }

    fun selectDifficulty(mode: DifficultyMode) {
        if (difficulty == mode) return
        difficulty = mode
        bestScore = scoreRepository.getBestScore(mode)
        scoreRepository.setLastDifficulty(mode)
    }

    fun startNewGame() {
        resetRunState(targetPhase = GamePhase.READY)
    }

    fun restartRun() {
        resetRunState(targetPhase = GamePhase.READY)
    }

    fun returnToTitle() {
        resetRunState(targetPhase = GamePhase.TITLE)
    }

    fun togglePause() {
        if (phase == GamePhase.PLAYING) {
            isPaused = !isPaused
        }
    }

    fun setPaused(paused: Boolean) {
        if (phase == GamePhase.PLAYING) {
            isPaused = paused
        } else if (!paused) {
            isPaused = false
        }
    }

    // [導覽 3] 拍翅控制：首次點擊由 READY 進入 PLAYING，給予老鷹向上初速並噴發羽毛粒子
    /** Triggers a wing flap (and transitions READY -> PLAYING on first tap). */
    fun flap(): Boolean {
        if (isPaused || phase == GamePhase.TITLE || phase == GamePhase.FALLING || phase == GamePhase.GAME_OVER) {
            return false
        }
        if (phase == GamePhase.READY) {
            phase = GamePhase.PLAYING
            phaseTimer = 0f
        }
        eagleVy = difficulty.flapVelocity
        flapAnimTimer = GameConfig.FLAP_ANIM_DURATION
        spawnFeathers(
            x = eagleX + 10f,
            y = eagleY + GameConfig.EAGLE_HEIGHT * 0.5f,
            count = 2,
            speedScale = 0.55f
        )
        frameEvents += GameEvent.Flap
        return true
    }

    // [自創特色 3a] 老鷹衝刺 (Dash)：能量滿 100% 時觸發，鎖定水平飛行 (vy = 0)、2.35 倍高速並附帶無敵保護
    /** Activates Eagle Dash when fully charged during active flight. */
    fun triggerDash(): Boolean {
        if (phase != GamePhase.PLAYING || isPaused) return false
        if (dashCharge < 1f || dashRemaining > 0f) return false

        dashCharge = 0f
        dashRemaining = GameConfig.DASH_DURATION
        invulnRemaining = max(invulnRemaining, GameConfig.DASH_DURATION + GameConfig.DASH_GRACE_DURATION)
        eagleVy = 0f
        stats = stats.copy(dashesUsed = stats.dashesUsed + 1)

        repeat(10) {
            particles += Particle(
                x = eagleX + random.nextFloat() * 14f,
                y = eagleY + GameConfig.EAGLE_HEIGHT * (0.2f + random.nextFloat() * 0.6f),
                vx = -140f - random.nextFloat() * 140f,
                vy = (random.nextFloat() - 0.5f) * 70f,
                size = 3.5f + random.nextFloat() * 3.5f,
                life = 0.36f,
                maxLife = 0.36f,
                kind = ParticleKind.DASH_TRAIL
            )
        }
        addPopup(
            text = "DASH!",
            x = eagleX + GameConfig.EAGLE_WIDTH * 0.5f,
            y = eagleY - 8f,
            accentHex = 0xFFFFD54FL
        )
        frameEvents += GameEvent.DashActivated
        return true
    }

    fun update(rawDt: Float): List<GameEvent> {
        val dt = rawDt.coerceIn(0f, GameConfig.MAX_DELTA_TIME_SEC)
        val emitted = ArrayList<GameEvent>(frameEvents.size + 4)
        if (frameEvents.isNotEmpty()) {
            emitted.addAll(frameEvents)
            frameEvents.clear()
        }
        if (dt <= 0f) return emitted

        phaseTimer += dt

        when (phase) {
            GamePhase.TITLE, GamePhase.READY -> {
                elapsedTime += dt
                scrollDistance += difficulty.baseSpeed * 0.55f * dt
                spawnAmbientCherryPetals(dt)
            }
            GamePhase.PLAYING -> {
                if (!isPaused) {
                    stepPlaying(dt, emitted)
                }
            }
            GamePhase.FALLING -> {
                elapsedTime += dt
                stepFalling(dt, emitted)
            }
            GamePhase.GAME_OVER -> {
                elapsedTime += dt
            }
        }

        if (!isPaused) {
            updateParticles(dt)
            updatePopups(dt)
            shakeIntensity *= max(0f, 1f - 9f * dt)
            if (shakeIntensity < 0.05f) shakeIntensity = 0f
            flapAnimTimer = max(0f, flapAnimTimer - dt)
            scorePopAnim = max(0f, scorePopAnim - dt * 3.5f)
        }

        return emitted
    }

    fun snapshot(): GameSnapshot {
        val multiplier = if (comboStreak >= 2) {
            comboStreak.coerceAtMost(GameConfig.MAX_COMBO_MULTIPLIER)
        } else {
            1
        }
        return GameSnapshot(
            phase = phase,
            isPaused = isPaused,
            difficulty = difficulty,
            score = score,
            bestScore = bestScore,
            isNewBest = isNewBest,
            eagleX = eagleX,
            eagleY = eagleY,
            eagleVy = eagleVy,
            eagleRotationDeg = computeEagleRotation(),
            flapAnimTimer = flapAnimTimer,
            worldWidth = worldWidth,
            scrollDistance = scrollDistance,
            elapsedTime = elapsedTime,
            timeOfDay = timeOfDay,
            previousTimeOfDay = previousTimeOfDay,
            phaseBlend = phaseBlend,
            activeWind = activeWind,
            pendingWind = pendingWind,
            windWarningRemaining = windWarningRemaining,
            windRemaining = windRemaining,
            hasShield = hasShield,
            invulnRemaining = invulnRemaining,
            slowMoRemaining = slowMoRemaining,
            dashCharge = dashCharge,
            dashRemaining = dashRemaining,
            comboStreak = comboStreak,
            comboMultiplier = multiplier,
            shakeIntensity = shakeIntensity,
            scorePopAnim = scorePopAnim,
            medal = MedalTier.fromScore(score),
            stats = stats,
            columns = columns.toList(),
            collectibles = collectibles.toList(),
            particles = particles.toList(),
            popups = popups.toList()
        )
    }

    private fun resetRunState(targetPhase: GamePhase) {
        phase = targetPhase
        isPaused = false
        eagleY = GameConfig.EAGLE_START_Y
        eagleVy = 0f
        score = 0
        bestScore = scoreRepository.getBestScore(difficulty)
        isNewBest = false
        phaseTimer = 0f
        flapAnimTimer = 0f
        scorePopAnim = 0f
        shakeIntensity = 0f

        timeOfDay = TimeOfDayPhase.DAWN
        previousTimeOfDay = TimeOfDayPhase.DAWN
        phaseBlend = 1f
        activeWind = WindType.CALM
        pendingWind = WindType.CALM
        windCooldown = nextWindInterval()
        windWarningRemaining = 0f
        windRemaining = 0f

        hasShield = false
        invulnRemaining = 0f
        slowMoRemaining = 0f

        dashCharge = 1f
        dashRemaining = 0f
        comboStreak = 0

        stats = RunStats()
        columns.clear()
        collectibles.clear()
        particles.clear()
        popups.clear()
        frameEvents.clear()
    }

    private fun stepPlaying(dt: Float, emitted: MutableList<GameEvent>) {
        elapsedTime += dt
        spawnAmbientCherryPetals(dt)

        updateDayNightCycle(dt, emitted)
        updateWindCycle(dt)

        if (slowMoRemaining > 0f) {
            slowMoRemaining = max(0f, slowMoRemaining - dt)
        }
        if (invulnRemaining > 0f) {
            invulnRemaining = max(0f, invulnRemaining - dt)
        }
        if (dashRemaining > 0f) {
            dashRemaining = max(0f, dashRemaining - dt)
        } else {
            dashCharge = (dashCharge + GameConfig.DASH_PASSIVE_CHARGE_PER_SEC * dt).coerceAtMost(1f)
        }

        val speed = currentHorizontalSpeed()
        scrollDistance += speed * dt

        // Vertical kinematics
        if (dashRemaining > 0f) {
            eagleVy = 0f
            particles += Particle(
                x = eagleX + 4f,
                y = eagleY + GameConfig.EAGLE_HEIGHT * (0.25f + random.nextFloat() * 0.5f),
                vx = -speed * 0.65f,
                vy = (random.nextFloat() - 0.5f) * 24f,
                size = 3f + random.nextFloat() * 3f,
                life = 0.25f,
                maxLife = 0.25f,
                kind = ParticleKind.DASH_TRAIL
            )
        } else {
            // [自創特色 1] 將當前氣流的垂直加速度疊加至重力，真實影響老鷹升降軌跡
            val windAccel = activeWind.verticalAccel * difficulty.windStrengthMultiplier
            eagleVy = min(difficulty.maxFallSpeed, eagleVy + (difficulty.gravity + windAccel) * dt)
            eagleY += eagleVy * dt
            if (eagleY < 0f) {
                eagleY = 0f
                if (eagleVy < 0f) eagleVy = 0f
            }
        }

        // Move and spawn columns
        for (i in columns.indices) {
            val c = columns[i]
            columns[i] = c.copy(x = c.x - speed * dt)
        }
        while (columns.isNotEmpty() && columns.first().x + GameConfig.COLUMN_WIDTH < -12f) {
            columns.removeAt(0)
        }
        if (columns.isEmpty()) {
            spawnColumn(worldWidth + GameConfig.FIRST_COLUMN_OFFSET, allowPowerUp = false)
        }
        while (columns.last().x < worldWidth + 24f) {
            spawnColumn(columns.last().x + GameConfig.COLUMN_SPACING, allowPowerUp = true)
        }

        // Move and collect power-ups
        stepCollectibles(dt, speed, emitted)

        // [自創特色 2] 觸地判定：若有憲法護盾則彈回安全高度並無敵，否則直接結束本局
        if (eagleY + GameConfig.EAGLE_HEIGHT >= GameConfig.GROUND_Y) {
            if (hasShield) {
                consumeShield(
                    newVy = GameConfig.SHIELD_GROUND_BOUNCE_VY,
                    emitted = emitted
                )
                eagleY = GameConfig.GROUND_Y - GameConfig.EAGLE_HEIGHT - 2f
            } else {
                eagleY = GameConfig.GROUND_Y - GameConfig.EAGLE_HEIGHT
                eagleVy = 0f
                comboStreak = 0
                val impactX = eagleX + GameConfig.EAGLE_WIDTH * 0.5f
                spawnCrashBurst(impactX, GameConfig.GROUND_Y - 4f)
                spawnGroundDust(impactX)
                shakeIntensity = 9f
                finishGameOver()
                emitted += GameEvent.Crash
                emitted += GameEvent.Land
                return
            }
        }

        // [導覽 3 & 特色 2] 石柱 AABB 碰撞判定（衝刺與無敵期間跳過；有護盾時呼叫 consumeShield 保命）
        if (invulnRemaining <= 0f && dashRemaining <= 0f) {
            val hitLeft = eagleX + GameConfig.HITBOX_PAD_X
            val hitRight = eagleX + GameConfig.EAGLE_WIDTH - GameConfig.HITBOX_PAD_X
            val hitTop = eagleY + GameConfig.HITBOX_PAD_Y
            val hitBottom = eagleY + GameConfig.EAGLE_HEIGHT - GameConfig.HITBOX_PAD_Y

            for (col in columns) {
                val hitsTop = rectsOverlap(
                    hitLeft, hitTop, hitRight, hitBottom,
                    col.x, 0f, col.x + GameConfig.COLUMN_WIDTH, col.gapTop
                )
                val hitsBottom = rectsOverlap(
                    hitLeft, hitTop, hitRight, hitBottom,
                    col.x, col.gapBottom, col.x + GameConfig.COLUMN_WIDTH, GameConfig.GROUND_Y
                )
                if (hitsTop || hitsBottom) {
                    if (hasShield) {
                        val eagleCenterY = eagleY + GameConfig.EAGLE_HEIGHT * 0.5f
                        val nudgeVy = if (eagleCenterY < col.gapCenterY) 130f else -210f
                        consumeShield(newVy = nudgeVy, emitted = emitted)
                    } else {
                        phase = GamePhase.FALLING
                        phaseTimer = 0f
                        eagleVy = GameConfig.FALL_BOUNCE_VY
                        comboStreak = 0
                        shakeIntensity = 9f
                        spawnCrashBurst(
                            x = eagleX + GameConfig.EAGLE_WIDTH * 0.5f,
                            y = eagleY + GameConfig.EAGLE_HEIGHT * 0.5f
                        )
                        emitted += GameEvent.Crash
                        return
                    }
                    break
                }
            }
        }

        // [自創特色 3b] 過柱計分與穿心連擊：飛過柱縫中央 24% 甜區觸發 PERFECT / COMBO (最高 x4) 並加速衝刺充能
        val eagleCenterX = eagleX + GameConfig.EAGLE_WIDTH * 0.5f
        val eagleCenterY = eagleY + GameConfig.EAGLE_HEIGHT * 0.5f
        for (i in columns.indices) {
            val col = columns[i]
            if (!col.passed && col.x + GameConfig.COLUMN_WIDTH < eagleCenterX) {
                columns[i] = col.copy(passed = true)
                val centerDist = abs(eagleCenterY - col.gapCenterY)
                val isPerfect = centerDist <= col.gapHeight * GameConfig.PERFECT_CENTER_TOLERANCE_RATIO
                if (isPerfect) {
                    comboStreak += 1
                    val multiplier = comboStreak.coerceAtMost(GameConfig.MAX_COMBO_MULTIPLIER)
                    addPoints(multiplier)
                    dashCharge = (dashCharge + GameConfig.DASH_PERFECT_CHARGE).coerceAtMost(1f)
                    stats = stats.copy(
                        columnsCleared = stats.columnsCleared + 1,
                        perfectPasses = stats.perfectPasses + 1,
                        maxCombo = max(stats.maxCombo, multiplier)
                    )
                    val label = if (multiplier > 1) "COMBO x$multiplier +$multiplier" else "PERFECT +1"
                    addPopup(
                        text = label,
                        x = eagleCenterX + 8f,
                        y = eagleY - 10f,
                        accentHex = 0xFFFFD54FL
                    )
                    emitted += GameEvent.PerfectScore(multiplier)
                } else {
                    comboStreak = 0
                    addPoints(1)
                    dashCharge = (dashCharge + GameConfig.DASH_COLUMN_CHARGE).coerceAtMost(1f)
                    stats = stats.copy(columnsCleared = stats.columnsCleared + 1)
                    emitted += GameEvent.Score
                }
            }
        }
    }

    private fun stepFalling(dt: Float, emitted: MutableList<GameEvent>) {
        eagleVy = min(difficulty.maxFallSpeed, eagleVy + difficulty.gravity * dt)
        eagleY += eagleVy * dt
        if (eagleY + GameConfig.EAGLE_HEIGHT >= GameConfig.GROUND_Y) {
            eagleY = GameConfig.GROUND_Y - GameConfig.EAGLE_HEIGHT
            eagleVy = 0f
            spawnGroundDust(eagleX + GameConfig.EAGLE_WIDTH * 0.5f)
            shakeIntensity = max(shakeIntensity, 4f)
            finishGameOver()
            emitted += GameEvent.Land
        }
    }

    private fun finishGameOver() {
        phase = GamePhase.GAME_OVER
        phaseTimer = 0f
        if (score > bestScore) {
            bestScore = score
            isNewBest = true
        }
        scoreRepository.saveBestScore(difficulty, bestScore)
    }

    private fun addPoints(points: Int) {
        score += points
        scorePopAnim = 1f
        if (score > bestScore) {
            bestScore = score
            isNewBest = true
        }
    }

    // [自創特色 1a] 動態晝夜更新：每跨 5 分啟動 1.8 秒平滑混色過渡 (phaseBlend)
    private fun updateDayNightCycle(dt: Float, emitted: MutableList<GameEvent>) {
        val target = TimeOfDayPhase.forScore(score)
        if (target != timeOfDay) {
            previousTimeOfDay = timeOfDay
            timeOfDay = target
            phaseBlend = 0f
            if (target.ordinal > stats.highestTimePhase.ordinal) {
                stats = stats.copy(highestTimePhase = target)
            }
            addPopup(
                text = target.displayName,
                x = worldWidth * 0.5f,
                y = 112f,
                accentHex = 0xFFAEE2FFL
            )
            emitted += GameEvent.PhaseChanged(target)
        }
        if (phaseBlend < 1f) {
            phaseBlend = min(1f, phaseBlend + dt / GameConfig.PHASE_BLEND_DURATION)
        }
    }

    // [自創特色 1b] 氣流狀態機：冷卻 -> 1.2 秒氣流預警 (pendingWind) -> 吹風 4.6 秒 (activeWind)
    private fun updateWindCycle(dt: Float) {
        if (score < GameConfig.WIND_MIN_SCORE && activeWind == WindType.CALM && pendingWind == WindType.CALM) {
            return
        }
        when {
            activeWind != WindType.CALM -> {
                windRemaining -= dt
                if (windRemaining <= 0f) {
                    activeWind = WindType.CALM
                    windRemaining = 0f
                    windCooldown = nextWindInterval()
                }
            }
            pendingWind != WindType.CALM -> {
                windWarningRemaining -= dt
                if (windWarningRemaining <= 0f) {
                    activeWind = pendingWind
                    pendingWind = WindType.CALM
                    windWarningRemaining = 0f
                    windRemaining = GameConfig.WIND_ACTIVE_DURATION
                }
            }
            else -> {
                windCooldown -= dt
                if (windCooldown <= 0f) {
                    val choices = arrayOf(
                        WindType.UPDRAFT,
                        WindType.DOWNDRAFT,
                        WindType.TAILWIND,
                        WindType.HEADWIND
                    )
                    pendingWind = choices[random.nextInt(choices.size)]
                    windWarningRemaining = GameConfig.WIND_WARNING_DURATION
                }
            }
        }
    }

    private fun nextWindInterval(): Float {
        return lerp(GameConfig.WIND_INTERVAL_MIN, GameConfig.WIND_INTERVAL_MAX, random.nextFloat())
    }

    private fun currentHorizontalSpeed(): Float {
        val progress = (score.toFloat() / difficulty.rampScoreCap.toFloat()).coerceIn(0f, 1f)
        val base = lerp(difficulty.baseSpeed, difficulty.maxSpeed, progress)
        val windFactor = activeWind.horizontalFactor
        val slowFactor = if (slowMoRemaining > 0f) GameConfig.SLOW_MO_SPEED_FACTOR else 1f
        val dashFactor = if (dashRemaining > 0f) GameConfig.DASH_SPEED_MULTIPLIER else 1f
        return base * windFactor * slowFactor * dashFactor
    }

    private fun spawnColumn(x: Float, allowPowerUp: Boolean) {
        val progress = (score.toFloat() / difficulty.rampScoreCap.toFloat()).coerceIn(0f, 1f)
        val gapHeight = lerp(difficulty.baseGap, difficulty.minGap, progress)
        val minTop = GameConfig.MIN_GAP_TOP
        val maxTop = GameConfig.GROUND_Y - GameConfig.MIN_GAP_BOTTOM - gapHeight

        val previous = columns.lastOrNull()
        val gapTop = if (previous == null) {
            lerp(minTop, maxTop, 0.5f)
        } else {
            val prevCenter = previous.gapCenterY
            val targetCenter = (prevCenter + (random.nextFloat() * 2f - 1f) * GameConfig.MAX_GAP_STEP)
                .coerceIn(minTop + gapHeight * 0.5f, maxTop + gapHeight * 0.5f)
            (targetCenter - gapHeight * 0.5f).coerceIn(minTop, maxTop)
        }

        val newCol = ColumnObstacle(
            id = nextColumnId++,
            x = x,
            gapTop = gapTop,
            gapHeight = gapHeight
        )
        columns += newCol

        if (allowPowerUp && previous != null && random.nextFloat() < difficulty.powerUpSpawnChance) {
            val itemX = (previous.x + GameConfig.COLUMN_WIDTH + x) * 0.5f
            val blendedCenter = (previous.gapCenterY + newCol.gapCenterY) * 0.5f
            val itemY = (blendedCenter + (random.nextFloat() - 0.5f) * 64f)
                .coerceIn(GameConfig.MIN_GAP_TOP + 26f, GameConfig.GROUND_Y - GameConfig.MIN_GAP_BOTTOM - 26f)
            val chosenType = pickPowerUpType()
            collectibles += CollectibleItem(
                id = nextCollectibleId++,
                type = chosenType,
                x = itemX,
                baseY = itemY,
                y = itemY,
                bobPhase = random.nextFloat() * 6.283f
            )
        }
    }

    private fun pickPowerUpType(): PowerUpType {
        val roll = random.nextFloat()
        return when {
            !hasShield && roll < 0.38f -> PowerUpType.SHIELD
            roll < 0.72f -> PowerUpType.GOLDEN_SEAL
            else -> PowerUpType.FILIBUSTER_SLOW
        }
    }

    private fun stepCollectibles(dt: Float, speed: Float, emitted: MutableList<GameEvent>) {
        val eagleCenterX = eagleX + GameConfig.EAGLE_WIDTH * 0.5f
        val eagleCenterY = eagleY + GameConfig.EAGLE_HEIGHT * 0.5f
        val pickupDistSq = (GameConfig.POWERUP_RADIUS + 16f) * (GameConfig.POWERUP_RADIUS + 16f)

        val iterator = collectibles.listIterator()
        while (iterator.hasNext()) {
            val item = iterator.next()
            val newX = item.x - speed * dt
            if (newX < -30f) {
                iterator.remove()
                continue
            }
            val newBob = item.bobPhase + dt * 4.2f
            val newY = item.baseY + sin(newBob) * 7f
            val dx = newX - eagleCenterX
            val dy = newY - eagleCenterY
            if (dx * dx + dy * dy <= pickupDistSq) {
                applyPowerUp(item.type, newX, newY, emitted)
                iterator.remove()
            } else {
                iterator.set(item.copy(x = newX, y = newY, bobPhase = newBob))
            }
        }
    }

    // [自創特色 2] 拾取道具效果：開啟護盾 / 慢動作 5 秒 / 金印直接 +3 分
    private fun applyPowerUp(
        type: PowerUpType,
        x: Float,
        y: Float,
        emitted: MutableList<GameEvent>
    ) {
        when (type) {
            PowerUpType.SHIELD -> {
                hasShield = true
                spawnSparkBurst(x, y, ParticleKind.SHIELD_SHARD, 10)
                addPopup(type.badgeText, x, y - 10f, 0xFF64D8FFL)
            }
            PowerUpType.FILIBUSTER_SLOW -> {
                slowMoRemaining = GameConfig.SLOW_MO_DURATION
                spawnSparkBurst(x, y, ParticleKind.SHIELD_SHARD, 10)
                addPopup(type.badgeText, x, y - 10f, 0xFFD09CFFL)
            }
            PowerUpType.GOLDEN_SEAL -> {
                addPoints(GameConfig.GOLDEN_SEAL_BONUS)
                stats = stats.copy(sealsCollected = stats.sealsCollected + 1)
                spawnSparkBurst(x, y, ParticleKind.GOLD_SPARK, 12)
                addPopup(type.badgeText, x, y - 10f, 0xFFFFD54FL)
            }
        }
        emitted += GameEvent.PowerUpCollected(type)
    }

    // [自創特色 2] 憲法護盾觸發保命：彈向安全方向、啟動 1.35 秒閃爍無敵與護盾碎裂粒子
    private fun consumeShield(newVy: Float, emitted: MutableList<GameEvent>) {
        hasShield = false
        invulnRemaining = GameConfig.SHIELD_INVULN_DURATION
        eagleVy = newVy
        comboStreak = 0
        shakeIntensity = 5f
        stats = stats.copy(shieldsTriggered = stats.shieldsTriggered + 1)
        val cx = eagleX + GameConfig.EAGLE_WIDTH * 0.5f
        val cy = eagleY + GameConfig.EAGLE_HEIGHT * 0.5f
        spawnSparkBurst(cx, cy, ParticleKind.SHIELD_SHARD, 14)
        addPopup("SHIELD SAVED!", cx, eagleY - 12f, 0xFF64D8FFL)
        emitted += GameEvent.ShieldBroken
    }

    private fun spawnFeathers(x: Float, y: Float, count: Int, speedScale: Float) {
        repeat(count) {
            particles += Particle(
                x = x,
                y = y,
                vx = (-45f - random.nextFloat() * 75f) * speedScale,
                vy = (random.nextFloat() - 0.5f) * 90f * speedScale,
                size = 3f + random.nextFloat() * 2.5f,
                life = 0.55f,
                maxLife = 0.55f,
                kind = ParticleKind.FEATHER,
                rotationDeg = random.nextFloat() * 360f,
                angularVelDeg = (random.nextFloat() - 0.5f) * 260f
            )
        }
    }

    private fun spawnCrashBurst(x: Float, y: Float) {
        spawnFeathers(x, y, count = 10, speedScale = 1.4f)
        repeat(7) {
            particles += Particle(
                x = x,
                y = y + 6f,
                vx = (random.nextFloat() - 0.5f) * 180f,
                vy = -60f - random.nextFloat() * 140f,
                size = 5f + random.nextFloat() * 3f,
                life = 0.85f,
                maxLife = 0.85f,
                kind = ParticleKind.BILL_PAPER,
                rotationDeg = random.nextFloat() * 360f,
                angularVelDeg = (random.nextFloat() - 0.5f) * 320f
            )
        }
    }

    private fun spawnGroundDust(x: Float) {
        repeat(8) {
            particles += Particle(
                x = x + (random.nextFloat() - 0.5f) * 18f,
                y = GameConfig.GROUND_Y - 2f,
                vx = (random.nextFloat() - 0.5f) * 110f,
                vy = -30f - random.nextFloat() * 70f,
                size = 3f + random.nextFloat() * 3f,
                life = 0.45f,
                maxLife = 0.45f,
                kind = ParticleKind.DUST
            )
        }
    }

    private fun spawnSparkBurst(x: Float, y: Float, kind: ParticleKind, count: Int) {
        repeat(count) {
            particles += Particle(
                x = x,
                y = y,
                vx = (random.nextFloat() - 0.5f) * 190f,
                vy = (random.nextFloat() - 0.5f) * 190f,
                size = 3f + random.nextFloat() * 3.5f,
                life = 0.50f,
                maxLife = 0.50f,
                kind = kind
            )
        }
    }

    private fun spawnAmbientCherryPetals(dt: Float) {
        petalSpawnTimer += dt
        if (petalSpawnTimer >= 0.45f && particles.size < 45) {
            petalSpawnTimer = 0f
            particles += Particle(
                x = worldWidth + 12f,
                y = 80f + random.nextFloat() * (GameConfig.GROUND_Y - 140f),
                vx = -48f - random.nextFloat() * 40f,
                vy = 16f + random.nextFloat() * 24f,
                size = 3f + random.nextFloat() * 2f,
                life = 5.5f,
                maxLife = 5.5f,
                kind = ParticleKind.CHERRY_PETAL,
                rotationDeg = random.nextFloat() * 360f,
                angularVelDeg = (random.nextFloat() - 0.5f) * 110f
            )
        }
    }

    private fun addPopup(text: String, x: Float, y: Float, accentHex: Long) {
        popups += FloatingPopup(
            text = text,
            x = x.coerceIn(54f, worldWidth - 54f),
            y = y.coerceIn(58f, GameConfig.GROUND_Y - 30f),
            vy = -44f,
            life = 0.95f,
            maxLife = 0.95f,
            accentHex = accentHex
        )
    }

    private fun updateParticles(dt: Float) {
        val iterator = particles.listIterator()
        while (iterator.hasNext()) {
            val p = iterator.next()
            val newLife = p.life - dt
            if (newLife <= 0f) {
                iterator.remove()
                continue
            }
            val gravity = when (p.kind) {
                ParticleKind.FEATHER -> 120f
                ParticleKind.BILL_PAPER -> 240f
                ParticleKind.DUST -> 160f
                ParticleKind.CHERRY_PETAL -> 8f
                else -> 60f
            }
            val newVy = p.vy + gravity * dt
            val newX = p.x + p.vx * dt
            val newY = p.y + newVy * dt
            iterator.set(
                p.copy(
                    x = newX,
                    y = newY,
                    vy = newVy,
                    life = newLife,
                    rotationDeg = p.rotationDeg + p.angularVelDeg * dt
                )
            )
        }
    }

    private fun updatePopups(dt: Float) {
        val iterator = popups.listIterator()
        while (iterator.hasNext()) {
            val pop = iterator.next()
            val newLife = pop.life - dt
            if (newLife <= 0f) {
                iterator.remove()
            } else {
                iterator.set(pop.copy(y = pop.y + pop.vy * dt, life = newLife))
            }
        }
    }

    private fun computeEagleRotation(): Float {
        if (phase == GamePhase.TITLE || phase == GamePhase.READY || dashRemaining > 0f) {
            return 0f
        }
        return ((eagleVy / 480f) * 58f).coerceIn(-28f, 74f)
    }

    private fun rectsOverlap(
        ax1: Float, ay1: Float, ax2: Float, ay2: Float,
        bx1: Float, by1: Float, bx2: Float, by2: Float
    ): Boolean = ax1 < bx2 && ax2 > bx1 && ay1 < by2 && ay2 > by1

    private fun lerp(a: Float, b: Float, t: Float): Float {
        val clamped = t.coerceIn(0f, 1f)
        return a + (b - a) * clamped
    }
}

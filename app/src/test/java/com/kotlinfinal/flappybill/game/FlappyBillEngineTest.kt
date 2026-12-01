package com.kotlinfinal.flappybill.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

private class FakeScoreRepository(
    initialDifficulty: DifficultyMode = DifficultyMode.CLASSIC
) : ScoreRepository {
    private val scores = mutableMapOf<DifficultyMode, Int>()
    private var lastDifficulty = initialDifficulty

    override fun getBestScore(difficulty: DifficultyMode): Int = scores[difficulty] ?: 0

    override fun saveBestScore(difficulty: DifficultyMode, score: Int) {
        if (score > (scores[difficulty] ?: 0)) {
            scores[difficulty] = score
        }
    }

    override fun getLastDifficulty(): DifficultyMode = lastDifficulty

    override fun setLastDifficulty(difficulty: DifficultyMode) {
        lastDifficulty = difficulty
    }
}

// [導覽 6] 純 Kotlin 遊戲引擎單元測試（共 9 項）：驗證狀態機、撞柱墜落、晝夜氣流、三道具與護盾、衝刺、暫停及難度隔離
class FlappyBillEngineTest {

    @Test
    fun titleToReadyToPlayingAndFlapEmitsEvent() {
        val repo = FakeScoreRepository()
        val engine = FlappyBillEngine(repo, Random(123))

        assertEquals(GamePhase.TITLE, engine.snapshot().phase)
        assertFalse(engine.flap())

        engine.startNewGame()
        assertEquals(GamePhase.READY, engine.snapshot().phase)

        assertTrue(engine.flap())
        val snap = engine.snapshot()
        assertEquals(GamePhase.PLAYING, snap.phase)
        assertEquals(DifficultyMode.CLASSIC.flapVelocity, snap.eagleVy, 0.01f)

        val events = engine.update(0.016f)
        assertTrue(events.contains(GameEvent.Flap))
    }

    @Test
    fun gravityCausesGroundCrashAndGameOver() {
        val repo = FakeScoreRepository()
        val engine = FlappyBillEngine(repo, Random(1))
        engine.startNewGame()
        engine.flap()

        val allEvents = mutableListOf<GameEvent>()
        repeat(200) {
            if (engine.snapshot().phase != GamePhase.GAME_OVER) {
                allEvents += engine.update(0.02f)
            }
        }

        val finalSnap = engine.snapshot()
        assertEquals(GamePhase.GAME_OVER, finalSnap.phase)
        assertTrue(allEvents.contains(GameEvent.Crash))
        assertTrue(allEvents.contains(GameEvent.Land))
        assertEquals(GameConfig.GROUND_Y - GameConfig.EAGLE_HEIGHT, finalSnap.eagleY, 0.1f)
    }

    @Test
    fun columnCollisionTransitionsToFallingThenGameOver() {
        val repo = FakeScoreRepository()
        val engine = FlappyBillEngine(repo, Random(7))
        engine.startNewGame()
        engine.flap()

        // Step until columns spawn and keep eagle near ceiling so it strikes top marble column
        var sawFalling = false
        val events = mutableListOf<GameEvent>()
        for (step in 0 until 400) {
            val snap = engine.snapshot()
            if (snap.phase == GamePhase.PLAYING && snap.eagleY > 22f) {
                engine.flap()
            }
            val stepEvents = engine.update(0.016f)
            events += stepEvents
            if (engine.snapshot().phase == GamePhase.FALLING) {
                sawFalling = true
            }
            if (engine.snapshot().phase == GamePhase.GAME_OVER) {
                break
            }
        }

        assertTrue("Expected eagle to hit top column and enter FALLING", sawFalling)
        assertEquals(GamePhase.GAME_OVER, engine.snapshot().phase)
        assertTrue(events.contains(GameEvent.Crash))
        assertTrue(events.contains(GameEvent.Land))
    }

    @Test
    fun dayNightCycleAndMedalTiersFollowScoreThresholds() {
        assertEquals(TimeOfDayPhase.DAWN, TimeOfDayPhase.forScore(0))
        assertEquals(TimeOfDayPhase.DAWN, TimeOfDayPhase.forScore(4))
        assertEquals(TimeOfDayPhase.NOON, TimeOfDayPhase.forScore(5))
        assertEquals(TimeOfDayPhase.SUNSET, TimeOfDayPhase.forScore(10))
        assertEquals(TimeOfDayPhase.NIGHT, TimeOfDayPhase.forScore(15))
        assertEquals(TimeOfDayPhase.DAWN, TimeOfDayPhase.forScore(20))

        assertEquals(MedalTier.NONE, MedalTier.fromScore(4))
        assertEquals(MedalTier.BRONZE, MedalTier.fromScore(5))
        assertEquals(MedalTier.SILVER, MedalTier.fromScore(15))
        assertEquals(MedalTier.GOLD, MedalTier.fromScore(30))
        assertEquals(MedalTier.PLATINUM, MedalTier.fromScore(50))
    }

    @Test
    fun autoplayClearsColumnsTriggersComboDayNightAndWindGusts() {
        val repo = FakeScoreRepository()
        val engine = FlappyBillEngine(repo, Random(42))
        engine.selectDifficulty(DifficultyMode.TOUR)
        engine.startNewGame()
        engine.flap()

        var sawPhaseChange = false
        var sawWindGust = false
        var sawPerfectCombo = false

        // Autopilot keeps eagle aligned with upcoming column gap center
        for (step in 0 until 2400) {
            val snap = engine.snapshot()
            if (snap.phase == GamePhase.GAME_OVER) break

            val upcoming = snap.columns.firstOrNull { it.x + GameConfig.COLUMN_WIDTH >= snap.eagleX }
            val targetY = (upcoming?.gapCenterY ?: GameConfig.EAGLE_START_Y) - GameConfig.EAGLE_HEIGHT * 0.5f
            if (snap.eagleY > targetY + 4f && snap.eagleVy > -10f) {
                engine.flap()
            }

            val events = engine.update(0.016f)
            if (events.any { it is GameEvent.PhaseChanged }) sawPhaseChange = true
            if (events.any { it is GameEvent.PerfectScore }) sawPerfectCombo = true
            if (engine.snapshot().activeWind != WindType.CALM) sawWindGust = true

            if (sawPhaseChange && sawWindGust && sawPerfectCombo && engine.snapshot().score >= 8) {
                break
            }
        }

        val snap = engine.snapshot()
        assertTrue("Expected score >= 5, was ${snap.score}", snap.score >= 5)
        assertTrue("Expected Day-Night phase transition", sawPhaseChange)
        assertTrue("Expected Washington wind gust to trigger", sawWindGust)
        assertTrue("Expected precision center pass event", sawPerfectCombo)
        assertTrue(snap.stats.perfectPasses >= 1)
    }

    @Test
    fun powerUpsShieldAndSlowMoAndGoldenSealWork() {
        val repo = FakeScoreRepository()
        val engine = FlappyBillEngine(repo, Random(99))
        engine.selectDifficulty(DifficultyMode.TOUR)
        engine.startNewGame()
        engine.flap()

        val collectedTypes = mutableSetOf<PowerUpType>()
        var shieldBrokenObserved = false

        // Stage 1: Steer toward collectibles until we collect Shield, Slow-Mo, and Golden Seal
        for (step in 0 until 4500) {
            val snap = engine.snapshot()
            if (snap.phase == GamePhase.GAME_OVER) break

            val upcomingCol = snap.columns.firstOrNull { it.x + GameConfig.COLUMN_WIDTH >= snap.eagleX }
            val nearbyItem = snap.collectibles.firstOrNull { it.x >= snap.eagleX - 10f && it.x <= snap.eagleX + 120f }
            val targetCenter = when {
                nearbyItem != null && upcomingCol == null -> nearbyItem.y
                nearbyItem != null && upcomingCol != null && nearbyItem.x < upcomingCol.x -> nearbyItem.y
                else -> upcomingCol?.gapCenterY ?: GameConfig.EAGLE_START_Y
            }
            val targetY = targetCenter - GameConfig.EAGLE_HEIGHT * 0.5f
            if (snap.eagleY > targetY + 4f && snap.eagleVy > -10f) {
                engine.flap()
            }

            val events = engine.update(0.016f)
            for (ev in events) {
                if (ev is GameEvent.PowerUpCollected) {
                    collectedTypes += ev.type
                }
            }

            // Once we have a shield and all 3 powerup types, stop flapping to test shield bounce!
            if (collectedTypes.size == 3 && engine.snapshot().hasShield) {
                break
            }
        }

        assertTrue("Expected GOLDEN_SEAL to be collected", collectedTypes.contains(PowerUpType.GOLDEN_SEAL))
        assertTrue("Expected FILIBUSTER_SLOW to be collected", collectedTypes.contains(PowerUpType.FILIBUSTER_SLOW))
        assertTrue("Expected SHIELD to be collected", collectedTypes.contains(PowerUpType.SHIELD))

        // Stage 2: Stop flapping while Shield is active and confirm Shield saves the eagle
        for (step in 0 until 200) {
            val events = engine.update(0.016f)
            if (events.contains(GameEvent.ShieldBroken)) {
                shieldBrokenObserved = true
                break
            }
        }

        assertTrue("Expected Shield to absorb collision/ground hit", shieldBrokenObserved)
        assertFalse(engine.snapshot().hasShield)
        assertEquals(GamePhase.PLAYING, engine.snapshot().phase)
        assertTrue(engine.snapshot().invulnRemaining > 0f)
    }

    @Test
    fun eagleDashLevelsFlightGrantsInvulnerabilityAndRecharges() {
        val repo = FakeScoreRepository()
        val engine = FlappyBillEngine(repo, Random(11))
        engine.startNewGame()
        assertFalse("Dash should not trigger before PLAYING", engine.triggerDash())

        engine.flap()
        assertTrue("Dash starts at 100% charge and should trigger", engine.triggerDash())

        val events = engine.update(0.016f)
        assertTrue(events.contains(GameEvent.DashActivated))
        val dashingSnap = engine.snapshot()
        assertEquals(0f, dashingSnap.eagleVy, 0.001f)
        assertEquals(0f, dashingSnap.dashCharge, 0.02f)
        assertTrue(dashingSnap.dashRemaining > 0f)
        assertTrue(dashingSnap.invulnRemaining > 0f)
        assertEquals(1, dashingSnap.stats.dashesUsed)
        assertFalse("Cannot trigger dash again while cooling down", engine.triggerDash())

        // Steer along column gaps until dashCharge refills to 1.0
        for (step in 0 until 350) {
            val s = engine.snapshot()
            if (s.phase != GamePhase.PLAYING) break
            val upcoming = s.columns.firstOrNull { it.x + GameConfig.COLUMN_WIDTH >= s.eagleX }
            val targetY = (upcoming?.gapCenterY ?: GameConfig.EAGLE_START_Y) - GameConfig.EAGLE_HEIGHT * 0.5f
            if (s.eagleY > targetY + 4f && s.eagleVy > -10f) {
                engine.flap()
            }
            engine.update(0.032f)
            if (engine.snapshot().dashCharge >= 1f) {
                break
            }
        }
        assertEquals(GamePhase.PLAYING, engine.snapshot().phase)
        assertTrue(engine.snapshot().dashCharge >= 1f)
    }

    @Test
    fun pauseHaltsSimulationAndWindTypesHaveDistinctPhysics() {
        val repo = FakeScoreRepository()
        val engine = FlappyBillEngine(repo, Random(17))
        engine.startNewGame()
        engine.flap()
        engine.update(0.016f)

        val beforePause = engine.snapshot()
        engine.togglePause()
        assertTrue(engine.snapshot().isPaused)
        assertFalse(engine.flap())

        engine.update(0.05f)
        val whilePaused = engine.snapshot()
        assertEquals(beforePause.eagleY, whilePaused.eagleY, 0.001f)
        assertEquals(beforePause.scrollDistance, whilePaused.scrollDistance, 0.001f)

        engine.togglePause()
        assertFalse(engine.snapshot().isPaused)
        engine.update(0.05f)
        assertTrue(engine.snapshot().scrollDistance > whilePaused.scrollDistance)

        assertTrue(WindType.UPDRAFT.verticalAccel < 0f)
        assertTrue(WindType.DOWNDRAFT.verticalAccel > 0f)
        assertTrue(WindType.TAILWIND.horizontalFactor > 1f)
        assertTrue(WindType.HEADWIND.horizontalFactor < 1f)
    }

    @Test
    fun difficultiesHaveIsolatedRecordsAndRestartResetsRunCleanly() {
        val repo = FakeScoreRepository()
        repo.saveBestScore(DifficultyMode.TOUR, 18)
        repo.saveBestScore(DifficultyMode.EXECUTIVE, 7)

        val engine = FlappyBillEngine(repo, Random(5))
        engine.selectDifficulty(DifficultyMode.TOUR)
        assertEquals(18, engine.snapshot().bestScore)

        engine.selectDifficulty(DifficultyMode.EXECUTIVE)
        assertEquals(7, engine.snapshot().bestScore)
        assertEquals(DifficultyMode.EXECUTIVE, repo.getLastDifficulty())

        // Run and crash, then verify restartRun resets everything cleanly
        engine.startNewGame()
        engine.flap()
        repeat(200) {
            if (engine.snapshot().phase != GamePhase.GAME_OVER) {
                engine.update(0.02f)
            }
        }
        assertEquals(GamePhase.GAME_OVER, engine.snapshot().phase)

        engine.restartRun()
        val resetSnap = engine.snapshot()
        assertEquals(GamePhase.READY, resetSnap.phase)
        assertEquals(0, resetSnap.score)
        assertEquals(0, resetSnap.comboStreak)
        assertEquals(1f, resetSnap.dashCharge, 0.001f)
        assertFalse(resetSnap.hasShield)
        assertTrue(resetSnap.columns.isEmpty())
        assertTrue(resetSnap.collectibles.isEmpty())
    }
}

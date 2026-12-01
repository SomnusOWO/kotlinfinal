package com.kotlinfinal.flappybill.game

// [導覽 3] 遊戲五階段狀態機：TITLE(開始) -> READY(待命) -> PLAYING(遊玩) -> FALLING(墜落) -> GAME_OVER(結束)
/** Lifecycle phase of a single game session. */
enum class GamePhase {
    TITLE,
    READY,
    PLAYING,
    FALLING,
    GAME_OVER
}

// [自創特色 4] 三段難度模式（輕鬆觀光／經典致敬／總統挑戰）：各自擁有獨立重力、柱縫、速度與道具機率
/**
 * Feature 4: Three selectable difficulty modes with independent best scores
 * and tailored physics/obstacle parameters.
 */
enum class DifficultyMode(
    val displayName: String,
    val subtitle: String,
    val gravity: Float,
    val flapVelocity: Float,
    val maxFallSpeed: Float,
    val baseSpeed: Float,
    val maxSpeed: Float,
    val baseGap: Float,
    val minGap: Float,
    val windStrengthMultiplier: Float,
    val powerUpSpawnChance: Float,
    val rampScoreCap: Int
) {
    TOUR(
        displayName = "輕鬆觀光",
        subtitle = "寬間距・微風・道具多",
        gravity = 940f,
        flapVelocity = -355f,
        maxFallSpeed = 480f,
        baseSpeed = 122f,
        maxSpeed = 175f,
        baseGap = 168f,
        minGap = 138f,
        windStrengthMultiplier = 0.65f,
        powerUpSpawnChance = 0.48f,
        rampScoreCap = 35
    ),
    CLASSIC(
        displayName = "經典致敬",
        subtitle = "原版節奏・平衡挑戰",
        gravity = 1140f,
        flapVelocity = -388f,
        maxFallSpeed = 540f,
        baseSpeed = 144f,
        maxSpeed = 216f,
        baseGap = 144f,
        minGap = 114f,
        windStrengthMultiplier = 1.0f,
        powerUpSpawnChance = 0.38f,
        rampScoreCap = 30
    ),
    EXECUTIVE(
        displayName = "總統挑戰",
        subtitle = "高速強風・極限窄縫",
        gravity = 1300f,
        flapVelocity = -415f,
        maxFallSpeed = 600f,
        baseSpeed = 170f,
        maxSpeed = 252f,
        baseGap = 126f,
        minGap = 100f,
        windStrengthMultiplier = 1.35f,
        powerUpSpawnChance = 0.30f,
        rampScoreCap = 24
    )
}

// [自創特色 1a] 華府動態晝夜：每 5 分依序循環切換 晨曦 -> 正午 -> 夕陽 -> 星夜
/** Feature 1a: Dynamic National Mall time-of-day sky progression. */
enum class TimeOfDayPhase(val displayName: String) {
    DAWN("晨曦華府"),
    NOON("白宮正午"),
    SUNSET("國會夕陽"),
    NIGHT("星夜華府");

    companion object {
        fun forScore(score: Int): TimeOfDayPhase {
            val safeScore = score.coerceAtLeast(0)
            val index = (safeScore / GameConfig.POINTS_PER_PHASE) % entries.size
            return entries[index]
        }
    }
}

// [自創特色 1b] 季節氣流：上升／下沉改變垂直加速度，順風／逆風改變水平捲動倍率
/** Feature 1b: Washington wind gusts that modify flight physics. */
enum class WindType(
    val displayName: String,
    val arrowSymbol: String,
    val verticalAccel: Float,
    val horizontalFactor: Float
) {
    CALM("風平浪靜", "•", 0f, 1.0f),
    UPDRAFT("上升氣流", "↑", -225f, 1.0f),
    DOWNDRAFT("下沉氣流", "↓", 205f, 1.0f),
    TAILWIND("順風加速", "→", 0f, 1.24f),
    HEADWIND("逆風減速", "←", 0f, 0.80f)
}

// [自創特色 2] 三大總統道具：憲法護盾、冗長辯論慢動作、總統金印
/** Feature 2: Collectible power-ups spawned along the National Mall. */
enum class PowerUpType(val displayName: String, val badgeText: String) {
    SHIELD("憲法護盾", "SHIELD"),
    FILIBUSTER_SLOW("冗長辯論慢動作", "SLOW-MO"),
    GOLDEN_SEAL("總統金印", "+3 SEAL")
}

// [自創特色 4] 總統勳章等級：結算依分數頒發銅(5)／銀(15)／金(30)／白金(50)勳章
/** Feature 4: Presidential Medal awarded at Game Over based on score. */
enum class MedalTier(val displayName: String, val minScore: Int) {
    NONE("見習飛官", 0),
    BRONZE("銅質國會章", 5),
    SILVER("銀質白宮章", 15),
    GOLD("金質自由章", 30),
    PLATINUM("總統白金章", 50);

    companion object {
        fun fromScore(score: Int): MedalTier =
            entries.lastOrNull { score >= it.minScore } ?: NONE
    }
}

data class ColumnObstacle(
    val id: Int,
    val x: Float,
    val gapTop: Float,
    val gapHeight: Float,
    val passed: Boolean = false
) {
    val gapBottom: Float get() = gapTop + gapHeight
    val gapCenterY: Float get() = gapTop + gapHeight * 0.5f
}

data class CollectibleItem(
    val id: Int,
    val type: PowerUpType,
    val x: Float,
    val baseY: Float,
    val y: Float,
    val bobPhase: Float
)

enum class ParticleKind {
    FEATHER,
    BILL_PAPER,
    SHIELD_SHARD,
    GOLD_SPARK,
    DASH_TRAIL,
    DUST,
    CHERRY_PETAL
}

data class Particle(
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val size: Float,
    val life: Float,
    val maxLife: Float,
    val kind: ParticleKind,
    val rotationDeg: Float = 0f,
    val angularVelDeg: Float = 0f
)

data class FloatingPopup(
    val text: String,
    val x: Float,
    val y: Float,
    val vy: Float,
    val life: Float,
    val maxLife: Float,
    val accentHex: Long
)

data class RunStats(
    val columnsCleared: Int = 0,
    val perfectPasses: Int = 0,
    val maxCombo: Int = 0,
    val sealsCollected: Int = 0,
    val shieldsTriggered: Int = 0,
    val dashesUsed: Int = 0,
    val highestTimePhase: TimeOfDayPhase = TimeOfDayPhase.DAWN
)

// [導覽 3] 單向事件流：引擎每幀輸出事件給音效系統，與 Android/Compose 完全解耦
sealed interface GameEvent {
    data object Flap : GameEvent
    data object Score : GameEvent
    data class PerfectScore(val multiplier: Int) : GameEvent
    data class PowerUpCollected(val type: PowerUpType) : GameEvent
    data object ShieldBroken : GameEvent
    data object DashActivated : GameEvent
    data object Crash : GameEvent
    data object Land : GameEvent
    data class PhaseChanged(val phase: TimeOfDayPhase) : GameEvent
}

interface ScoreRepository {
    fun getBestScore(difficulty: DifficultyMode): Int
    fun saveBestScore(difficulty: DifficultyMode, score: Int)
    fun getLastDifficulty(): DifficultyMode
    fun setLastDifficulty(difficulty: DifficultyMode)
}

// [導覽 3] 不可變畫面快照：每幀單向傳遞給 Compose Canvas 與 HUD 渲染
data class GameSnapshot(
    val phase: GamePhase,
    val isPaused: Boolean,
    val difficulty: DifficultyMode,
    val score: Int,
    val bestScore: Int,
    val isNewBest: Boolean,
    val eagleX: Float,
    val eagleY: Float,
    val eagleVy: Float,
    val eagleRotationDeg: Float,
    val flapAnimTimer: Float,
    val worldWidth: Float,
    val scrollDistance: Float,
    val elapsedTime: Float,
    val timeOfDay: TimeOfDayPhase,
    val previousTimeOfDay: TimeOfDayPhase,
    val phaseBlend: Float,
    val activeWind: WindType,
    val pendingWind: WindType,
    val windWarningRemaining: Float,
    val windRemaining: Float,
    val hasShield: Boolean,
    val invulnRemaining: Float,
    val slowMoRemaining: Float,
    val dashCharge: Float,
    val dashRemaining: Float,
    val comboStreak: Int,
    val comboMultiplier: Int,
    val shakeIntensity: Float,
    val scorePopAnim: Float,
    val medal: MedalTier,
    val stats: RunStats,
    val columns: List<ColumnObstacle>,
    val collectibles: List<CollectibleItem>,
    val particles: List<Particle>,
    val popups: List<FloatingPopup>
)

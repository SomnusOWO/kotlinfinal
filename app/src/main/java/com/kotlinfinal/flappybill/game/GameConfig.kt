package com.kotlinfinal.flappybill.game

/**
 * Virtual coordinate space and tuning constants for the Flappy Bill engine.
 * Using a fixed virtual height (640f) with adaptive width lets the game scale
 * identically across different phone aspect ratios while keeping physics consistent.
 */
object GameConfig {
    // [導覽 3] 虛擬座標系：固定高度 640、寬度隨螢幕比例自適應，確保不同手機跳躍手感一致
    const val WORLD_HEIGHT = 640f
    const val GROUND_Y = 548f
    const val DEFAULT_WORLD_WIDTH = 360f
    const val MIN_WORLD_WIDTH = 300f
    const val MAX_WORLD_WIDTH = 460f

    // [導覽 3] 老鷹尺寸與寬容碰撞盒（內縮判定邊界，操作手感更公平）
    const val EAGLE_WIDTH = 44f
    const val EAGLE_HEIGHT = 32f
    const val HITBOX_PAD_X = 9f
    const val HITBOX_PAD_Y = 7f
    const val EAGLE_X_RATIO = 0.28f
    const val EAGLE_START_Y = 248f

    // Marble column obstacles
    const val COLUMN_WIDTH = 56f
    const val COLUMN_CAP_HEIGHT = 18f
    const val COLUMN_SPACING = 224f
    const val FIRST_COLUMN_OFFSET = 140f
    const val MIN_GAP_TOP = 64f
    const val MIN_GAP_BOTTOM = 72f
    const val MAX_GAP_STEP = 128f

    // [自創特色 1] 華府動態晝夜循環與季節氣流參數
    const val POINTS_PER_PHASE = 5
    const val PHASE_BLEND_DURATION = 1.8f
    const val WIND_MIN_SCORE = 2
    const val WIND_INTERVAL_MIN = 7.5f
    const val WIND_INTERVAL_MAX = 11.0f
    const val WIND_WARNING_DURATION = 1.2f
    const val WIND_ACTIVE_DURATION = 4.6f

    // [自創特色 2] 三大總統道具系統參數
    const val SHIELD_INVULN_DURATION = 1.35f
    const val SHIELD_GROUND_BOUNCE_VY = -370f
    const val SLOW_MO_DURATION = 5.0f
    const val SLOW_MO_SPEED_FACTOR = 0.62f
    const val GOLDEN_SEAL_BONUS = 3
    const val POWERUP_RADIUS = 16f

    // [自創特色 3] 精準穿心連擊與老鷹衝刺參數
    const val PERFECT_CENTER_TOLERANCE_RATIO = 0.24f
    const val MAX_COMBO_MULTIPLIER = 4
    const val DASH_DURATION = 0.34f
    const val DASH_GRACE_DURATION = 0.25f
    const val DASH_SPEED_MULTIPLIER = 2.35f
    const val DASH_PASSIVE_CHARGE_PER_SEC = 0.08f
    const val DASH_COLUMN_CHARGE = 0.34f
    const val DASH_PERFECT_CHARGE = 0.50f

    // Physics & UI polish
    const val FLAP_ANIM_DURATION = 0.26f
    const val FALL_BOUNCE_VY = -140f
    const val RESTART_LOCKOUT_SEC = 0.45f
    const val MAX_DELTA_TIME_SEC = 0.05f
}

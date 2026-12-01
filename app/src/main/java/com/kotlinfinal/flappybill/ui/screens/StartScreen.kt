package com.kotlinfinal.flappybill.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kotlinfinal.flappybill.game.DifficultyMode
import com.kotlinfinal.flappybill.ui.theme.CrimsonRed
import com.kotlinfinal.flappybill.ui.theme.NavyBorder
import com.kotlinfinal.flappybill.ui.theme.NavyCard
import com.kotlinfinal.flappybill.ui.theme.NavyDark
import com.kotlinfinal.flappybill.ui.theme.ParchmentCream
import com.kotlinfinal.flappybill.ui.theme.PresidentialGold
import com.kotlinfinal.flappybill.ui.theme.RoyalBlue
import com.kotlinfinal.flappybill.ui.theme.SkyCyan

@Composable
fun StartScreen(
    selectedDifficulty: DifficultyMode,
    bestScoreForDifficulty: Int,
    isMuted: Boolean,
    onSelectDifficulty: (DifficultyMode) -> Unit,
    onStartGame: () -> Unit,
    onToggleMute: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showFeaturesDialog by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        // [導覽 4] 開始畫面頂部功能列：「自創特色 (4)」說明彈窗與靜音切換
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(
                onClick = { showFeaturesDialog = true },
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.dp, PresidentialGold.copy(alpha = 0.7f)),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = NavyCard,
                    contentColor = PresidentialGold
                )
            ) {
                Icon(
                    imageVector = Icons.Rounded.Info,
                    contentDescription = "自創特色說明",
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(text = "自創特色 (4)", fontWeight = FontWeight.Bold)
            }

            Surface(
                shape = CircleShape,
                color = NavyCard,
                border = BorderStroke(1.dp, NavyBorder)
            ) {
                IconButton(onClick = onToggleMute) {
                    Icon(
                        imageVector = if (isMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                        contentDescription = if (isMuted) "開啟音效" else "靜音",
                        tint = ParchmentCream
                    )
                }
            }
        }

        // Main Title Card
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.Center),
            shape = RoundedCornerShape(24.dp),
            color = NavyCard,
            border = BorderStroke(2.dp, PresidentialGold.copy(alpha = 0.85f)),
            shadowElevation = 12.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = CrimsonRed
                ) {
                    Text(
                        text = "WHITEHOUSE ARCADE 致敬作",
                        color = ParchmentCream,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.sp,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "FLAPPY BILL",
                    style = MaterialTheme.typography.displayLarge.copy(fontSize = 36.sp),
                    color = PresidentialGold,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "護送法案飛越華府國家廣場",
                    style = MaterialTheme.typography.bodyMedium,
                    color = ParchmentCream.copy(alpha = 0.88f),
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Best score badge for selected mode
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = RoyalBlue.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, PresidentialGold.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.EmojiEvents,
                            contentDescription = null,
                            tint = PresidentialGold,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "${selectedDifficulty.displayName}最高紀錄：$bestScoreForDifficulty 分",
                            color = ParchmentCream,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "選擇挑戰難度",
                    color = ParchmentCream.copy(alpha = 0.78f),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // [自創特色 4] 三段難度選擇按鈕：切換後同步更新上方顯示的該難度獨立最高紀錄
                    DifficultyMode.entries.forEach { mode ->
                        val selected = mode == selectedDifficulty
                        Surface(
                            onClick = { onSelectDifficulty(mode) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) PresidentialGold else NavyDark.copy(alpha = 0.75f),
                            border = BorderStroke(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) ParchmentCream else NavyBorder
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = mode.displayName,
                                    color = if (selected) NavyDark else ParchmentCream,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 13.sp,
                                    maxLines = 1
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = when (mode) {
                                        DifficultyMode.TOUR -> "寬縫・道具多"
                                        DifficultyMode.CLASSIC -> "原汁原味"
                                        DifficultyMode.EXECUTIVE -> "高速強風"
                                    },
                                    color = if (selected) NavyDark.copy(alpha = 0.8f) else ParchmentCream.copy(alpha = 0.65f),
                                    fontSize = 10.sp,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                // [導覽 4] 開始飛行按鈕：由 TITLE 切換至 READY 準備起飛畫面
                Button(
                    onClick = onStartGame,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CrimsonRed,
                        contentColor = ParchmentCream
                    )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(26.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "開始飛行  PLAY",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.sp
                    )
                }
            }
        }

        // Bottom copyright-free notice
        Text(
            text = "100% Jetpack Compose Canvas 原創繪製 ＋ PCM 即時合成音效",
            color = ParchmentCream.copy(alpha = 0.8f),
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 4.dp)
        )
    }

    if (showFeaturesDialog) {
        FeaturesShowcaseDialog(onDismiss = { showFeaturesDialog = false })
    }
}

// [導覽 4] 四大自創特色展示彈窗：便於玩家與錄影展示快速瀏覽
@Composable
private fun FeaturesShowcaseDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NavyDark,
        titleContentColor = PresidentialGold,
        textContentColor = ParchmentCream,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = PresidentialGold)
                Spacer(modifier = Modifier.width(8.dp))
                Text("四大自創特色功能", fontWeight = FontWeight.ExtraBold)
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                FeatureItem(
                    icon = Icons.Rounded.Air,
                    tint = SkyCyan,
                    title = "1. 華府動態晝夜與季節氣流",
                    description = "每累積 5 分天空平滑切換「晨曦華府 → 白宮正午 → 國會夕陽 → 星夜華府」（白宮與國會大廈會點燈）；飛行途中有氣流預警，隨機產生上升／下沉／順風／逆風改變物理手感。"
                )
                FeatureItem(
                    icon = Icons.Rounded.Shield,
                    tint = PresidentialGold,
                    title = "2. 三大總統道具系統",
                    description = "憲法護盾可抵擋一次撞柱或觸地並彈回安全高度；冗長辯論慢動作可暫時減緩捲動速度；總統金印直接額外 +3 分。"
                )
                FeatureItem(
                    icon = Icons.Rounded.Bolt,
                    tint = Color(0xFFFFB74D),
                    title = "3. 精準穿心連擊 & 老鷹衝刺 (Dash)",
                    description = "穿過柱縫中央甜區觸發 Perfect 連擊加倍（最高 x4）；右下角「衝刺」集滿後可水平無敵高速突破兩根石柱。"
                )
                FeatureItem(
                    icon = Icons.Rounded.Star,
                    tint = Color(0xFFF0A8BD),
                    title = "4. 三段難度、獨立紀錄與總統勳章",
                    description = "支援「輕鬆觀光 / 經典致敬 / 總統挑戰」三種難度與分開計算的最佳紀錄，結束畫面依分數頒發銅／銀／金／白金勳章。"
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("我知道了", color = PresidentialGold, fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
private fun FeatureItem(
    icon: ImageVector,
    tint: Color,
    title: String,
    description: String
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = RoyalBlue.copy(alpha = 0.35f),
        border = BorderStroke(1.dp, NavyBorder.copy(alpha = 0.6f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier
                    .padding(top = 2.dp)
                    .size(20.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(text = title, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = tint)
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = description,
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    color = ParchmentCream.copy(alpha = 0.88f)
                )
            }
        }
    }
}

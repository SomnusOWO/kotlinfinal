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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Refresh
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kotlinfinal.flappybill.game.GameSnapshot
import com.kotlinfinal.flappybill.game.MedalTier
import com.kotlinfinal.flappybill.ui.theme.CrimsonRed
import com.kotlinfinal.flappybill.ui.theme.NavyBorder
import com.kotlinfinal.flappybill.ui.theme.NavyCard
import com.kotlinfinal.flappybill.ui.theme.NavyDark
import com.kotlinfinal.flappybill.ui.theme.ParchmentCream
import com.kotlinfinal.flappybill.ui.theme.PresidentialGold
import com.kotlinfinal.flappybill.ui.theme.RoyalBlue
import com.kotlinfinal.flappybill.ui.theme.SkyCyan

@Composable
fun GameOverScreen(
    snapshot: GameSnapshot,
    onPlayAgain: () -> Unit,
    onReturnToTitle: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .padding(horizontal = 20.dp, vertical = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = NavyCard,
            border = BorderStroke(2.dp, PresidentialGold),
            shadowElevation = 14.dp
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
                        text = snapshot.difficulty.displayName,
                        color = ParchmentCream,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "GROUNDED · 迫降廣場",
                    color = PresidentialGold,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Black,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(14.dp))

                // [導覽 4 & 特色 4] 結算卡片：顯示總統勳章、本次得分、該難度最佳紀錄與破紀錄 NEW BEST! 標籤
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = RoyalBlue.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, NavyBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            MedalBadge(medal = snapshot.medal)
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = snapshot.medal.displayName,
                                color = medalColor(snapshot.medal),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }

                        Column(horizontalAlignment = Alignment.End) {
                            if (snapshot.isNewBest) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = CrimsonRed
                                ) {
                                    Text(
                                        text = "NEW BEST!",
                                        color = PresidentialGold,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Black,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                            }
                            Text(
                                text = "本次得分",
                                color = ParchmentCream.copy(alpha = 0.72f),
                                fontSize = 12.sp
                            )
                            Text(
                                text = snapshot.score.toString(),
                                color = Color.White,
                                fontSize = 36.sp,
                                fontWeight = FontWeight.Black
                            )
                            Text(
                                text = "最佳紀錄：${snapshot.bestScore}",
                                color = PresidentialGold,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // [導覽 4] 本局四項統計數據：最高連擊、總統金印、老鷹衝刺次數、抵達時段
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatTile(
                        label = "最高連擊",
                        value = "x${maxOf(1, snapshot.stats.maxCombo)}",
                        modifier = Modifier.weight(1f)
                    )
                    StatTile(
                        label = "總統金印",
                        value = "${snapshot.stats.sealsCollected} 枚",
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatTile(
                        label = "老鷹衝刺",
                        value = "${snapshot.stats.dashesUsed} 次",
                        modifier = Modifier.weight(1f)
                    )
                    StatTile(
                        label = "抵達時段",
                        value = snapshot.stats.highestTimePhase.displayName,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))

                // [導覽 4] 再玩一次按鈕：呼叫 engine.restartRun() 重置本局狀態並回到起飛畫面
                Button(
                    onClick = onPlayAgain,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PresidentialGold,
                        contentColor = NavyDark
                    )
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(22.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "再玩一次  PLAY AGAIN",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Black
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedButton(
                    onClick = onReturnToTitle,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, NavyBorder)
                ) {
                    Icon(
                        Icons.Rounded.Home,
                        contentDescription = null,
                        tint = ParchmentCream,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "返回開始畫面",
                        color = ParchmentCream,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun MedalBadge(medal: MedalTier) {
    val color = medalColor(medal)
    Surface(
        modifier = Modifier.size(64.dp),
        shape = CircleShape,
        color = color.copy(alpha = 0.22f),
        border = BorderStroke(2.5.dp, color)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.Rounded.EmojiEvents,
                contentDescription = medal.displayName,
                tint = color,
                modifier = Modifier.size(34.dp)
            )
        }
    }
}

private fun medalColor(medal: MedalTier): Color = when (medal) {
    MedalTier.NONE -> Color(0xFF94A3B8)
    MedalTier.BRONZE -> Color(0xFFD98A4E)
    MedalTier.SILVER -> Color(0xFFE2E8F0)
    MedalTier.GOLD -> PresidentialGold
    MedalTier.PLATINUM -> SkyCyan
}

@Composable
private fun StatTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = NavyDark.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, NavyBorder.copy(alpha = 0.6f))
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                color = ParchmentCream.copy(alpha = 0.68f),
                fontSize = 11.sp
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                color = ParchmentCream,
                fontSize = 14.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1
            )
        }
    }
}

package com.finpop.app.feature.game

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

private val MenuBlue = Color(0xFF1D4ED8)
private val MenuInk = Color(0xFF0F172A)
private val MenuMuted = Color(0xFF475569)
private val MenuIce = Color(0xFFF6F8FA)
private val MenuBorder = Color(0xFFCBD5FA)
private val MenuRed = Color(0xFFB91C1C)

@Composable
internal fun GameMenuPopup(
    onClose: () -> Unit,
    onPause: (() -> Unit)?,
    onAbandon: (() -> Unit)?,
    onRefresh: (() -> Unit)?,
    onLogout: (() -> Unit)?,
    showLogout: Boolean,
) {
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        val ticketShape = RoundedCornerShape(9.dp)
        Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 24.dp), contentAlignment = Alignment.Center) {
            Column(
                Modifier.widthIn(max = 348.dp).fillMaxWidth()
                    .shadow(18.dp, ticketShape).clip(ticketShape).background(Color.White)
                    .verticalScroll(rememberScrollState()),
            ) {
                Row(
                    Modifier.fillMaxWidth().background(MenuBlue).padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("대결 메뉴", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                    IconButton(onClick = onClose, modifier = Modifier.size(40.dp).semantics { contentDescription = "메뉴 닫기" }) {
                        Box(Modifier.size(32.dp).background(Color.White, RoundedCornerShape(4.dp)), contentAlignment = Alignment.Center) {
                            Text("×", color = MenuInk, fontSize = 23.sp)
                        }
                    }
                }
                Box {
                    Column(
                        Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        val shape = RoundedCornerShape(4.dp)
                        Text(
                            "이어하려면 먼저 대결을 일시정지해 주세요. 퀴즈·황금열쇠 선택의 남은 시간이 보존됩니다. 앱만 닫으면 제한 시간은 계속 흐르며, 포기하면 보상 없이 종료됩니다.",
                            Modifier.fillMaxWidth().background(MenuIce, shape).border(1.dp, MenuBorder, shape).padding(12.dp),
                            color = MenuMuted, fontSize = 13.sp, lineHeight = 21.sp,
                        )
                        GameMenuAction("대결 일시정지", "⏸", Color(0xFFF0F3FF), onPause, Modifier.fillMaxWidth(), showArrow = true)
                        GameMenuAction("대결 포기", "⚑", Color.White, onAbandon, Modifier.fillMaxWidth(), danger = true, showArrow = true)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (showLogout) GameMenuAction("로그아웃", "↪", MenuIce, onLogout, Modifier.weight(1f))
                            GameMenuAction("상태 새로고침", "↻", MenuIce, onRefresh, Modifier.weight(1f))
                        }
                        Box(
                            Modifier.padding(top = 6.dp, bottom = 8.dp).fillMaxWidth()
                                .shadow(3.dp, shape).clip(shape).background(MenuBlue).border(2.dp, MenuInk, shape)
                                .clickable(role = Role.Button, onClick = onClose).heightIn(min = 50.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text("계속하기", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.fillMaxWidth().height(1.dp).background(MenuBorder))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Canvas(Modifier.size(28.dp, 16.dp)) {
                                    var x = 0f
                                    for (bar in listOf(2, 1, 3, 1, 2, 2, 1, 3)) {
                                        drawRect(MenuInk, topLeft = Offset(x, 0f), size = Size(bar.dp.toPx(), size.height))
                                        x += (bar + 1).dp.toPx()
                                    }
                                }
                                Text("*FIN-MENU-2026*", color = MenuInk, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                            Text("SEC: B // ROW: 04", color = MenuMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    Canvas(Modifier.matchParentSize()) {
                        val notchColor = Color(0xFF5A5E6B)
                        val y = 92.dp.toPx()
                        drawCircle(notchColor, 12.dp.toPx(), Offset(0f, y))
                        drawCircle(notchColor, 12.dp.toPx(), Offset(size.width, y))
                    }
                }
            }
        }
    }
}

@Composable
private fun GameMenuAction(
    label: String,
    symbol: String,
    background: Color,
    onClick: (() -> Unit)?,
    modifier: Modifier,
    danger: Boolean = false,
    showArrow: Boolean = false,
) {
    val shape = RoundedCornerShape(4.dp)
    val labelColor = when {
        onClick == null -> MenuMuted
        danger -> MenuRed
        else -> MenuInk
    }
    Row(
        modifier.heightIn(min = if (showArrow) 46.dp else 40.dp).clip(shape).background(background)
            .border(1.dp, if (danger) MenuRed.copy(alpha = 0.35f) else MenuBorder, shape)
            .clickable(enabled = onClick != null, role = Role.Button) { onClick?.invoke() }
            .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalArrangement = if (showArrow) Arrangement.Start else Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(symbol, color = if (danger) labelColor else MenuBlue, fontSize = 17.sp)
        Spacer(Modifier.width(7.dp))
        Text(label, color = labelColor, fontSize = if (showArrow) 15.sp else 12.sp, fontWeight = FontWeight.Bold)
        if (showArrow) {
            Spacer(Modifier.weight(1f))
            Text("›", color = labelColor, fontSize = 20.sp)
        }
    }
}

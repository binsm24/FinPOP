package com.finpop.app.feature.game

import com.finpop.app.ui.FinPopColors
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.finpop.app.R
import com.finpop.app.data.user.OwnedCharacter
import com.finpop.app.ui.component.MainAppBar

private val LobbyBlue = FinPopColors.Blue
private val LobbyInk = FinPopColors.Ink
private val LobbyMuted = FinPopColors.Muted
private val LobbyLine = FinPopColors.Line
private val LobbyCard = RoundedCornerShape(6.dp)

private data class LobbyCharacter(val id: String, val name: String, val passive: String, val description: String, val image: Int)

private val LobbyCharacters = listOf(
    LobbyCharacter("CHEESE", "치즈 팝콘", "골드 부스터", "일반 주사위 이동 시 레벨에 따른 골드를 추가로 받아요.", R.drawable.lobby_cheese),
    LobbyCharacter("CARAMEL", "카라멜 팝콘", "복리 스위트", "퀴즈 정답 시 레벨에 따른 골드를 추가로 받아요.", R.drawable.lobby_caramel),
    LobbyCharacter("ONION", "어니언 팝콘", "크런치 방어", "상대 영토에 방문할 때 지급한 골드의 일부를 돌려받아요.", R.drawable.lobby_onion),
)

internal fun playerCharacterPortrait(characterId: String): Int =
    LobbyCharacters.firstOrNull { it.id == characterId }?.image ?: R.drawable.lobby_cheese

@Composable
internal fun GameLobbyScreen(
    walletGold: Int,
    owned: List<OwnedCharacter>,
    onMenuClick: () -> Unit,
    onStart: (String) -> Unit,
) {
    var aiSelected by rememberSaveable { mutableStateOf(false) }
    var characterId by rememberSaveable { mutableStateOf<String?>(null) }
    val selected = LobbyCharacters.find { it.id == characterId && owned.any { entry -> entry.id == it.id } }

    Scaffold(
        containerColor = FinPopColors.Cream,
        topBar = {
            MainAppBar("Game Lobby", onMenuClick, titleSize = 30.sp, iconSize = 32.dp, fitTitleToWidth = true)
        },
        bottomBar = {
            Surface(color = FinPopColors.Cream, shadowElevation = 5.dp) {
                Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 10.dp)) {
                    Button(
                        onClick = { selected?.let { onStart(it.id) } },
                        enabled = aiSelected && selected != null,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        shape = LobbyCard,
                        colors = ButtonDefaults.buttonColors(containerColor = LobbyBlue),
                    ) {
                        Text(
                            if (aiSelected && selected != null) "게임 시작 (MATCH START)  →" else "모드와 캐릭터를 선택하세요",
                            fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center,
                        )
                    }
                    Text("방 생성 및 친구 초대 · 준비 중", Modifier.padding(top = 8.dp), color = LobbyMuted, fontSize = 14.sp)
                }
            }
        },
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding)
                .background(Brush.verticalGradient(0f to FinPopColors.Cream,
                    0.35f to FinPopColors.PaleBlue, 1f to FinPopColors.Sky))
                .verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(
                Modifier.fillMaxWidth().background(FinPopColors.PaleBlue, LobbyCard).border(1.dp, LobbyLine, LobbyCard).padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text("보유 골드", color = LobbyMuted, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Text("%,d G".format(walletGold), color = LobbyInk, fontSize = 27.sp, fontWeight = FontWeight.ExtraBold)
            }
            HorizontalDivider(color = LobbyLine)
            LobbyHeading("1", "대전 모드 선택")
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LobbyModeCard("실시간 PVP", "랭킹 배틀 (1v1)", null, false, Modifier.weight(1f))
                LobbyModeCard("연습 PVE", "AI 뱅커 대결", { aiSelected = true }, aiSelected, Modifier.weight(1f))
            }
            LobbyHeading("2", "출전 캐릭터 선택")
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LobbyCharacters.forEach { character ->
                    val chosen = selected == character
                    val available = owned.any { it.id == character.id }
                    Column(
                        Modifier.weight(1f).clip(LobbyCard).background(FinPopColors.Cream)
                            .border(if (chosen) 2.dp else 1.dp, if (chosen) LobbyBlue else LobbyLine, LobbyCard)
                            .clickable(enabled = available, role = Role.RadioButton) { characterId = character.id }
                            .padding(horizontal = 5.dp, vertical = 9.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Image(
                            painterResource(character.image), contentDescription = null,
                            modifier = Modifier.size(62.dp).clip(RoundedCornerShape(11.dp))
                                .border(2.dp, if (chosen) LobbyBlue else LobbyMuted, RoundedCornerShape(11.dp)).padding(4.dp),
                            contentScale = ContentScale.Fit,
                        )
                        Text(character.name, color = LobbyInk, fontSize = 16.sp, fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center)
                        Text(character.passive, color = if (chosen) LobbyBlue else LobbyMuted,
                            fontSize = 13.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center)
                        Text(
                            if (chosen) "✓ 선택됨" else if (available) "출전 선택" else "미보유",
                            Modifier.background(if (chosen) LobbyBlue else FinPopColors.PaleBlue, LobbyCard).padding(horizontal = 7.dp, vertical = 4.dp),
                            color = if (chosen) Color.White else LobbyMuted, fontSize = 13.sp,
                            fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
                        )
                    }
                }
            }
            Surface(shape = RoundedCornerShape(9.dp), color = FinPopColors.Cream, shadowElevation = 2.dp) {
                Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        selected?.let { "${it.name}  Lv.${owned.first { entry -> entry.id == it.id }.level}" } ?: "캐릭터를 선택해 주세요",
                        color = LobbyInk, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold,
                    )
                    HorizontalDivider(color = LobbyLine)
                    Text(
                        selected?.description ?: "출전할 캐릭터를 선택하면 고유 패시브가 표시됩니다.",
                        Modifier.fillMaxWidth().background(FinPopColors.PaleBlue, LobbyCard).padding(10.dp),
                        color = LobbyInk, fontSize = 16.sp, fontWeight = FontWeight.Medium,
                    )
                    if (selected != null) Text("레벨업 · 준비 중", color = LobbyMuted, fontSize = 14.sp)
                }
            }
        }
    }
}

@Composable
private fun LobbyHeading(number: String, title: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
        Text(number, Modifier.background(LobbyInk, RoundedCornerShape(2.dp)).padding(horizontal = 5.dp),
            color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        Text(title, color = LobbyInk, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
    }
}

@Composable
private fun LobbyModeCard(
    badge: String, title: String, onSelect: (() -> Unit)?,
    selected: Boolean, modifier: Modifier,
) {
    Column(
        modifier.clip(LobbyCard).background(FinPopColors.Cream)
            .border(1.dp, if (selected) LobbyBlue else LobbyLine, LobbyCard)
            .clickable(enabled = onSelect != null, role = Role.RadioButton) { onSelect?.invoke() }.padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(badge, Modifier.background(FinPopColors.LightBlue, LobbyCard).padding(4.dp), color = LobbyMuted, fontSize = 13.sp)
        Text(title, color = LobbyInk, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
        HorizontalDivider(color = LobbyLine)
        Text(if (selected) "✓ 선택됨" else if (onSelect != null) "선택하기" else "준비 중",
            color = if (onSelect != null) LobbyBlue else LobbyMuted, fontSize = 14.sp, fontWeight = FontWeight.Bold)
    }
}

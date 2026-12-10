package com.finpop.app.feature.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.finpop.app.data.lobby.LobbyCharacter
import com.finpop.app.R
import com.finpop.app.ui.FinPopColors
import com.finpop.app.ui.component.MainAppBar
import com.finpop.app.ui.component.TicketAction
import com.finpop.app.ui.component.TicketDialog
import com.finpop.app.ui.component.TicketMessage

private val Ink = FinPopColors.Ink
private val Muted = FinPopColors.Muted
private val Accent = FinPopColors.Blue
private val Line = FinPopColors.Line

internal fun playerCharacterPortrait(characterId: String): Int = when (characterId) {
    "CARAMEL" -> R.drawable.lobby_caramel
    "ONION" -> R.drawable.lobby_onion
    else -> R.drawable.lobby_cheese
}

@Composable
fun LobbyScreen(
    nickname: String,
    userLevel: Int,
    characters: List<LobbyCharacter>,
    selectedCharacterId: String,
    hasActiveGame: Boolean,
    loading: Boolean,
    errorMessage: String?,
    onSelectCharacter: (String) -> Unit,
    onStartGame: () -> Unit,
    onResumeGame: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    walletGold: Int? = null,
) {
    var confirmNewGame by remember { mutableStateOf(false) }
    val selected = characters.firstOrNull { it.id == selectedCharacterId }
    val canStart = !loading && errorMessage == null && selected?.unlocked == true

    Column(modifier.fillMaxSize().background(FinPopColors.Cream).safeDrawingPadding()) {
        MainAppBar("Game Lobby", onMenuClick = null, titleSize = 30.sp, iconSize = 32.dp, fitTitleToWidth = true)
        Column(
            Modifier.fillMaxSize()
                .background(Brush.verticalGradient(0f to FinPopColors.Cream, 0.35f to FinPopColors.PaleBlue, 1f to FinPopColors.Sky))
                .verticalScroll(rememberScrollState()).padding(16.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = FinPopColors.PaleBlue,
                border = BorderStroke(1.dp, Line),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(nickname, color = Ink, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                        if (walletGold != null) {
                            Text("보유 골드", color = Muted, fontSize = 15.sp)
                            Text("%,d G".format(walletGold), color = Ink, fontSize = 27.sp, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                    Text("Lv.$userLevel", color = Accent, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                }
            }

            SectionTitle("게임 모드")
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                ModeCard(title = "AI봇 대결", subtitle = "각 7턴 · 700G", selected = true, enabled = true, modifier = Modifier.weight(1f))
                ModeCard(title = "1대1 대결", subtitle = "준비 중", selected = false, enabled = false, modifier = Modifier.weight(1f))
            }

            SectionTitle("출전 캐릭터")
            when {
                loading -> Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(Modifier.size(28.dp), color = Accent)
                }
                errorMessage != null -> Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(errorMessage, color = Color(0xFFDC2626), fontSize = 13.sp)
                    TextButton(onClick = onRetry) { Text("다시 시도") }
                }
                else -> Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    characters.chunked(3).forEach { group ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            group.forEach { character ->
                                CharacterCard(
                                    character = character,
                                    selected = character.id == selectedCharacterId,
                                    onClick = { if (character.unlocked) onSelectCharacter(character.id) },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            repeat(3 - group.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                    selected?.let {
                        Text(it.abilityDescription, Modifier.fillMaxWidth()
                            .background(FinPopColors.PaleBlue, RoundedCornerShape(8.dp)).padding(12.dp),
                            color = Ink, fontSize = 16.sp, lineHeight = 22.sp)
                    }
                }
            }

            Spacer(Modifier.height(28.dp))
            if (hasActiveGame) {
                Text("진행 중인 대결이 있어요.", color = Muted, fontSize = 13.sp)
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = onResumeGame,
                    enabled = !loading && errorMessage == null,
                    colors = ButtonDefaults.buttonColors(containerColor = Accent),
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                ) { Text("이어하기", fontSize = 16.sp, fontWeight = FontWeight.SemiBold) }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { confirmNewGame = true },
                    enabled = canStart,
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                ) { Text("새 게임 시작", color = Ink, fontSize = 15.sp) }
            } else {
                Button(
                    onClick = onStartGame,
                    enabled = canStart,
                    colors = ButtonDefaults.buttonColors(containerColor = Accent),
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                ) { Text("게임 시작", fontSize = 16.sp, fontWeight = FontWeight.SemiBold) }
            }
        }
    }

    if (confirmNewGame) {
        TicketDialog("새 게임 시작", onClose = { confirmNewGame = false }, dismissOnClickOutside = true) {
            TicketMessage("진행 중인 대결을 포기하고 새로 시작할까요?\n포기한 대결은 포인트와 완료 횟수에 반영되지 않아요.")
            TicketAction("포기하고 시작", primary = true, onClick = {
                confirmNewGame = false
                onStartGame()
            })
            TicketAction("취소", onClick = { confirmNewGame = false })
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Spacer(Modifier.height(24.dp))
    Text(text, color = Ink, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
    Spacer(Modifier.height(10.dp))
}

@Composable
private fun ModeCard(title: String, subtitle: String, selected: Boolean, enabled: Boolean, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (selected) FinPopColors.LightBlue else FinPopColors.Cream,
        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) Accent else Line),
        modifier = modifier.alpha(if (enabled) 1f else 0.5f),
    ) {
        Column(Modifier.padding(14.dp)) {
            Text(title, color = Ink, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(4.dp))
            Text(subtitle, color = Muted, fontSize = 12.sp)
        }
    }
}

@Composable
private fun CharacterCard(character: LobbyCharacter, selected: Boolean, onClick: () -> Unit, modifier: Modifier) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = FinPopColors.Cream,
        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) Accent else Line),
        modifier = modifier
            .alpha(if (character.unlocked) 1f else 0.5f)
            .clickable(enabled = character.unlocked, onClick = onClick),
    ) {
        Column(Modifier.padding(horizontal = 5.dp, vertical = 9.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Image(painterResource(playerCharacterPortrait(character.id)), contentDescription = null,
                modifier = Modifier.size(60.dp))
            Text(character.name, color = Ink, fontSize = 16.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            Text(character.abilityName, color = Accent, fontSize = 13.sp, textAlign = TextAlign.Center)
            Text(
                when {
                    !character.unlocked -> "Lv.${character.unlockUserLevel} 해금"
                    selected -> "선택됨"
                    else -> "Lv.${character.characterLevel}"
                },
                color = if (selected) Accent else Muted,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun LobbyScreenPreview() {
    LobbyScreen(
        nickname = "팝콘초보",
        userLevel = 1,
        characters = listOf(
            LobbyCharacter("CHEESE", "치즈 팝콘", "골든 팝", "일반 주사위 이동 시 30~50G 획득.", 1, 1),
            LobbyCharacter("CARAMEL", "카라멜 팝콘", "달콤한 정답", "퀴즈 정답 판정 후 30~50G 획득.", 2, null),
        ),
        selectedCharacterId = "CHEESE",
        hasActiveGame = true,
        loading = false,
        errorMessage = null,
        onSelectCharacter = {},
        onStartGame = {},
        onResumeGame = {},
        onRetry = {},
    )
}

package com.finpop.app.feature.game

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.finpop.app.data.game.remote.ServerInitiativeResult

/** 서버 선공 결과를 표시합니다. 굴림 연출의 숫자는 게임 판정에 사용하지 않습니다. */
@Composable
internal fun GameInitiativePopup(result: ServerInitiativeResult?, seconds: Int, enabled: Boolean, onStart: () -> Unit) {
    val progress = if (result == null) initiativeProgress() else 0f
    val rolling = result == null
    val finalRoll = result?.rolls?.lastOrNull()
    val preview = (progress * 6).toInt().coerceIn(0, 5) + 1
    AlertDialog(onDismissRequest = {},
        containerColor = Color(0xFFF8FAFC),
        title = { Text(if (rolling) "선공을 정하고 있어요" else if (result?.firstPlayerId == "P1") "내가 먼저 시작해요!" else "AI가 먼저 시작해요!", fontWeight = FontWeight.Bold) },
        text = { Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                InitiativeDice("나", finalRoll?.playerDice ?: preview, Color(0xFF1D4ED8), if (rolling) progress * 360 else 0f)
                InitiativeDice("AI", finalRoll?.aiDice ?: (preview % 6 + 1), Color(0xFFFF4D35), if (rolling) -progress * 360 else 0f)
            }
            if (rolling) {
                Text("주사위를 굴려 선공을 정하고 있어요.")
                LinearProgressIndicator(Modifier.fillMaxWidth())
            } else {
                Text("높은 숫자가 나온 쪽부터 시작합니다.")
                if (result.rolls.size > 1) Text("동률로 "+(result.rolls.size-1)+"회 다시 굴렸습니다.")
                Text(if (seconds > 0) seconds.toString()+"초 후 자동으로 시작합니다." else "게임을 시작하고 있습니다.")
            }
        } },
        confirmButton = { if (!rolling) Button(enabled = enabled, onClick = onStart) { Text("게임 시작") } })
}

@Composable
private fun InitiativeDice(label: String, value: Int, color: Color, rotation: Float) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(label, color = color, fontWeight = FontWeight.Bold)
        Canvas(Modifier.size(68.dp).rotate(rotation).background(Color.White, RoundedCornerShape(6.dp))
            .border(2.dp, Color(0xFF0F172A), RoundedCornerShape(6.dp))) {
            val dots = when (value) {
                1 -> listOf(1 to 1)
                2 -> listOf(0 to 0, 2 to 2)
                3 -> listOf(0 to 0, 1 to 1, 2 to 2)
                4 -> listOf(0 to 0, 2 to 0, 0 to 2, 2 to 2)
                5 -> listOf(0 to 0, 2 to 0, 1 to 1, 0 to 2, 2 to 2)
                else -> listOf(0 to 0, 2 to 0, 0 to 1, 2 to 1, 0 to 2, 2 to 2)
            }
            dots.forEach { (x,y) -> drawCircle(color, size.width * 0.075f, Offset(size.width*(0.25f+x*0.25f),size.height*(0.25f+y*0.25f))) }
        }
        Text(value.toString(), color = color, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun initiativeProgress(): Float {
    val transition = rememberInfiniteTransition(label = "선공 주사위")
    val progress by transition.animateFloat(0f, 1f, infiniteRepeatable(tween(700, easing = LinearEasing)), label = "굴림 연출")
    return progress
}

@androidx.compose.ui.tooling.preview.Preview(name = "선공 안내 · 내 선공", showBackground = true)
@Composable
private fun PlayerInitiativePreview() {
    MaterialTheme {
        GameInitiativePopup(ServerInitiativeResult("preview", "preview", listOf(com.finpop.app.data.game.remote.ServerInitiativeRoll(6, 2)), "P1"),5,true,{})
    }
}

@androidx.compose.ui.tooling.preview.Preview(name = "선공 안내 · AI 선공", showBackground = true)
@Composable
private fun AiInitiativePreview() {
    MaterialTheme {
        GameInitiativePopup(ServerInitiativeResult("preview", "preview", listOf(com.finpop.app.data.game.remote.ServerInitiativeRoll(3, 3),com.finpop.app.data.game.remote.ServerInitiativeRoll(2, 6)), "P2"),5,true,{})
    }
}

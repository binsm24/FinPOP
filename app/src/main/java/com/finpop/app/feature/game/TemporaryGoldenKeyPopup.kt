package com.finpop.app.feature.game

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/** 팀원 팝업이 준비될 때까지 서버 이벤트를 확인하는 임시 화면입니다. */
@Composable
fun TemporaryGoldenKeyPopup(state: GameGoldenKeyUiState, actions: GameGoldenKeyActions) {
    val pending = state.pending
    val result = state.result
    val eventType = pending?.eventType ?: result?.eventType
    val actor = pending?.playerId ?: result?.playerId
    val title = when (eventType) {
        "STEAL_TILE" -> "상대 칸 빼앗기"
        "RETURN_TILE" -> "내 칸 반납"
        "GAIN_200" -> "200G 받기"
        "GAIN_300" -> "300G 받기"
        "MOVE_ISLAND" -> "무인도로 이동"
        "MOVE_START" -> "출발로 이동"
        else -> "황금열쇠"
    }
    AlertDialog(
        onDismissRequest = {},
        title = { Text("황금열쇠 · $title") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("${if (actor == "P2") "AI" else "나"}의 이벤트")
                Text("팀원 팝업 연결 전 임시 확인 화면입니다.")
                if (pending != null) {
                    Text("남은 시간: ${state.secondsRemaining ?: 0}초")
                    Text(if (actor == "P2") "AI가 대상 칸을 선택하고 있습니다." else "대상 칸을 선택하세요. 시간이 끝나면 서버가 자동 처리합니다.")
                    state.candidates.forEach { candidate ->
                        OutlinedButton(
                            onClick = { actions.chooseServerTile(candidate.serverTileId) },
                            enabled = state.canSelect,
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text("보드 ${candidate.boardTileId}번 칸 · ${candidate.price}G") }
                    }
                    if (state.secondsRemaining == 0) Text("서버 처리 결과를 기다리고 있습니다.")
                } else if (result != null) {
                    if (result.selectionMode == "NO_TARGET") Text("대상 칸이 없어 변경 없이 종료됐습니다.")
                    else when (result.eventType) {
                        "STEAL_TILE" -> Text("보드 ${result.targetTileId?.let(::toBoardTileId)}번 칸을 가져왔습니다.")
                        "RETURN_TILE" -> Text("보드 ${result.targetTileId?.let(::toBoardTileId)}번 칸을 반납했습니다.")
                        "MOVE_ISLAND" -> Text("무인도로 이동했습니다.")
                        "MOVE_START" -> Text("출발로 이동했습니다.")
                    }
                    if (result.amount != 0) Text("서버 반영 금액: ${result.amount}G")
                    Text("확인을 누르면 차례 진행을 이어갑니다.")
                }
                if (state.busy) LinearProgressIndicator(Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            if (pending == null && result != null) {
                TextButton(enabled = state.canConfirm, onClick = actions.confirmResult) { Text("확인") }
            }
        },
    )
}

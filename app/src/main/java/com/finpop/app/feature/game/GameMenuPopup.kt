package com.finpop.app.feature.game

import androidx.compose.runtime.Composable
import com.finpop.app.ui.component.TicketAction
import com.finpop.app.ui.component.TicketDialog
import com.finpop.app.ui.component.TicketMessage

@Composable
internal fun GameMenuPopup(
    onClose: () -> Unit,
    onPause: (() -> Unit)?,
    onAbandon: (() -> Unit)?,
    onRefresh: (() -> Unit)?,
    onLogout: (() -> Unit)?,
    showLogout: Boolean,
) {
    TicketDialog("대결 메뉴", onClose) {
        TicketMessage("이어서 하려면 대결을 일시정지해 주세요. 퀴즈·황금열쇠 선택의 남은 시간이 보존됩니다. 앱만 닫으면 제한 시간은 계속 흐릅니다.")
        TicketAction("대결 일시정지", { onPause?.invoke() }, enabled = onPause != null, symbol = "⏸")
        TicketAction("대결 포기", { onAbandon?.invoke() }, enabled = onAbandon != null, danger = true, symbol = "⚑")
        if (showLogout) TicketAction("로그아웃", { onLogout?.invoke() }, enabled = onLogout != null, symbol = "↪")
        TicketAction("상태 새로고침", { onRefresh?.invoke() }, enabled = onRefresh != null, symbol = "↻")
        TicketAction("계속하기", onClose, primary = true)
    }
}

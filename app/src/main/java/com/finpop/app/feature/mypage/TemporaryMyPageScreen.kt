package com.finpop.app.feature.mypage

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.finpop.app.data.user.UserProfile
import com.finpop.app.data.user.UserRepository
import com.finpop.app.data.character.characterProgress
import com.finpop.app.ui.FinPopColors as C
import com.finpop.app.ui.component.MainAppBar
import com.finpop.app.ui.component.MainBottomNavigationBar
import com.finpop.app.ui.component.MainTab
import kotlinx.coroutines.CancellationException

/** 관리방 연동 확인을 위한 임시 화면입니다. 미구현 통계와 광고는 예시 값으로 표시하지 않습니다. */
@Composable
fun TemporaryMyPageRoute(
    reloadKey: Int = 0,
    onOpenCharacterManagement: () -> Unit,
    onTabSelected: (MainTab) -> Unit,
    onMessage: (String) -> Unit,
) {
    var profile by remember { mutableStateOf<UserProfile?>(null) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var retry by remember { mutableIntStateOf(0) }
    LaunchedEffect(reloadKey, retry) {
        loading = true
        error = null
        try { profile = UserRepository.getMyProfile() }
        catch (e: CancellationException) { throw e }
        catch (_: Exception) { error = "계정 정보를 불러오지 못했습니다." }
        finally { loading = false }
    }
    Scaffold(
        modifier = Modifier.safeDrawingPadding(), containerColor = C.PaleBlue,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = { MainAppBar("My Page", onMenuClick = { onMessage("설정 메뉴는 연결 준비 중입니다.") }) },
        bottomBar = { MainBottomNavigationBar(MainTab.MyPage, onTabSelected) },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text("캐릭터 관리 연결 확인용 임시 마이페이지", fontSize = 12.sp, color = C.Muted)
            if (loading) LinearProgressIndicator(Modifier.fillMaxWidth())
            if (error != null) {
                Text(error.orEmpty(), color = MaterialTheme.colorScheme.error)
                Button({ retry++ }, enabled = !loading) { Text("다시 시도") }
            }
            profile?.let { me ->
                MyPageCard {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        Box(Modifier.size(64.dp).background(C.LightBlue, RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) {
                            Text("♙", fontSize = 36.sp, color = C.Blue)
                        }
                        Column(Modifier.weight(1f)) {
                            Text(me.nickname, color = C.Ink, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                            Text("Lv.${me.userLevel}  ·  금융 지식 성장 중", color = C.Blue)
                        }
                    }
                }
                MyPageCard {
                    Text("나의 계정 정보", fontWeight = FontWeight.Bold, color = C.Ink, fontSize = 19.sp)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        AccountValue("누적 포인트", "${me.totalPoints} P")
                        AccountValue("보유 골드", "%,d G".format(me.walletGold))
                    }
                    Text("게임 승리 수·퀴즈 정답률 통계는 연결 준비 중입니다.", color = C.Muted, fontSize = 12.sp)
                }
                val progress = characterProgress(me.totalPoints, me.userLevel)
                MyPageCard {
                    Text("다음 레벨: Lv.${me.userLevel + 1}", fontWeight = FontWeight.Bold, color = C.Ink)
                    LinearProgressIndicator(progress = { progress.fraction }, modifier = Modifier.fillMaxWidth())
                    Text("${progress.remaining} P 남음 · ${(progress.fraction * 100).toInt()}%", color = C.Blue)
                }
            }
            MyPageCard {
                MenuRow("♙", "캐릭터 관리", "보유 캐릭터 선택과 능력 강화", onOpenCharacterManagement)
                HorizontalDivider(color = C.Line)
                MenuRow("▣", "퀴즈 카드 보관함", "연결 준비 중") { onMessage("보관함 화면은 연결 준비 중입니다.") }
                HorizontalDivider(color = C.Line)
                MenuRow("▤", "금융 뉴스", "경제 뉴스와 시장 지표 확인") { onTabSelected(MainTab.News) }
                HorizontalDivider(color = C.Line)
                MenuRow("?", "신뢰센터 & 고객 문의", "연결 준비 중") { onMessage("고객 문의 화면은 준비 중입니다.") }
            }
            Text("광고·프로필 편집·마이페이지 로그아웃은 이 임시 화면에 연결하지 않았습니다.", color = C.Muted, fontSize = 12.sp)
            TextButton({ retry++ }, enabled = !loading) { Text("계정 정보 새로고침") }
        }
    }
}

@Composable
private fun MyPageCard(content: @Composable ColumnScope.() -> Unit) {
    Surface(shape = RoundedCornerShape(12.dp), color = Color.White) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp), content = content)
    }
}

@Composable
private fun AccountValue(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, color = C.Muted)
        Text(value, color = C.Blue, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
    }
}

@Composable
private fun MenuRow(icon: String, title: String, subtitle: String, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick).padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.size(40.dp).background(C.LightBlue, RoundedCornerShape(7.dp)), contentAlignment = Alignment.Center) {
            Text(icon, color = C.Blue, fontSize = 24.sp)
        }
        Column(Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = C.Ink)
            Text(subtitle, fontSize = 12.sp, color = C.Muted)
        }
        Text("›", color = C.Muted, fontSize = 25.sp)
    }
}

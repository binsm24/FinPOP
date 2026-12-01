package com.finpop.app.navigation

import androidx.activity.compose.BackHandler

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.finpop.app.data.auth.AuthRepository
import com.finpop.app.data.user.UserRepository
import com.finpop.app.feature.auth.LoginAction
import com.finpop.app.feature.auth.LoginScreen
import com.finpop.app.feature.game.MainGameBoardScreen
import com.finpop.app.feature.game.GameBoardUiState
import com.finpop.app.feature.game.GameBoardPlayerId
import com.finpop.app.feature.game.PawnHopMillis
import com.finpop.app.feature.game.TilePurchaseUiEvent
import com.finpop.app.feature.game.TurnOrderPopup
import com.finpop.app.feature.game.gameBoardDestination
import com.finpop.app.feature.game.quizTile
import com.finpop.app.feature.quiz.AiQuizResultPopup
import com.finpop.app.feature.quiz.GoldenKeyBonus
import com.finpop.app.feature.quiz.SpecialTileEvent
import com.finpop.app.feature.quiz.SpecialTilePopup
import com.finpop.app.feature.quiz.TerritorySeizurePopup
import com.finpop.app.feature.quiz.TileQuizPopup
import com.finpop.app.feature.quiz.specialTileEvent
import com.finpop.app.feature.splash.SplashScreen
import kotlinx.coroutines.launch
import kotlinx.coroutines.CancellationException
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import kotlinx.coroutines.delay
import kotlin.random.Random
import com.finpop.app.ui.component.MainTab

/** App navigation and local board gameplay. */
@Composable
fun Navigation(
    onMessage: (String) -> Unit,
    splashSession: Int = 0,
    // Temporary guest-game fallback until the team quiz resolver is wired in.
    resolveAiQuiz: (tileId: Int) -> Boolean = { Random.nextBoolean() },
) {
    val navController = rememberNavController()
    var shownSplashSession by remember { mutableIntStateOf(0) }

    NavHost(
        navController = navController,
        startDestination = "splash",
        enterTransition = { fadeIn(tween(350)) },
        exitTransition = { fadeOut(tween(350)) },
    ) {
        composable("splash") { entry ->
            var hasSession by remember { mutableStateOf<Boolean?>(null) }
            var splashFinished by remember { mutableStateOf(false) }
            LaunchedEffect(entry) {
                hasSession = try { AuthRepository.hasSession() }
                catch (cancelled: CancellationException) { throw cancelled }
                catch (_: Exception) { false }
            }
            LaunchedEffect(splashFinished, hasSession) {
                if (splashFinished && hasSession != null && navController.currentBackStackEntry == entry) {
                    navController.navigate(if (hasSession == true) "game-board" else "login") {
                        popUpTo("splash") { inclusive = true }
                        launchSingleTop = true
                    }
                }
            }
            SplashScreen(onEnter = { splashFinished = true })
        }
        composable("login") {
            // 로그인 진행 상태 (로딩 중인 버튼, 에러 메시지)
            val context = LocalContext.current
            val scope = rememberCoroutineScope()
            var loadingAction by remember { mutableStateOf<LoginAction?>(null) }
            var errorMessage by remember { mutableStateOf<String?>(null) }

            LoginScreen(
                onGoogleLogin = {
                    scope.launch {
                        loadingAction = LoginAction.Google
                        errorMessage = null
                        try {
                            AuthRepository.signInWithGoogle(context)
                            val me = UserRepository.getMyProfile()
                            onMessage("${me.nickname}님 환영해요! (Lv.${me.userLevel})")
                            navController.navigate("game-board") { popUpTo("login") { inclusive = true }; launchSingleTop = true }
                        } catch (e: GetCredentialCancellationException) {
                            // 사용자가 계정 선택 창을 닫음 → 아무것도 안 함
                        } catch (e: Exception) {
                            errorMessage = "로그인에 실패했어요: ${e.message}"
                        } finally {
                            loadingAction = null
                        }
                    }
                },
                onGuestLogin = {
                    scope.launch {
                        loadingAction = LoginAction.Guest
                        errorMessage = null
                        try {
                            AuthRepository.signInAsGuest()
                            onMessage("게스트로 시작합니다")
                            navController.navigate("game-board") { popUpTo("login") { inclusive = true }; launchSingleTop = true }
                        } catch (e: Exception) {
                            errorMessage = "게스트 입장에 실패했어요: ${e.message}"
                        } finally {
                            loadingAction = null
                        }
                    }
                },
                onTermsClick = { onMessage("이용약관 화면 연결 예정") },
                onPrivacyClick = { onMessage("개인정보 처리방침 화면 연결 예정") },
                loadingAction = loadingAction,
                errorMessage = errorMessage,
            )
        }
        composable("game-board") {
            val context = LocalContext.current
            val scope = rememberCoroutineScope()
            var showLogoutDialog by remember { mutableStateOf(false) }
            var signingOut by remember { mutableStateOf(false) }
            var logoutError by remember { mutableStateOf<String?>(null) }
            GameBoardDestination(onMessage, resolveAiQuiz, onLogoutRequest = {
                logoutError = null
                showLogoutDialog = true
            })
            if (showLogoutDialog) {
                AlertDialog(
                    onDismissRequest = { if (!signingOut) showLogoutDialog = false },
                    title = { Text("로그아웃") },
                    text = { Text(logoutError ?: "로그아웃할까요?\n게스트 계정은 로그아웃 후 다시 접근하지 못할 수 있습니다.") },
                    confirmButton = {
                        TextButton(enabled = !signingOut, onClick = {
                            signingOut = true
                            logoutError = null
                            scope.launch {
                                try {
                                    AuthRepository.signOut(context)
                                    showLogoutDialog = false
                                    navController.navigate("login") {
                                        popUpTo(navController.graph.id) { inclusive = true }
                                        launchSingleTop = true
                                    }
                                    onMessage("로그아웃했어요")
                                } catch (cancelled: CancellationException) { throw cancelled }
                                catch (_: Exception) { logoutError = "로그아웃에 실패했습니다. 다시 시도해 주세요." }
                                finally { signingOut = false }
                            }
                        }) { Text(if (signingOut) "로그아웃 중…" else "로그아웃") }
                    },
                    dismissButton = {
                        TextButton(enabled = !signingOut, onClick = { showLogoutDialog = false }) { Text("취소") }
                    },
                )
            }
        }
    }

    LaunchedEffect(splashSession) {
        if (shownSplashSession != splashSession) {
            shownSplashSession = splashSession
            navController.navigate("splash") {
                popUpTo(navController.graph.id) { inclusive = true }
            }
        }
    }
}

@Composable
private fun GameBoardDestination(
    onMessage: (String) -> Unit,
    resolveAiQuiz: (tileId: Int) -> Boolean,
    onLogoutRequest: () -> Unit,
) {
    BackHandler { /* Keep the current game open on system back. */ }
    var boardState by remember { mutableStateOf(GameBoardUiState()) }
    var diceValue by rememberSaveable { mutableIntStateOf(4) }
    var isRolling by remember { mutableStateOf(false) }
    var movingPlayerId by remember { mutableStateOf<GameBoardPlayerId?>(null) }
    var dicePlayerId by rememberSaveable { mutableStateOf(GameBoardPlayerId.P1) }
    var activeQuizTileId by remember { mutableStateOf<Int?>(null) }
    var quizCollapsed by remember { mutableStateOf(false) }
    var aiQuizCorrect by remember { mutableStateOf<Boolean?>(null) }
    var specialEvent by remember { mutableStateOf<SpecialTileEvent?>(null) }
    var islandRestPending by remember { mutableStateOf(false) }
    var choosingFirstTurn by remember { mutableStateOf(true) }
    val activeTile = activeQuizTileId?.let(::quizTile)
    val aiTile = aiQuizCorrect?.let { quizTile(boardState.aiPosition) }
    val hasPopup = choosingFirstTurn || activeTile != null || aiTile != null || specialEvent != null

    fun finishAiTurn() {
        aiQuizCorrect = null
        boardState = boardState.copy(currentPlayerId = GameBoardPlayerId.P1)
    }

    fun confirmAiQuiz() {
        val tile = quizTile(boardState.aiPosition)
        if (aiQuizCorrect == true && tile != null && boardState.aiGold >= tile.price &&
            tile.id !in boardState.playerOwnedTiles && tile.id !in boardState.aiOwnedTiles
        ) {
            boardState = boardState.copy(aiGold = boardState.aiGold - tile.price)
                .withPurchase(TilePurchaseUiEvent(
                    "ai-turn-${boardState.aiTurnsRemaining}", tile.id, GameBoardPlayerId.P2,
                ))
        }
        finishAiTurn()
    }

    fun finishPlayerTurn() {
        activeQuizTileId = null
        specialEvent = null
        quizCollapsed = false
        if (boardState.aiTurnsRemaining > 0) {
            boardState = boardState.copy(currentPlayerId = GameBoardPlayerId.P2)
            dicePlayerId = GameBoardPlayerId.P2
            isRolling = true
        }
    }

    LaunchedEffect(islandRestPending, boardState.currentPlayerId, hasPopup, isRolling) {
        if (islandRestPending && boardState.isPlayerTurn && !hasPopup && !isRolling) {
            delay(1100)
            islandRestPending = false
            if (boardState.playerTurnsRemaining > 0) {
                boardState = boardState.copy(playerTurnsRemaining = boardState.playerTurnsRemaining - 1)
                finishPlayerTurn()
            }
        }
    }

    LaunchedEffect(isRolling, dicePlayerId) {
        if (!isRolling) return@LaunchedEffect
        val roller = dicePlayerId
        val playerRolling = roller == GameBoardPlayerId.P1
        delay(900)
        val roll = Random.nextInt(1, 7)
        diceValue = roll
        movingPlayerId = roller
        repeat(roll) {
            boardState = if (playerRolling) {
                boardState.copy(playerPosition = gameBoardDestination(boardState.playerPosition, 1))
            } else {
                boardState.copy(aiPosition = gameBoardDestination(boardState.aiPosition, 1))
            }
            delay(PawnHopMillis.toLong() + 55)
        }
        delay(180)
        movingPlayerId = null
        isRolling = false
        if (playerRolling) {
            val destination = boardState.playerPosition
            boardState = boardState.copy(
                playerTurnsRemaining = boardState.playerTurnsRemaining - 1,
            )
            activeQuizTileId = quizTile(destination)?.id
            specialEvent = specialTileEvent(destination)
            if (specialEvent == SpecialTileEvent.Island) islandRestPending = true
            if (activeQuizTileId == null && specialEvent == null) finishPlayerTurn()
        } else {
            val destination = boardState.aiPosition
            val toll = if (destination in boardState.playerOwnedTiles) {
                quizTile(destination)?.toll ?: 0
            } else 0
            val paid = toll.coerceAtMost(boardState.aiGold)
            boardState = boardState.copy(
                aiTurnsRemaining = boardState.aiTurnsRemaining - 1,
                aiGold = boardState.aiGold - paid,
                playerGold = boardState.playerGold + paid,
            )
            if (quizTile(destination) == null) finishAiTurn()
            else aiQuizCorrect = resolveAiQuiz(destination)
        }
    }
    MainGameBoardScreen(
        state = boardState.copy(
            diceValue = diceValue, isRolling = isRolling && movingPlayerId == null, dicePlayerId = dicePlayerId,
            movingPlayerId = movingPlayerId,
            canRollDice = !hasPopup && !isRolling && !islandRestPending && boardState.canRollDice,
            isPlayerResting = islandRestPending && boardState.isPlayerTurn && !hasPopup,
        ),
        onPurchaseAnimationFinished = { eventId ->
            boardState = boardState.purchaseAnimationFinished(eventId)
        },
        onMenuClick = { if (!hasPopup) onLogoutRequest() },
        onTabSelected = { tab ->
            if (!hasPopup && tab != MainTab.Board) onMessage("${tab.label} 화면 연결 예정")
        },
        onRollDice = { playerId ->
            if (!isRolling && !hasPopup && !islandRestPending && boardState.isPlayerTurn &&
                boardState.playerTurnsRemaining > 0 && playerId == GameBoardPlayerId.P1
            ) {
                dicePlayerId = playerId
                isRolling = true
            }
        },
        onTileClick = { onMessage("보드 칸 상세 화면 연결 예정") },
        blurBoard = hasPopup && !quizCollapsed,
        overlay = if (choosingFirstTurn) {
            {
                TurnOrderPopup { firstPlayer ->
                    if (choosingFirstTurn) {
                        choosingFirstTurn = false
                        boardState = boardState.copy(currentPlayerId = firstPlayer)
                        dicePlayerId = firstPlayer
                        isRolling = firstPlayer == GameBoardPlayerId.P2
                    }
                }
            }
        } else activeTile?.let { tile ->
            {
                val available = tile.id !in boardState.playerOwnedTiles && tile.id !in boardState.aiOwnedTiles
                TileQuizPopup(
                    tile = tile,
                    gold = boardState.playerGold,
                    canAcquire = available,
                    collapsed = quizCollapsed,
                    onToggleCollapsed = { quizCollapsed = !quizCollapsed },
                    onAcquire = {
                        if (activeQuizTileId == tile.id && available && boardState.playerGold >= tile.price) {
                            boardState = boardState.copy(playerGold = boardState.playerGold - tile.price)
                                .withPurchase(TilePurchaseUiEvent(
                                    "player-turn-${boardState.playerTurnsRemaining}", tile.id, GameBoardPlayerId.P1,
                                ))
                            finishPlayerTurn()
                        }
                    },
                    onFinish = ::finishPlayerTurn,
                )
            }
        } ?: aiTile?.let { tile ->
            { AiQuizResultPopup(tile, aiQuizCorrect == true, onConfirm = ::confirmAiQuiz) }
        } ?: specialEvent?.let { event ->
            {
                if (event == SpecialTileEvent.TerritorySeizure) {
                    TerritorySeizurePopup(
                        territories = boardState.aiOwnedTiles.sorted().mapNotNull(::quizTile),
                        onSeize = { tileId ->
                            if (specialEvent == event && tileId in boardState.aiOwnedTiles) {
                                boardState = boardState.withPurchase(TilePurchaseUiEvent(
                                    "seizure-turn-${boardState.playerTurnsRemaining}", tileId, GameBoardPlayerId.P1,
                                ))
                                finishPlayerTurn()
                            }
                        },
                        onClose = { if (specialEvent == event) finishPlayerTurn() },
                    )
                } else {
                    SpecialTilePopup(
                        event = event,
                        onConfirm = {
                            if (specialEvent == event) {
                                if (event == SpecialTileEvent.GoldenKey) {
                                    boardState = boardState.copy(playerGold = boardState.playerGold + GoldenKeyBonus)
                                }
                                finishPlayerTurn()
                            }
                        },
                        onClose = { if (specialEvent == event) finishPlayerTurn() },
                    )
                }
            }
        },
    )
}

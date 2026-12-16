package com.finpop.app.feature.news

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.browser.customtabs.CustomTabColorSchemeParams
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.finpop.app.data.news.MarketIndicator
import com.finpop.app.data.news.NewsArticle
import com.finpop.app.data.news.NewsCategory
import com.finpop.app.ui.FinPopColors
import com.finpop.app.ui.component.MainAppBar
import com.finpop.app.ui.component.MainChromeIcon
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val Ink = FinPopColors.Ink
private val Muted = FinPopColors.Muted
private val Line = FinPopColors.Line
private val Up = Color(0xFFD32F2F)   // 국내 관례: 상승 빨강
private val Down = FinPopColors.Blue // 하락 파랑
private val Lemon = Color(0xFFFFED75)
private val Seoul: ZoneId = ZoneId.of("Asia/Seoul")

/** ViewModel 을 연결하는 진입점. Navigation 에서는 이것만 호출한다. */
@Composable
fun NewsRoute(
    bottomBar: @Composable () -> Unit = {},
    viewModel: NewsViewModel = viewModel(factory = NewsViewModel.Factory),
) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current
    NewsScreen(
        state = state,
        onCategorySelected = viewModel::selectCategory,
        onQueryChange = viewModel::onQueryChange,
        onSearch = viewModel::search,
        onClearSearch = viewModel::clearSearch,
        onLoadMore = viewModel::loadMore,
        onRefresh = viewModel::refresh,
        onRetryNews = viewModel::retryNews,
        onRetryMarket = viewModel::retryMarket,
        onOpenArticle = { openArticle(context, it.originalUrl) },
        bottomBar = bottomBar,
    )
}

/** 기사 원문을 Custom Tabs 로 연다. 지원 브라우저가 없으면 일반 브라우저 Intent. */
fun openArticle(context: Context, url: String) {
    val uri = Uri.parse(url)
    if (uri.scheme != "https" && uri.scheme != "http") return
    try {
        CustomTabsIntent.Builder()
            .setShowTitle(true)
            .setDefaultColorSchemeParams(
                CustomTabColorSchemeParams.Builder().setToolbarColor(FinPopColors.Blue.toArgb()).build(),
            )
            .build()
            .launchUrl(context, uri)
    } catch (_: ActivityNotFoundException) {
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: ActivityNotFoundException) { /* 브라우저 없음: 무시 */ }
    }
}

@Composable
fun NewsScreen(
    state: NewsUiState,
    onCategorySelected: (NewsCategory) -> Unit,
    onQueryChange: (String) -> Unit,
    onSearch: () -> Unit,
    onClearSearch: () -> Unit,
    onLoadMore: () -> Unit,
    onRefresh: () -> Unit,
    onRetryNews: () -> Unit,
    onRetryMarket: () -> Unit,
    onOpenArticle: (NewsArticle) -> Unit,
    modifier: Modifier = Modifier,
    bottomBar: @Composable () -> Unit = {},
) {
    val listState = rememberLazyListState()
    // 주제·검색어가 바뀌면 목록 맨 위로
    LaunchedEffect(state.category, state.appliedQuery) { listState.scrollToItem(0) }

    Column(modifier.fillMaxSize().background(FinPopColors.Cream).statusBarsPadding()) {
        MainAppBar(
            "Economy News", onMenuClick = null, titleSize = 26.sp, iconSize = 28.dp, fitTitleToWidth = true,
            leadingIcon = { MainChromeIcon("news", FinPopColors.Blue, Modifier.size(28.dp)) },
        )
        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).fillMaxWidth().background(FinPopColors.PaleBlue),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item(key = "search") {
                SearchBar(state.queryInput, state.appliedQuery, onQueryChange, onSearch, onClearSearch)
            }
            item(key = "categories") { CategoryRow(state.category, onCategorySelected) }
            item(key = "header") {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        if (state.appliedQuery.isBlank()) "최신 경제 뉴스" else "‘${state.appliedQuery}’ 검색 결과",
                        color = Ink, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                    if (state.isSampleNews) SampleBadge()
                    TextButton(onClick = onRefresh, enabled = !state.loading) { Text("새로고침", color = FinPopColors.Blue, fontSize = 13.sp) }
                }
            }

            when {
                state.loading -> item(key = "loading") { CenterBox { CircularProgressIndicator(Modifier.size(28.dp), color = FinPopColors.Blue) } }
                state.newsError != null -> item(key = "error") { InlineError(state.newsError, onRetryNews) }
                state.articles.isEmpty() -> item(key = "empty") {
                    CenterBox {
                        Text(
                            if (state.appliedQuery.isBlank()) "표시할 기사가 없어요." else "검색 결과가 없어요.\n다른 검색어로 찾아보세요.",
                            color = Muted, fontSize = 14.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        )
                    }
                }
                else -> {
                    items(state.articles, key = { it.articleId }) { article ->
                        ArticleCard(article, onClick = { onOpenArticle(article) })
                    }
                    item(key = "more") {
                        when {
                            state.loadingMore -> CenterBox { CircularProgressIndicator(Modifier.size(24.dp), color = FinPopColors.Blue) }
                            state.loadMoreError != null -> InlineError(state.loadMoreError, onLoadMore)
                            state.hasNext -> OutlinedButton(
                                onClick = onLoadMore, modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(4.dp), border = BorderStroke(1.dp, FinPopColors.Blue),
                            ) { Text("기사 더 보기", color = FinPopColors.Blue, fontWeight = FontWeight.Bold) }
                            else -> Text("마지막 기사예요.", color = Muted, fontSize = 12.sp,
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                        }
                    }
                }
            }

            item(key = "market") {
                MarketSection(state.indicators, state.marketLoading, state.marketError, state.isSampleMarket, onRetryMarket)
            }
        }
        bottomBar()
    }
}

@Composable
private fun SearchBar(
    input: String,
    applied: String,
    onQueryChange: (String) -> Unit,
    onSearch: () -> Unit,
    onClear: () -> Unit,
) {
    val focus = LocalFocusManager.current
    val submit = { focus.clearFocus(); onSearch() }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = input,
            onValueChange = onQueryChange,
            modifier = Modifier.weight(1f),
            singleLine = true,
            placeholder = { Text("궁금한 경제 키워드 (예: 금리, 환율)", fontSize = 14.sp) },
            trailingIcon = if (input.isNotEmpty() || applied.isNotEmpty()) {
                {
                    TextButton(onClick = { focus.clearFocus(); onClear() },
                        modifier = Modifier.semantics { contentDescription = "검색어 지우기" }) {
                        Text("✕", color = Muted)
                    }
                }
            } else null,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { submit() }),
            shape = RoundedCornerShape(4.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = FinPopColors.Blue, unfocusedBorderColor = Line,
                focusedContainerColor = FinPopColors.Cream, unfocusedContainerColor = FinPopColors.Cream,
            ),
        )
        Box(
            Modifier.heightIn(min = 56.dp).background(FinPopColors.Blue, RoundedCornerShape(4.dp))
                .clickable(role = Role.Button, onClick = submit).padding(horizontal = 16.dp),
            contentAlignment = Alignment.Center,
        ) { Text("검색", color = FinPopColors.Cream, fontWeight = FontWeight.Bold) }
    }
}

@Composable
private fun CategoryRow(selected: NewsCategory, onSelect: (NewsCategory) -> Unit) {
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        NewsCategory.entries.forEach { category ->
            val isSelected = category == selected
            Box(
                Modifier.background(if (isSelected) FinPopColors.Blue else FinPopColors.Cream, RoundedCornerShape(2.dp))
                    .border(1.dp, if (isSelected) FinPopColors.Blue else Line, RoundedCornerShape(2.dp))
                    .selectable(selected = isSelected, role = Role.Tab, onClick = { onSelect(category) })
                    .padding(horizontal = 14.dp, vertical = 8.dp),
            ) {
                Text(category.label, color = if (isSelected) FinPopColors.Cream else FinPopColors.DeepBlue,
                    fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun ArticleCard(article: NewsArticle, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(4.dp),
        color = FinPopColors.Cream,
        border = BorderStroke(1.dp, Line),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(article.title, color = Ink, fontSize = 15.sp, fontWeight = FontWeight.Bold, lineHeight = 21.sp,
                maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (article.description.isNotBlank()) {
                Text(article.description, color = Muted, fontSize = 13.sp, lineHeight = 18.sp,
                    maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    listOfNotNull(article.sourceName, relativeTime(article.publishedAt)).joinToString(" · "),
                    color = Muted, fontSize = 11.sp, modifier = Modifier.weight(1f), maxLines = 1,
                )
                Text("원문 보기 ↗", color = FinPopColors.Blue, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun MarketSection(
    indicators: List<MarketIndicator>,
    loading: Boolean,
    error: String?,
    isSample: Boolean,
    onRetry: () -> Unit,
) {
    Column(Modifier.fillMaxWidth().padding(top = 14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("시장 지표", color = Ink, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f))
            if (isSample) SampleBadge()
        }
        when {
            loading -> CenterBox { CircularProgressIndicator(Modifier.size(24.dp), color = FinPopColors.Blue) }
            error != null -> InlineError(error, onRetry)
            else -> {
                indicators.chunked(2).forEach { pair ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        pair.forEach { IndicatorCard(it, Modifier.weight(1f)) }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
                val sources = indicators.mapNotNull { it.source }.distinct().joinToString(", ")
                if (sources.isNotBlank()) {
                    Text("출처: $sources · 공급원 기준일 시세로 실시간이 아니에요.", color = Muted, fontSize = 11.sp)
                }
            }
        }
    }
}

@Composable
private fun IndicatorCard(item: MarketIndicator, modifier: Modifier = Modifier) {
    Surface(modifier, shape = RoundedCornerShape(4.dp), color = FinPopColors.Cream, border = BorderStroke(1.dp, Line)) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(indicatorLabel(item.symbol), color = Muted, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            if (!item.available) {
                Text("조회 불가", color = Muted, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                Text("잠시 후 다시 확인해 주세요", color = Muted, fontSize = 11.sp)
                return@Column
            }
            Text("%,.2f".format(item.value), color = Ink, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold)
            val change = item.change
            val color = when {
                change == null || change == 0.0 -> Muted
                change > 0 -> Up
                else -> Down
            }
            val arrow = when { change == null || change == 0.0 -> "–"; change > 0 -> "▲"; else -> "▼" }
            val rate = item.changeRate?.let { " (%+.2f%%)".format(it) }.orEmpty()
            Text(if (change == null) "전일 대비 정보 없음" else "$arrow " + "%,.2f".format(kotlin.math.abs(change)) + rate,
                color = color, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            item.baseDate?.let { Text("${formatDate(it)} 기준", color = Muted, fontSize = 10.sp) }
        }
    }
}

@Composable
private fun SampleBadge() {
    Box(Modifier.padding(end = 4.dp).background(Lemon, RoundedCornerShape(2.dp)).border(1.dp, Ink, RoundedCornerShape(2.dp))
        .padding(horizontal = 6.dp, vertical = 2.dp)) {
        Text("예시 데이터", color = Ink, fontSize = 10.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun InlineError(message: String, onRetry: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(message, color = Color(0xFFDC3238), fontSize = 13.sp)
        TextButton(onClick = onRetry) { Text("다시 시도", color = FinPopColors.Blue, fontWeight = FontWeight.Bold) }
    }
}

@Composable
private fun CenterBox(content: @Composable () -> Unit) {
    Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) { content() }
}

internal fun indicatorLabel(symbol: String) = when (symbol) {
    "KOSPI" -> "코스피"
    "KOSDAQ" -> "코스닥"
    "USD_KRW" -> "원/달러"
    "JPY_KRW" -> "원/엔 (100엔)"
    "EUR_KRW" -> "원/유로"
    else -> symbol
}

/** "방금 전", "15분 전", "3시간 전", 하루 넘으면 "12월 15일" */
internal fun relativeTime(iso: String?, now: Instant = Instant.now()): String? {
    val time = iso?.let { runCatching { Instant.parse(it) }.getOrNull() } ?: return null
    val minutes = Duration.between(time, now).toMinutes()
    return when {
        minutes < 1 -> "방금 전"
        minutes < 60 -> "${minutes}분 전"
        minutes < 24 * 60 -> "${minutes / 60}시간 전"
        else -> DateTimeFormatter.ofPattern("M월 d일").format(time.atZone(Seoul))
    }
}

private fun formatDate(isoDate: String): String =
    runCatching { DateTimeFormatter.ofPattern("M월 d일").format(LocalDate.parse(isoDate)) }.getOrDefault(isoDate)

@Preview(showBackground = true, widthDp = 390, heightDp = 900)
@Composable
private fun NewsScreenPreview() {
    NewsScreen(
        state = NewsUiState(
            articles = listOf(
                NewsArticle("1", "기준금리 동결, 대출 이자에는 어떤 영향이?", "금리가 유지되면 변동금리 대출의 이자 부담은 비슷하게 이어진다.",
                    "hankyung.com", "https://example.com", Instant.now().minusSeconds(3600).toString()),
                NewsArticle("2", "원·달러 환율 소폭 하락", "환율 변동 폭이 클 때는 나눠서 환전하는 방법이 거론된다.",
                    "mk.co.kr", "https://example.com", Instant.now().minusSeconds(600).toString()),
            ),
            hasNext = true, isSampleNews = true, isSampleMarket = true,
            indicators = listOf(
                MarketIndicator("KOSPI", 2500.0, "point", "2026-12-15", 10.0, 0.4016, "예시 데이터", "AVAILABLE"),
                MarketIndicator("KOSDAQ", 720.5, "point", "2026-12-15", -3.2, -0.4422, "예시 데이터", "AVAILABLE"),
                MarketIndicator("USD_KRW", 1380.0, "KRW per 1 USD", "2026-12-15", 2.5, 0.18, "예시 데이터", "AVAILABLE"),
                MarketIndicator("EUR_KRW", status = "UNAVAILABLE"),
            ),
        ),
        onCategorySelected = {}, onQueryChange = {}, onSearch = {}, onClearSearch = {}, onLoadMore = {},
        onRefresh = {}, onRetryNews = {}, onRetryMarket = {}, onOpenArticle = {},
    )
}

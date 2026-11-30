package com.finsmart.app.ui.screens.articles

import android.webkit.WebView
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.finsmart.app.core.AppContainer
import com.finsmart.app.core.vmFactory
import com.finsmart.app.data.ArticlesRepository
import com.finsmart.app.data.remote.ArticleDetail
import com.finsmart.app.data.remote.ArticleListItem
import com.finsmart.app.ui.screens.import.BackCircleButton
import com.finsmart.app.ui.screens.import.DarkButton
import com.finsmart.app.ui.screens.import.ImportColors
import kotlinx.coroutines.launch

data class ArticlesUiState(
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val items: List<ArticleListItem> = emptyList(),
    val errorMessage: String? = null,
    val cacheUpdatedAt: Long = 0L,
)

class ArticlesViewModel(private val repo: ArticlesRepository) : ViewModel() {

    var state by mutableStateOf(ArticlesUiState())
        private set

    private var loadedOnce = false

    fun loadIfNeeded() {
        if (loadedOnce) return
        loadedOnce = true
        val cached = repo.cachedFeed()
        val cachedAt = repo.cacheUpdatedAt()
        if (cached.isNotEmpty()) {
            state = state.copy(isLoading = false, items = cached, cacheUpdatedAt = cachedAt)
            refresh(silent = true)
        } else {
            refresh(silent = false)
        }
    }

    fun refresh(silent: Boolean = false) {
        viewModelScope.launch {
            if (silent) state = state.copy(isRefreshing = true, errorMessage = null)
            else state = state.copy(isLoading = state.items.isEmpty(), isRefreshing = !state.items.isEmpty(), errorMessage = null)
            repo.refreshFeed().fold(
                onSuccess = { items ->
                    state = state.copy(
                        isLoading = false, isRefreshing = false,
                        items = items, errorMessage = null,
                        cacheUpdatedAt = System.currentTimeMillis(),
                    )
                },
                onFailure = { e ->

                    state = state.copy(
                        isLoading = false, isRefreshing = false,
                        errorMessage = if (state.items.isEmpty()) e.message else null,
                    )
                },
            )
        }
    }
}

@Composable
fun ArticlesScreen(
    onOpenArticle: (String) -> Unit,
    container: AppContainer,
) {
    val vm: ArticlesViewModel = viewModel(factory = vmFactory { ArticlesViewModel(container.articlesRepository) })
    val state = vm.state
    LaunchedEffect(Unit) { vm.loadIfNeeded() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ImportColors.ScreenBg)
            .systemBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
    ) {
        Spacer(Modifier.height(20.dp))
        Text("Полезные статьи", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = ImportColors.TextPrimary)
        Text(
            "Короткие материалы о личных финансах. Лента обновляется с сервера, кэш хранится на устройстве.",
            fontSize = 13.sp, color = ImportColors.TextSecondary, modifier = Modifier.padding(top = 4.dp),
        )
        Spacer(Modifier.height(16.dp))

        when {
            state.isLoading -> Box(Modifier.fillMaxWidth().padding(top = 48.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = ImportColors.GreenButton, modifier = Modifier.size(28.dp))
            }
            state.errorMessage != null && state.items.isEmpty() -> {
                Box(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                        .background(ImportColors.CardBgDark).padding(16.dp)
                ) {
                    Column {
                        Text(state.errorMessage, color = ImportColors.RedText, fontSize = 13.sp)
                        Spacer(Modifier.height(10.dp))
                        DarkButton("Повторить", onClick = { vm.refresh() }, modifier = Modifier.fillMaxWidth())
                    }
                }
            }
            state.items.isEmpty() -> {
                Box(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                        .background(ImportColors.CardBgDark).padding(horizontal = 16.dp, vertical = 32.dp)
                ) {
                    Text(
                        "Статей пока нет.",
                        fontSize = 13.sp, color = ImportColors.TextTertiary,
                        textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
            else -> {
                if (state.isRefreshing) {
                    Text("Обновляем ленту...", fontSize = 11.sp, color = ImportColors.TextTertiary)
                    Spacer(Modifier.height(8.dp))
                }
                state.items.forEachIndexed { index, item ->
                    ArticleCard(item = item, onClick = { onOpenArticle(item.id) })
                    if (index != state.items.lastIndex) {
                        HorizontalDivider(color = ImportColors.DashedBorder, thickness = 0.7.dp, modifier = Modifier.padding(vertical = 10.dp))
                    }
                }
                Spacer(Modifier.height(12.dp))
                DarkButton("Обновить ленту", onClick = { vm.refresh() }, modifier = Modifier.fillMaxWidth())
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun ArticleCard(item: ArticleListItem, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(ImportColors.CardBg)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
        Text(item.title, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = ImportColors.TextPrimary)
        Spacer(Modifier.height(6.dp))
        Text(item.summary, fontSize = 13.sp, color = ImportColors.TextSecondary, maxLines = 3, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(8.dp))
        Text(
            "${item.author} • ${item.readTimeMinutes} мин",
            fontSize = 11.sp, color = ImportColors.TextTertiary,
        )
    }
}

data class ArticleDetailUiState(
    val isLoading: Boolean = true,
    val detail: ArticleDetail? = null,
    val errorMessage: String? = null,
)

class ArticleDetailViewModel(private val repo: ArticlesRepository, private val articleId: String) : ViewModel() {
    var state by mutableStateOf(ArticleDetailUiState())
        private set

    fun load() {
        viewModelScope.launch {
            state = ArticleDetailUiState(isLoading = true)
            repo.getDetail(articleId).fold(
                onSuccess = { state = ArticleDetailUiState(isLoading = false, detail = it) },
                onFailure = { state = ArticleDetailUiState(isLoading = false, errorMessage = it.message) },
            )
        }
    }
}

@Composable
fun ArticleDetailScreen(
    articleId: String,
    onBack: () -> Unit,
    container: AppContainer,
) {
    val vm: ArticleDetailViewModel = viewModel(factory = vmFactory { ArticleDetailViewModel(container.articlesRepository, articleId) })
    val state = vm.state
    LaunchedEffect(articleId) { vm.load() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ImportColors.ScreenBg)
            .systemBarsPadding()
            .padding(horizontal = 16.dp),
    ) {
        Spacer(Modifier.height(16.dp))
        BackCircleButton(onClick = onBack)
        Spacer(Modifier.height(16.dp))

        when {
            state.isLoading -> Box(Modifier.fillMaxWidth().padding(top = 48.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = ImportColors.GreenButton, modifier = Modifier.size(28.dp))
            }
            state.errorMessage != null -> {
                Text(state.errorMessage, color = ImportColors.RedText, fontSize = 13.sp)
                Spacer(Modifier.height(10.dp))
                DarkButton("Повторить", onClick = vm::load, modifier = Modifier.fillMaxWidth())
            }
            state.detail != null -> {
                val d = state.detail
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    Text(d.title, fontSize = 24.sp, fontWeight = FontWeight.Bold, color = ImportColors.TextPrimary)
                    Spacer(Modifier.height(6.dp))
                    Text("${d.author} • ${d.readTimeMinutes} мин чтения", fontSize = 12.sp, color = ImportColors.TextTertiary)
                    Spacer(Modifier.height(14.dp))
                    ArticleHtml(contentHtml = d.contentHtml)
                    Spacer(Modifier.height(24.dp))
                }
            }
        }
    }
}

@Composable
private fun ArticleHtml(contentHtml: String) {
    val html = """
        <html><head><meta name='viewport' content='width=device-width, initial-scale=1.0'>
        <style>
          body { background:#2A2D35; color:#E5E7EB; font-family:sans-serif; font-size:15px; line-height:1.55; margin:0; padding:14px; }
          h1,h2,h3 { color:#FFFFFF; }
          a { color:#22C55E; }
        </style></head><body>$contentHtml</body></html>
    """.trimIndent()
    AndroidView(
        factory = { ctx ->
            WebView(ctx).apply {
                setBackgroundColor(android.graphics.Color.TRANSPARENT)
                settings.javaScriptEnabled = false
                loadDataWithBaseURL(null, html, "text/html", "utf-8", null)
            }
        },
        update = { it.loadDataWithBaseURL(null, html, "text/html", "utf-8", null) },
        modifier = Modifier.fillMaxWidth().height(420.dp).clip(RoundedCornerShape(12.dp)),
    )
}

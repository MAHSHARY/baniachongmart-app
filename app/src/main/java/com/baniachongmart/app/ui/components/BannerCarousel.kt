package com.baniachongmart.app.ui.components

import android.content.Context
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.baniachongmart.app.BaniachongMartApp
import com.baniachongmart.app.R
import com.baniachongmart.app.ui.theme.AmberSecondary
import com.baniachongmart.app.ui.theme.GreenPrimary
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL
import java.util.regex.Pattern

data class HomeBannerItem(
    val imageUrl: String,
    val categorySlug: String? = null,
    val productSlug: String? = null,
    val linkUrl: String? = null
)

object HomeBannerProvider {
    private const val PREFS_NAME = "baniachong_home_banners"
    private const val KEY_BANNERS_JSON = "key_cached_home_banners_v2"
    private const val WP_BANNER_PAGE_URL =
        "https://baniachongmart.com/wp-json/wp/v2/pages?slug=app-home-banners&_fields=content,modified"

    private val gson = Gson()

    private val prefs by lazy {
        try {
            BaniachongMartApp.instance.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        } catch (_: Exception) {
            null
        }
    }

    @Volatile
    private var memoryCache: List<HomeBannerItem>? = null

    fun getCachedBanners(): List<HomeBannerItem> {
        memoryCache?.let { return it }
        return try {
            val json = prefs?.getString(KEY_BANNERS_JSON, null) ?: return emptyList()
            val type = object : TypeToken<List<HomeBannerItem>>() {}.type
            val parsed: List<HomeBannerItem> = gson.fromJson(json, type) ?: emptyList()
            memoryCache = parsed
            parsed
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun saveCache(items: List<HomeBannerItem>) {
        memoryCache = items
        try {
            prefs?.edit()?.putString(KEY_BANNERS_JSON, gson.toJson(items))?.apply()
        } catch (_: Exception) {}
    }

    suspend fun fetchLiveBanners(): List<HomeBannerItem>? = withContext(Dispatchers.IO) {
        try {
            val conn = (URL(WP_BANNER_PAGE_URL).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 6000
                readTimeout = 6000
                setRequestProperty("Accept", "application/json")
                setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android; BaniachongMartApp)")
            }
            if (conn.responseCode != 200) return@withContext null

            val body = conn.inputStream.bufferedReader().use { it.readText() }
            val pages = JSONArray(body)
            if (pages.length() == 0) {
                // Dedicated WordPress page not created yet -> keep built-in default banners
                return@withContext null
            }

            val contentHtml = pages.getJSONObject(0)
                .optJSONObject("content")
                ?.optString("rendered", "")
                .orEmpty()

            val extracted = parseBannersFromHtml(contentHtml)
            saveCache(extracted)
            return@withContext extracted
        } catch (_: Exception) {
            return@withContext null
        }
    }

    private fun parseBannersFromHtml(html: String): List<HomeBannerItem> {
        if (html.isBlank()) return emptyList()
        val result = mutableListOf<HomeBannerItem>()
        val seenUrls = mutableSetOf<String>()

        // Match optional <a href="..."> wrapping an <img ...> tag, or standalone <img ...>
        val pattern = Pattern.compile(
            """(?:<a\b[^>]*href=["']([^"']+)["'][^>]*>)?\s*<img\b([^>]*)>(?:\s*</a>)?""",
            Pattern.CASE_INSENSITIVE or Pattern.DOTALL
        )
        val matcher = pattern.matcher(html)
        while (matcher.find()) {
            val href = matcher.group(1)?.trim()
            val imgAttrs = matcher.group(2) ?: continue

            val rawSrc = extractAttr(imgAttrs, "data-src")
                ?: extractAttr(imgAttrs, "data-lazy-src")
                ?: extractAttr(imgAttrs, "src")
                ?: continue

            val normalizedUrl = normalizeImageUrl(rawSrc) ?: continue
            if (seenUrls.add(normalizedUrl)) {
                val categorySlug = extractCategorySlug(href)
                val productSlug = if (categorySlug == null) extractProductSlug(href) else null
                val linkUrl = normalizeLinkUrl(href)
                result.add(
                    HomeBannerItem(
                        imageUrl = normalizedUrl,
                        categorySlug = categorySlug,
                        productSlug = productSlug,
                        linkUrl = linkUrl
                    )
                )
            }
        }
        return result
    }

    private fun extractAttr(attrs: String, name: String): String? {
        val p = Pattern.compile("""\b$name=["']([^"']+)["']""", Pattern.CASE_INSENSITIVE)
        val m = p.matcher(attrs)
        return if (m.find()) m.group(1)?.trim() else null
    }

    private fun normalizeImageUrl(raw: String): String? {
        val lower = raw.lowercase()
        if (raw.isBlank() || lower.startsWith("data:") || lower.contains("emoji") || lower.contains("gravatar")) {
            return null
        }
        return when {
            lower.startsWith("http://") -> "https://" + raw.substring(7)
            lower.startsWith("https://") -> raw
            raw.startsWith("//") -> "https:$raw"
            raw.startsWith("/") -> "https://baniachongmart.com$raw"
            else -> "https://baniachongmart.com/$raw"
        }
    }

    private fun extractCategorySlug(href: String?): String? {
        if (href.isNullOrBlank()) return null
        val p = Pattern.compile("""/product-category/(?:[^/]+/)*([^/?#]+)/?""", Pattern.CASE_INSENSITIVE)
        val m = p.matcher(href)
        return if (m.find()) m.group(1)?.trim()?.lowercase() else null
    }

    private fun extractProductSlug(href: String?): String? {
        if (href.isNullOrBlank()) return null
        val p = Pattern.compile("""/(?:product|shop)/([^/?#]+)/?""", Pattern.CASE_INSENSITIVE)
        val m = p.matcher(href)
        val slug = if (m.find()) m.group(1)?.trim() else null
        return slug?.takeIf { it.isNotBlank() && !it.equals("page", ignoreCase = true) }
    }

    private fun normalizeLinkUrl(href: String?): String? {
        val trimmed = href?.trim().orEmpty()
        if (trimmed.isBlank() || trimmed == "#" || trimmed.startsWith("javascript:", ignoreCase = true)) {
            return null
        }
        return when {
            trimmed.startsWith("http://", ignoreCase = true) -> "https://" + trimmed.substring(7)
            trimmed.startsWith("https://", ignoreCase = true) -> trimmed
            trimmed.startsWith("//") -> "https:$trimmed"
            trimmed.startsWith("/") -> "https://baniachongmart.com$trimmed"
            else -> trimmed
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun BannerCarousel(
    modifier: Modifier = Modifier,
    refreshSignal: Boolean = false,
    onBannerClick: (Int) -> Unit = {},
    onRemoteBannerClick: (HomeBannerItem) -> Unit = {}
) {
    val context = LocalContext.current
    var remoteBanners by remember { mutableStateOf(HomeBannerProvider.getCachedBanners()) }

    LaunchedEffect(refreshSignal) {
        val fresh = HomeBannerProvider.fetchLiveBanners()
        if (fresh != null) {
            remoteBanners = fresh
        }
    }

    val fallbackDrawables = remember {
        listOf(
            R.drawable.home_banner_1,
            R.drawable.home_banner_2
        )
    }

    val useRemote = remoteBanners.isNotEmpty()
    val pageCount = if (useRemote) remoteBanners.size else fallbackDrawables.size
    val pagerState = rememberPagerState(pageCount = { pageCount })

    LaunchedEffect(pagerState, pageCount) {
        while (true) {
            delay(4000)
            if (pageCount > 1) {
                val nextPage = (pagerState.currentPage + 1) % pageCount
                pagerState.animateScrollToPage(
                    page = nextPage,
                    animationSpec = tween(durationMillis = 600)
                )
            }
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxWidth(),
            pageSpacing = 10.dp
        ) { page ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable {
                        if (useRemote && page < remoteBanners.size) {
                            onRemoteBannerClick(remoteBanners[page])
                        } else {
                            onBannerClick(page)
                        }
                    },
                shape = RoundedCornerShape(12.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                ) {
                    if (useRemote && page < remoteBanners.size) {
                        AsyncImage(
                            model = ImageRequest.Builder(context)
                                .data(remoteBanners[page].imageUrl)
                                .crossfade(true)
                                .build(),
                            contentDescription = "Baniachong Mart Banner ${page + 1}",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        val drawableIdx = page.coerceIn(0, fallbackDrawables.lastIndex)
                        Image(
                            painter = painterResource(id = fallbackDrawables[drawableIdx]),
                            contentDescription = "Baniachong Mart Banner ${page + 1}",
                            contentScale = ContentScale.FillWidth,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }
        }

        if (pageCount > 1) {
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(pageCount) { index ->
                    val isSelected = pagerState.currentPage == index
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 3.dp)
                            .size(if (isSelected) 8.dp else 6.dp)
                            .clip(CircleShape)
                            .background(if (isSelected) GreenPrimary else AmberSecondary.copy(alpha = 0.4f))
                    )
                }
            }
        }
    }
}

package com.baniachongmart.app.ui.components

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.baniachongmart.app.BaniachongMartApp
import com.baniachongmart.app.data.repository.AppCache
import com.baniachongmart.app.ui.theme.GreenPrimary
import com.baniachongmart.app.ui.theme.Surface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.ConcurrentHashMap
import java.util.regex.Pattern

object CategoryBannerProvider {

    private const val PREFS_NAME = "baniachong_category_banners"
    private val dynamicBanners = ConcurrentHashMap<String, String>()

    private val prefs by lazy {
        try {
            BaniachongMartApp.instance.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        } catch (_: Exception) {
            null
        }
    }

    private val bannerMap = mapOf(
        "vegetables" to "https://baniachongmart.com/wp-content/uploads/2026/11/Vegetables-Banner-2400x406-1.webp",
        "dry-vegetables-aromatics-egg" to "https://baniachongmart.com/wp-content/uploads/2026/11/Dry-Vegetables-Aromatics-Egg-2400x406-1.webp",
        "fish" to "https://baniachongmart.com/wp-content/uploads/2026/11/Fish-Banner-1600x270-1.webp",
        "meat" to "https://baniachongmart.com/wp-content/uploads/2026/11/Meat-Banner-1600x270-1.webp",
        "fish-meats" to "https://baniachongmart.com/wp-content/uploads/2026/11/Fish-Meat-Banner-1600x270-1.webp",
        "cooking-essentials" to "https://baniachongmart.com/wp-content/uploads/2026/11/Cooking-Essentials-Banner-2400x406-1.jpg",
        "grocery" to "https://baniachongmart.com/wp-content/uploads/2026/11/grocery-category-banner.jpg",
        "rice-lentils-pulse" to "https://baniachongmart.com/wp-content/uploads/2026/11/rice-category-banner.jpg",
        "ata-moida-suji" to "https://baniachongmart.com/wp-content/uploads/2026/11/flours-category-banner.jpg",
        "drinks" to "https://baniachongmart.com/wp-content/uploads/2026/11/drinks-category-banner-2048x346-1.jpg",
        "softdrink" to "https://baniachongmart.com/wp-content/uploads/2026/11/Soft-Drinks-Banner-2400x406-1.webp",
        "tea" to "https://baniachongmart.com/wp-content/uploads/2026/11/tea-category-banner-2048x346-1.jpg",
        "coffee" to "https://baniachongmart.com/wp-content/uploads/2026/11/coffee-category-banner-2048x346-1.jpg",
        "fruits" to "https://baniachongmart.com/wp-content/uploads/2026/11/fruits-banner.jpeg",
        "baby-care" to "https://baniachongmart.com/wp-content/uploads/2026/11/Baby-Care-Banner-2400x406-1.webp",
        "baby-food" to "https://baniachongmart.com/wp-content/uploads/2026/11/Baby-Food-Banner-2400x406-1.webp",
        "chocolate" to "https://baniachongmart.com/wp-content/uploads/2026/11/Chocolate-Banner-2400x406-1.webp",
        "cake" to "https://baniachongmart.com/wp-content/uploads/2026/11/Cake-Banner-2400x406-1.webp",
        "shutki" to "https://baniachongmart.com/wp-content/uploads/2026/11/Shutki-Banner-2400x406-1.webp",
        "powder-milk" to "https://baniachongmart.com/wp-content/uploads/2026/11/Powder-Milk-Banner-2400x406-1.webp",
        "detergent-cleaning" to "https://baniachongmart.com/wp-content/uploads/2026/11/Detergent-Cleaning-2400x406-1.webp",
        "lotion-cream" to "https://baniachongmart.com/wp-content/uploads/2026/11/Lotion-Cream-Banner-2400x406-1.webp",
        "beauty-cosmetics" to "https://baniachongmart.com/wp-content/uploads/2026/10/Sunsilk-Banner-Updated-2400x288-1.png",
        "clothes" to "https://baniachongmart.com/wp-content/uploads/2026/11/Womens-Clothing-Banner-2400x406-1.webp",
        "shoes" to "https://baniachongmart.com/wp-content/uploads/2026/11/Shoes-Banner-2400x406-1.webp",
        "appliance" to "https://baniachongmart.com/wp-content/uploads/2026/11/Appliances-Banner-2400x406-1.webp",
        "computer-accessories" to "https://baniachongmart.com/wp-content/uploads/2026/11/Computer-Accessories-Banner-2400x406-1.webp",
        "smart-watches" to "https://baniachongmart.com/wp-content/uploads/2026/11/Gadget-Banner-1600x270-1.webp",
        "restaurant-menu" to "https://baniachongmart.com/wp-content/uploads/2026/11/Restaurant-Menu-1600x270-1.webp",
        "food" to "https://baniachongmart.com/wp-content/uploads/2026/11/Food-Banner-2400x406-1.webp"
    )

    private val idMap = mapOf(
        99 to "https://baniachongmart.com/wp-content/uploads/2026/11/Appliances-Banner-2400x406-1.webp",
        91 to "https://baniachongmart.com/wp-content/uploads/2026/11/Baby-Care-Banner-2400x406-1.webp",
        103 to "https://baniachongmart.com/wp-content/uploads/2026/11/Baby-Food-Banner-2400x406-1.webp",
        37 to "https://baniachongmart.com/wp-content/uploads/2026/10/Sunsilk-Banner-Updated-2400x288-1.png",
        100 to "https://baniachongmart.com/wp-content/uploads/2026/11/Cake-Banner-2400x406-1.webp",
        104 to "https://baniachongmart.com/wp-content/uploads/2026/11/Chocolate-Banner-2400x406-1.webp",
        95 to "https://baniachongmart.com/wp-content/uploads/2026/11/Womens-Clothing-Banner-2400x406-1.webp",
        86 to "https://baniachongmart.com/wp-content/uploads/2026/11/coffee-category-banner-2048x346-1.jpg",
        98 to "https://baniachongmart.com/wp-content/uploads/2026/11/Computer-Accessories-Banner-2400x406-1.webp",
        67 to "https://baniachongmart.com/wp-content/uploads/2026/11/Cooking-Essentials-Banner-2400x406-1.jpg",
        78 to "https://baniachongmart.com/wp-content/uploads/2026/11/Detergent-Cleaning-2400x406-1.webp",
        84 to "https://baniachongmart.com/wp-content/uploads/2026/11/drinks-category-banner-2048x346-1.jpg",
        93 to "https://baniachongmart.com/wp-content/uploads/2026/11/Dry-Vegetables-Aromatics-Egg-2400x406-1.webp",
        89 to "https://baniachongmart.com/wp-content/uploads/2026/11/Fish-Banner-1600x270-1.webp",
        38 to "https://baniachongmart.com/wp-content/uploads/2026/11/Fish-Meat-Banner-1600x270-1.webp",
        83 to "https://baniachongmart.com/wp-content/uploads/2026/11/flours-category-banner.jpg",
        66 to "https://baniachongmart.com/wp-content/uploads/2026/11/Food-Banner-2400x406-1.webp",
        106 to "https://baniachongmart.com/wp-content/uploads/2026/11/fruits-banner.jpeg",
        51 to "https://baniachongmart.com/wp-content/uploads/2026/11/grocery-category-banner.jpg",
        105 to "https://baniachongmart.com/wp-content/uploads/2026/11/Lotion-Cream-Banner-2400x406-1.webp",
        88 to "https://baniachongmart.com/wp-content/uploads/2026/11/Meat-Banner-1600x270-1.webp",
        101 to "https://baniachongmart.com/wp-content/uploads/2026/11/Powder-Milk-Banner-2400x406-1.webp",
        62 to "https://baniachongmart.com/wp-content/uploads/2026/11/Restaurant-Menu-1600x270-1.webp",
        77 to "https://baniachongmart.com/wp-content/uploads/2026/11/rice-category-banner.jpg",
        96 to "https://baniachongmart.com/wp-content/uploads/2026/11/Shoes-Banner-2400x406-1.webp",
        102 to "https://baniachongmart.com/wp-content/uploads/2026/11/Shutki-Banner-2400x406-1.webp",
        97 to "https://baniachongmart.com/wp-content/uploads/2026/11/Gadget-Banner-1600x270-1.webp",
        90 to "https://baniachongmart.com/wp-content/uploads/2026/11/Soft-Drinks-Banner-2400x406-1.webp",
        85 to "https://baniachongmart.com/wp-content/uploads/2026/11/tea-category-banner-2048x346-1.jpg",
        94 to "https://baniachongmart.com/wp-content/uploads/2026/11/Vegetables-Banner-2400x406-1.webp"
    )

    init {
        // Load dynamically cached banners from SharedPreferences
        try {
            prefs?.all?.forEach { (key, value) ->
                if (value is String && value.isNotBlank()) {
                    dynamicBanners[key] = value
                }
            }
        } catch (_: Exception) {}
    }

    fun getBannerUrl(categoryId: Int, slug: String? = null): String? {
        val cleanSlug = slug?.lowercase()?.trim() ?: AppCache.categories?.find { it.id == categoryId }?.slug?.lowercase()?.trim()

        // 1. Check live dynamically saved banners first (reflects website updates immediately)
        if (!cleanSlug.isNullOrBlank() && dynamicBanners.containsKey(cleanSlug)) {
            return dynamicBanners[cleanSlug]
        }
        val idKey = categoryId.toString()
        if (dynamicBanners.containsKey(idKey)) {
            return dynamicBanners[idKey]
        }

        // 2. Check static fallback idMap
        idMap[categoryId]?.let { return it }

        // 3. Check static fallback bannerMap
        if (!cleanSlug.isNullOrBlank()) {
            bannerMap[cleanSlug]?.let { return it }
            bannerMap.entries.firstOrNull { cleanSlug.contains(it.key) || it.key.contains(cleanSlug) }?.value?.let {
                return it
            }
        }
        return null
    }

    /**
     * Fetches live category banner directly from the website's category page in real-time.
     * When website admin updates the category banner, this immediately extracts and updates the app!
     */
    suspend fun fetchLiveCategoryBanner(categoryId: Int, slug: String? = null, forceRefresh: Boolean = false): String? = withContext(Dispatchers.IO) {
        val cleanSlug = slug?.lowercase()?.trim() ?: AppCache.categories?.find { it.id == categoryId }?.slug?.lowercase()?.trim()
        if (cleanSlug.isNullOrBlank()) return@withContext getBannerUrl(categoryId, slug)

        if (!forceRefresh && dynamicBanners.containsKey(cleanSlug)) {
            return@withContext dynamicBanners[cleanSlug]
        }

        try {
            val url = URL("https://baniachongmart.com/product-category/$cleanSlug/")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 6000
                readTimeout = 6000
                setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android; BaniachongMartApp)")
            }

            if (conn.responseCode == 200) {
                val html = conn.inputStream.bufferedReader().use { it.readText() }

                // 1. Look for high-res banner image in header or elementor
                val bannerPattern = Pattern.compile(
                    "<img[^>]+src=\"([^\">]+/([^\">]*(?:Banner|banner|2400x|1600x)[^\">]*\\.(?:webp|jpg|jpeg|png)))\"[^>]*>",
                    Pattern.CASE_INSENSITIVE
                )
                val matcher = bannerPattern.matcher(html)
                var foundUrl: String? = null
                if (matcher.find()) {
                    foundUrl = matcher.group(1)
                } else {
                    val eImgPattern = Pattern.compile(
                        "<img[^>]+class=\"[^\"]*e-image-base[^\"]*\"[^>]+src=\"([^\">]+)\"",
                        Pattern.CASE_INSENSITIVE
                    )
                    val eMatcher = eImgPattern.matcher(html)
                    if (eMatcher.find()) {
                        foundUrl = eMatcher.group(1)
                    }
                }

                if (!foundUrl.isNullOrBlank()) {
                    dynamicBanners[cleanSlug] = foundUrl
                    dynamicBanners[categoryId.toString()] = foundUrl
                    prefs?.edit()?.putString(cleanSlug, foundUrl)?.putString(categoryId.toString(), foundUrl)?.apply()
                    return@withContext foundUrl
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }

        return@withContext getBannerUrl(categoryId, slug)
    }
}

/**
 * Mobile-optimized category banner card with auto live-sync from website.
 */
@Composable
fun CategoryBannerCard(
    categoryId: Int,
    categoryName: String,
    slug: String? = null,
    modifier: Modifier = Modifier
) {
    var bannerUrl by remember(categoryId, slug) {
        mutableStateOf(CategoryBannerProvider.getBannerUrl(categoryId = categoryId, slug = slug))
    }

    LaunchedEffect(categoryId, slug) {
        val liveUrl = CategoryBannerProvider.fetchLiveCategoryBanner(categoryId = categoryId, slug = slug)
        if (!liveUrl.isNullOrBlank() && liveUrl != bannerUrl) {
            bannerUrl = liveUrl
        }
    }

    CategoryBannerCard(
        categoryName = categoryName,
        bannerUrl = bannerUrl,
        modifier = modifier
    )
}

/**
 * Mobile-optimized category banner card.
 * Uses ContentScale.FillWidth and proportional wrap height so that 2400x346 / 2400x406
 * website banners display 100% in full without being cropped on the sides.
 * If bannerUrl is null or blank, nothing is rendered (never shows fallback icons or placeholders).
 */
@Composable
fun CategoryBannerCard(
    categoryName: String,
    bannerUrl: String?,
    modifier: Modifier = Modifier
) {
    if (bannerUrl.isNullOrBlank()) return

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp)),
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = Surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.White),
            contentAlignment = Alignment.Center
        ) {
            SubcomposeAsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(bannerUrl)
                    .crossfade(true)
                    .build(),
                contentDescription = categoryName,
                contentScale = ContentScale.FillWidth, // Fits full width and height with 0% cropped!
                modifier = Modifier
                    .fillMaxWidth()
                    .wrapContentHeight(),
                loading = {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(5.91f) // Matches exact 2400x406 ratio while loading
                            .background(Color(0xFFE2E8F0)),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = GreenPrimary
                        )
                    }
                },
                error = {
                    // Never show any placeholder or icon if error occurs
                }
            )
        }
    }
}

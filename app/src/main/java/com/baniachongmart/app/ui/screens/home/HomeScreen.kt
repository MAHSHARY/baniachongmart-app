package com.baniachongmart.app.ui.screens.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.content.Intent
import android.net.Uri
import com.baniachongmart.app.BuildConfig
import com.baniachongmart.app.R
import com.baniachongmart.app.data.repository.CartRepository
import com.baniachongmart.app.data.repository.ProductRepository
import com.baniachongmart.app.data.util.AppUpdateManager
import com.baniachongmart.app.ui.components.*
import com.baniachongmart.app.ui.theme.*
import kotlinx.coroutines.launch

@Composable
fun HomeScreen(
    onProductClick: (Int) -> Unit,
    onNavigateToCart: () -> Unit,
    onNavigateToCategory: (Int, String) -> Unit,
    onNavigateToWishlist: () -> Unit = {},
    onNavigateToCategories: () -> Unit = {},
    viewModel: HomeViewModel = remember { HomeViewModel() }
) {
    val uiState by viewModel.uiState.collectAsState()
    val isRefreshing by viewModel.isRefreshing.collectAsState()
    val cartItems by CartRepository.cartItems.collectAsState()
    val totalCartCount = cartItems.sumOf { it.quantity }
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val bannerRepo = remember { ProductRepository() }
    val updateInfo by AppUpdateManager.updateState.collectAsState()

    // Background In-App Update Check on app start (direct flavor only for Play Store policy compliance)
    LaunchedEffect(Unit) {
        if (BuildConfig.ENABLE_EXTERNAL_UPDATE) {
            var currentVersion = ""
            val currentCode = try {
                val pInfo = context.packageManager.getPackageInfo(context.packageName, 0)
                currentVersion = pInfo.versionName ?: ""
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
                    pInfo.longVersionCode.toInt()
                } else {
                    @Suppress("DEPRECATION")
                    pInfo.versionCode
                }
            } catch (e: Exception) {
                2
            }
            AppUpdateManager.checkForUpdates(currentCode, currentVersion)
        }
    }

    if (BuildConfig.ENABLE_EXTERNAL_UPDATE && updateInfo != null) {
        UpdateDialog(
            updateInfo = updateInfo!!,
            onUpdateClick = {
                AppUpdateManager.startUpdateDownload(context, updateInfo!!.apkUrl)
            },
            onDismissClick = {
                AppUpdateManager.dismissUpdate()
            }
        )
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            CommonTopBar(
                cartCount = totalCartCount,
                onCartClick = onNavigateToCart,
                onWishlistClick = onNavigateToWishlist
            )
        },
        containerColor = Background
    ) { innerPadding ->
        if (uiState.isLoading && uiState.categories.isEmpty()) {
            LoadingSpinner(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            )
        } else {
            PullToRefreshWrapper(
                isRefreshing = isRefreshing,
                onRefresh = { viewModel.refresh() },
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    contentPadding = PaddingValues(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                // Search bar
                item(span = { GridItemSpan(2) }) {
                    SearchBarComponent(
                        query = uiState.searchQuery,
                        onQueryChange = viewModel::onSearchQueryChanged,
                        onSearch = viewModel::performSearch
                    )
                }

                // Banner
                item(span = { GridItemSpan(2) }) {
                    BannerCarousel(
                        refreshSignal = isRefreshing,
                        onRemoteBannerClick = { banner ->
                            val openExternalUrl: (String?) -> Unit = { url ->
                                if (!url.isNullOrBlank()) {
                                    try {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                    } catch (_: Exception) {}
                                }
                            }

                            val catSlug = banner.categorySlug
                            val prodSlug = banner.productSlug
                            if (!catSlug.isNullOrBlank()) {
                                val decodedCat = try {
                                    Uri.decode(catSlug).lowercase()
                                } catch (_: Exception) {
                                    catSlug.lowercase()
                                }
                                val matchedCat = uiState.categories.find {
                                    it.slug.equals(catSlug, ignoreCase = true) ||
                                        it.slug.equals(decodedCat, ignoreCase = true)
                                }
                                if (matchedCat != null) {
                                    onNavigateToCategory(matchedCat.id, matchedCat.cleanName)
                                } else {
                                    openExternalUrl(banner.linkUrl)
                                }
                            } else if (!prodSlug.isNullOrBlank()) {
                                coroutineScope.launch {
                                    val product = bannerRepo.getProductBySlug(prodSlug, banner.linkUrl).getOrNull()
                                    if (product != null) {
                                        onProductClick(product.id)
                                    } else {
                                        openExternalUrl(banner.linkUrl)
                                    }
                                }
                            } else {
                                openExternalUrl(banner.linkUrl)
                            }
                        }
                    )
                }

                // Category header & Horizontal Category Chips
                item(span = { GridItemSpan(2) }) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(width = 4.dp, height = 18.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(AmberSecondary)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "ক্যাটাগরি সমূহ",
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = TextPrimary
                                )
                            }

                            if (uiState.selectedCategory != null) {
                                Text(
                                    text = "সব পণ্য দেখুন →",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = AmberSecondary,
                                    modifier = Modifier.clickable {
                                        viewModel.filterByCategory(null)
                                    }
                                )
                            } else {
                                Text(
                                    text = "সব দেখুন →",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = AmberSecondary,
                                    modifier = Modifier.clickable {
                                        onNavigateToCategories()
                                    }
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        LazyRow(
                            modifier = Modifier.height(104.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(horizontal = 2.dp)
                        ) {
                            // "সব পণ্য" (Shob Ponno) with custom All Products icon
                            item {
                                val isSelected = uiState.selectedCategory == null
                                HomeCategoryIconChip(
                                    title = "সব পণ্য",
                                    iconSpec = CategoryIconSpec(
                                        iconRes = R.drawable.ic_cat_all,
                                        containerColor = GreenContainer
                                    ),
                                    isSelected = isSelected,
                                    onClick = { viewModel.filterByCategory(null) }
                                )
                            }

                            items(uiState.categories, key = { it.id }) { category ->
                                val isSelected = uiState.selectedCategory?.id == category.id
                                val iconSpec = remember(category.id, category.slug, category.cleanName) {
                                    CategoryIconProvider.resolve(category.slug, category.cleanName)
                                }
                                HomeCategoryIconChip(
                                    title = category.cleanName,
                                    iconSpec = iconSpec,
                                    isSelected = isSelected,
                                    onClick = { viewModel.filterByCategory(category) }
                                )
                            }
                        }
                    }
                }

                // Custom Daraz-style Loading Indicator
                if (uiState.isLoading) {
                    item(span = { GridItemSpan(2) }) {
                        LoadingSpinner(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(260.dp)
                        )
                    }
                } else if (uiState.searchQuery.isNotBlank()) {
                    // Search results view
                    item(span = { GridItemSpan(2) }) {
                        Text(
                            text = "অনুসন্ধানের ফলাফল (\"${uiState.searchQuery}\")",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }

                    if (uiState.isSearching) {
                        item(span = { GridItemSpan(2) }) {
                            LoadingSpinner(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(180.dp)
                            )
                        }
                    } else if (uiState.searchResults.isEmpty()) {
                        item(span = { GridItemSpan(2) }) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(150.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(text = "কোনো পণ্য পাওয়া যায়নি!", color = TextSecondary, fontSize = 14.sp)
                            }
                        }
                    } else {
                        items(uiState.searchResults) { product ->
                            ProductCard(
                                product = product,
                                onClick = { onProductClick(product.id) },
                                onAddToCart = { qty -> CartRepository.addToCart(product, quantity = qty) }
                            )
                        }
                    }
                } else if (uiState.selectedCategory != null) {
                    // Single category view
                    val currentCat = uiState.selectedCategory!!

                    item(span = { GridItemSpan(2) }) {
                        CategoryBannerCard(
                            categoryId = currentCat.id,
                            categoryName = currentCat.cleanName,
                            slug = currentCat.slug,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp, bottom = 4.dp)
                        )
                    }

                    item(span = { GridItemSpan(2) }) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${currentCat.cleanName} এর সকল পণ্য",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                        }
                    }

                    if (uiState.singleCategoryProducts.isEmpty()) {
                        item(span = { GridItemSpan(2) }) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(150.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(text = "এই ক্যাটাগরিতে কোনো পণ্য নেই!", color = TextSecondary, fontSize = 14.sp)
                            }
                        }
                    } else {
                        items(uiState.singleCategoryProducts) { product ->
                            ProductCard(
                                product = product,
                                onClick = { onProductClick(product.id) },
                                onAddToCart = { qty -> CartRepository.addToCart(product, quantity = qty) }
                            )
                        }
                    }
                } else {
                    // Under "সব পণ্য" (Shob Ponno): 2 products per category!
                    uiState.categoryProducts.forEach { itemGroup ->
                        val cat = itemGroup.category
                        val prods = itemGroup.products

                        if (prods.isNotEmpty()) {
                            // Category Section Header
                            item(span = { GridItemSpan(2) }) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 16.dp, bottom = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(width = 4.dp, height = 18.dp)
                                                .clip(RoundedCornerShape(2.dp))
                                                .background(AmberSecondary)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = cat.cleanName,
                                            fontSize = 17.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = TextPrimary
                                        )
                                    }

                                    Text(
                                        text = "সব দেখুন →",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = AmberSecondary,
                                        modifier = Modifier.clickable {
                                            onNavigateToCategory(cat.id, cat.cleanName)
                                        }
                                    )
                                }
                            }

                            // Exactly 2 products for this category
                            items(prods) { product ->
                                ProductCard(
                                    product = product,
                                    onClick = { onProductClick(product.id) },
                                    onAddToCart = { qty -> CartRepository.addToCart(product, quantity = qty) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
}

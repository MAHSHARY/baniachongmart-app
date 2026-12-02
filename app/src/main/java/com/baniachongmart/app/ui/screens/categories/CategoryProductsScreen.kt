package com.baniachongmart.app.ui.screens.categories

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.baniachongmart.app.data.model.Product
import com.baniachongmart.app.data.repository.AppCache
import com.baniachongmart.app.data.repository.CartRepository
import com.baniachongmart.app.data.repository.PreferenceManager
import com.baniachongmart.app.data.repository.ProductRepository
import com.baniachongmart.app.ui.components.CategoryBannerCard
import com.baniachongmart.app.ui.components.CategoryBannerProvider
import com.baniachongmart.app.ui.components.LoadingSpinner
import com.baniachongmart.app.ui.components.ProductCard
import com.baniachongmart.app.ui.components.PullToRefreshWrapper
import com.baniachongmart.app.ui.theme.AmberSecondary
import com.baniachongmart.app.ui.theme.Background
import com.baniachongmart.app.ui.theme.GreenPrimary
import com.baniachongmart.app.ui.theme.Surface
import com.baniachongmart.app.ui.theme.TextPrimary
import com.baniachongmart.app.ui.theme.TextSecondary
import kotlinx.coroutines.launch

enum class CategorySortOption(val label: String) {
    DEFAULT("সবগুলো"),
    PRICE_LOW("কম দাম"),
    PRICE_HIGH("বেশি দাম"),
    ON_SALE("অফার"),
    IN_STOCK("স্টকে আছে")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoryProductsScreen(
    categoryId: Int,
    categoryName: String,
    onBackClick: () -> Unit,
    onProductClick: (Int) -> Unit,
    onNavigateToCart: () -> Unit,
    onNavigateToWishlist: () -> Unit = {}
) {
    val repository = remember { ProductRepository() }
    val scope = rememberCoroutineScope()
    var products by remember { mutableStateOf<List<Product>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var isRefreshing by remember { mutableStateOf(false) }
    var isLoadingMore by remember { mutableStateOf(false) }
    var selectedSort by remember { mutableStateOf(CategorySortOption.DEFAULT) }

    val displayedProducts = remember(products, selectedSort) {
        when (selectedSort) {
            CategorySortOption.DEFAULT -> products
            CategorySortOption.PRICE_LOW -> products.sortedBy { it.minPrice }
            CategorySortOption.PRICE_HIGH -> products.sortedByDescending { it.minPrice }
            CategorySortOption.ON_SALE -> products.filter { it.onSale }
            CategorySortOption.IN_STOCK -> products.filter { it.isInStock }
        }
    }

    val wishlistIds by PreferenceManager.wishlistIds.collectAsState()

    val categoryTotalCount = remember(categoryId) {
        AppCache.categories?.find { it.id == categoryId }?.count ?: 0
    }

    val categorySlug = remember(categoryId) {
        AppCache.categories?.find { it.id == categoryId }?.slug ?: ""
    }

    val cartItems by CartRepository.cartItems.collectAsState()
    val totalCartCount = cartItems.sumOf { it.quantity }

    var bannerUrl by remember(categoryId) {
        mutableStateOf(CategoryBannerProvider.getBannerUrl(categoryId = categoryId, slug = categorySlug))
    }

    LaunchedEffect(categoryId) {
        val liveUrl = CategoryBannerProvider.fetchLiveCategoryBanner(categoryId = categoryId, slug = categorySlug)
        if (!liveUrl.isNullOrBlank() && liveUrl != bannerUrl) {
            bannerUrl = liveUrl
        }
    }

    val loadProducts: (Boolean) -> Unit = { forceRefresh ->
        scope.launch {
            if (forceRefresh) {
                isRefreshing = true
                launch {
                    val freshBanner = CategoryBannerProvider.fetchLiveCategoryBanner(
                        categoryId = categoryId,
                        slug = categorySlug,
                        forceRefresh = true
                    )
                    if (!freshBanner.isNullOrBlank()) {
                        bannerUrl = freshBanner
                    }
                }
            } else if (products.isEmpty()) {
                isLoading = true
            }
            repository.getAllProductsForCategory(
                categoryId = categoryId,
                forceRefresh = forceRefresh,
                onProgress = { loadedList, isComplete ->
                    products = loadedList
                    isLoading = false
                    isRefreshing = false
                    isLoadingMore = !isComplete
                }
            )
            isLoading = false
            isRefreshing = false
            isLoadingMore = false
        }
    }

    LaunchedEffect(categoryId) {
        loadProducts(false)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = categoryName,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        fontSize = 18.sp
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = Color.White
                        )
                    }
                },
                actions = {
                    Box(modifier = Modifier.padding(4.dp)) {
                        IconButton(onClick = onNavigateToWishlist) {
                            Icon(
                                imageVector = Icons.Default.Favorite,
                                contentDescription = "Wishlist",
                                tint = Color.White
                            )
                        }
                        if (wishlistIds.isNotEmpty()) {
                            Badge(
                                containerColor = Color(0xFFEF4444),
                                contentColor = Color.White,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .offset(x = (-4).dp, y = 4.dp)
                            ) {
                                Text(text = wishlistIds.size.toString(), fontSize = 10.sp)
                            }
                        }
                    }

                    Box(modifier = Modifier.padding(4.dp)) {
                        IconButton(onClick = onNavigateToCart) {
                            Icon(
                                imageVector = Icons.Default.ShoppingCart,
                                contentDescription = "Cart",
                                tint = Color.White
                            )
                        }
                        if (totalCartCount > 0) {
                            Badge(
                                containerColor = AmberSecondary,
                                contentColor = Color.White,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .offset(x = (-4).dp, y = 4.dp)
                            ) {
                                Text(text = totalCartCount.toString(), fontSize = 10.sp)
                            }
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = GreenPrimary)
            )
        },
        containerColor = Background
    ) { innerPadding ->
        PullToRefreshWrapper(
            isRefreshing = isRefreshing,
            onRefresh = { loadProducts(true) },
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (isLoading) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp)
                ) {
                    if (!bannerUrl.isNullOrBlank()) {
                        CategoryBannerCard(
                            categoryName = categoryName,
                            bannerUrl = bannerUrl,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(24.dp))
                    }
                    LoadingSpinner(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    )
                }
            } else if (products.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (!bannerUrl.isNullOrBlank()) {
                        CategoryBannerCard(
                            categoryName = categoryName,
                            bannerUrl = bannerUrl,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(40.dp))
                    }
                    Text(
                        text = "এই ক্যাটাগরিতে বর্তমানে কোনো পণ্য নেই!",
                        color = TextSecondary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    contentPadding = PaddingValues(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    // 1. Mobile Auto-Optimized Category Banner (only if banner exists)
                    if (!bannerUrl.isNullOrBlank()) {
                        item(span = { GridItemSpan(2) }) {
                            CategoryBannerCard(
                                categoryName = categoryName,
                                bannerUrl = bannerUrl,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 2.dp)
                            )
                        }
                    }

                    // 2. Section Subtitle: Total Product Count
                    item(span = { GridItemSpan(2) }) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(vertical = 4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(width = 4.dp, height = 16.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(AmberSecondary)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            val countText = if (isLoadingMore && products.isNotEmpty()) {
                                if (categoryTotalCount > products.size) {
                                    "সকল পণ্য ($categoryTotalCount টির মধ্যে ${products.size} টি লোড হয়েছে...)"
                                } else {
                                    "সকল পণ্য (${products.size} টি... লোড হচ্ছে)"
                                }
                            } else {
                                "সকল পণ্য (${displayedProducts.size} টি)"
                            }
                            Text(
                                text = countText,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                        }
                    }

                    // 2.5 Sort & Filter Chips
                    item(span = { GridItemSpan(2) }) {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(vertical = 2.dp)
                        ) {
                            items(CategorySortOption.entries) { option ->
                                val isSelected = selectedSort == option
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(20.dp))
                                        .background(if (isSelected) GreenPrimary else Surface)
                                        .clickable { selectedSort = option }
                                        .padding(horizontal = 12.dp, vertical = 6.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = option.label,
                                        fontSize = 12.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) Color.White else TextPrimary
                                    )
                                }
                            }
                        }
                    }

                    // 3. Category Products
                    if (displayedProducts.isEmpty()) {
                        item(span = { GridItemSpan(2) }) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(140.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "এই ফিল্টারে কোনো পণ্য পাওয়া যায়নি!",
                                    color = TextSecondary,
                                    fontSize = 14.sp
                                )
                            }
                        }
                    } else {
                        items(displayedProducts, key = { it.id }) { product ->
                            ProductCard(
                                product = product,
                                onClick = { onProductClick(product.id) },
                                onAddToCart = { qty -> CartRepository.addToCart(product, quantity = qty) }
                            )
                        }
                    }

                    // 4. Loading More Footer Indicator
                    if (isLoadingMore) {
                        item(span = { GridItemSpan(2) }) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 16.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = GreenPrimary
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "আরও পণ্য লোড হচ্ছে...",
                                    fontSize = 12.5.sp,
                                    color = TextSecondary,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

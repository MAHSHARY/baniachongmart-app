package com.baniachongmart.app.ui.screens.categories

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.baniachongmart.app.data.model.Category
import com.baniachongmart.app.data.repository.AppCache
import com.baniachongmart.app.data.repository.CartRepository
import com.baniachongmart.app.data.repository.ProductRepository
import com.baniachongmart.app.ui.components.BottomMintWaveBackdrop
import com.baniachongmart.app.ui.components.CategoryIconProvider
import com.baniachongmart.app.ui.components.CommonTopBar
import com.baniachongmart.app.ui.components.LoadingSpinner
import com.baniachongmart.app.ui.components.PullToRefreshWrapper
import com.baniachongmart.app.ui.theme.*
import kotlinx.coroutines.launch

@Composable
fun CategoriesScreen(
    onCategoryClick: (Int, String) -> Unit,
    onNavigateToCart: () -> Unit,
    onNavigateToWishlist: () -> Unit = {}
) {
    val repository = remember { ProductRepository() }
    val scope = rememberCoroutineScope()
    val syncedCategories by AppCache.categoriesFlow.collectAsState()
    var localCategories by remember { mutableStateOf<List<Category>>(AppCache.categories ?: emptyList()) }
    val categories = if (syncedCategories.isNotEmpty()) syncedCategories else localCategories
    var isLoading by remember { mutableStateOf(categories.isEmpty()) }
    var isRefreshing by remember { mutableStateOf(false) }

    val cartItems by CartRepository.cartItems.collectAsState()
    val totalCartCount = cartItems.sumOf { it.quantity }

    val loadCategories: (Boolean) -> Unit = { forceRefresh ->
        scope.launch {
            if (forceRefresh) isRefreshing = true else if (categories.isEmpty()) isLoading = true
            val res = repository.getCategories(forceRefresh = forceRefresh)
            localCategories = res.getOrDefault(emptyList())
            isLoading = false
            isRefreshing = false
        }
    }

    LaunchedEffect(Unit) {
        loadCategories(false)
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
        containerColor = Color.White
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.White)
                .padding(innerPadding)
        ) {
            BottomMintWaveBackdrop(
                modifier = Modifier.align(Alignment.BottomCenter)
            )

            PullToRefreshWrapper(
                isRefreshing = isRefreshing,
                onRefresh = { loadCategories(true) },
                modifier = Modifier.fillMaxSize()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp)
                ) {
                    Spacer(modifier = Modifier.height(10.dp))

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(width = 4.dp, height = 20.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(AmberSecondary)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "সকল ক্যাটাগরি (${categories.size} টি)",
                            fontSize = 19.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF0F172A)
                        )
                    }

                    Spacer(modifier = Modifier.height(3.dp))

                    Text(
                        text = "আপনার পছন্দের বিভাগ থেকে কেনাকাটা করুন",
                        fontSize = 12.5.sp,
                        color = Color(0xFF64748B)
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    if (isLoading) {
                        LoadingSpinner(modifier = Modifier.fillMaxSize())
                    } else {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(2),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            contentPadding = PaddingValues(bottom = 32.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(categories, key = { it.id }) { category ->
                                val iconSpec = remember(category.id, category.slug, category.cleanName) {
                                    CategoryIconProvider.resolve(category.slug, category.cleanName)
                                }

                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable { onCategoryClick(category.id, category.cleanName) },
                                    shape = RoundedCornerShape(16.dp),
                                    color = Color(0xFFF0F8F2),
                                    border = BorderStroke(1.dp, Color(0xFFE0EFE5)),
                                    shadowElevation = 0.5.dp
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 10.dp, vertical = 16.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Box(
                                            modifier = Modifier.size(68.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Image(
                                                painter = painterResource(id = iconSpec.iconRes),
                                                contentDescription = category.cleanName,
                                                contentScale = ContentScale.Fit,
                                                modifier = Modifier.size(62.dp)
                                            )
                                        }

                                        Spacer(modifier = Modifier.height(10.dp))

                                        Text(
                                            text = category.cleanName,
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF1E293B),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            textAlign = TextAlign.Center
                                        )

                                        Spacer(modifier = Modifier.height(2.dp))

                                        Text(
                                            text = "${category.count} টি পণ্য",
                                            fontSize = 11.5.sp,
                                            color = Color(0xFF64748B),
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
    }
}

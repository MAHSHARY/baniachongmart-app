package com.baniachongmart.app.ui.screens.categories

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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.baniachongmart.app.data.model.Category
import com.baniachongmart.app.data.repository.AppCache
import com.baniachongmart.app.data.repository.CartRepository
import com.baniachongmart.app.data.repository.ProductRepository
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
        containerColor = Background
    ) { innerPadding ->
        PullToRefreshWrapper(
            isRefreshing = isRefreshing,
            onRefresh = { loadCategories(true) },
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp)
            ) {
            Spacer(modifier = Modifier.height(16.dp))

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
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
            }

            Text(
                text = "আপনার পছন্দের বিভাগ থেকে কেনাকাটা করুন",
                fontSize = 13.sp,
                color = TextSecondary
            )

            Spacer(modifier = Modifier.height(16.dp))

            if (isLoading) {
                LoadingSpinner(modifier = Modifier.fillMaxSize())
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(categories) { category ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onCategoryClick(category.id, category.cleanName) },
                            colors = CardDefaults.cardColors(containerColor = Surface),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(80.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(GreenContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (category.imageUrl.isNotBlank()) {
                                        AsyncImage(
                                            model = category.imageUrl,
                                            contentDescription = category.cleanName,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        Text(
                                            text = category.cleanName.take(2).uppercase(),
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 20.sp,
                                            color = GreenDark
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                Text(
                                    text = category.cleanName,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )

                                Text(
                                    text = "${category.count} টি পণ্য",
                                    fontSize = 12.sp,
                                    color = TextSecondary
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

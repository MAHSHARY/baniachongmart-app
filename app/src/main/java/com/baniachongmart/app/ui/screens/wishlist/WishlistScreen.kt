package com.baniachongmart.app.ui.screens.wishlist

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.baniachongmart.app.data.model.Product
import com.baniachongmart.app.data.repository.CartRepository
import com.baniachongmart.app.data.repository.PreferenceManager
import com.baniachongmart.app.data.repository.ProductRepository
import com.baniachongmart.app.ui.components.LoadingSpinner
import com.baniachongmart.app.ui.components.ProductCard
import com.baniachongmart.app.ui.theme.*
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WishlistScreen(
    onBackClick: () -> Unit,
    onProductClick: (Int) -> Unit,
    onNavigateToCart: () -> Unit,
    onNavigateToHome: () -> Unit
) {
    val repository = remember { ProductRepository() }
    val scope = rememberCoroutineScope()
    val wishlistIds by PreferenceManager.wishlistIds.collectAsState()
    val cartItems by CartRepository.cartItems.collectAsState()
    val totalCartCount = cartItems.sumOf { it.quantity }

    var products by remember { mutableStateOf<List<Product>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }

    LaunchedEffect(wishlistIds) {
        if (wishlistIds.isEmpty()) {
            products = emptyList()
            isLoading = false
            return@LaunchedEffect
        }

        isLoading = true
        scope.launch {
            val list = mutableListOf<Product>()
            for (id in wishlistIds) {
                val res = repository.getProductDetails(id)
                res.getOrNull()?.let { list.add(it) }
            }
            products = list
            isLoading = false
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(text = "পছন্দের তালিকা (${wishlistIds.size})", fontWeight = FontWeight.Bold, color = Color.White) },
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
                    Box(modifier = Modifier.padding(8.dp)) {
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
                                modifier = Modifier.align(Alignment.TopEnd).offset(x = (-2).dp, y = 4.dp)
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
        if (isLoading && products.isEmpty()) {
            LoadingSpinner(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            )
        } else if (wishlistIds.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(24.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.FavoriteBorder,
                        contentDescription = "Empty Wishlist",
                        tint = TextTertiary,
                        modifier = Modifier.size(70.dp)
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "পছন্দের তালিকা খালি!",
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "পণ্য দেখার সময় ❤️ আইকনে ট্যাপ করে পছন্দের তালিকায় রাখুন",
                        fontSize = 13.sp,
                        color = TextSecondary,
                        lineHeight = 18.sp
                    )
                    Spacer(modifier = Modifier.height(18.dp))
                    Button(
                        onClick = onNavigateToHome,
                        colors = ButtonDefaults.buttonColors(containerColor = GreenPrimary),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(text = "কেনাকাটা শুরু করুন", color = Color.White)
                    }
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                contentPadding = PaddingValues(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                items(products) { product ->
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

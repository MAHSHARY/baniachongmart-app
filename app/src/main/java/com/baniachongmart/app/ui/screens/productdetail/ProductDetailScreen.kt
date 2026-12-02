package com.baniachongmart.app.ui.screens.productdetail

import android.content.Intent
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.baniachongmart.app.data.model.Product
import com.baniachongmart.app.data.model.ProductVariationDetails
import com.baniachongmart.app.data.model.cleanHtml
import com.baniachongmart.app.data.repository.CartRepository
import com.baniachongmart.app.data.repository.PreferenceManager
import com.baniachongmart.app.data.repository.ProductRepository
import com.baniachongmart.app.ui.components.LoadingSpinner
import com.baniachongmart.app.ui.components.ProductCard
import com.baniachongmart.app.ui.components.PullToRefreshWrapper
import com.baniachongmart.app.ui.theme.*
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun ProductDetailScreen(
    productId: Int,
    onBackClick: () -> Unit,
    onNavigateToCart: () -> Unit,
    onNavigateToCheckout: () -> Unit,
    onProductClick: (Int) -> Unit = {}
) {
    val repository = remember { ProductRepository() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var product by remember { mutableStateOf<Product?>(null) }
    var variations by remember { mutableStateOf<List<ProductVariationDetails>>(emptyList()) }
    var relatedProducts by remember { mutableStateOf<List<Product>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var isRefreshing by remember { mutableStateOf(false) }
    var quantity by remember { mutableIntStateOf(1) }
    var selectedVariation by remember { mutableStateOf<String?>(null) }
    var selectedVariationId by remember { mutableStateOf<Int?>(null) }
    var currentPrice by remember { mutableDoubleStateOf(0.0) }
    var currentRegularPrice by remember { mutableDoubleStateOf(0.0) }
    var isItemInStock by remember { mutableStateOf(true) }

    val cartItems by CartRepository.cartItems.collectAsState()
    val totalCartCount = cartItems.sumOf { it.quantity }
    val wishlistIds by PreferenceManager.wishlistIds.collectAsState()
    val isWishlisted = wishlistIds.contains(productId)

    val loadProductDetails: (Boolean) -> Unit = { forceRefresh ->
        scope.launch {
            if (forceRefresh) isRefreshing = true else isLoading = true
            val res = repository.getProductDetails(productId, forceRefresh = forceRefresh)
            val p = res.getOrNull()
            product = p
            if (p != null) {
                currentPrice = p.displayPrice
                currentRegularPrice = p.displayRegularPrice
                isItemInStock = p.isInStock

                // Fetch real WooCommerce variations ONLY if this is a variable product
                if (p.variations.isNotEmpty()) {
                    val varDetails = repository.getProductVariations(p, forceRefresh = forceRefresh)
                    variations = varDetails

                    // Select first variation if available
                    val firstTerm = p.attributes.firstOrNull()?.terms?.firstOrNull()?.name
                    if (firstTerm != null) {
                        selectedVariation = firstTerm
                        val match = varDetails.find { it.attributeValue.equals(firstTerm, ignoreCase = true) }
                        if (match != null) {
                            selectedVariationId = match.id
                            currentPrice = match.price
                            currentRegularPrice = match.regularPrice
                            isItemInStock = match.isInStock
                        }
                    }
                } else {
                    variations = emptyList()
                    selectedVariation = null
                    selectedVariationId = null
                }

                // Load related products from primary category
                val primaryCatId = p.categories.firstOrNull()?.id
                if (primaryCatId != null) {
                    val relRes = repository.getProducts(categoryId = primaryCatId, perPage = 10, forceRefresh = forceRefresh)
                    relatedProducts = relRes.getOrDefault(emptyList())
                        .filter { it.id != p.id }
                        .take(6)
                }
            }
            isLoading = false
            isRefreshing = false
        }
    }

    LaunchedEffect(productId) {
        loadProductDetails(false)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(text = "পণ্যের বিবরণ", fontWeight = FontWeight.Bold, color = Color.White) },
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
                    IconButton(onClick = {
                        val productUrl = if (!product?.slug.isNullOrBlank()) {
                            "https://baniachongmart.com/product/${product?.slug}/"
                        } else {
                            "https://baniachongmart.com/"
                        }
                        val shareText = "${product?.cleanName ?: "বানিয়াচং মার্ট পণ্য"}\nমূল্য: ৳ ${currentPrice.toInt()}\nঅর্ডার করতে ভিজিট করুন: $productUrl"
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, product?.cleanName ?: "পণ্য")
                            putExtra(Intent.EXTRA_TEXT, shareText)
                        }
                        context.startActivity(Intent.createChooser(shareIntent, "পণ্য শেয়ার করুন"))
                    }) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = "Share",
                            tint = Color.White
                        )
                    }

                    IconButton(onClick = { PreferenceManager.toggleWishlist(productId) }) {
                        Icon(
                            imageVector = if (isWishlisted) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = "Wishlist",
                            tint = if (isWishlisted) Color(0xFFFF5252) else Color.White
                        )
                    }

                    Box(modifier = Modifier.clickable { onNavigateToCart() }.padding(12.dp)) {
                        Icon(
                            imageVector = Icons.Default.ShoppingCart,
                            contentDescription = "Cart",
                            tint = Color.White
                        )
                        if (totalCartCount > 0) {
                            Badge(
                                containerColor = AmberSecondary,
                                contentColor = Color.White,
                                modifier = Modifier.align(Alignment.TopEnd).offset(x = 4.dp, y = (-4).dp)
                            ) {
                                Text(text = totalCartCount.toString(), fontSize = 10.sp)
                            }
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = GreenPrimary)
            )
        },
        bottomBar = {
            if (product != null) {
                Surface(
                    color = Surface,
                    shadowElevation = 8.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = {
                                product?.let {
                                    CartRepository.addToCart(
                                        product = it,
                                        quantity = quantity,
                                        variation = if (it.variations.isNotEmpty()) selectedVariation else null,
                                        variationId = if (it.variations.isNotEmpty()) selectedVariationId else null,
                                        unitPrice = currentPrice
                                    )
                                }
                            },
                            enabled = isItemInStock,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = GreenContainer,
                                disabledContainerColor = SurfaceVariant
                            ),
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Text(
                                text = if (isItemInStock) "কার্টে রাখুন" else "স্টক নেই",
                                color = if (isItemInStock) GreenDark else TextTertiary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                        }

                        Button(
                            onClick = {
                                product?.let {
                                    CartRepository.addToCart(
                                        product = it,
                                        quantity = quantity,
                                        variation = if (it.variations.isNotEmpty()) selectedVariation else null,
                                        variationId = if (it.variations.isNotEmpty()) selectedVariationId else null,
                                        unitPrice = currentPrice
                                    )
                                    onNavigateToCheckout()
                                }
                            },
                            enabled = isItemInStock,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AmberSecondary,
                                disabledContainerColor = TextTertiary.copy(alpha = 0.4f)
                            ),
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Text(
                                text = if (isItemInStock) "এখনই কিনুন" else "স্টক শেষ",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                        }
                    }
                }
            }
        },
        containerColor = Background
    ) { innerPadding ->
        PullToRefreshWrapper(
            isRefreshing = isRefreshing,
            onRefresh = { loadProductDetails(true) },
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (isLoading) {
                LoadingSpinner(modifier = Modifier.fillMaxSize())
            } else if (product == null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = "পণ্যটি লোড করা সম্ভব হয়নি!", color = TextSecondary)
                }
            } else {
                val item = product!!
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                ) {
                // Product Image Gallery (supports multiple images with swipe + indicators)
                val galleryUrls = remember(item.id, item.images) {
                    item.images.mapNotNull { it.src.takeIf { s -> s.isNotBlank() } }
                        .ifEmpty { listOf(item.mainImageUrl) }
                }
                val pagerState = rememberPagerState(pageCount = { galleryUrls.size })

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(270.dp)
                        .background(Surface)
                ) {
                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier.fillMaxSize()
                    ) { page ->
                        AsyncImage(
                            model = galleryUrls[page],
                            contentDescription = "${item.cleanName} ${page + 1}",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    if (galleryUrls.size > 1) {
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 10.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.Black.copy(alpha = 0.25f))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            repeat(galleryUrls.size) { index ->
                                val active = pagerState.currentPage == index
                                Box(
                                    modifier = Modifier
                                        .padding(horizontal = 3.dp)
                                        .size(if (active) 8.dp else 6.dp)
                                        .clip(CircleShape)
                                        .background(if (active) Color.White else Color.White.copy(alpha = 0.5f))
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(10.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.Black.copy(alpha = 0.45f))
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = "${pagerState.currentPage + 1}/${galleryUrls.size}",
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    // Title
                    Text(
                        text = item.cleanName,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    // Dynamic Price & Stock Status (Updates on variation/weight change!)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = "৳ ${currentPrice.toInt()}",
                                fontSize = 24.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = GreenPrimary
                            )

                            if (currentRegularPrice > currentPrice) {
                                Text(
                                    text = "৳ ${currentRegularPrice.toInt()}",
                                    fontSize = 14.sp,
                                    color = TextTertiary,
                                    textDecoration = TextDecoration.LineThrough
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (isItemInStock) GreenContainer else ErrorContainer)
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = if (isItemInStock) "স্টকে আছে" else "স্টক আউট",
                                color = if (isItemInStock) GreenDark else ErrorRed,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }
                    }

                    // Product Attributes / Variations (e.g. Weight / ওজন, Size, Volume, etc.)
                    // Only display variation selector buttons if the product actually has variations!
                    if (item.variations.isNotEmpty() && item.attributes.isNotEmpty()) {
                        item.attributes.forEach { attribute ->
                            val attrTitle = when (attribute.name.lowercase().trim()) {
                                "weight" -> "ওজন (Weight)"
                                "size" -> "সাইজ (Size)"
                                "color" -> "রং (Color)"
                                "volume" -> "পরিমাণ (Volume)"
                                else -> attribute.name.replaceFirstChar { it.uppercase() }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            Text(
                                text = "$attrTitle নির্বাচন করুন:",
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp,
                                color = TextPrimary
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items(attribute.terms) { term ->
                                    val isSelected = selectedVariation == term.name
                                    // Look up variation price for this term
                                    val termVar = variations.find { it.attributeValue.equals(term.name, ignoreCase = true) }
                                    val termPriceText = if (termVar != null) " (৳${termVar.price.toInt()})" else ""

                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (isSelected) GreenPrimary else Surface)
                                            .border(
                                                width = 1.5.dp,
                                                color = if (isSelected) GreenPrimary else OutlineColor,
                                                shape = RoundedCornerShape(8.dp)
                                            )
                                            .clickable {
                                                selectedVariation = term.name
                                                if (termVar != null) {
                                                    selectedVariationId = termVar.id
                                                    currentPrice = termVar.price
                                                    currentRegularPrice = termVar.regularPrice
                                                    isItemInStock = termVar.isInStock
                                                }
                                            }
                                            .padding(horizontal = 14.dp, vertical = 8.dp)
                                    ) {
                                        Text(
                                            text = "${term.name}$termPriceText",
                                            fontSize = 13.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSelected) Color.White else TextPrimary
                                        )
                                    }
                                }
                            }
                        }
                    } else if (!item.weight.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(14.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(GreenContainer)
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "ওজন (Weight): ",
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp,
                                color = GreenDark
                            )
                            Text(
                                text = "${item.weight} kg",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = GreenDark
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Quantity selector
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "পরিমাণ:",
                            fontWeight = FontWeight.Medium,
                            fontSize = 14.sp,
                            color = TextPrimary
                        )

                        Spacer(modifier = Modifier.width(16.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .border(1.dp, OutlineColor, RoundedCornerShape(6.dp))
                                .background(Surface)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .background(SurfaceVariant)
                                    .clickable { if (quantity > 1) quantity-- },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Remove, contentDescription = "Decrease", tint = TextPrimary, modifier = Modifier.size(16.dp))
                            }

                            Text(
                                text = quantity.toString(),
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                modifier = Modifier.padding(horizontal = 14.dp)
                            )

                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .background(GreenPrimary)
                                    .clickable { quantity++ },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Add, contentDescription = "Increase", tint = Color.White, modifier = Modifier.size(16.dp))
                            }
                        }

                        Spacer(modifier = Modifier.weight(1f))

                        Text(
                            text = "মোট: ৳ ${(currentPrice * quantity).toInt()}",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = GreenPrimary
                        )
                    }

                    Spacer(modifier = Modifier.height(20.dp))
                    HorizontalDivider(color = OutlineColor)
                    Spacer(modifier = Modifier.height(16.dp))

                    // Description
                    Text(
                        text = "পণ্যের বিবরণ",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = TextPrimary
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    val descText = item.cleanDescription.ifBlank { item.cleanShortDescription }.ifBlank { "বানিয়াচং মার্টের প্রিমিয়াম কোয়ালিটি পণ্য। ১০০% খাঁটি ও নির্ভেজাল।" }
                    Text(
                        text = descText,
                        fontSize = 14.sp,
                        color = TextSecondary,
                        lineHeight = 22.sp
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    // Dedicated Delivery Charge Card (বড়বাজার এর ভিতর ৪০৳, বড়বাজার এর বাহিরে ৫০৳)
                    Card(
                        shape = RoundedCornerShape(10.dp),
                        colors = CardDefaults.cardColors(containerColor = GreenContainer),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.LocalShipping,
                                    contentDescription = "Delivery",
                                    tint = GreenPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "ডেলিভারি চার্জ (Delivery Charge)",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = GreenDark
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(GreenPrimary)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "বড়বাজার এর ভিতর:",
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = TextPrimary
                                    )
                                }
                                Text(
                                    text = "৳ ৪০",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = GreenPrimary
                                )
                            }

                            Spacer(modifier = Modifier.height(6.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(AmberSecondary)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "বড়বাজার এর বাহিরে:",
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = TextPrimary
                                    )
                                }
                                Text(
                                    text = "৳ ৫০",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = AmberSecondary
                                )
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            Text(
                                text = "• বানিয়াচংয়ে দ্রুততম হোম ডেলিভারি ও ক্যাশ অন ডেলিভারি সুবিধা।",
                                fontSize = 12.sp,
                                color = TextSecondary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Product Specifications Summary Card
                    Card(
                        shape = RoundedCornerShape(10.dp),
                        colors = CardDefaults.cardColors(containerColor = SurfaceVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = "পণ্যের বৈশিষ্ট্য (Specifications)",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = TextPrimary
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            val categoryName = item.categories.firstOrNull()?.name?.cleanHtml() ?: "গ্রোসারি"
                            SpecificationRow(label = "ক্যাটাগরি", value = categoryName)

                            if (item.variations.isNotEmpty() && selectedVariation != null) {
                                SpecificationRow(label = "নির্বাচিত ওজন/সাইজ", value = selectedVariation!!)
                            } else if (!item.weight.isNullOrBlank()) {
                                SpecificationRow(label = "ওজন", value = "${item.weight} kg")
                            }

                            SpecificationRow(label = "একক মূল্য", value = "৳ ${currentPrice.toInt()}")
                            SpecificationRow(label = "ডেলিভারি চার্জ", value = "বড়বাজার ৪০৳ | বাহিরে ৫০৳")
                            SpecificationRow(label = "মূল্য পরিশোধ", value = "ক্যাশ অন ডেলিভারি (COD) / বিকাশ")
                        }
                    }

                    // Related Products Horizontal Carousel
                    if (relatedProducts.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(20.dp))

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(width = 4.dp, height = 18.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(AmberSecondary)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "সম্পর্কিত আরও পণ্য",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(relatedProducts, key = { it.id }) { relProduct ->
                                ProductCard(
                                    product = relProduct,
                                    onClick = { onProductClick(relProduct.id) },
                                    onAddToCart = { qty -> CartRepository.addToCart(relProduct, quantity = qty) },
                                    modifier = Modifier.width(160.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                    }
                }
            }
        }
    }
}
}

@Composable
fun SpecificationRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, fontSize = 13.sp, color = TextSecondary)
        Text(text = value, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
    }
}

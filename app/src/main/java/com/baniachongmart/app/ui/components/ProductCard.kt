package com.baniachongmart.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.baniachongmart.app.data.model.Product
import com.baniachongmart.app.data.model.cleanHtml
import com.baniachongmart.app.data.repository.PreferenceManager
import com.baniachongmart.app.ui.theme.*
import kotlinx.coroutines.delay

@Composable
fun ProductCard(
    product: Product,
    onClick: () -> Unit,
    onAddToCart: () -> Unit,
    modifier: Modifier = Modifier
) {
    var isAddedJustNow by remember { mutableStateOf(false) }
    val wishlistIds by PreferenceManager.wishlistIds.collectAsState()
    val isWishlisted = wishlistIds.contains(product.id)

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() },
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp)
        ) {
            // Product Image & Badges
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(130.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(SurfaceVariant)
            ) {
                AsyncImage(
                    model = product.mainImageUrl,
                    contentDescription = product.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )

                if (!product.isInStock) {
                    Box(
                        modifier = Modifier
                            .padding(6.dp)
                            .align(Alignment.TopStart)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color(0xFF64748B))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "স্টক নেই",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                } else if (product.onSale) {
                    Box(
                        modifier = Modifier
                            .padding(6.dp)
                            .align(Alignment.TopStart)
                            .clip(RoundedCornerShape(4.dp))
                            .background(AmberSecondary)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "অফার",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Wishlist / Favorite Heart Button (Top-Right)
                Box(
                    modifier = Modifier
                        .padding(6.dp)
                        .align(Alignment.TopEnd)
                        .size(28.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color.White.copy(alpha = 0.9f))
                        .clickable { PreferenceManager.toggleWishlist(product.id) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isWishlisted) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = "Favorite",
                        tint = if (isWishlisted) Color(0xFFEF4444) else TextSecondary,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Category tag
            val categoryName = product.categories.firstOrNull()?.name?.cleanHtml() ?: "Grocery"
            Text(
                text = categoryName,
                color = TextTertiary,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            // Product Name
            Text(
                text = product.cleanName,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
                color = TextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                lineHeight = 18.sp,
                modifier = Modifier.height(36.dp)
            )

            Spacer(modifier = Modifier.height(6.dp))

            // Price & Add to Cart Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f, fill = false)) {
                    Text(
                        text = product.formattedPriceDisplay,
                        fontSize = if (product.hasPriceRange) 13.sp else 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = GreenPrimary,
                        maxLines = 1
                    )

                    if (product.onSale && product.displayRegularPrice > product.displayPrice && !product.hasPriceRange) {
                        Text(
                            text = "৳ ${product.displayRegularPrice.toInt()}",
                            fontSize = 12.sp,
                            color = TextTertiary,
                            textDecoration = TextDecoration.LineThrough
                        )
                    }
                }

                // Add to Cart Button (opens detail page if product has variations or is out of stock)
                val requiresOptionChoice = product.hasPriceRange || product.variations.isNotEmpty()
                val buttonBg = when {
                    !product.isInStock -> SurfaceVariant
                    isAddedJustNow -> GreenPrimary
                    else -> AmberSecondary
                }
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(buttonBg)
                        .clickable {
                            if (!product.isInStock || requiresOptionChoice) {
                                onClick()
                            } else {
                                onAddToCart()
                                isAddedJustNow = true
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isAddedJustNow) Icons.Default.Check else Icons.Default.Add,
                        contentDescription = if (requiresOptionChoice) "Select Options" else "Add to Cart",
                        tint = if (product.isInStock) Color.White else TextTertiary,
                        modifier = Modifier.size(18.dp)
                    )
                }

                LaunchedEffect(isAddedJustNow) {
                    if (isAddedJustNow) {
                        delay(1200)
                        isAddedJustNow = false
                    }
                }
            }
        }
    }
}

package com.baniachongmart.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.outlined.ShoppingCart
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
import com.baniachongmart.app.data.repository.PreferenceManager
import com.baniachongmart.app.ui.theme.*
import kotlinx.coroutines.delay

@Composable
fun ProductCard(
    product: Product,
    onClick: () -> Unit,
    onAddToCart: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var isAddedJustNow by remember { mutableStateOf(false) }
    var cardQuantity by remember(product.id) { mutableIntStateOf(1) }
    val wishlistIds by PreferenceManager.wishlistIds.collectAsState()
    val isWishlisted = wishlistIds.contains(product.id)

    val requiresOptionChoice = product.hasPriceRange || product.variations.isNotEmpty()
    val unitTag = remember(product.id, product.weight, product.attributes) {
        when {
            !product.weight.isNullOrBlank() -> "${product.weight} কেজি"
            product.attributes.firstOrNull()?.terms?.firstOrNull()?.name?.isNotBlank() == true ->
                product.attributes.firstOrNull()?.terms?.firstOrNull()?.name ?: ""
            else -> ""
        }
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable { onClick() },
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        border = BorderStroke(0.8.dp, Color(0xFFE2E8F0))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp)
        ) {
            // Product Image with Offer/Stock badge & Circular Wishlist Heart
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(122.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(SurfaceVariant)
            ) {
                AsyncImage(
                    model = product.mainImageUrl,
                    contentDescription = product.cleanName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )

                if (!product.isInStock) {
                    Box(
                        modifier = Modifier
                            .padding(6.dp)
                            .align(Alignment.TopStart)
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0xFF64748B))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "স্টক নেই",
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                } else if (product.onSale) {
                    Box(
                        modifier = Modifier
                            .padding(6.dp)
                            .align(Alignment.TopStart)
                            .clip(RoundedCornerShape(6.dp))
                            .background(AmberSecondary)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "অফার",
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Circular White Wishlist Heart Button (Top-Right)
                Surface(
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.94f),
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .padding(6.dp)
                        .align(Alignment.TopEnd)
                        .size(28.dp)
                        .clip(CircleShape)
                        .clickable { PreferenceManager.toggleWishlist(product.id) }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isWishlisted) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = "Favorite",
                            tint = if (isWishlisted) Color(0xFFEF4444) else Color(0xFF334155),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(7.dp))

            // Product Name
            Text(
                text = product.cleanName,
                fontWeight = FontWeight.Bold,
                fontSize = 13.5.sp,
                color = TextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                lineHeight = 17.sp,
                modifier = Modifier.height(34.dp)
            )

            Spacer(modifier = Modifier.height(4.dp))

            // Price Row (Left) & Unit Pill + Stock Check (Right)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (product.onSale && product.displayRegularPrice > product.displayPrice && !product.hasPriceRange) {
                            Text(
                                text = "৳${product.displayRegularPrice.toInt()}",
                                fontSize = 11.sp,
                                color = TextTertiary,
                                textDecoration = TextDecoration.LineThrough,
                                maxLines = 1
                            )
                        }
                        Text(
                            text = product.formattedPriceDisplay,
                            fontSize = if (product.hasPriceRange) 12.5.sp else 14.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = GreenPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(modifier = Modifier.height(2.dp))

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (product.isInStock) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = Color(0xFF16A34A),
                                modifier = Modifier.size(11.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = "স্টকে আছে",
                                fontSize = 10.sp,
                                color = Color(0xFF15803D),
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        } else {
                            Text(
                                text = "স্টক শেষ",
                                fontSize = 10.sp,
                                color = ErrorRed,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }
                    }
                }

                if (unitTag.isNotBlank()) {
                    Box(
                        modifier = Modifier
                            .padding(start = 4.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(GreenContainer)
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = unitTag,
                            fontSize = 10.sp,
                            color = GreenPrimary,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Bottom Row: Inline [- 1 +] Stepper + Green "যোগ করুন" Cart Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (!requiresOptionChoice && product.isInStock) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .height(30.dp)
                            .clip(RoundedCornerShape(7.dp))
                            .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(7.dp))
                            .background(Color(0xFFF8FAFC))
                    ) {
                        Box(
                            modifier = Modifier
                                .size(width = 22.dp, height = 30.dp)
                                .clickable { if (cardQuantity > 1) cardQuantity-- },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Remove,
                                contentDescription = "Decrease",
                                tint = TextPrimary,
                                modifier = Modifier.size(12.dp)
                            )
                        }

                        Text(
                            text = cardQuantity.toString(),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary,
                            modifier = Modifier.padding(horizontal = 3.dp)
                        )

                        Box(
                            modifier = Modifier
                                .size(width = 22.dp, height = 30.dp)
                                .clickable { cardQuantity++ },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = "Increase",
                                tint = TextPrimary,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }
                }

                val buttonBg = when {
                    !product.isInStock -> SurfaceVariant
                    isAddedJustNow -> Color(0xFF15803D)
                    else -> GreenPrimary
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(30.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(buttonBg)
                        .clickable {
                            if (!product.isInStock || requiresOptionChoice) {
                                onClick()
                            } else {
                                onAddToCart(cardQuantity)
                                isAddedJustNow = true
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    ) {
                        if (product.isInStock) {
                            Icon(
                                imageVector = if (isAddedJustNow) Icons.Default.Check else Icons.Outlined.ShoppingCart,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                        }
                        Text(
                            text = when {
                                !product.isInStock -> "স্টক নেই"
                                isAddedJustNow -> "যুক্ত হয়েছে"
                                requiresOptionChoice -> "অপশন দেখুন"
                                else -> "কার্টে যোগ করুন"
                            },
                            color = if (product.isInStock) Color.White else TextTertiary,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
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

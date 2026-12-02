package com.baniachongmart.app.ui.components

import android.app.Activity
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.baniachongmart.app.R
import com.baniachongmart.app.data.repository.PreferenceManager
import com.baniachongmart.app.ui.theme.AmberSecondary
import com.baniachongmart.app.ui.theme.GreenPrimary

@Composable
fun CommonTopBar(
    cartCount: Int,
    onCartClick: () -> Unit,
    onWishlistClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val wishlistIds by PreferenceManager.wishlistIds.collectAsState()
    val wishlistCount = wishlistIds.size

    val view = LocalView.current
    if (!view.isInEditMode) {
        DisposableEffect(Unit) {
            val window = (view.context as? Activity)?.window
            val insetsController = window?.let { WindowCompat.getInsetsController(it, view) }
            val originalLightStatusBars = insetsController?.isAppearanceLightStatusBars ?: false

            insetsController?.isAppearanceLightStatusBars = true

            onDispose {
                insetsController?.isAppearanceLightStatusBars = originalLightStatusBars
            }
        }
    }

    Column(
        modifier = modifier.fillMaxWidth()
    ) {
        Surface(
            color = Color.White,
            modifier = Modifier.fillMaxWidth(),
            shadowElevation = 2.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Left: Official Logo + Location Tag
                Column(
                    verticalArrangement = Arrangement.Center
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.logo_header),
                        contentDescription = "Baniachong Mart",
                        modifier = Modifier.height(30.dp),
                        contentScale = ContentScale.Fit
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(top = 2.dp, start = 2.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocationOn,
                            contentDescription = "Location",
                            tint = AmberSecondary,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = "বানিয়াচং, হবিগঞ্জ",
                            fontSize = 11.sp,
                            color = Color(0xFF64748B),
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                // Right: Wishlist Icon & Cart Icon
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Wishlist Icon with Badge
                    Box(
                        modifier = Modifier
                            .clickable { onWishlistClick() }
                            .padding(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Favorite,
                            contentDescription = "Wishlist",
                            tint = GreenPrimary,
                            modifier = Modifier.size(24.dp)
                        )

                        if (wishlistCount > 0) {
                            Badge(
                                containerColor = Color(0xFFEF4444),
                                contentColor = Color.White,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .offset(x = 6.dp, y = (-4).dp)
                            ) {
                                Text(
                                    text = wishlistCount.toString(),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    // Cart Icon with Badge
                    Box(
                        modifier = Modifier
                            .clickable { onCartClick() }
                            .padding(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ShoppingCart,
                            contentDescription = "Cart",
                            tint = GreenPrimary,
                            modifier = Modifier.size(24.dp)
                        )

                        if (cartCount > 0) {
                            Badge(
                                containerColor = AmberSecondary,
                                contentColor = Color.White,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .offset(x = 6.dp, y = (-4).dp)
                            ) {
                                Text(
                                    text = cartCount.toString(),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }

        // Green bottom border
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.dp)
                .background(GreenPrimary)
        )
    }
}

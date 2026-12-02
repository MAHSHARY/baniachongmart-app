package com.baniachongmart.app.ui.screens.profile

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.baniachongmart.app.BuildConfig
import com.baniachongmart.app.R
import com.baniachongmart.app.data.api.ApiConstants
import com.baniachongmart.app.data.repository.CartRepository
import com.baniachongmart.app.data.repository.OrderRecord
import com.baniachongmart.app.data.repository.PreferenceManager
import com.baniachongmart.app.data.util.AppUpdateManager
import com.baniachongmart.app.ui.components.BottomMintWaveBackdrop
import com.baniachongmart.app.ui.components.GreenCurvedHeader
import com.baniachongmart.app.ui.components.UpdateDialog
import com.baniachongmart.app.ui.theme.*
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    onNavigateToWishlist: () -> Unit = {},
    onNavigateToMyAccount: () -> Unit = {},
    onNavigateToCart: () -> Unit = {}
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val orderHistory by PreferenceManager.orderHistory.collectAsState()
    val wishlistIds by PreferenceManager.wishlistIds.collectAsState()
    val isUserLoggedIn by PreferenceManager.isUserLoggedIn.collectAsState()
    val customerName by PreferenceManager.customerName.collectAsState()
    var showOrderHistorySheet by remember { mutableStateOf(false) }
    var isSyncingAll by remember { mutableStateOf(false) }
    var syncingOrderId by remember { mutableStateOf<String?>(null) }

    val currentVersionName = remember {
        try {
            val pInfo = context.packageManager.getPackageInfo(context.packageName, 0)
            pInfo.versionName ?: "1.2.6"
        } catch (e: Exception) {
            "1.2.6"
        }
    }

    // Auto-sync order statuses whenever user opens the order history sheet
    LaunchedEffect(showOrderHistorySheet) {
        if (showOrderHistorySheet && orderHistory.isNotEmpty()) {
            isSyncingAll = true
            try {
                PreferenceManager.syncAllOrders()
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                isSyncingAll = false
            }
        }
    }

    // Live sync login state from cookies whenever Account screen is visible
    LaunchedEffect(Unit) {
        PreferenceManager.syncLoginFromCookies()
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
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

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Top Green Curved Header + Overlapping Floating Logo Card matching reference
                Box(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    GreenCurvedHeader(
                        title = "অ্যাকাউন্ট",
                        extraBottomSpace = 44.dp
                    )

                    Surface(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .offset(y = 32.dp)
                            .size(90.dp),
                        shape = RoundedCornerShape(22.dp),
                        color = Color.White,
                        shadowElevation = 8.dp,
                        border = androidx.compose.foundation.BorderStroke(0.6.dp, Color(0xFFE2E8F0))
                    ) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.app_logo),
                                contentDescription = "Baniachong Mart Logo",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(10.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(42.dp))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Baniachong ",
                            fontSize = 22.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF0B6E3A)
                        )
                        Text(
                            text = "Mart",
                            fontSize = 22.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = AmberSecondary
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    // Tagline with delicate side accent lines matching reference
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(0.86f)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(1.dp)
                                .background(Color(0xFF86EFAC).copy(alpha = 0.65f))
                        )
                        Text(
                            text = "বানিয়াচংয়ের বিশ্বস্ত অনলাইন বাজার",
                            fontSize = 12.5.sp,
                            color = Color(0xFF475569),
                            modifier = Modifier.padding(horizontal = 10.dp)
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(1.dp)
                                .background(Color(0xFF86EFAC).copy(alpha = 0.65f))
                        )
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    // --- Login / Customer Account Card ---
                    val isLoggedIn = isUserLoggedIn || customerName.isNotBlank()
                    val displayName = when {
                        customerName.isNotBlank() -> customerName
                        isUserLoggedIn -> "সম্মানিত গ্রাহক"
                        else -> ""
                    }

                    Surface(
                        color = Color.White,
                        shape = RoundedCornerShape(16.dp),
                        shadowElevation = 3.dp,
                        border = androidx.compose.foundation.BorderStroke(0.8.dp, Color(0xFFEEF2F6)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onNavigateToMyAccount() }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (isLoggedIn) Color(0xFFE7F7EC) else Color(0xFFFFF1E6)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (isLoggedIn) Icons.Default.CheckCircle else Icons.Default.Person,
                                        contentDescription = "Account",
                                        tint = if (isLoggedIn) GreenPrimary else Color(0xFFF57C00),
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    if (isLoggedIn) {
                                        Text(
                                            text = displayName,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.5.sp,
                                            color = GreenDark
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Box(
                                                modifier = Modifier
                                                    .size(7.dp)
                                                    .clip(CircleShape)
                                                    .background(GreenPrimary)
                                            )
                                            Spacer(modifier = Modifier.width(5.dp))
                                            Text(
                                                text = "লগইন সক্রিয় • ড্যাশবোর্ড দেখুন",
                                                fontSize = 12.sp,
                                                color = GreenPrimary,
                                                fontWeight = FontWeight.Medium
                                            )
                                        }
                                    } else {
                                        Text(
                                            text = "লগইন / অ্যাকাউন্ট",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp,
                                            color = Color(0xFF0F172A)
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = "লগইন করুন বা নতুন অ্যাকাউন্ট তৈরি করুন",
                                            fontSize = 12.sp,
                                            color = Color(0xFF64748B)
                                        )
                                    }
                                }
                            }

                            if (isLoggedIn) {
                                TextButton(
                                    onClick = {
                                        coroutineScope.launch {
                                            val cookieManager = android.webkit.CookieManager.getInstance()
                                            cookieManager.removeAllCookies {
                                                cookieManager.flush()
                                            }
                                            PreferenceManager.setLoggedOut()
                                            Toast.makeText(context, "লগআউট সফল হয়েছে", Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = "লগআউট",
                                        color = Color.Red.copy(alpha = 0.85f),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            } else {
                                Icon(
                                    imageVector = Icons.Default.ChevronRight,
                                    contentDescription = "Login",
                                    tint = Color(0xFF64748B)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // --- 1. Wishlist (আমার পছন্দের পণ্য) ---
                    Surface(
                        color = Color.White,
                        shape = RoundedCornerShape(16.dp),
                        shadowElevation = 3.dp,
                        border = androidx.compose.foundation.BorderStroke(0.8.dp, Color(0xFFEEF2F6)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onNavigateToWishlist() }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color(0xFFE8F7ED)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Favorite,
                                        contentDescription = "Wishlist",
                                        tint = Color(0xFFF57C00),
                                        modifier = Modifier.size(23.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(14.dp))
                                Column {
                                    Text(
                                        text = "আমার পছন্দের পণ্য (Wishlist)",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                        color = Color(0xFF0F172A)
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "${wishlistIds.size} টি পণ্য সংরক্ষিত আছে",
                                        fontSize = 12.sp,
                                        color = Color(0xFF64748B)
                                    )
                                }
                            }

                            Icon(
                                imageVector = Icons.Default.ChevronRight,
                                contentDescription = "Go",
                                tint = Color(0xFF64748B)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // --- 2. Order History Button (আমার পূর্বের অর্ডারসমূহ) ---
                    Surface(
                        color = Color.White,
                        shape = RoundedCornerShape(16.dp),
                        shadowElevation = 3.dp,
                        border = androidx.compose.foundation.BorderStroke(0.8.dp, Color(0xFFEEF2F6)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { showOrderHistorySheet = true }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color(0xFFE6F1FC)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ReceiptLong,
                                        contentDescription = "Order History",
                                        tint = Color(0xFF1E88E5),
                                        modifier = Modifier.size(23.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(14.dp))
                                Column {
                                    Text(
                                        text = "আমার অর্ডারসমূহ (Order History)",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                        color = Color(0xFF0F172A)
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = if (orderHistory.isEmpty()) "খুঁজে দেখুন আপনার পূর্বের অর্ডারগুলো" else "${orderHistory.size} টি সফল অর্ডার সংরক্ষিত",
                                        fontSize = 12.sp,
                                        color = Color(0xFF64748B)
                                    )
                                }
                            }

                            Icon(
                                imageVector = Icons.Default.ChevronRight,
                                contentDescription = "View Orders",
                                tint = Color(0xFF64748B)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // --- 3. Contact & Support Cards ---
                    ContactActionCard(
                        icon = Icons.Default.Call,
                        title = "হটলাইন নম্বর",
                        subtitle = ApiConstants.HOTLINE_DISPLAY,
                        buttonText = "কল করুন",
                        buttonIcon = Icons.Default.Call,
                        onClick = {
                            val intent = Intent(Intent.ACTION_DIAL).apply {
                                data = Uri.parse("tel:${ApiConstants.HOTLINE}")
                            }
                            context.startActivity(intent)
                        }
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    ContactActionCard(
                        icon = Icons.AutoMirrored.Filled.Chat,
                        title = "হোয়াটসঅ্যাপ সাপোর্ট",
                        subtitle = "সরাসরি চ্যাটে অর্ডার বা প্রশ্ন করুন",
                        buttonText = "চ্যাট করুন",
                        buttonIcon = Icons.AutoMirrored.Filled.Chat,
                        onClick = {
                            val intent = Intent(Intent.ACTION_VIEW).apply {
                                data = Uri.parse("https://wa.me/8801306774466")
                            }
                            context.startActivity(intent)
                        }
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    ContactActionCard(
                        icon = Icons.Default.LocationOn,
                        title = "দোকানের ঠিকানা",
                        subtitle = ApiConstants.STORE_ADDRESS,
                        buttonText = null,
                        onClick = {}
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    ContactActionCard(
                        icon = Icons.Default.Email,
                        title = "ইমেইল",
                        subtitle = ApiConstants.STORE_EMAIL,
                        buttonText = "মেইল করুন",
                        buttonIcon = Icons.Default.Email,
                        onClick = {
                            val intent = Intent(Intent.ACTION_SENDTO).apply {
                                data = Uri.parse("mailto:${ApiConstants.STORE_EMAIL}")
                            }
                            context.startActivity(intent)
                        }
                    )

                    Spacer(modifier = Modifier.height(18.dp))

                    if (BuildConfig.ENABLE_EXTERNAL_UPDATE) {
                        OutlinedButton(
                            onClick = {
                                coroutineScope.launch {
                                    val currentCode = try {
                                        val pInfo = context.packageManager.getPackageInfo(context.packageName, 0)
                                        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
                                            pInfo.longVersionCode.toInt()
                                        } else {
                                            @Suppress("DEPRECATION")
                                            pInfo.versionCode
                                        }
                                    } catch (e: Exception) {
                                        2
                                    }
                                    val update = AppUpdateManager.checkForUpdates(currentCode, currentVersionName)
                                    if (update == null) {
                                        Toast.makeText(context, "আপনার অ্যাপটি সর্বশেষ সংস্করণে আপ-টু-ডেট আছে (v$currentVersionName)", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            },
                            shape = RoundedCornerShape(10.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, OutlineColor),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.SystemUpdate,
                                contentDescription = null,
                                tint = GreenPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(text = "অ্যাপ আপডেট চেক করুন", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                    }

                    Text(
                        text = "অ্যাপ সংস্করণ v$currentVersionName • বানিয়াচং মার্ট",
                        fontSize = 12.sp,
                        color = TextTertiary
                    )

                    Spacer(modifier = Modifier.height(34.dp))
                }
            }
        }

        val profileUpdateInfo by AppUpdateManager.updateState.collectAsState()
        if (BuildConfig.ENABLE_EXTERNAL_UPDATE && profileUpdateInfo != null) {
            UpdateDialog(
                updateInfo = profileUpdateInfo!!,
                onUpdateClick = {
                    AppUpdateManager.startUpdateDownload(context, profileUpdateInfo!!.apkUrl)
                },
                onDismissClick = {
                    AppUpdateManager.dismissUpdate()
                }
            )
        }

        if (showOrderHistorySheet) {
            ModalBottomSheet(
                onDismissRequest = { showOrderHistorySheet = false },
                containerColor = Background,
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(0.85f)
                        .padding(horizontal = 16.dp)
                        .padding(bottom = 24.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ReceiptLong,
                                contentDescription = null,
                                tint = GreenPrimary,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "আমার পূর্বের অর্ডারসমূহ",
                                fontWeight = FontWeight.Bold,
                                fontSize = 17.sp,
                                color = TextPrimary
                            )
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (isSyncingAll) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp,
                                    color = GreenPrimary
                                )
                            } else {
                                IconButton(
                                    onClick = {
                                        coroutineScope.launch {
                                            isSyncingAll = true
                                            try {
                                                PreferenceManager.syncAllOrders()
                                            } finally {
                                                isSyncingAll = false
                                            }
                                        }
                                    },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Refresh,
                                        contentDescription = "Sync All Orders",
                                        tint = GreenPrimary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(4.dp))
                            IconButton(
                                onClick = { showOrderHistorySheet = false },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Close",
                                    tint = TextSecondary
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = Color(0xFFE2E8F0), modifier = Modifier.padding(bottom = 12.dp))

                    if (orderHistory.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ReceiptLong,
                                    contentDescription = null,
                                    tint = TextTertiary,
                                    modifier = Modifier.size(48.dp)
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = "এখনও কোনো অর্ডার করেননি",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = TextSecondary
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "পছন্দের পণ্য কার্টে যোগ করে অর্ডার সম্পন্ন করুন",
                                    fontSize = 12.sp,
                                    color = TextTertiary
                                )
                            }
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .verticalScroll(rememberScrollState())
                        ) {
                            orderHistory.forEachIndexed { index, order ->
                                val isThisRefreshing = (syncingOrderId == order.orderId) || isSyncingAll
                                OrderItemCard(
                                    order = order,
                                    isRefreshing = isThisRefreshing,
                                    onRefresh = {
                                        coroutineScope.launch {
                                            syncingOrderId = order.orderId
                                            try {
                                                PreferenceManager.syncOrder(order)
                                            } finally {
                                                syncingOrderId = null
                                            }
                                        }
                                    },
                                    onReorder = {
                                        order.items.forEach { cartItem ->
                                            CartRepository.addToCart(
                                                product = cartItem.product,
                                                quantity = cartItem.quantity,
                                                variation = cartItem.selectedVariation,
                                                variationId = cartItem.variationId,
                                                unitPrice = cartItem.unitPrice
                                            )
                                        }
                                        showOrderHistorySheet = false
                                        Toast.makeText(context, "পণ্যগুলো কার্টে যোগ করা হয়েছে!", Toast.LENGTH_SHORT).show()
                                        onNavigateToCart()
                                    }
                                )
                                if (index < orderHistory.size - 1) {
                                    Spacer(modifier = Modifier.height(12.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun OrderItemCard(
    order: OrderRecord,
    isRefreshing: Boolean = false,
    onRefresh: () -> Unit = {},
    onReorder: () -> Unit = {}
) {
    val raw = order.statusRaw.lowercase().trim()
    val (badgeBg, badgeTextColor, statusIcon) = when {
        raw == "completed" || order.status.contains("সম্পন্ন") -> Triple(
            Color(0xFFDCFCE7),
            Color(0xFF15803D),
            Icons.Default.CheckCircle
        )
        raw == "processing" || order.status.contains("প্রক্রিয়াধীন") -> Triple(
            Color(0xFFE0F2FE),
            Color(0xFF0284C7),
            Icons.Default.Autorenew
        )
        raw == "on-hold" || raw == "on_hold" || order.status.contains("হোল্ড") -> Triple(
            Color(0xFFFEF3C7),
            Color(0xFFB45309),
            Icons.Default.PauseCircle
        )
        raw == "cancelled" || raw == "failed" || order.status.contains("বাতিল") || order.status.contains("ব্যর্থ") -> Triple(
            Color(0xFFFEE2E2),
            Color(0xFFB91C1C),
            Icons.Default.Cancel
        )
        raw == "refunded" || order.status.contains("ফেরত") -> Triple(
            Color(0xFFF3E8FF),
            Color(0xFF7E22CE),
            Icons.AutoMirrored.Filled.Undo
        )
        else -> Triple(
            Color(0xFFF1F5F9),
            Color(0xFF475569),
            Icons.Default.Schedule
        )
    }

    Card(
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // Header Row: Order Number & Live Status Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "অর্ডার ${order.orderId}",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = TextPrimary
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    // Status Badge with icon
                    Surface(
                        color = badgeBg,
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = statusIcon,
                                contentDescription = null,
                                tint = badgeTextColor,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = order.status,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = badgeTextColor
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(4.dp))

                    // Individual Order Live-Sync Button
                    if (isRefreshing) {
                        Box(
                            modifier = Modifier.size(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(14.dp),
                                strokeWidth = 1.8.dp,
                                color = GreenPrimary
                            )
                        }
                    } else {
                        IconButton(
                            onClick = onRefresh,
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "লাইভ রিফ্রেশ",
                                tint = TextSecondary,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "তারিখ: ${order.date}",
                fontSize = 11.sp,
                color = TextSecondary
            )

            if (order.itemsSummary.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "পণ্য: ${order.itemsSummary}",
                    fontSize = 12.sp,
                    color = TextPrimary,
                    maxLines = 2
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${order.itemsCount} টি পণ্য",
                    fontSize = 12.sp,
                    color = TextSecondary
                )
                Text(
                    text = "মোট: ৳ ${order.totalAmount.toInt()}",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = GreenPrimary
                )
            }

            if (!order.items.isNullOrEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onReorder,
                    shape = RoundedCornerShape(8.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, GreenPrimary),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = GreenPrimary),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.fillMaxWidth().height(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.AddShoppingCart,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "আবার অর্ডার করুন",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun ContactActionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    buttonText: String?,
    buttonIcon: ImageVector? = null,
    onClick: () -> Unit
) {
    Surface(
        color = Color.White,
        shape = RoundedCornerShape(16.dp),
        shadowElevation = 3.dp,
        border = androidx.compose.foundation.BorderStroke(0.8.dp, Color(0xFFEEF2F6)),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(enabled = buttonText != null) { onClick() }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFFE8F7ED)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = title, tint = Color(0xFF0B6E3A), modifier = Modifier.size(22.dp))
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Color(0xFF0F172A))
                Spacer(modifier = Modifier.height(2.dp))
                Text(text = subtitle, fontSize = 12.sp, color = Color(0xFF64748B))
            }

            if (buttonText != null) {
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = onClick,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (title.contains("হটলাইন")) Color(0xFFF57C00) else Color(0xFF0B6E3A)
                    ),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    if (buttonIcon != null) {
                        Icon(
                            imageVector = buttonIcon,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                    }
                    Text(text = buttonText, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }
            }
        }
    }
}

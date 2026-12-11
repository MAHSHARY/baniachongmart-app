package com.baniachongmart.app.ui.screens.checkout

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.webkit.CookieManager
import android.webkit.JsResult
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.baniachongmart.app.data.model.CartItem
import com.baniachongmart.app.data.repository.CartRepository
import com.baniachongmart.app.data.repository.CheckoutSummary
import com.baniachongmart.app.data.repository.NativeCheckoutService
import com.baniachongmart.app.data.repository.NativeOrderReceipt
import com.baniachongmart.app.data.repository.OrderRecord
import com.baniachongmart.app.data.repository.PreferenceManager
import com.baniachongmart.app.ui.components.LoadingSpinner
import com.baniachongmart.app.ui.theme.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CheckoutScreen(
    onBackClick: () -> Unit,
    onOrderComplete: () -> Unit
) {
    val cartItems by CartRepository.cartItems.collectAsState()
    var useWebFallback by remember { mutableStateOf(false) }

    if (useWebFallback) {
        WebViewCheckoutContent(
            cartItems = cartItems,
            onBackClick = onBackClick,
            onOrderComplete = onOrderComplete,
            onSwitchToNative = { useWebFallback = false }
        )
    } else {
        NativeCheckoutContent(
            cartItems = cartItems,
            onBackClick = onBackClick,
            onOrderComplete = onOrderComplete,
            onSwitchToWebView = { useWebFallback = true }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NativeCheckoutContent(
    cartItems: List<CartItem>,
    onBackClick: () -> Unit,
    onOrderComplete: () -> Unit,
    onSwitchToWebView: () -> Unit
) {
    val service = remember { NativeCheckoutService() }
    val coroutineScope = rememberCoroutineScope()

    val savedAddr = remember { NativeCheckoutService.loadSavedAddress() }
    var fullName by remember { mutableStateOf(savedAddr.name) }
    var phone by remember { mutableStateOf(savedAddr.phone) }
    var address by remember { mutableStateOf(savedAddr.address) }
    var city by remember { mutableStateOf(savedAddr.city) }
    var email by remember { mutableStateOf(savedAddr.email) }
    var orderNote by remember { mutableStateOf("") }
    var couponCode by remember { mutableStateOf("") }

    var summary by remember { mutableStateOf<CheckoutSummary?>(null) }
    var isSyncing by remember { mutableStateOf(true) }
    var isUpdatingShipping by remember { mutableStateOf(false) }
    var isApplyingCoupon by remember { mutableStateOf(false) }
    var isSubmitting by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var couponFeedback by remember { mutableStateOf<String?>(null) }
    var orderReceipt by remember { mutableStateOf<NativeOrderReceipt?>(null) }
    var finalPaidTotal by remember { mutableDoubleStateOf(CartRepository.grandTotal) }

    var savedCartSnapshot by remember { mutableStateOf(cartItems.toList()) }
    var savedItemCount by remember { mutableIntStateOf(CartRepository.totalItemCount) }

    LaunchedEffect(cartItems) {
        if (cartItems.isNotEmpty()) {
            savedCartSnapshot = cartItems.toList()
            savedItemCount = CartRepository.totalItemCount
        }
    }

    LaunchedEffect(Unit) {
        if (cartItems.isNotEmpty()) {
            isSyncing = true
            errorMessage = null
            service.syncCartAndLoadSummary(cartItems)
                .onSuccess { summary = it }
                .onFailure { errorMessage = it.message ?: "সার্ভারের সাথে সংযোগ করতে সমস্যা হয়েছে" }
            isSyncing = false
        } else {
            isSyncing = false
        }
    }

    BackHandler {
        if (orderReceipt != null) {
            onOrderComplete()
        } else {
            onBackClick()
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = if (orderReceipt != null) "অর্ডার সম্পন্ন হয়েছে" else "চেকআউট",
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            fontSize = 17.sp
                        )
                        if (orderReceipt == null) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(
                                color = AmberSecondary,
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = "BETA",
                                    color = Color.White,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = {
                        if (orderReceipt != null) onOrderComplete() else onBackClick()
                    }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = Color.White
                        )
                    }
                },
                actions = {
                    if (orderReceipt == null) {
                        TextButton(onClick = onSwitchToWebView) {
                            Text(
                                text = "ওয়েব ভিউ",
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = GreenPrimary)
            )
        },
        bottomBar = {
            if (orderReceipt == null && cartItems.isNotEmpty()) {
                val displayTotal = summary?.grandTotal ?: CartRepository.grandTotal
                Surface(
                    color = Color.White,
                    shadowElevation = 10.dp,
                    border = BorderStroke(0.6.dp, OutlineColor),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = "সর্বমোট মূল্য",
                                fontSize = 12.sp,
                                color = TextSecondary
                            )
                            Text(
                                text = "৳ ${displayTotal.toInt()}",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = GreenPrimary
                            )
                        }

                        Spacer(modifier = Modifier.width(14.dp))

                        Button(
                            onClick = {
                                val cleanPhone = phone.filter { it.isDigit() }
                                when {
                                    fullName.isBlank() -> errorMessage = "অনুগ্রহ করে আপনার পুরো নাম লিখুন"
                                    cleanPhone.length < 10 -> errorMessage = "সঠিক ১১ ডিজিটের মোবাইল নম্বর লিখুন"
                                    address.isBlank() -> errorMessage = "ডেলিভারির সম্পূর্ণ ঠিকানা লিখুন"
                                    else -> {
                                        errorMessage = null
                                        isSubmitting = true
                                        coroutineScope.launch {
                                            if (summary == null) {
                                                service.syncCartAndLoadSummary(cartItems).onSuccess { summary = it }
                                            }
                                            val currentTotal = summary?.grandTotal ?: CartRepository.grandTotal
                                            service.submitOrder(
                                                fullName = fullName,
                                                phone = phone,
                                                address = address,
                                                city = city,
                                                email = email,
                                                customerNote = orderNote
                                            ).onSuccess { receipt ->
                                                finalPaidTotal = currentTotal
                                                orderReceipt = receipt

                                                val sdf = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())
                                                val itemsSummary = savedCartSnapshot.joinToString(", ") {
                                                    "${it.product.cleanName} (${it.quantity}x)"
                                                }
                                                val cleanEmail = email.trim().ifBlank {
                                                    "customer.${cleanPhone.ifBlank { "guest" }}@baniachongmart.com"
                                                }
                                                val newOrder = OrderRecord(
                                                    orderId = "#${receipt.orderNumber}",
                                                    date = sdf.format(Date()),
                                                    totalAmount = currentTotal,
                                                    itemsCount = savedItemCount.coerceAtLeast(1),
                                                    itemsSummary = itemsSummary.ifBlank { "অর্ডারকৃত পণ্যসমূহ" },
                                                    status = "অর্ডার গৃহীত হয়েছে (Received)",
                                                    rawOrderId = receipt.orderId.toString(),
                                                    orderKey = receipt.orderKey,
                                                    billingEmail = cleanEmail,
                                                    statusRaw = receipt.status,
                                                    items = savedCartSnapshot
                                                )
                                                PreferenceManager.saveOrder(newOrder)
                                                CartRepository.clearCart()
                                                CoroutineScope(Dispatchers.IO).launch {
                                                    delay(1000)
                                                    PreferenceManager.syncOrder(newOrder)
                                                }
                                            }.onFailure { err ->
                                                errorMessage = err.message ?: "অর্ডার সাবমিট করতে সমস্যা হয়েছে। ওয়েব ভিউ চেষ্টা করুন।"
                                            }
                                            isSubmitting = false
                                        }
                                    }
                                }
                            },
                            enabled = !isSubmitting && !isSyncing,
                            colors = ButtonDefaults.buttonColors(containerColor = GreenPrimary),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            if (isSubmitting) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = Color.White,
                                    strokeWidth = 2.2.dp
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "অর্ডার কনফার্ম করুন",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }
        },
        containerColor = Color(0xFFF6FAF7)
    ) { innerPadding ->
        if (orderReceipt != null) {
            val receipt = orderReceipt!!
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color.White,
                    shadowElevation = 4.dp,
                    border = BorderStroke(1.dp, Color(0xFFDDF3E5)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(72.dp)
                                .clip(CircleShape)
                                .background(GreenContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = "Success",
                                tint = GreenPrimary,
                                modifier = Modifier.size(44.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Text(
                            text = "অর্ডার সফলভাবে গ্রহণ করা হয়েছে!",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = TextPrimary,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = "অর্ডার নম্বর: #${receipt.orderNumber}",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = GreenPrimary
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(
                            text = "সর্বমোট: ৳ ${finalPaidTotal.toInt()} • ক্যাশ অন ডেলিভারি",
                            fontSize = 13.sp,
                            color = TextSecondary
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        Text(
                            text = "আমাদের প্রতিনিধি শীঘ্রই আপনার নম্বরে যোগাযোগ করবেন। অর্ডারের অবস্থা 'অ্যাকাউন্ট → আমার অর্ডারসমূহ' থেকে দেখতে পারবেন।",
                            fontSize = 12.5.sp,
                            color = TextSecondary,
                            textAlign = TextAlign.Center,
                            lineHeight = 18.sp
                        )

                        Spacer(modifier = Modifier.height(22.dp))

                        Button(
                            onClick = onOrderComplete,
                            colors = ButtonDefaults.buttonColors(containerColor = GreenPrimary),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Home,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "হোমে ফিরে যান",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = Color.White
                            )
                        }
                    }
                }
            }
        } else if (cartItems.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.ShoppingBag,
                        contentDescription = "Empty",
                        tint = TextTertiary,
                        modifier = Modifier.size(60.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "আপনার কার্ট বর্তমানে খালি!",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = onBackClick,
                        colors = ButtonDefaults.buttonColors(containerColor = GreenPrimary),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(text = "পণ্য তালিকায় ফিরুন", color = Color.White)
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (errorMessage != null) {
                    Surface(
                        color = ErrorContainer,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(0.8.dp, ErrorRed.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.ErrorOutline,
                                contentDescription = null,
                                tint = ErrorRed,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = errorMessage!!,
                                color = Color(0xFF991B1B),
                                fontSize = 12.5.sp,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // 1. Delivery Information Card
                CheckoutSectionCard(
                    title = "ডেলিভারি তথ্য",
                    icon = Icons.Default.LocalShipping
                ) {
                    OutlinedTextField(
                        value = fullName,
                        onValueChange = { fullName = it },
                        label = { Text("আপনার পুরো নাম *") },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text("মোবাইল নম্বর (যেমন: 017XXXXXXXX) *") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = address,
                        onValueChange = { address = it },
                        label = { Text("সম্পূর্ণ ঠিকানা (গ্রাম/পাড়া, বাড়ি/দোকান নং) *") },
                        minLines = 2,
                        maxLines = 3,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = city,
                            onValueChange = { city = it },
                            label = { Text("শহর / থানা") },
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = email,
                            onValueChange = { email = it },
                            label = { Text("ইমেইল (ঐচ্ছিক)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = orderNote,
                        onValueChange = { orderNote = it },
                        label = { Text("ডেলিভারি নোট (ঐচ্ছিক)") },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // 2. Shipping Rate Card
                CheckoutSectionCard(
                    title = "ডেলিভারি এলাকা নির্বাচন",
                    icon = Icons.Default.LocationOn
                ) {
                    if (isSyncing) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(vertical = 8.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = GreenPrimary)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("ডেলিভারি চার্জ লোড হচ্ছে...", fontSize = 13.sp, color = TextSecondary)
                        }
                    } else if (summary?.shippingRates.isNullOrEmpty()) {
                        Text("স্ট্যান্ডার্ড ডেলিভারি প্রযোজ্য", fontSize = 13.sp, color = TextSecondary)
                    } else {
                        summary!!.shippingRates.forEach { rate ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (rate.selected) GreenContainer.copy(alpha = 0.65f) else Color(0xFFF8FAFC),
                                border = BorderStroke(
                                    width = if (rate.selected) 1.5.dp else 0.8.dp,
                                    color = if (rate.selected) GreenPrimary else OutlineColor
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable(enabled = !isUpdatingShipping) {
                                        isUpdatingShipping = true
                                        coroutineScope.launch {
                                            service.selectShippingRate(rate.rateId)
                                                .onSuccess { summary = it }
                                                .onFailure { errorMessage = it.message }
                                            isUpdatingShipping = false
                                        }
                                    }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                        RadioButton(
                                            selected = rate.selected,
                                            onClick = null,
                                            colors = RadioButtonDefaults.colors(selectedColor = GreenPrimary)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = rate.name,
                                            fontSize = 13.sp,
                                            fontWeight = if (rate.selected) FontWeight.Bold else FontWeight.Medium,
                                            color = TextPrimary
                                        )
                                    }
                                    Text(
                                        text = "৳ ${rate.price.toInt()}",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = GreenPrimary
                                    )
                                }
                            }
                        }
                    }
                }

                // 3. Coupon Card
                CheckoutSectionCard(
                    title = "কুপন কোড (যদি থাকে)",
                    icon = Icons.Default.LocalOffer
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = couponCode,
                            onValueChange = { couponCode = it },
                            placeholder = { Text("কুপন লিখুন", fontSize = 13.sp) },
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                if (couponCode.isNotBlank()) {
                                    isApplyingCoupon = true
                                    couponFeedback = null
                                    coroutineScope.launch {
                                        service.applyCoupon(couponCode)
                                            .onSuccess {
                                                summary = it
                                                couponFeedback = "কুপন সফলভাবে যুক্ত হয়েছে!"
                                                couponCode = ""
                                            }
                                            .onFailure {
                                                couponFeedback = it.message ?: "কুপনটি সঠিক নয়"
                                            }
                                        isApplyingCoupon = false
                                    }
                                }
                            },
                            enabled = !isApplyingCoupon && couponCode.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(containerColor = AmberSecondary),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.height(52.dp)
                        ) {
                            Text(
                                text = if (isApplyingCoupon) "..." else "প্রয়োগ",
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }

                    if (!couponFeedback.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = couponFeedback!!,
                            fontSize = 12.sp,
                            color = if (couponFeedback!!.contains("সফল")) GreenPrimary else ErrorRed
                        )
                    }

                    summary?.appliedCoupons?.forEach { c ->
                        Spacer(modifier = Modifier.height(6.dp))
                        Surface(
                            color = GreenContainer,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${c.code.uppercase()} (-৳${c.discountAmount.toInt()})",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = GreenDark
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Remove coupon",
                                    tint = GreenDark,
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clickable {
                                            coroutineScope.launch {
                                                service.removeCoupon(c.code).onSuccess { summary = it }
                                            }
                                        }
                                )
                            }
                        }
                    }
                }

                // 4. Payment Method Card
                CheckoutSectionCard(
                    title = "পেমেন্ট পদ্ধতি",
                    icon = Icons.Default.Payments
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = GreenContainer.copy(alpha = 0.65f),
                        border = BorderStroke(1.5.dp, GreenPrimary),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = true,
                                onClick = null,
                                colors = RadioButtonDefaults.colors(selectedColor = GreenPrimary)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "ক্যাশ অন ডেলিভারি (Cash on Delivery)",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = TextPrimary
                                )
                                Text(
                                    text = "পণ্য হাতে পেয়ে টাকা পরিশোধ করুন",
                                    fontSize = 12.sp,
                                    color = TextSecondary
                                )
                            }
                        }
                    }
                }

                // 5. Order Summary Card
                CheckoutSectionCard(
                    title = "অর্ডার সামারি (${cartItems.sumOf { it.quantity }} টি পণ্য)",
                    icon = Icons.Default.ReceiptLong
                ) {
                    cartItems.forEach { item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${item.product.cleanName}${if (!item.selectedVariation.isNullOrBlank()) " (${item.selectedVariation})" else ""} × ${item.quantity}",
                                fontSize = 13.sp,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "৳ ${(item.unitPrice * item.quantity).toInt()}",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TextPrimary
                            )
                        }
                    }

                    HorizontalDivider(color = OutlineColor, modifier = Modifier.padding(vertical = 8.dp))

                    SummaryRow("পণ্যের মূল্য", "৳ ${(summary?.itemsSubtotal ?: CartRepository.grandTotal).toInt()}")
                    SummaryRow("ডেলিভারি চার্জ", "৳ ${(summary?.shippingTotal ?: 0.0).toInt()}")
                    if ((summary?.discountTotal ?: 0.0) > 0.0) {
                        SummaryRow("কুপন ছাড়", "- ৳ ${summary!!.discountTotal.toInt()}", valueColor = GreenPrimary)
                    }
                    HorizontalDivider(color = OutlineColor, modifier = Modifier.padding(vertical = 8.dp))
                    SummaryRow(
                        label = "সর্বমোট",
                        value = "৳ ${(summary?.grandTotal ?: CartRepository.grandTotal).toInt()}",
                        isBold = true,
                        valueColor = GreenPrimary
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun CheckoutSectionCard(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color.White,
        shadowElevation = 2.dp,
        border = BorderStroke(0.8.dp, Color(0xFFEAEFF4)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(GreenContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = GreenPrimary, modifier = Modifier.size(17.dp))
                }
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = title,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
private fun SummaryRow(
    label: String,
    value: String,
    isBold: Boolean = false,
    valueColor: Color = TextPrimary
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            fontSize = if (isBold) 15.sp else 13.sp,
            fontWeight = if (isBold) FontWeight.Bold else FontWeight.Normal,
            color = if (isBold) TextPrimary else TextSecondary
        )
        Text(
            text = value,
            fontSize = if (isBold) 16.sp else 13.sp,
            fontWeight = if (isBold) FontWeight.ExtraBold else FontWeight.SemiBold,
            color = valueColor
        )
    }
}

@SuppressLint("SetJavaScriptEnabled")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WebViewCheckoutContent(
    cartItems: List<CartItem>,
    onBackClick: () -> Unit,
    onOrderComplete: () -> Unit,
    onSwitchToNative: () -> Unit
) {
    var webViewInstance by remember { mutableStateOf<WebView?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var loadingProgress by remember { mutableIntStateOf(0) }
    var isOrderCompleted by remember { mutableStateOf(false) }

    var savedCartSnapshot by remember { mutableStateOf(cartItems.toList()) }
    var savedGrandTotal by remember { mutableDoubleStateOf(CartRepository.grandTotal) }
    var savedItemCount by remember { mutableIntStateOf(CartRepository.totalItemCount) }

    LaunchedEffect(cartItems) {
        if (cartItems.isNotEmpty()) {
            savedCartSnapshot = cartItems.toList()
            savedGrandTotal = CartRepository.grandTotal
            savedItemCount = CartRepository.totalItemCount
        }
    }

    LaunchedEffect(isLoading) {
        if (isLoading) {
            delay(12_000L)
            isLoading = false
        }
    }

    BackHandler {
        if (webViewInstance?.canGoBack() == true && !isOrderCompleted) {
            webViewInstance?.goBack()
        } else {
            onBackClick()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (isOrderCompleted) "অর্ডার সম্পন্ন হয়েছে" else "ওয়েব চেকআউট",
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        fontSize = 17.sp
                    )
                },
                navigationIcon = {
                    IconButton(onClick = {
                        if (isOrderCompleted) onOrderComplete() else onBackClick()
                    }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = Color.White
                        )
                    }
                },
                actions = {
                    if (isOrderCompleted) {
                        IconButton(onClick = onOrderComplete) {
                            Icon(Icons.Default.Home, contentDescription = "Home", tint = Color.White)
                        }
                    } else {
                        TextButton(onClick = onSwitchToNative) {
                            Text("অ্যাপ ফর্ম", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                        IconButton(onClick = { webViewInstance?.reload() }) {
                            Icon(Icons.Default.Refresh, contentDescription = "Reload", tint = Color.White)
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = GreenPrimary)
            )
        },
        bottomBar = {
            if (isOrderCompleted) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 8.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Button(
                        onClick = onOrderComplete,
                        colors = ButtonDefaults.buttonColors(containerColor = GreenPrimary),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(16.dp)
                            .height(48.dp)
                    ) {
                        Text(
                            text = "হোমে ফিরে যান",
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }
        },
        containerColor = Background
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
        ) {
            AndroidView(
                factory = { context ->
                    WebView(context).apply {
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.useWideViewPort = true
                        settings.loadWithOverviewMode = true
                        settings.setSupportZoom(false)
                        settings.setSupportMultipleWindows(false)
                        settings.javaScriptCanOpenWindowsAutomatically = false
                        settings.cacheMode = WebSettings.LOAD_DEFAULT
                        settings.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                        setBackgroundColor(android.graphics.Color.WHITE)

                        val cookieManager = CookieManager.getInstance()
                        cookieManager.setAcceptCookie(true)
                        cookieManager.setAcceptThirdPartyCookies(this, true)
                        val existingCookies = cookieManager.getCookie("https://baniachongmart.com").orEmpty()
                        existingCookies.split(";").forEach { rawCookie ->
                            val name = rawCookie.substringBefore("=").trim()
                            if (name.startsWith("wp_woocommerce_session_") ||
                                name == "woocommerce_items_in_cart" ||
                                name == "woocommerce_cart_hash"
                            ) {
                                cookieManager.setCookie("https://baniachongmart.com", "$name=; Max-Age=0; path=/")
                            }
                        }
                        cookieManager.flush()

                        val hideChromeAndPopupsScript = """
                            (function() {
                                function cleanCheckoutPage() {
                                    var selectors = [
                                        'header.site-header',
                                        'body > footer',
                                        '.site-footer',
                                        '.storefront-handheld-footer-bar',
                                        '.mobile-navigation',
                                        '.breadcrumb',
                                        '.rtsb-toast-container',
                                        '.rtsb-notifications',
                                        '.rtsb-cart-float-menu',
                                        '.rtsb-drawer-container',
                                        '.rtsb-flying-cart',
                                        '.qlwapp',
                                        '.woocommerce-store-notice',
                                        '.entry-banner',
                                        '.entry-banner-content'
                                    ];
                                    selectors.forEach(function(sel) {
                                        var els = document.querySelectorAll(sel);
                                        for (var i = 0; i < els.length; i++) { els[i].remove(); }
                                    });
                                }
                                cleanCheckoutPage();
                            })();
                        """.trimIndent()

                        webChromeClient = object : WebChromeClient() {
                            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                super.onProgressChanged(view, newProgress)
                                loadingProgress = newProgress
                                if (newProgress >= 15) {
                                    view?.evaluateJavascript(hideChromeAndPopupsScript, null)
                                }
                            }
                            override fun onJsAlert(view: WebView?, url: String?, message: String?, result: JsResult?): Boolean {
                                result?.confirm()
                                return true
                            }
                            override fun onJsConfirm(view: WebView?, url: String?, message: String?, result: JsResult?): Boolean {
                                result?.confirm()
                                return true
                            }
                        }

                        webViewClient = object : WebViewClient() {
                            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean = false

                            override fun onPageFinished(view: WebView?, url: String?) {
                                super.onPageFinished(view, url)
                                val cleanUrl = url?.trimEnd('/') ?: ""
                                val isBootstrapPage = cleanUrl == "https://baniachongmart.com" || cleanUrl.startsWith("data:") || cleanUrl == "about:blank"
                                if (!isBootstrapPage) {
                                    if (cleanUrl.contains("baniachongmart.com")) {
                                        view?.evaluateJavascript(hideChromeAndPopupsScript, null)
                                    }
                                    isLoading = false
                                }

                                if (url != null && url.contains("order-received") && !isOrderCompleted) {
                                    isOrderCompleted = true
                                    val sdf = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())
                                    val extractedOrderId = url.substringAfter("order-received/")
                                        .substringBefore("/")
                                        .substringBefore("?")
                                        .trim()
                                        .ifBlank { "${System.currentTimeMillis() % 1000000}" }
                                    val extractedKey = if (url.contains("key=")) {
                                        url.substringAfter("key=").substringBefore("&").substringBefore("#").trim()
                                    } else ""
                                    val newOrder = OrderRecord(
                                        orderId = "#$extractedOrderId",
                                        date = sdf.format(Date()),
                                        totalAmount = savedGrandTotal,
                                        itemsCount = savedItemCount.coerceAtLeast(1),
                                        itemsSummary = savedCartSnapshot.joinToString(", ") { "${it.product.cleanName} (${it.quantity}x)" },
                                        status = "অর্ডার গৃহীত হয়েছে (Received)",
                                        rawOrderId = extractedOrderId,
                                        orderKey = extractedKey,
                                        billingEmail = "",
                                        statusRaw = "on-hold",
                                        items = savedCartSnapshot
                                    )
                                    PreferenceManager.saveOrder(newOrder)
                                    CartRepository.clearCart()
                                }
                            }
                        }

                        val itemsJson = cartItems.joinToString(prefix = "[", postfix = "]") {
                            val targetId = it.variationId ?: it.product.variations.firstOrNull()?.id ?: it.product.id
                            "{\"id\": $targetId, \"quantity\": ${it.quantity}}"
                        }

                        val bootstrapHtml = """
                            <!DOCTYPE html>
                            <html>
                            <head><meta name="viewport" content="width=device-width, initial-scale=1.0"></head>
                            <body style="margin:0;background:#fff;">
                              <script>
                                const items = $itemsJson;
                                async function syncAndOpen() {
                                  for (let i = 0; i < items.length; i++) {
                                    const fd = new FormData();
                                    fd.append('product_id', items[i].id);
                                    fd.append('quantity', items[i].quantity);
                                    try {
                                      await fetch('https://baniachongmart.com/?wc-ajax=add_to_cart', {
                                        method: 'POST', credentials: 'same-origin', body: fd
                                      });
                                    } catch (e) {}
                                  }
                                  window.location.replace('https://baniachongmart.com/checkout/');
                                }
                                syncAndOpen();
                              </script>
                            </body>
                            </html>
                        """.trimIndent()

                        loadDataWithBaseURL("https://baniachongmart.com/", bootstrapHtml, "text/html", "UTF-8", null)
                        webViewInstance = this
                    }
                },
                modifier = Modifier.fillMaxSize()
            )

            AnimatedVisibility(
                visible = isLoading,
                enter = fadeIn(),
                exit = fadeOut(animationSpec = tween(durationMillis = 250))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.White),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        LoadingSpinner(modifier = Modifier.size(90.dp), badgeSize = 52.dp, ringSize = 70.dp)
                        Spacer(modifier = Modifier.height(16.dp))
                        Text("ওয়েব চেকআউট প্রস্তুত হচ্ছে...", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = TextPrimary)
                    }
                }
            }
        }
    }
}

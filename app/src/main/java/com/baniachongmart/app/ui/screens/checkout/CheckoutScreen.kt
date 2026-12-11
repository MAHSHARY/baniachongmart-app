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
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.baniachongmart.app.data.repository.CartRepository
import com.baniachongmart.app.data.repository.OrderRecord
import com.baniachongmart.app.data.repository.PreferenceManager
import com.baniachongmart.app.ui.components.LoadingSpinner
import com.baniachongmart.app.ui.theme.Background
import com.baniachongmart.app.ui.theme.GreenPrimary
import com.baniachongmart.app.ui.theme.TextPrimary
import com.baniachongmart.app.ui.theme.TextSecondary
import com.baniachongmart.app.ui.theme.TextTertiary
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@SuppressLint("SetJavaScriptEnabled")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CheckoutScreen(
    onBackClick: () -> Unit,
    onOrderComplete: () -> Unit
) {
    val cartItems by CartRepository.cartItems.collectAsState()
    var webViewInstance by remember { mutableStateOf<WebView?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var loadingProgress by remember { mutableIntStateOf(0) }
    var isOrderCompleted by remember { mutableStateOf(false) }

    // Snapshot cart details so that clearing the cart later NEVER loses order details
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

    // Safety guard: never leave the white loading overlay stuck forever
    LaunchedEffect(isLoading) {
        if (isLoading) {
            delay(12_000L)
            isLoading = false
        }
    }

    // Android back navigation handling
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
                        text = if (isOrderCompleted) "অর্ডার সম্পন্ন হয়েছে" else "চেকআউট",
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
                            Icon(
                                imageVector = Icons.Default.Home,
                                contentDescription = "Home",
                                tint = Color.White
                            )
                        }
                    } else {
                        IconButton(onClick = { webViewInstance?.reload() }) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Reload",
                                tint = Color.White
                            )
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
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(16.dp)
                            .height(48.dp)
                    ) {
                        Text(
                            text = "হোমে ফিরে যান (Back to Shop)",
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }
        },
        containerColor = Background
    ) { innerPadding ->
        if (cartItems.isEmpty() && !isOrderCompleted) {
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
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "পণ্য যোগ করে চেকআউট করুন",
                        fontSize = 13.sp,
                        color = TextSecondary
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = onBackClick,
                        colors = ButtonDefaults.buttonColors(containerColor = GreenPrimary),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(text = "পণ্য তালিকায় ফিরুন", color = Color.White)
                    }
                }
            }
        } else {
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
                            settings.databaseEnabled = true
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
                            // Clear ONLY WooCommerce cart/session cookies synchronously so we preserve login
                            // and avoid the async removeAllCookies(null) race with bootstrap fetch().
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

                            // Script to hide headers, footers, website popups, sales notifications, floating ads, remove duplicate logo, and adjust primary logo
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
                                            '.rtsb-notification-style-1',
                                            '.rtsb-notifications-item',
                                            '.rtsb-slider-bottom_left_fadein',
                                            '.rtsb-cart-float-menu',
                                            '.rtsb-drawer-container',
                                            '.rtsb-flying-cart',
                                            '.qlwapp',
                                            '.woocommerce-store-notice',
                                            '.entry-banner',
                                            '.entry-banner-content',
                                            '.pswp__share-modal',
                                            '.light-logo',
                                            'a.light-logo',
                                            '.additional-logo',
                                            '.site-branding .light-logo',
                                            '.mean-container .mean-bar .light-logo'
                                        ];
                                        selectors.forEach(function(sel) {
                                            var els = document.querySelectorAll(sel);
                                            for (var i = 0; i < els.length; i++) {
                                                els[i].remove();
                                            }
                                        });

                                        // Remove duplicate monochrome logo images
                                        var extraImgs = document.querySelectorAll('img[src*="monochrome"], img[src*="payment-logo"]');
                                        for (var k = 0; k < extraImgs.length; k++) {
                                            extraImgs[k].remove();
                                        }

                                        // Style ONLY the single primary dark logo
                                        var mainLogos = document.querySelectorAll('.mean-container .mean-bar a.dark-logo img, a.dark-logo img');
                                        for (var j = 0; j < mainLogos.length; j++) {
                                            mainLogos[j].style.setProperty('max-width', '195px', 'important');
                                            mainLogos[j].style.setProperty('width', '195px', 'important');
                                            mainLogos[j].style.setProperty('height', 'auto', 'important');
                                            mainLogos[j].style.setProperty('max-height', '46px', 'important');
                                            mainLogos[j].style.setProperty('min-height', '36px', 'important');
                                            mainLogos[j].style.setProperty('object-fit', 'contain', 'important');
                                            mainLogos[j].style.setProperty('display', 'block', 'important');
                                        }

                                        // Track user billing email for live order status sync
                                        var emailInput = document.querySelector('input[name="billing_email"]');
                                        if (emailInput && emailInput.value) {
                                            window._checkout_billing_email = emailInput.value.trim();
                                            try { localStorage.setItem('last_billing_email', emailInput.value.trim()); } catch(e){}
                                        }
                                    }

                                    function captureEmailOnInput(e) {
                                        if (e.target && e.target.name === 'billing_email' && e.target.value) {
                                            window._checkout_billing_email = e.target.value.trim();
                                            try { localStorage.setItem('last_billing_email', e.target.value.trim()); } catch(err){}
                                        }
                                    }
                                    document.addEventListener('input', captureEmailOnInput, true);
                                    document.addEventListener('change', captureEmailOnInput, true);

                                    var style = document.getElementById('native-checkout-style');
                                    if (!style) {
                                        style = document.createElement('style');
                                        style.id = 'native-checkout-style';
                                        style.innerHTML = 'header.site-header, body > footer, .site-footer, .storefront-handheld-footer-bar, .mobile-navigation, .breadcrumb, .rtsb-toast-container, .rtsb-notifications, .rtsb-notification-style-1, .rtsb-notifications-item, .rtsb-slider-bottom_left_fadein, .rtsb-cart-float-menu, .rtsb-drawer-container, .rtsb-flying-cart, .qlwapp, .woocommerce-store-notice, .entry-banner, .entry-banner-content, .light-logo, a.light-logo, .additional-logo, img[src*="monochrome"] { display: none !important; visibility: hidden !important; opacity: 0 !important; pointer-events: none !important; height: 0 !important; width: 0 !important; max-height: 0 !important; overflow: hidden !important; position: absolute !important; left: -9999px !important; bottom: -9999px !important; z-index: -9999 !important; } .mean-container .mean-bar a.dark-logo img, a.dark-logo img { max-width: 195px !important; width: 195px !important; height: auto !important; max-height: 46px !important; min-height: 36px !important; object-fit: contain !important; display: block !important; } .mean-container .mean-bar { min-height: 58px !important; padding: 8px 16px !important; display: flex !important; align-items: center !important; background: #FFFFFF !important; border-bottom: 1px solid #E2E8F0 !important; } body { padding-top: 8px !important; padding-bottom: 0 !important; margin-top: 0 !important; margin-bottom: 0 !important; }';
                                        (document.head || document.documentElement).appendChild(style);
                                    }

                                    cleanCheckoutPage();

                                    if (window.MutationObserver && !window._checkoutObserverAttached) {
                                        window._checkoutObserverAttached = true;
                                        var observer = new MutationObserver(function() {
                                            cleanCheckoutPage();
                                        });
                                        var target = document.body || document.documentElement;
                                        if (target) {
                                            observer.observe(target, { childList: true, subtree: true });
                                        }
                                    }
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
                                override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                                    super.onPageStarted(view, url, favicon)
                                    if (url != null && (url.contains("checkout") || url.contains("order-received"))) {
                                        view?.evaluateJavascript(hideChromeAndPopupsScript, null)
                                    }
                                }

                                override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                                    return false // Load all navigation inside the in-app WebView
                                }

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

                                    // Check if order was successfully placed
                                    if (url != null && url.contains("order-received")) {
                                        if (!isOrderCompleted) {
                                            isOrderCompleted = true

                                            val currentSnapshotItems = if (savedCartSnapshot.isNotEmpty()) savedCartSnapshot else cartItems.toList()
                                            val currentSnapshotTotal = if (savedGrandTotal > 0.0) savedGrandTotal else CartRepository.grandTotal
                                            val currentSnapshotCount = if (savedItemCount > 0) savedItemCount else CartRepository.totalItemCount
                                            val itemsSummaryFallback = currentSnapshotItems.joinToString(", ") { "${it.product.cleanName} (${it.quantity}x)" }
                                            val sdf = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())
                                            val orderDate = sdf.format(Date())

                                            val extractedOrderId = url.substringAfter("order-received/")
                                                .substringBefore("/")
                                                .substringBefore("?")
                                                .trim()
                                                .ifBlank { "${System.currentTimeMillis() % 1000000}" }

                                            val extractedKey = if (url.contains("key=")) {
                                                url.substringAfter("key=").substringBefore("&").substringBefore("#").trim()
                                            } else ""

                                            // Extract billing email and page total from the order-received page
                                            val extractScript = """
                                                (function() {
                                                    var email = '';
                                                    try {
                                                        email = window._checkout_billing_email || localStorage.getItem('last_billing_email') || '';
                                                    } catch(e) {}
                                                    if (!email) {
                                                        var el = document.querySelector('input[name="billing_email"], .woocommerce-order-overview__email strong, td.woocommerce-table__cell--billing-email');
                                                        if (el) email = el.value || el.innerText || '';
                                                    }

                                                    var pageTotal = 0;
                                                    var totalEl = document.querySelector('.woocommerce-order-overview__total strong, .woocommerce-Price-amount, .order-total .amount');
                                                    if (totalEl) {
                                                        var text = totalEl.innerText || totalEl.textContent || '';
                                                        var numStr = text.replace(/[^0-9.]/g, '');
                                                        if (numStr) pageTotal = parseFloat(numStr) || 0;
                                                    }

                                                    var scrapedItems = [];
                                                    var productRows = document.querySelectorAll('.woocommerce-table__product-name, .order_item .product-name');
                                                    productRows.forEach(function(row) {
                                                        var name = row.innerText || row.textContent || '';
                                                        if (name) scrapedItems.push(name.trim().replace(/\s+/g, ' '));
                                                    });

                                                    return JSON.stringify({
                                                        email: email.trim(),
                                                        pageTotal: pageTotal,
                                                        scrapedItems: scrapedItems
                                                    });
                                                })();
                                            """.trimIndent()

                                            view?.evaluateJavascript(extractScript) { resultStr ->
                                                var capturedEmail = ""
                                                var pageTotal = 0.0
                                                var scrapedSummary = ""
                                                var scrapedCount = 0

                                                try {
                                                    if (!resultStr.isNullOrBlank() && resultStr != "null") {
                                                        val unquoted = if (resultStr.startsWith("\"") && resultStr.endsWith("\"")) {
                                                            org.json.JSONTokener(resultStr).nextValue().toString()
                                                        } else resultStr
                                                        val json = JSONObject(unquoted)
                                                        capturedEmail = json.optString("email", "").trim()
                                                        pageTotal = json.optDouble("pageTotal", 0.0)
                                                        val itemsArr = json.optJSONArray("scrapedItems")
                                                        if (itemsArr != null && itemsArr.length() > 0) {
                                                            scrapedCount = itemsArr.length()
                                                            val list = mutableListOf<String>()
                                                            for (i in 0 until itemsArr.length()) {
                                                                list.add(itemsArr.getString(i))
                                                            }
                                                            scrapedSummary = list.joinToString(", ")
                                                        }
                                                    }
                                                } catch (e: Exception) {
                                                    capturedEmail = resultStr?.removeSurrounding("\"")?.replace("\\", "")?.trim().orEmpty()
                                                }

                                                val finalAmount = when {
                                                    pageTotal > 0.0 -> pageTotal
                                                    currentSnapshotTotal > 0.0 -> currentSnapshotTotal
                                                    else -> 0.0
                                                }

                                                val finalCount = when {
                                                    currentSnapshotCount > 0 -> currentSnapshotCount
                                                    scrapedCount > 0 -> scrapedCount
                                                    currentSnapshotItems.isNotEmpty() -> currentSnapshotItems.size
                                                    else -> 1
                                                }

                                                val finalSummary = when {
                                                    itemsSummaryFallback.isNotBlank() -> itemsSummaryFallback
                                                    scrapedSummary.isNotBlank() -> scrapedSummary
                                                    else -> "অর্ডারকৃত পণ্যসমূহ"
                                                }

                                                val newOrder = OrderRecord(
                                                    orderId = "#$extractedOrderId",
                                                    date = orderDate,
                                                    totalAmount = finalAmount,
                                                    itemsCount = finalCount,
                                                    itemsSummary = finalSummary,
                                                    status = "অর্ডার গৃহীত হয়েছে (Received)",
                                                    rawOrderId = extractedOrderId,
                                                    orderKey = extractedKey,
                                                    billingEmail = capturedEmail,
                                                    statusRaw = "on-hold",
                                                    items = currentSnapshotItems.toList()
                                                )

                                                // 1. First save order with non-zero, accurate values
                                                PreferenceManager.saveOrder(newOrder)

                                                // 2. NOW safely clear cart (AFTER order is saved!)
                                                CartRepository.clearCart()

                                                // 3. Immediately sync live status & verified details with WooCommerce backend
                                                CoroutineScope(Dispatchers.IO).launch {
                                                    delay(1000)
                                                    PreferenceManager.syncOrder(newOrder)
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // Prepare items JSON for WooCommerce cart sync (supports variation IDs with fallback!)
                            val itemsJson = cartItems.joinToString(prefix = "[", postfix = "]") {
                                val targetId = it.variationId ?: it.product.variations.firstOrNull()?.id ?: it.product.id
                                "{\"id\": $targetId, \"quantity\": ${it.quantity}}"
                            }

                            val bootstrapHtml = """
                                <!DOCTYPE html>
                                <html>
                                <head>
                                <meta name="viewport" content="width=device-width, initial-scale=1.0">
                                <style>
                                  body { margin: 0; background: #FFFFFF; }
                                </style>
                                </head>
                                <body>
                                  <script>
                                    const items = $itemsJson;
                                    async function syncAndOpen() {
                                      try {
                                        // Sequentially add each product to WooCommerce session to prevent PHP race conditions
                                        for (let i = 0; i < items.length; i++) {
                                          const item = items[i];
                                          const fd = new FormData();
                                          fd.append('product_id', item.id);
                                          fd.append('quantity', item.quantity);
                                          try {
                                            const res = await fetch('https://baniachongmart.com/?wc-ajax=add_to_cart', {
                                              method: 'POST',
                                              credentials: 'same-origin',
                                              body: fd
                                            });
                                            const text = await res.text();
                                            if (text && text.indexOf('"error":true') !== -1) {
                                              await fetch('https://baniachongmart.com/?add-to-cart=' + encodeURIComponent(item.id) + '&quantity=' + encodeURIComponent(item.quantity), {
                                                credentials: 'same-origin'
                                              });
                                            }
                                          } catch (e) {
                                            console.error('Add to cart failed for item:', item, e);
                                          }
                                        }
                                      } catch (err) {
                                        console.error('Sync error:', err);
                                      }
                                      window.location.replace('https://baniachongmart.com/checkout/');
                                    }
                                    syncAndOpen();
                                  </script>
                                </body>
                                </html>
                            """.trimIndent()

                            loadDataWithBaseURL(
                                "https://baniachongmart.com/",
                                bootstrapHtml,
                                "text/html",
                                "UTF-8",
                                null
                            )

                            webViewInstance = this
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )

                // Smooth Native Daraz-Style Centered Loading Overlay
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
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(24.dp)
                        ) {
                            LoadingSpinner(
                                modifier = Modifier.size(90.dp),
                                badgeSize = 52.dp,
                                ringSize = 70.dp
                            )
                            Spacer(modifier = Modifier.height(18.dp))
                            Text(
                                text = "চেকআউট প্রস্তুত করা হচ্ছে...",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = TextPrimary
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "নিরাপদ চেকআউট লোড হচ্ছে, অনুগ্রহ করে অপেক্ষা করুন",
                                fontSize = 12.sp,
                                color = TextSecondary
                            )
                            Spacer(modifier = Modifier.height(20.dp))
                            LinearProgressIndicator(
                                progress = { (loadingProgress / 100f).coerceIn(0.15f, 1f) },
                                color = GreenPrimary,
                                trackColor = Color(0xFFF1F5F9),
                                modifier = Modifier
                                    .width(160.dp)
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(2.dp))
                            )
                        }
                    }
                }
            }
        }
    }
}

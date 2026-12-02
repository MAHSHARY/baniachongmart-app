package com.baniachongmart.app.ui.screens.account

import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.webkit.*
import com.baniachongmart.app.data.repository.PreferenceManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.baniachongmart.app.data.api.ApiConstants
import com.baniachongmart.app.ui.components.LoadingSpinner
import com.baniachongmart.app.ui.theme.AmberSecondary
import com.baniachongmart.app.ui.theme.Background
import com.baniachongmart.app.ui.theme.GreenPrimary

class WebAppInterface(
    private val onStatusDetected: (isLoggedIn: Boolean, displayName: String, email: String) -> Unit
) {
    @JavascriptInterface
    fun onUserStatusDetected(isLoggedIn: Boolean, displayName: String, email: String) {
        onStatusDetected(isLoggedIn, displayName, email)
    }
}

@SuppressLint("SetJavaScriptEnabled")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyAccountScreen(
    onBackClick: () -> Unit
) {
    val context = LocalContext.current
    var webViewInstance by remember { mutableStateOf<WebView?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var loadingProgress by remember { mutableIntStateOf(0) }
    var filePathCallback by remember { mutableStateOf<ValueCallback<Array<Uri>>?>(null) }

    val webAppInterface = remember {
        WebAppInterface { isLoggedIn, displayName, email ->
            if (isLoggedIn) {
                val current = PreferenceManager.customerName.value
                val nameToSave = if (displayName.isNotBlank()) displayName else current
                PreferenceManager.setLoggedInUser(nameToSave, email)
            } else {
                PreferenceManager.setLoggedOut()
            }
        }
    }

    val fileChooserLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val uriList = WebChromeClient.FileChooserParams.parseResult(result.resultCode, result.data)
        filePathCallback?.onReceiveValue(uriList)
        filePathCallback = null
    }

    // Handle system back navigation inside WebView history
    BackHandler {
        PreferenceManager.syncLoginFromCookies()
        if (webViewInstance?.canGoBack() == true) {
            webViewInstance?.goBack()
        } else {
            onBackClick()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "লগইন / অ্যাকাউন্ট",
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            fontSize = 17.sp
                        )
                        Text(
                            text = "baniachongmart.com/my-account",
                            color = Color.White.copy(alpha = 0.85f),
                            fontSize = 11.sp
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = {
                        PreferenceManager.syncLoginFromCookies()
                        if (webViewInstance?.canGoBack() == true) {
                            webViewInstance?.goBack()
                        } else {
                            onBackClick()
                        }
                    }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = Color.White
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { webViewInstance?.reload() }) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Reload",
                            tint = Color.White
                        )
                    }
                    IconButton(onClick = {
                        try {
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(ApiConstants.MY_ACCOUNT_URL))
                            context.startActivity(intent)
                        } catch (e: Exception) {
                            e.printStackTrace()
                        }
                    }) {
                        Icon(
                            imageVector = Icons.Default.Language,
                            contentDescription = "Open in Browser",
                            tint = Color.White
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = GreenPrimary)
            )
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
                factory = { ctx ->
                    WebView(ctx).apply {
                        settings.apply {
                            javaScriptEnabled = true
                            domStorageEnabled = true
                            databaseEnabled = true
                            useWideViewPort = true
                            loadWithOverviewMode = true
                            setSupportZoom(true)
                            builtInZoomControls = true
                            displayZoomControls = false
                            cacheMode = WebSettings.LOAD_DEFAULT
                            userAgentString = "$userAgentString BaniachongMartApp/1.2"
                        }

                        // Enable persistent cookies so customer login sessions are preserved across app restarts
                        val cookieManager = CookieManager.getInstance()
                        cookieManager.setAcceptCookie(true)
                        cookieManager.setAcceptThirdPartyCookies(this, true)
                        cookieManager.flush()

                        addJavascriptInterface(webAppInterface, "AndroidBridge")

                        // Script to hide extraneous website chrome (mobile headers with small logo, mean-bar, footers, popups, install banner)
                        // and render a clean, modern, native-feeling WooCommerce customer dashboard.
                        val optimizeDashboardScript = """
                            (function() {
                                function cleanAccountDashboard() {
                                    var hideSelectors = [
                                        'header.site-header',
                                        'header#masthead',
                                        '#masthead',
                                        '.header-area',
                                        '.header-top-bar',
                                        '.header-menu',
                                        '.rt-header-menu',
                                        '.mean-container',
                                        '.mean-bar',
                                        '.mobile-logo',
                                        '.dark-logo',
                                        '.light-logo',
                                        '.header-icon-area',
                                        '.additional-menu-area',
                                        '.site-branding',
                                        'footer',
                                        'footer.site-footer',
                                        '.site-footer',
                                        '.storefront-handheld-footer-bar',
                                        '.mobile-navigation',
                                        '.breadcrumb',
                                        '.entry-banner',
                                        '.entry-banner-content',
                                        '#bm-install-bar',
                                        '.bm-footer-download',
                                        '.qlwapp',
                                        '#qlwapp',
                                        '.qlwapp-toggle',
                                        '.rtsb-notifications',
                                        '.rtsb-cart-float-menu',
                                        '.rtsb-flying-cart',
                                        '.rtsb-drawer-container',
                                        '.woocommerce-store-notice'
                                    ];
                                    hideSelectors.forEach(function(sel) {
                                        var els = document.querySelectorAll(sel);
                                        for (var i = 0; i < els.length; i++) {
                                            els[i].style.setProperty('display', 'none', 'important');
                                            els[i].style.setProperty('visibility', 'hidden', 'important');
                                            els[i].style.setProperty('height', '0', 'important');
                                            els[i].style.setProperty('opacity', '0', 'important');
                                            els[i].style.setProperty('pointer-events', 'none', 'important');
                                        }
                                    });

                                    // Specifically remove dynamically generated install bar and WhatsApp floating widget
                                    var installBar = document.getElementById('bm-install-bar');
                                    if (installBar) installBar.remove();
                                    var qlwapp = document.querySelector('.qlwapp');
                                    if (qlwapp) qlwapp.remove();

                                    // Inject modern, responsive mobile styling for WooCommerce customer dashboard
                                    if (!document.getElementById('bm-account-style')) {
                                        var style = document.createElement('style');
                                        style.id = 'bm-account-style';
                                        style.innerHTML = `
                                            /* Completely remove top website header & mobile mean-bar & install banner */
                                            header.site-header, #masthead, .header-area, .header-top-bar, .header-menu,
                                            .rt-header-menu, .mean-container, .mean-bar, .mobile-logo, .header-icon-area,
                                            footer, footer.site-footer, #bm-install-bar, .qlwapp {
                                                display: none !important;
                                                visibility: hidden !important;
                                                height: 0 !important;
                                                opacity: 0 !important;
                                                pointer-events: none !important;
                                            }

                                            body {
                                                padding-top: 10px !important;
                                                padding-bottom: 30px !important;
                                                background: #f8fafc !important;
                                            }
                                            .site-content { padding-top: 0 !important; }
                                            .entry-content { margin-top: 0 !important; }
                                            .container { max-width: 100% !important; padding-left: 14px !important; padding-right: 14px !important; }

                                            /* --- Beautiful Modern Horizontal Pill Tab Bar for Customer Dashboard --- */
                                            .woocommerce-MyAccount-navigation {
                                                width: 100% !important;
                                                float: none !important;
                                                margin-bottom: 20px !important;
                                                overflow-x: auto !important;
                                                -webkit-overflow-scrolling: touch !important;
                                                padding: 4px 0 8px 0 !important;
                                            }
                                            .woocommerce-MyAccount-navigation ul {
                                                list-style: none !important;
                                                padding: 0 !important;
                                                margin: 0 !important;
                                                display: flex !important;
                                                flex-wrap: nowrap !important;
                                                gap: 10px !important;
                                                border: none !important;
                                                overflow-x: auto !important;
                                                white-space: nowrap !important;
                                            }
                                            .woocommerce-MyAccount-navigation li {
                                                margin: 0 !important;
                                                padding: 0 !important;
                                                border: none !important;
                                                flex-shrink: 0 !important;
                                                position: relative !important;
                                            }

                                            /* ELIMINATE ALL OVERLAPPING FONT ICONS / GLYPHS IN BUTTONS */
                                            .woocommerce-MyAccount-navigation li .icon,
                                            .woocommerce-MyAccount-navigation li i,
                                            .woocommerce-MyAccount-navigation li svg,
                                            .woocommerce-MyAccount-navigation li a::before,
                                            .woocommerce-MyAccount-navigation li a:before,
                                            .woocommerce-MyAccount-navigation li a::after,
                                            .woocommerce-MyAccount-navigation li a:after {
                                                display: none !important;
                                                content: none !important;
                                                opacity: 0 !important;
                                                visibility: hidden !important;
                                            }

                                            .woocommerce-MyAccount-navigation li a {
                                                display: inline-flex !important;
                                                align-items: center !important;
                                                justify-content: center !important;
                                                padding: 9px 20px !important;
                                                background: #ffffff !important;
                                                color: #334155 !important;
                                                border-radius: 22px !important;
                                                text-decoration: none !important;
                                                font-weight: 600 !important;
                                                font-size: 14px !important;
                                                border: 1.5px solid #cbd5e1 !important;
                                                box-shadow: 0 1px 3px rgba(0,0,0,0.06) !important;
                                                transition: all 0.2s ease !important;
                                                line-height: 1.4 !important;
                                            }
                                            .woocommerce-MyAccount-navigation li.is-active a {
                                                background: #059669 !important;
                                                color: #ffffff !important;
                                                border-color: #059669 !important;
                                                box-shadow: 0 3px 8px rgba(5, 150, 105, 0.35) !important;
                                                font-weight: 700 !important;
                                            }

                                            /* Content Area */
                                            .woocommerce-MyAccount-content {
                                                width: 100% !important;
                                                float: none !important;
                                            }
                                            .woocommerce-MyAccount-content > p {
                                                background: #ffffff !important;
                                                padding: 18px !important;
                                                border-radius: 12px !important;
                                                border: 1px solid #e2e8f0 !important;
                                                box-shadow: 0 1px 4px rgba(0,0,0,0.04) !important;
                                                line-height: 1.6 !important;
                                                color: #334155 !important;
                                                font-size: 14.5px !important;
                                            }
                                            .woocommerce-MyAccount-content a {
                                                color: #059669 !important;
                                                font-weight: 600 !important;
                                            }

                                            /* Login and Registration Forms */
                                            .woocommerce-form-login, .woocommerce-form-register {
                                                padding: 20px !important;
                                                border: 1px solid #e2e8f0 !important;
                                                border-radius: 12px !important;
                                                background: #ffffff !important;
                                                box-shadow: 0 2px 8px rgba(0,0,0,0.04) !important;
                                            }
                                            .woocommerce-button, .button, input[type="submit"] {
                                                background-color: #059669 !important;
                                                color: #ffffff !important;
                                                border-radius: 8px !important;
                                                padding: 11px 22px !important;
                                                font-weight: bold !important;
                                                border: none !important;
                                            }
                                            .woocommerce-Orders-table, .woocommerce-table {
                                                width: 100% !important;
                                                border-radius: 8px !important;
                                                overflow: hidden !important;
                                            }
                                        `;
                                        (document.head || document.documentElement).appendChild(style);
                                    }

                                    // Detect WooCommerce login status and customer display name
                                    try {
                                        var logoutLink = document.querySelector('a[href*="customer-logout"], .woocommerce-MyAccount-navigation-link--customer-logout a');
                                        if (!logoutLink) {
                                            var allA = document.getElementsByTagName('a');
                                            for (var i = 0; i < allA.length; i++) {
                                                if (allA[i].href && allA[i].href.indexOf('customer-logout') !== -1) {
                                                    logoutLink = allA[i];
                                                    break;
                                                }
                                            }
                                        }

                                        var detectedName = '';
                                        var strongName = document.querySelector('.woocommerce-MyAccount-content p strong, .woocommerce-MyAccount-content strong');
                                        if (strongName && strongName.innerText && strongName.innerText.trim().length > 0) {
                                            detectedName = strongName.innerText.trim();
                                        }
                                        if (!detectedName) {
                                            var bodyTxt = document.body ? document.body.innerText : '';
                                            var m = bodyTxt.match(/Hello\s+([^\(\n\r]+?)(?:\s*\(not|\s*\?)/i);
                                            if (m && m[1]) {
                                                detectedName = m[1].trim();
                                            }
                                        }

                                        if (logoutLink) {
                                            if (window.AndroidBridge && window.AndroidBridge.onUserStatusDetected) {
                                                window.AndroidBridge.onUserStatusDetected(true, detectedName, '');
                                            }
                                        } else {
                                            var loginForm = document.querySelector('form.login, form.woocommerce-form-login, #customer_login');
                                            if (loginForm) {
                                                if (window.AndroidBridge && window.AndroidBridge.onUserStatusDetected) {
                                                    window.AndroidBridge.onUserStatusDetected(false, '', '');
                                                }
                                            }
                                        }
                                    } catch(e) {}
                                }

                                cleanAccountDashboard();
                                setInterval(cleanAccountDashboard, 400);
                            })();
                        """.trimIndent()

                        webChromeClient = object : WebChromeClient() {
                            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                loadingProgress = newProgress
                                if (newProgress > 25) {
                                    view?.evaluateJavascript(optimizeDashboardScript, null)
                                }
                                if (newProgress >= 90) {
                                    isLoading = false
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

                            override fun onShowFileChooser(
                                webView: WebView?,
                                filePathCallbackInternal: ValueCallback<Array<Uri>>?,
                                fileChooserParams: FileChooserParams?
                            ): Boolean {
                                filePathCallback?.onReceiveValue(null)
                                filePathCallback = filePathCallbackInternal

                                val intent = fileChooserParams?.createIntent() ?: Intent(Intent.ACTION_GET_CONTENT).apply {
                                    type = "*/*"
                                }
                                try {
                                    fileChooserLauncher.launch(intent)
                                } catch (e: Exception) {
                                    filePathCallback = null
                                    return false
                                }
                                return true
                            }
                        }

                        webViewClient = object : WebViewClient() {
                            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                                isLoading = true
                                view?.evaluateJavascript(optimizeDashboardScript, null)
                            }

                            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                                val targetUrl = request?.url?.toString() ?: return false
                                if (targetUrl.startsWith("tel:") || targetUrl.startsWith("mailto:") || targetUrl.startsWith("whatsapp:")) {
                                    try {
                                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(targetUrl))
                                        context.startActivity(intent)
                                    } catch (e: Exception) {
                                        e.printStackTrace()
                                    }
                                    return true
                                }
                                if (targetUrl.contains("customer-logout")) {
                                    PreferenceManager.setLoggedOut()
                                }
                                return false // Load all navigation inside in-app WebView
                            }

                            override fun onPageFinished(view: WebView?, url: String?) {
                                isLoading = false
                                view?.evaluateJavascript(optimizeDashboardScript, null)
                                CookieManager.getInstance().flush()

                                // 1. Sync from cookies
                                PreferenceManager.syncLoginFromCookies()

                                // 2. Direct evaluateJavascript inspection of customer name & login state
                                val inspectScript = """
                                    (function() {
                                        try {
                                            var isLogged = false;
                                            var links = document.getElementsByTagName('a');
                                            for (var i = 0; i < links.length; i++) {
                                                if (links[i].href && links[i].href.indexOf('customer-logout') !== -1) {
                                                    isLogged = true;
                                                    break;
                                                }
                                            }
                                            var name = '';
                                            var strong = document.querySelector('.woocommerce-MyAccount-content p strong, .woocommerce-MyAccount-content strong');
                                            if (strong && strong.innerText && strong.innerText.trim().length > 0) {
                                                name = strong.innerText.trim();
                                            }
                                            if (!name) {
                                                var bodyTxt = document.body ? document.body.innerText : '';
                                                var m = bodyTxt.match(/Hello\s+([^\(\n\r]+?)(?:\s*\(not|\s*\?)/i);
                                                if (m && m[1]) name = m[1].trim();
                                            }
                                            var hasLogin = !!document.querySelector('form.login, form.woocommerce-form-login, #customer_login');
                                            return JSON.stringify({ isLogged: isLogged, name: name, hasLogin: hasLogin });
                                        } catch(e) {
                                            return JSON.stringify({ isLogged: false, name: '', hasLogin: false });
                                        }
                                    })();
                                """.trimIndent()

                                view?.evaluateJavascript(inspectScript) { res ->
                                    try {
                                        if (!res.isNullOrBlank() && res != "null") {
                                            val clean = if (res.startsWith("\"") && res.endsWith("\"")) {
                                                org.json.JSONTokener(res).nextValue() as? String ?: res
                                            } else res
                                            val json = org.json.JSONObject(clean)
                                            val isLogged = json.optBoolean("isLogged", false)
                                            val name = json.optString("name", "").trim()
                                            val hasLogin = json.optBoolean("hasLogin", false)

                                            if (isLogged) {
                                                val current = PreferenceManager.customerName.value
                                                val nameToSave = if (name.isNotBlank()) name else current
                                                PreferenceManager.setLoggedInUser(nameToSave)
                                            } else if (hasLogin && !isLogged) {
                                                val cookies = CookieManager.getInstance().getCookie("https://baniachongmart.com") ?: ""
                                                if (!cookies.contains("wordpress_logged_in_")) {
                                                    PreferenceManager.setLoggedOut()
                                                }
                                            }
                                        }
                                    } catch (_: Exception) {}
                                }
                            }
                        }

                        loadUrl(ApiConstants.MY_ACCOUNT_URL)
                        webViewInstance = this
                    }
                },
                modifier = Modifier.fillMaxSize()
            )

            // Linear Progress Indicator during loading
            if (isLoading) {
                LinearProgressIndicator(
                    progress = { loadingProgress / 100f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter),
                    color = AmberSecondary,
                    trackColor = Color.Transparent
                )
            }

            // Spinner while initial page is blank
            if (isLoading && loadingProgress < 40) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Background.copy(alpha = 0.6f)),
                    contentAlignment = Alignment.Center
                ) {
                    LoadingSpinner()
                }
            }
        }
    }
}

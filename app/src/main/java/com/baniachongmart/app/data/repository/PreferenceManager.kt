package com.baniachongmart.app.data.repository

import android.content.Context
import android.content.SharedPreferences
import android.webkit.CookieManager
import com.baniachongmart.app.BaniachongMartApp
import com.baniachongmart.app.data.model.CartItem
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale

data class OrderRecord(
    val orderId: String,
    val date: String,
    val totalAmount: Double,
    val itemsCount: Int,
    val itemsSummary: String,
    val status: String,
    val rawOrderId: String = "",
    val orderKey: String = "",
    val billingEmail: String = "",
    val statusRaw: String = "",
    val items: List<CartItem> = emptyList()
)

object PreferenceManager {
    private const val PREFS_NAME = "baniachong_mart_prefs"
    private const val KEY_WELCOME_SOUND = "key_welcome_sound_enabled"
    private const val KEY_WISHLIST = "key_wishlist_ids"
    private const val KEY_ORDERS = "key_order_history"
    private const val KEY_USER_LOGGED_IN = "key_user_logged_in"
    private const val KEY_CUSTOMER_NAME = "key_customer_name"
    private const val KEY_CUSTOMER_EMAIL = "key_customer_email"

    private val prefs: SharedPreferences by lazy {
        BaniachongMartApp.instance.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    private val gson = Gson()

    // 1. Welcome Voice Sound Setting (Default: true)
    private val _isWelcomeSoundEnabled = MutableStateFlow(true)
    val isWelcomeSoundEnabled: StateFlow<Boolean> = _isWelcomeSoundEnabled.asStateFlow()

    // 2. Wishlist Product IDs
    private val _wishlistIds = MutableStateFlow<Set<Int>>(emptySet())
    val wishlistIds: StateFlow<Set<Int>> = _wishlistIds.asStateFlow()

    // 3. Order History Records
    private val _orderHistory = MutableStateFlow<List<OrderRecord>>(emptyList())
    val orderHistory: StateFlow<List<OrderRecord>> = _orderHistory.asStateFlow()

    // 4. User Login State & Customer Information
    private val _isUserLoggedIn = MutableStateFlow(false)
    val isUserLoggedIn: StateFlow<Boolean> = _isUserLoggedIn.asStateFlow()

    private val _customerName = MutableStateFlow("")
    val customerName: StateFlow<String> = _customerName.asStateFlow()

    private val _customerEmail = MutableStateFlow("")
    val customerEmail: StateFlow<String> = _customerEmail.asStateFlow()

    init {
        loadPreferences()
    }

    private fun loadPreferences() {
        // Load Welcome Voice setting
        val soundPref = prefs.getBoolean(KEY_WELCOME_SOUND, true)
        _isWelcomeSoundEnabled.value = soundPref

        // Load Wishlist
        val wishlistSet = prefs.getStringSet(KEY_WISHLIST, emptySet()) ?: emptySet()
        _wishlistIds.value = wishlistSet.mapNotNull { it.toIntOrNull() }.toSet()

        // Load Orders
        val ordersJson = prefs.getString(KEY_ORDERS, null)
        if (!ordersJson.isNullOrBlank()) {
            try {
                val type = object : TypeToken<List<OrderRecord>>() {}.type
                val rawList: List<OrderRecord> = gson.fromJson(ordersJson, type) ?: emptyList()
                @Suppress("USELESS_ELVIS")
                _orderHistory.value = rawList.map { rec ->
                    if (rec.items == null) rec.copy(items = emptyList()) else rec
                }
            } catch (_: Exception) {
                _orderHistory.value = emptyList()
            }
        }

        // Load Login State
        _isUserLoggedIn.value = prefs.getBoolean(KEY_USER_LOGGED_IN, false)
        _customerName.value = prefs.getString(KEY_CUSTOMER_NAME, "") ?: ""
        _customerEmail.value = prefs.getString(KEY_CUSTOMER_EMAIL, "") ?: ""

        // Check if user is already logged in via WebView cookies
        syncLoginFromCookies()
    }

    fun extractUsernameFromCookie(cookieString: String?): String? {
        if (cookieString.isNullOrBlank()) return null
        try {
            val pattern = java.util.regex.Pattern.compile("wordpress_logged_in_[a-f0-9]+=([^;%|]+)", java.util.regex.Pattern.CASE_INSENSITIVE)
            val matcher = pattern.matcher(cookieString)
            if (matcher.find()) {
                val raw = matcher.group(1) ?: return null
                return java.net.URLDecoder.decode(raw, "UTF-8").trim()
            }
        } catch (_: Exception) {}
        return null
    }

    fun syncLoginFromCookies() {
        try {
            val cookieManager = CookieManager.getInstance()
            val cookies = cookieManager.getCookie("https://baniachongmart.com")
                ?: cookieManager.getCookie("https://baniachongmart.com/my-account/") ?: ""
            if (cookies.contains("wordpress_logged_in_")) {
                val uname = extractUsernameFromCookie(cookies)
                val current = _customerName.value
                val nameToSave = if (current.isNotBlank()) current else (uname ?: "")
                setLoggedInUser(nameToSave)
            }
        } catch (_: Exception) {}
    }

    fun setLoggedInUser(name: String, email: String = "") {
        _isUserLoggedIn.value = true
        _customerName.value = name
        _customerEmail.value = email
        prefs.edit()
            .putBoolean(KEY_USER_LOGGED_IN, true)
            .putString(KEY_CUSTOMER_NAME, name)
            .putString(KEY_CUSTOMER_EMAIL, email)
            .apply()
    }

    fun setLoggedOut() {
        _isUserLoggedIn.value = false
        _customerName.value = ""
        _customerEmail.value = ""
        prefs.edit()
            .putBoolean(KEY_USER_LOGGED_IN, false)
            .putString(KEY_CUSTOMER_NAME, "")
            .putString(KEY_CUSTOMER_EMAIL, "")
            .apply()
    }

    fun setWelcomeSoundEnabled(enabled: Boolean) {
        _isWelcomeSoundEnabled.value = enabled
        prefs.edit().putBoolean(KEY_WELCOME_SOUND, enabled).apply()
    }

    fun toggleWishlist(productId: Int) {
        val current = _wishlistIds.value.toMutableSet()
        if (current.contains(productId)) {
            current.remove(productId)
        } else {
            current.add(productId)
        }
        _wishlistIds.value = current
        prefs.edit().putStringSet(KEY_WISHLIST, current.map { it.toString() }.toSet()).apply()
    }

    fun isWishlisted(productId: Int): Boolean {
        return _wishlistIds.value.contains(productId)
    }

    fun saveOrder(order: OrderRecord) {
        val current = _orderHistory.value.toMutableList()
        current.add(0, order) // Add newest at top
        _orderHistory.value = current
        val json = gson.toJson(current)
        prefs.edit().putString(KEY_ORDERS, json).apply()
    }

    fun updateOrder(updatedOrder: OrderRecord) {
        val current = _orderHistory.value.toMutableList()
        val index = current.indexOfFirst {
            it.orderId == updatedOrder.orderId ||
                (it.rawOrderId.isNotBlank() && it.rawOrderId == updatedOrder.rawOrderId)
        }
        if (index != -1) {
            current[index] = updatedOrder
            _orderHistory.value = current
            val json = gson.toJson(current)
            prefs.edit().putString(KEY_ORDERS, json).apply()
        }
    }

    /**
     * Live sync order status with WooCommerce Store API
     */
    suspend fun syncOrder(order: OrderRecord): OrderRecord = withContext(Dispatchers.IO) {
        val rawId = order.rawOrderId.ifBlank { order.orderId.replace("#", "").trim() }
        if (rawId.isBlank()) return@withContext order

        try {
            val urlBuilder = StringBuilder("https://baniachongmart.com/wp-json/wc/store/v1/order/$rawId")
            val params = mutableListOf<String>()
            if (order.orderKey.isNotBlank()) {
                params.add("key=${URLEncoder.encode(order.orderKey, "UTF-8")}")
            }
            if (order.billingEmail.isNotBlank()) {
                params.add("billing_email=${URLEncoder.encode(order.billingEmail, "UTF-8")}")
            }
            if (params.isNotEmpty()) {
                urlBuilder.append("?").append(params.joinToString("&"))
            }

            val url = URL(urlBuilder.toString())
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 7000
                readTimeout = 7000
                setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android; BaniachongMartApp)")
                setRequestProperty("Accept", "application/json")
                try {
                    val cookies = CookieManager.getInstance().getCookie("https://baniachongmart.com")
                    if (!cookies.isNullOrBlank()) {
                        setRequestProperty("Cookie", cookies)
                    }
                } catch (_: Exception) {}
            }

            if (conn.responseCode == 200) {
                val responseText = conn.inputStream.bufferedReader().use { it.readText() }
                val jsonObj = JSONObject(responseText)
                val statusRaw = jsonObj.optString("status", "").trim()
                val mappedStatus = if (statusRaw.isNotBlank()) mapWooCommerceStatus(statusRaw) else order.status

                // 1. Recover or verify total amount
                var newTotal = order.totalAmount
                val totalsObj = jsonObj.optJSONObject("totals")
                if (totalsObj != null) {
                    val rawTotalPrice = totalsObj.optString("total_price", "").trim()
                    val minorUnit = totalsObj.optInt("currency_minor_unit", 0)
                    val parsedPrice = rawTotalPrice.toDoubleOrNull()
                    if (parsedPrice != null && parsedPrice > 0.0) {
                        val calcTotal = if (minorUnit > 0) parsedPrice / Math.pow(10.0, minorUnit.toDouble()) else parsedPrice
                        if (newTotal <= 0.0 || calcTotal > 0.0) {
                            if (newTotal <= 0.0) {
                                newTotal = calcTotal
                            }
                        }
                    }
                } else if (newTotal <= 0.0) {
                    val totalStr = jsonObj.optString("total", "").replace(Regex("[^0-9.]"), "")
                    val parsed = totalStr.toDoubleOrNull()
                    if (parsed != null && parsed > 0.0) {
                        newTotal = parsed
                    }
                }

                // 2. Recover or verify items count and summary
                var newItemsCount = order.itemsCount
                var newItemsSummary = order.itemsSummary
                val itemsArr = jsonObj.optJSONArray("items")
                if (itemsArr != null && itemsArr.length() > 0) {
                    var sumQty = 0
                    val sumNames = mutableListOf<String>()
                    for (i in 0 until itemsArr.length()) {
                        val itm = itemsArr.getJSONObject(i)
                        val name = itm.optString("name", "").trim()
                        val qty = itm.optInt("quantity", 1)
                        sumQty += qty
                        if (name.isNotBlank()) {
                            sumNames.add("$name (${qty}x)")
                        }
                    }
                    if (newItemsCount <= 0 && sumQty > 0) {
                        newItemsCount = sumQty
                    }
                    if (newItemsSummary.isBlank() && sumNames.isNotEmpty()) {
                        newItemsSummary = sumNames.joinToString(", ")
                    }
                }

                val updated = order.copy(
                    status = mappedStatus,
                    statusRaw = statusRaw.ifBlank { order.statusRaw },
                    totalAmount = newTotal,
                    itemsCount = newItemsCount,
                    itemsSummary = newItemsSummary
                )
                updateOrder(updated)
                return@withContext updated
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return@withContext order
    }

    suspend fun syncAllOrders() = withContext(Dispatchers.IO) {
        val orders = _orderHistory.value
        for (ord in orders) {
            syncOrder(ord)
        }
    }

    fun mapWooCommerceStatus(status: String): String {
        return when (status.lowercase(Locale.ROOT).trim()) {
            "processing" -> "প্রক্রিয়াধীন (Processing)"
            "on-hold", "on_hold" -> "হোল্ডে আছে (On-Hold)"
            "completed" -> "সম্পন্ন হয়েছে (Completed)"
            "pending" -> "অপেক্ষমান (Pending)"
            "cancelled" -> "বাতিল করা হয়েছে (Cancelled)"
            "refunded" -> "মূল্য ফেরত (Refunded)"
            "failed" -> "ব্যর্থ হয়েছে (Failed)"
            else -> status.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.ROOT) else it.toString() }
        }
    }
}

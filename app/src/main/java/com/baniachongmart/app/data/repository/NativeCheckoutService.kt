package com.baniachongmart.app.data.repository

import android.content.Context
import android.webkit.CookieManager
import com.baniachongmart.app.BaniachongMartApp
import com.baniachongmart.app.data.model.CartItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

data class ShippingRateOption(
    val rateId: String,
    val name: String,
    val price: Double,
    val selected: Boolean
)

data class AppliedCouponInfo(
    val code: String,
    val discountAmount: Double
)

data class CheckoutSummary(
    val itemsSubtotal: Double,
    val shippingTotal: Double,
    val discountTotal: Double,
    val grandTotal: Double,
    val shippingRates: List<ShippingRateOption>,
    val paymentMethods: List<String>,
    val appliedCoupons: List<AppliedCouponInfo>
)

data class NativeOrderReceipt(
    val orderId: Int,
    val orderNumber: String,
    val orderKey: String,
    val status: String
)

data class SavedCustomerAddress(
    val name: String = "",
    val phone: String = "",
    val address: String = "",
    val city: String = "বানিয়াচং",
    val email: String = ""
)

class NativeCheckoutService {

    companion object {
        private const val STORE_BASE = "https://baniachongmart.com/wp-json/wc/store/v1"
        private const val PREFS_ADDR = "baniachong_checkout_addr_prefs"
        private const val KEY_NAME = "addr_name"
        private const val KEY_PHONE = "addr_phone"
        private const val KEY_ADDRESS = "addr_line"
        private const val KEY_CITY = "addr_city"
        private const val KEY_EMAIL = "addr_email"
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

        fun loadSavedAddress(): SavedCustomerAddress {
            return try {
                val prefs = BaniachongMartApp.instance.getSharedPreferences(PREFS_ADDR, Context.MODE_PRIVATE)
                SavedCustomerAddress(
                    name = prefs.getString(KEY_NAME, "") ?: "",
                    phone = prefs.getString(KEY_PHONE, "") ?: "",
                    address = prefs.getString(KEY_ADDRESS, "") ?: "",
                    city = prefs.getString(KEY_CITY, "বানিয়াচং")?.ifBlank { "বানিয়াচং" } ?: "বানিয়াচং",
                    email = prefs.getString(KEY_EMAIL, "") ?: ""
                )
            } catch (_: Exception) {
                SavedCustomerAddress()
            }
        }

        fun saveAddress(addr: SavedCustomerAddress) {
            try {
                val prefs = BaniachongMartApp.instance.getSharedPreferences(PREFS_ADDR, Context.MODE_PRIVATE)
                prefs.edit()
                    .putString(KEY_NAME, addr.name.trim())
                    .putString(KEY_PHONE, addr.phone.trim())
                    .putString(KEY_ADDRESS, addr.address.trim())
                    .putString(KEY_CITY, addr.city.trim().ifBlank { "বানিয়াচং" })
                    .putString(KEY_EMAIL, addr.email.trim())
                    .apply()
            } catch (_: Exception) {}
        }
    }

    private val cookieStore = ConcurrentHashMap<String, Cookie>()
    @Volatile
    private var currentNonce: String = ""

    private val cookieJar = object : CookieJar {
        override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
            cookies.forEach { cookie ->
                cookieStore[cookie.name] = cookie
            }
        }

        override fun loadForRequest(url: HttpUrl): List<Cookie> {
            val now = System.currentTimeMillis()
            val list = cookieStore.values.filter { it.expiresAt >= now }.toMutableList()

            // Attach WordPress login cookie from WebView CookieManager if user is logged in
            try {
                val rawWebCookies = CookieManager.getInstance().getCookie("https://baniachongmart.com").orEmpty()
                rawWebCookies.split(";").forEach { rawPair ->
                    val idx = rawPair.indexOf('=')
                    if (idx > 0) {
                        val name = rawPair.substring(0, idx).trim()
                        val value = rawPair.substring(idx + 1).trim()
                        if (name.startsWith("wordpress_logged_in_") && !cookieStore.containsKey(name)) {
                            list.add(
                                Cookie.Builder()
                                    .name(name)
                                    .value(value)
                                    .domain(url.host)
                                    .path("/")
                                    .build()
                            )
                        }
                    }
                }
            } catch (_: Exception) {}

            return list
        }
    }

    private val client = OkHttpClient.Builder()
        .cookieJar(cookieJar)
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(25, TimeUnit.SECONDS)
        .build()

    private fun executeJson(
        method: String,
        endpoint: String,
        jsonBody: JSONObject? = null
    ): JSONObject {
        val url = "$STORE_BASE$endpoint"
        val builder = Request.Builder()
            .url(url)
            .header("Accept", "application/json")
            .header("User-Agent", "Mozilla/5.0 (Linux; Android; BaniachongMartApp)")

        if (currentNonce.isNotBlank()) {
            builder.header("Nonce", currentNonce)
        }

        when (method) {
            "POST" -> {
                val payload = (jsonBody?.toString() ?: "{}").toRequestBody(JSON_MEDIA_TYPE)
                builder.post(payload)
            }
            "DELETE" -> {
                val payload = (jsonBody?.toString() ?: "{}").toRequestBody(JSON_MEDIA_TYPE)
                builder.delete(payload)
            }
            else -> builder.get()
        }

        client.newCall(builder.build()).execute().use { response ->
            response.header("Nonce")?.takeIf { it.isNotBlank() }?.let {
                currentNonce = it
            }
            val bodyStr = response.body?.string().orEmpty()
            val parsed = if (bodyStr.isNotBlank() && bodyStr.trimStart().startsWith("{")) {
                JSONObject(bodyStr)
            } else {
                JSONObject()
            }

            if (!response.isSuccessful) {
                val rawMsg = parsed.optString("message", "").ifBlank {
                    "HTTP ${response.code}: সার্ভার থেকে ত্রুটি পাওয়া গেছে"
                }
                val cleanMsg = rawMsg.replace(Regex("<[^>]*>"), "").trim()
                throw IllegalStateException(cleanMsg)
            }
            return parsed
        }
    }

    private fun parseSummary(cartJson: JSONObject): CheckoutSummary {
        val totals = cartJson.optJSONObject("totals") ?: JSONObject()
        val itemsSubtotal = (totals.optString("total_items", "0").toDoubleOrNull() ?: 0.0) / 100.0
        val shippingTotal = (totals.optString("total_shipping", "0").toDoubleOrNull() ?: 0.0) / 100.0
        val discountTotal = (totals.optString("total_discount", "0").toDoubleOrNull() ?: 0.0) / 100.0
        val grandTotal = (totals.optString("total_price", "0").toDoubleOrNull() ?: 0.0) / 100.0

        val shippingRates = mutableListOf<ShippingRateOption>()
        val packagesArr = cartJson.optJSONArray("shipping_rates") ?: JSONArray()
        if (packagesArr.length() > 0) {
            val firstPkg = packagesArr.optJSONObject(0)
            val ratesArr = firstPkg?.optJSONArray("shipping_rates") ?: JSONArray()
            for (i in 0 until ratesArr.length()) {
                val r = ratesArr.optJSONObject(i) ?: continue
                shippingRates.add(
                    ShippingRateOption(
                        rateId = r.optString("rate_id"),
                        name = r.optString("name"),
                        price = (r.optString("price", "0").toDoubleOrNull() ?: 0.0) / 100.0,
                        selected = r.optBoolean("selected", false)
                    )
                )
            }
        }

        val paymentMethods = mutableListOf<String>()
        val pmArr = cartJson.optJSONArray("payment_methods") ?: JSONArray()
        for (i in 0 until pmArr.length()) {
            pmArr.optString(i).takeIf { it.isNotBlank() }?.let { paymentMethods.add(it) }
        }

        val coupons = mutableListOf<AppliedCouponInfo>()
        val couponArr = cartJson.optJSONArray("coupons") ?: JSONArray()
        for (i in 0 until couponArr.length()) {
            val c = couponArr.optJSONObject(i) ?: continue
            val cTotals = c.optJSONObject("totals")
            val cDisc = (cTotals?.optString("total_discount", "0")?.toDoubleOrNull() ?: 0.0) / 100.0
            coupons.add(AppliedCouponInfo(code = c.optString("code"), discountAmount = cDisc))
        }

        return CheckoutSummary(
            itemsSubtotal = itemsSubtotal,
            shippingTotal = shippingTotal,
            discountTotal = discountTotal,
            grandTotal = grandTotal,
            shippingRates = shippingRates,
            paymentMethods = paymentMethods,
            appliedCoupons = coupons
        )
    }

    suspend fun syncCartAndLoadSummary(items: List<CartItem>): Result<CheckoutSummary> = withContext(Dispatchers.IO) {
        try {
            cookieStore.clear()
            currentNonce = ""

            val initialCart = executeJson("GET", "/cart")
            val existingItems = initialCart.optJSONArray("items")
            if (existingItems != null && existingItems.length() > 0) {
                executeJson("DELETE", "/cart/items")
            }

            var latestCartJson = initialCart
            for (item in items) {
                val targetId = item.variationId ?: item.product.variations.firstOrNull()?.id ?: item.product.id
                val payload = JSONObject().apply {
                    put("id", targetId)
                    put("quantity", item.quantity)
                }
                latestCartJson = executeJson("POST", "/cart/add-item", payload)
            }

            Result.success(parseSummary(latestCartJson))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun selectShippingRate(rateId: String): Result<CheckoutSummary> = withContext(Dispatchers.IO) {
        try {
            val payload = JSONObject().apply {
                put("package_id", 0)
                put("rate_id", rateId)
            }
            val cartJson = executeJson("POST", "/cart/select-shipping-rate", payload)
            Result.success(parseSummary(cartJson))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun applyCoupon(code: String): Result<CheckoutSummary> = withContext(Dispatchers.IO) {
        try {
            val payload = JSONObject().apply { put("code", code.trim()) }
            val cartJson = executeJson("POST", "/cart/apply-coupon", payload)
            Result.success(parseSummary(cartJson))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun removeCoupon(code: String): Result<CheckoutSummary> = withContext(Dispatchers.IO) {
        try {
            val payload = JSONObject().apply { put("code", code.trim()) }
            val cartJson = executeJson("POST", "/cart/remove-coupon", payload)
            Result.success(parseSummary(cartJson))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun submitOrder(
        fullName: String,
        phone: String,
        address: String,
        city: String,
        email: String,
        customerNote: String,
        paymentMethod: String = "cod"
    ): Result<NativeOrderReceipt> = withContext(Dispatchers.IO) {
        try {
            val cleanName = fullName.trim()
            val cleanPhone = phone.trim()
            val cleanAddress = address.trim()
            val cleanCity = city.trim().ifBlank { "বানিয়াচং" }
            val cleanEmail = email.trim().ifBlank {
                val digits = cleanPhone.filter { it.isDigit() }.ifBlank { "guest" }
                "customer.$digits@baniachongmart.com"
            }

            val nameParts = cleanName.split(Regex("\\s+"), limit = 2)
            val firstName = nameParts.getOrNull(0) ?: cleanName
            val lastName = nameParts.getOrNull(1) ?: ""

            val billing = JSONObject().apply {
                put("first_name", firstName)
                put("last_name", lastName)
                put("company", "")
                put("address_1", cleanAddress)
                put("address_2", "")
                put("city", cleanCity)
                put("state", "BD-20")
                put("postcode", "3350")
                put("country", "BD")
                put("email", cleanEmail)
                put("phone", cleanPhone)
            }

            val shipping = JSONObject().apply {
                put("first_name", firstName)
                put("last_name", lastName)
                put("company", "")
                put("address_1", cleanAddress)
                put("address_2", "")
                put("city", cleanCity)
                put("state", "BD-20")
                put("postcode", "3350")
                put("country", "BD")
                put("phone", cleanPhone)
            }

            val payload = JSONObject().apply {
                put("billing_address", billing)
                put("shipping_address", shipping)
                put("payment_method", paymentMethod)
                put("customer_note", customerNote.trim())
            }

            val res = executeJson("POST", "/checkout", payload)
            val orderId = res.optInt("order_id", 0)
            val orderNumber = res.optString("order_number", orderId.toString()).ifBlank { orderId.toString() }
            val orderKey = res.optString("order_key", "")
            val status = res.optString("status", "processing")

            saveAddress(
                SavedCustomerAddress(
                    name = cleanName,
                    phone = cleanPhone,
                    address = cleanAddress,
                    city = cleanCity,
                    email = email.trim()
                )
            )

            Result.success(
                NativeOrderReceipt(
                    orderId = orderId,
                    orderNumber = orderNumber,
                    orderKey = orderKey,
                    status = status
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}

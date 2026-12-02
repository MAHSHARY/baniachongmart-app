package com.baniachongmart.app.data.repository

import android.content.Context
import android.content.SharedPreferences
import com.baniachongmart.app.BaniachongMartApp
import com.baniachongmart.app.data.model.CartItem
import com.baniachongmart.app.data.model.OrderCustomerInfo
import com.baniachongmart.app.data.model.OrderSubmissionResult
import com.baniachongmart.app.data.model.Product
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.random.Random

object CartRepository {

    private const val PREFS_NAME = "baniachong_mart_prefs"
    private const val KEY_CART_ITEMS = "key_saved_cart_items"

    private val prefs: SharedPreferences? by lazy {
        try {
            BaniachongMartApp.instance.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        } catch (_: Exception) {
            null
        }
    }

    private val gson = Gson()

    private val _cartItems = MutableStateFlow<List<CartItem>>(loadSavedCart())
    val cartItems: StateFlow<List<CartItem>> = _cartItems.asStateFlow()

    private fun loadSavedCart(): List<CartItem> {
        return try {
            val json = prefs?.getString(KEY_CART_ITEMS, null) ?: return emptyList()
            val type = object : TypeToken<List<CartItem>>() {}.type
            val restored: List<CartItem>? = gson.fromJson(json, type)
            restored?.filter { it.quantity > 0 } ?: emptyList()
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun persistCart(items: List<CartItem>) {
        try {
            prefs?.edit()?.putString(KEY_CART_ITEMS, gson.toJson(items))?.apply()
        } catch (_: Exception) {}
    }

    fun addToCart(
        product: Product,
        quantity: Int = 1,
        variation: String? = null,
        variationId: Int? = null,
        unitPrice: Double? = null
    ) {
        if (!product.isInStock) return
        val effectivePrice = unitPrice ?: product.displayPrice
        val current = _cartItems.value.toMutableList()
        val index = current.indexOfFirst {
            it.product.id == product.id && it.variationId == variationId && it.selectedVariation == variation
        }
        if (index >= 0) {
            val existing = current[index]
            current[index] = existing.copy(quantity = existing.quantity + quantity)
        } else {
            current.add(
                CartItem(
                    product = product,
                    quantity = quantity,
                    selectedVariation = variation,
                    variationId = variationId,
                    unitPrice = effectivePrice
                )
            )
        }
        _cartItems.value = current
        persistCart(current)
    }

    fun updateQuantity(productId: Int, newQuantity: Int, variationId: Int? = null, variation: String? = null) {
        val current = _cartItems.value.toMutableList()
        val index = current.indexOfFirst {
            it.product.id == productId &&
            (variationId == null || it.variationId == variationId) &&
            (variation == null || it.selectedVariation == variation)
        }
        if (index >= 0) {
            if (newQuantity <= 0) {
                current.removeAt(index)
            } else {
                current[index] = current[index].copy(quantity = newQuantity)
            }
            _cartItems.value = current
            persistCart(current)
        }
    }

    fun removeFromCart(productId: Int, variationId: Int? = null, variation: String? = null) {
        val updated = _cartItems.value.filterNot {
            it.product.id == productId &&
            (variationId == null || it.variationId == variationId) &&
            (variation == null || it.selectedVariation == variation)
        }
        _cartItems.value = updated
        persistCart(updated)
    }

    fun clearCart() {
        _cartItems.value = emptyList()
        persistCart(emptyList())
    }

    val subtotal: Double
        get() = _cartItems.value.sumOf { it.totalPrice }

    val deliveryCharge: Double
        get() = 0.0

    val grandTotal: Double
        get() = subtotal

    val totalItemCount: Int
        get() = _cartItems.value.sumOf { it.quantity }

    suspend fun placeOrder(customerInfo: OrderCustomerInfo): OrderSubmissionResult {
        if (_cartItems.value.isEmpty()) {
            return OrderSubmissionResult(isSuccess = false, message = "আপনার কার্ট খালি!")
        }

        val generatedOrderId = "BM-" + Random.nextInt(100000, 999999)
        clearCart()

        return OrderSubmissionResult(
            isSuccess = true,
            orderId = generatedOrderId,
            message = "অর্ডার সফলভাবে গ্রহণ করা হয়েছে! অর্ডার আইডি: $generatedOrderId"
        )
    }
}

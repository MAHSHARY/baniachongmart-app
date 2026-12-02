package com.baniachongmart.app.data.model

data class CartItem(
    val product: Product,
    var quantity: Int = 1,
    val selectedVariation: String? = null,
    val variationId: Int? = null,
    val unitPrice: Double = product.displayPrice
) {
    val totalPrice: Double
        get() = unitPrice * quantity
}

package com.baniachongmart.app.data.model

data class OrderCustomerInfo(
    val fullName: String,
    val phone: String,
    val deliveryAddress: String,
    val unionArea: String,
    val note: String = "",
    val paymentMethod: PaymentMethod = PaymentMethod.CASH_ON_DELIVERY
)

enum class PaymentMethod(val titleBn: String, val titleEn: String) {
    CASH_ON_DELIVERY("ক্যাশ অন ডেলিভারি (পণ্য পেয়ে টাকা)", "Cash on Delivery"),
    BKASH("বিকাশ (অগ্রিম পরিশোধ)", "bKash"),
    NAGAD("নগদ (অগ্রিম পরিশোধ)", "Nagad")
}

data class OrderSubmissionResult(
    val isSuccess: Boolean,
    val orderId: String? = null,
    val message: String
)

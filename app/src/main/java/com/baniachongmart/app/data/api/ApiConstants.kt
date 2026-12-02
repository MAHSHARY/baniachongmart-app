package com.baniachongmart.app.data.api

object ApiConstants {
    const val BASE_URL = "https://baniachongmart.com/wp-json/wc/store/v1/"
    const val WC_V3_URL = "https://baniachongmart.com/wp-json/wc/v3/"
    const val SITE_URL = "https://baniachongmart.com/"

    // Store Info
    const val HOTLINE = "01306774455"
    const val HOTLINE_DISPLAY = "01306-774455"
    const val WHATSAPP_NUMBER = "01306774466"
    const val STORE_EMAIL = "contact@baniachongmart.com"
    const val STORE_ADDRESS = "বড় বাজার, বানিয়াচং, হবিগঞ্জ, বাংলাদেশ"
    const val DEFAULT_DELIVERY_CHARGE = 40.0 // BDT 40 inside Boro Bazar
    const val MY_ACCOUNT_URL = "https://baniachongmart.com/my-account/"

    // Optional Consumer Key / Secret if using v3 endpoints
    var consumerKey: String = ""
    var consumerSecret: String = ""
}

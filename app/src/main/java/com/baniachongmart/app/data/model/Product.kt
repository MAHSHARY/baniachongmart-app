package com.baniachongmart.app.data.model

import com.google.gson.annotations.SerializedName

fun String.cleanHtml(): String {
    return this.replace("&amp;", "&")
        .replace("&#8211;", "–")
        .replace("&#8217;", "’")
        .replace("&#8220;", "\"")
        .replace("&#8221;", "\"")
        .replace("&#038;", "&")
        .replace("&quot;", "\"")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace(Regex("<[^>]*>"), "")
        .trim()
}

fun Product.isExcludedProduct(): Boolean {
    if (id == 4816 || id == 4819) return true
    val s = (slug ?: "").lowercase()
    if (s.contains("bazar-list") || s.contains("medicine-list")) return true
    val n = name.lowercase()
    if (n.contains("তালিকা পাঠান") || n.contains("বাজারের তালিকা") || n.contains("ওষুধের তালিকা")) return true
    return false
}

data class Product(
    @SerializedName("id") val id: Int,
    @SerializedName("name") val name: String,
    @SerializedName("slug") val slug: String? = null,
    @SerializedName("short_description") val shortDescription: String? = "",
    @SerializedName("description") val description: String? = "",
    @SerializedName("prices") val prices: ProductPrices? = null,
    @SerializedName("images") val images: List<ProductImage> = emptyList(),
    @SerializedName("categories") val categories: List<ProductCategoryRef> = emptyList(),
    @SerializedName("attributes") val attributes: List<ProductAttribute> = emptyList(),
    @SerializedName("weight") val weight: String? = null,
    @SerializedName("is_in_stock") val isInStock: Boolean = true,
    @SerializedName("on_sale") val onSale: Boolean = false,
    @SerializedName("variations") val variations: List<ProductVariationRef> = emptyList()
) {
    val cleanName: String
        get() = name.cleanHtml()

    val displayPrice: Double
        get() {
            val raw = prices?.price ?: return 0.0
            return (raw.toDoubleOrNull() ?: 0.0) / 100.0
        }

    val displayRegularPrice: Double
        get() {
            val raw = prices?.regularPrice ?: return displayPrice
            return (raw.toDoubleOrNull() ?: 0.0) / 100.0
        }

    val minPrice: Double
        get() {
            val raw = prices?.priceRange?.minAmount ?: prices?.price ?: return displayPrice
            return (raw.toDoubleOrNull() ?: 0.0) / 100.0
        }

    val maxPrice: Double
        get() {
            val raw = prices?.priceRange?.maxAmount ?: prices?.price ?: return minPrice
            return (raw.toDoubleOrNull() ?: 0.0) / 100.0
        }

    val hasPriceRange: Boolean
        get() = maxPrice > minPrice

    val formattedPriceDisplay: String
        get() {
            return if (hasPriceRange) {
                "৳ ${minPrice.toInt()} - ৳ ${maxPrice.toInt()}"
            } else {
                "৳ ${displayPrice.toInt()}"
            }
        }

    val mainImageUrl: String
        get() = images.firstOrNull()?.src ?: ""

    val cleanShortDescription: String
        get() = shortDescription?.cleanHtml() ?: ""

    val cleanDescription: String
        get() = description?.cleanHtml() ?: ""
}

data class ProductAttribute(
    @SerializedName("id") val id: Int = 0,
    @SerializedName("name") val name: String,
    @SerializedName("taxonomy") val taxonomy: String? = null,
    @SerializedName("has_variations") val hasVariations: Boolean = false,
    @SerializedName("terms") val terms: List<AttributeTerm> = emptyList()
)

data class AttributeTerm(
    @SerializedName("id") val id: Int = 0,
    @SerializedName("name") val name: String,
    @SerializedName("slug") val slug: String? = null
)

data class ProductPrices(
    @SerializedName("price") val price: String? = "0",
    @SerializedName("regular_price") val regularPrice: String? = "0",
    @SerializedName("sale_price") val salePrice: String? = "0",
    @SerializedName("price_range") val priceRange: PriceRange? = null,
    @SerializedName("currency_code") val currencyCode: String? = "BDT",
    @SerializedName("currency_symbol") val currencySymbol: String? = "৳"
)

data class PriceRange(
    @SerializedName("min_amount") val minAmount: String? = null,
    @SerializedName("max_amount") val maxAmount: String? = null
)

data class ProductImage(
    @SerializedName("id") val id: Int,
    @SerializedName("src") val src: String,
    @SerializedName("thumbnail") val thumbnail: String? = null,
    @SerializedName("name") val name: String? = null
)

data class ProductCategoryRef(
    @SerializedName("id") val id: Int,
    @SerializedName("name") val name: String,
    @SerializedName("slug") val slug: String
)

data class ProductVariationRef(
    @SerializedName("id") val id: Int,
    @SerializedName("attributes") val attributes: List<VariationAttribute> = emptyList()
)

data class VariationAttribute(
    @SerializedName("name") val name: String,
    @SerializedName("value") val value: String
)

data class ProductVariationDetails(
    val id: Int,
    val attributeName: String,
    val attributeValue: String,
    val price: Double,
    val regularPrice: Double,
    val isInStock: Boolean
)

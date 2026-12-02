package com.baniachongmart.app.data.model

import com.google.gson.annotations.SerializedName

data class Category(
    @SerializedName("id") val id: Int,
    @SerializedName("name") val name: String,
    @SerializedName("slug") val slug: String,
    @SerializedName("description") val description: String? = null,
    @SerializedName("parent") val parent: Int = 0,
    @SerializedName("count") val count: Int = 0,
    @SerializedName("image") val image: CategoryImage? = null
) {
    val cleanName: String
        get() = name.cleanHtml()

    val imageUrl: String
        get() = image?.src ?: ""
}

data class CategoryImage(
    @SerializedName("id") val id: Int,
    @SerializedName("src") val src: String,
    @SerializedName("thumbnail") val thumbnail: String? = null,
    @SerializedName("name") val name: String? = null
)

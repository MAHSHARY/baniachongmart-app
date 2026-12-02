package com.baniachongmart.app.data.api

import com.baniachongmart.app.data.model.Category
import com.baniachongmart.app.data.model.Product
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface WooCommerceStoreApi {

    @GET("products")
    suspend fun getProducts(
        @Query("per_page") perPage: Int = 20,
        @Query("page") page: Int = 1,
        @Query("category") categoryId: Int? = null,
        @Query("search") search: String? = null,
        @Query("featured") featured: Boolean? = null,
        @Query("slug") slug: String? = null,
        @Query("_cb") cacheBust: Long? = null
    ): List<Product>

    @GET("products/{id}")
    suspend fun getProductDetails(
        @Path("id") id: Int
    ): Product

    @GET("products/categories")
    suspend fun getCategories(
        @Query("per_page") perPage: Int = 100,
        @Query("page") page: Int = 1,
        @Query("hide_empty") hideEmpty: Boolean = false,
        @Query("_cb") cacheBust: Long? = null
    ): List<Category>
}

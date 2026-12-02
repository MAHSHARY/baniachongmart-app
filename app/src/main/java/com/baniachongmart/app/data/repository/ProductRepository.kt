package com.baniachongmart.app.data.repository

import com.baniachongmart.app.data.api.RetrofitClient
import com.baniachongmart.app.data.model.Category
import com.baniachongmart.app.data.model.Product
import com.baniachongmart.app.data.model.ProductVariationDetails
import com.baniachongmart.app.data.model.isExcludedProduct
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext

/**
 * In-memory Cache to eliminate unnecessary reloading when navigating back and forth
 */
object AppCache {
    var categories: List<Category>? = null
    val productsByCategory = mutableMapOf<String, List<Product>>()
    val productDetails = mutableMapOf<Int, Product>()
    val productVariations = mutableMapOf<Int, List<ProductVariationDetails>>()
    var homeFeaturedGroups: List<Any>? = null // CategoryWithProducts list cache
}

class ProductRepository {

    suspend fun getProducts(
        page: Int = 1,
        perPage: Int = 20,
        categoryId: Int? = null,
        searchQuery: String? = null,
        forceRefresh: Boolean = false
    ): Result<List<Product>> = withContext(Dispatchers.IO) {
        val cacheKey = "cat_${categoryId}_q_${searchQuery}_p_${page}_sz_${perPage}"

        if (!forceRefresh && AppCache.productsByCategory.containsKey(cacheKey)) {
            return@withContext Result.success(AppCache.productsByCategory[cacheKey]!!)
        }

        try {
            val rawResponse = RetrofitClient.api.getProducts(
                page = page,
                perPage = perPage,
                categoryId = categoryId,
                search = searchQuery
            )
            val response = rawResponse.filter { !it.isExcludedProduct() }
            if (response.isNotEmpty()) {
                AppCache.productsByCategory[cacheKey] = response
                // Also cache individual products by ID for instant detail viewing
                response.forEach { AppCache.productDetails[it.id] = it }
                Result.success(response)
            } else {
                if (searchQuery.isNullOrBlank() && categoryId == null) {
                    Result.success(MockDataProvider.fallbackProducts)
                } else if (categoryId != null) {
                    val fallback = MockDataProvider.fallbackProducts.filter { p ->
                        p.categories.any { it.id == categoryId }
                    }
                    Result.success(fallback)
                } else {
                    Result.success(emptyList())
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
            // Check cache first on failure
            if (AppCache.productsByCategory.containsKey(cacheKey)) {
                return@withContext Result.success(AppCache.productsByCategory[cacheKey]!!)
            }

            val filtered = if (categoryId != null) {
                MockDataProvider.fallbackProducts.filter { p ->
                    p.categories.any { it.id == categoryId }
                }
            } else if (!searchQuery.isNullOrBlank()) {
                MockDataProvider.fallbackProducts.filter {
                    it.name.contains(searchQuery, ignoreCase = true)
                }
            } else {
                MockDataProvider.fallbackProducts
            }
            Result.success(filtered)
        }
    }

    /**
     * Loads ALL products for a given category by progressively fetching pages from WooCommerce API.
     * Invokes [onProgress] on each page chunk so the UI can immediately display the initial batch
     * while subsequent pages stream in smoothly in the background.
     */
    suspend fun getAllProductsForCategory(
        categoryId: Int,
        forceRefresh: Boolean = false,
        onProgress: ((loadedProducts: List<Product>, isComplete: Boolean) -> Unit)? = null
    ): Result<List<Product>> = withContext(Dispatchers.IO) {
        val cacheKey = "cat_all_${categoryId}"

        if (!forceRefresh && AppCache.productsByCategory.containsKey(cacheKey)) {
            val cached = AppCache.productsByCategory[cacheKey]!!
            onProgress?.invoke(cached, true)
            return@withContext Result.success(cached)
        }

        val allProducts = mutableListOf<Product>()
        val seenIds = mutableSetOf<Int>()
        var page = 1
        val pageSize = 100 // Maximum supported by WooCommerce per request
        var hasMore = true

        try {
            while (hasMore) {
                val rawPageResponse = RetrofitClient.api.getProducts(
                    page = page,
                    perPage = pageSize,
                    categoryId = categoryId
                )
                val pageResponse = rawPageResponse.filter { !it.isExcludedProduct() }

                if (pageResponse.isNotEmpty()) {
                    val uniqueItems = pageResponse.filter { seenIds.add(it.id) }
                    allProducts.addAll(uniqueItems)
                    pageResponse.forEach { AppCache.productDetails[it.id] = it }

                    if (pageResponse.size < pageSize) {
                        hasMore = false
                    } else {
                        page++
                    }

                    onProgress?.invoke(allProducts.toList(), !hasMore)
                } else {
                    hasMore = false
                }
            }

            if (allProducts.isNotEmpty()) {
                AppCache.productsByCategory[cacheKey] = allProducts
                Result.success(allProducts)
            } else {
                val fallback = MockDataProvider.fallbackProducts.filter { p ->
                    p.categories.any { it.id == categoryId }
                }
                onProgress?.invoke(fallback, true)
                Result.success(fallback)
            }
        } catch (e: Exception) {
            e.printStackTrace()
            if (allProducts.isNotEmpty()) {
                AppCache.productsByCategory[cacheKey] = allProducts
                onProgress?.invoke(allProducts.toList(), true)
                Result.success(allProducts)
            } else if (AppCache.productsByCategory.containsKey(cacheKey)) {
                val cached = AppCache.productsByCategory[cacheKey]!!
                onProgress?.invoke(cached, true)
                Result.success(cached)
            } else {
                val fallback = MockDataProvider.fallbackProducts.filter { p ->
                    p.categories.any { it.id == categoryId }
                }
                onProgress?.invoke(fallback, true)
                Result.success(fallback)
            }
        }
    }

    suspend fun getCategories(forceRefresh: Boolean = false): Result<List<Category>> = withContext(Dispatchers.IO) {
        if (!forceRefresh && AppCache.categories != null) {
            return@withContext Result.success(AppCache.categories!!)
        }

        try {
            val response = RetrofitClient.api.getCategories(perPage = 100)
            if (response.isNotEmpty()) {
                val publishedProducts = fetchAllPublishedProductsSafe()
                val resultList = if (publishedProducts != null) {
                    val publishedCounts = mutableMapOf<Int, Int>()
                    publishedProducts.forEach { product ->
                        AppCache.productDetails[product.id] = product
                        product.categories.forEach { catRef ->
                            publishedCounts[catRef.id] = (publishedCounts[catRef.id] ?: 0) + 1
                        }
                    }
                    response.map { cat ->
                        cat.copy(count = publishedCounts[cat.id] ?: 0)
                    }.filter { it.count > 0 }.sortedByDescending { it.count }
                } else {
                    val activeCategories = response.filter { it.count > 0 }.sortedByDescending { it.count }
                    if (activeCategories.isNotEmpty()) activeCategories else response
                }

                AppCache.categories = resultList
                Result.success(resultList)
            } else {
                AppCache.categories = MockDataProvider.fallbackCategories
                Result.success(MockDataProvider.fallbackCategories)
            }
        } catch (e: Exception) {
            e.printStackTrace()
            if (AppCache.categories != null) {
                Result.success(AppCache.categories!!)
            } else {
                Result.success(MockDataProvider.fallbackCategories)
            }
        }
    }

    private suspend fun fetchAllPublishedProductsSafe(): List<Product>? {
        return try {
            val allProducts = mutableListOf<Product>()
            val seenIds = mutableSetOf<Int>()
            var page = 1
            val pageSize = 100
            while (page <= 15) {
                val pageResponse = RetrofitClient.api.getProducts(page = page, perPage = pageSize)
                if (pageResponse.isEmpty()) break
                pageResponse
                    .filter { !it.isExcludedProduct() && seenIds.add(it.id) }
                    .forEach { allProducts.add(it) }
                if (pageResponse.size < pageSize) break
                page++
            }
            if (allProducts.isNotEmpty()) allProducts else null
        } catch (_: Exception) {
            null
        }
    }

    suspend fun getProductBySlug(slug: String): Result<Product> = withContext(Dispatchers.IO) {
        try {
            val cleanSlug = slug.trim()
            if (cleanSlug.isBlank()) return@withContext Result.failure(IllegalArgumentException("Empty slug"))
            val res = RetrofitClient.api.getProducts(slug = cleanSlug, perPage = 1)
            val product = res.firstOrNull { !it.isExcludedProduct() }
            if (product != null) {
                AppCache.productDetails[product.id] = product
                Result.success(product)
            } else {
                Result.failure(NoSuchElementException("পণ্য পাওয়া যায়নি"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getProductDetails(id: Int, forceRefresh: Boolean = false): Result<Product> = withContext(Dispatchers.IO) {
        if (id == 4816 || id == 4819) {
            return@withContext Result.failure(IllegalArgumentException("পণ্যটি উপলব্ধ নয়"))
        }

        if (!forceRefresh && AppCache.productDetails.containsKey(id)) {
            val cached = AppCache.productDetails[id]!!
            if (cached.isExcludedProduct()) {
                return@withContext Result.failure(IllegalArgumentException("পণ্যটি উপলব্ধ নয়"))
            }
            return@withContext Result.success(cached)
        }

        try {
            val response = RetrofitClient.api.getProductDetails(id)
            if (response.isExcludedProduct()) {
                return@withContext Result.failure(IllegalArgumentException("পণ্যটি উপলব্ধ নয়"))
            }
            AppCache.productDetails[id] = response
            Result.success(response)
        } catch (e: Exception) {
            e.printStackTrace()
            if (AppCache.productDetails.containsKey(id)) {
                Result.success(AppCache.productDetails[id]!!)
            } else {
                val cached = MockDataProvider.fallbackProducts.find { it.id == id }
                if (cached != null) {
                    Result.success(cached)
                } else {
                    Result.failure(e)
                }
            }
        }
    }

    suspend fun getProductVariations(product: Product, forceRefresh: Boolean = false): List<ProductVariationDetails> = withContext(Dispatchers.IO) {
        if (product.variations.isEmpty()) return@withContext emptyList()

        if (!forceRefresh && AppCache.productVariations.containsKey(product.id)) {
            return@withContext AppCache.productVariations[product.id]!!
        }

        try {
            val list = coroutineScope {
                product.variations.map { vRef ->
                    async {
                        try {
                            val pVar = RetrofitClient.api.getProductDetails(vRef.id)
                            val attr = vRef.attributes.firstOrNull()
                            ProductVariationDetails(
                                id = vRef.id,
                                attributeName = attr?.name ?: "weight",
                                attributeValue = attr?.value ?: "",
                                price = pVar.displayPrice,
                                regularPrice = pVar.displayRegularPrice,
                                isInStock = pVar.isInStock
                            )
                        } catch (e: Exception) {
                            null
                        }
                    }
                }.awaitAll().filterNotNull()
            }
            if (list.isNotEmpty()) {
                AppCache.productVariations[product.id] = list
            }
            list
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }
}

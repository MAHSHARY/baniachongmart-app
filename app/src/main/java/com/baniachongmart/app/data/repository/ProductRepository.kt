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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

/**
 * In-memory Cache to eliminate unnecessary reloading when navigating back and forth
 */
object AppCache {
    var categories: List<Category>? = null
    var allPublishedProducts: List<Product>? = null
    val productsByCategory = mutableMapOf<String, List<Product>>()
    val productDetails = mutableMapOf<Int, Product>()
    val productVariations = mutableMapOf<Int, List<ProductVariationDetails>>()
    var homeFeaturedGroups: List<Any>? = null // CategoryWithProducts list cache

    private val _categoriesFlow = MutableStateFlow<List<Category>>(emptyList())
    val categoriesFlow: StateFlow<List<Category>> = _categoriesFlow.asStateFlow()

    fun publishCategories(list: List<Category>) {
        categories = list
        _categoriesFlow.value = list
    }

    fun clearProductCaches() {
        productsByCategory.clear()
        homeFeaturedGroups = null
        allPublishedProducts = null
    }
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
            val cb = if (forceRefresh) System.currentTimeMillis() else null
            val rawResponse = RetrofitClient.api.getProducts(
                page = page,
                perPage = perPage,
                categoryId = categoryId,
                search = searchQuery,
                cacheBust = cb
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
            val cb = if (forceRefresh) System.currentTimeMillis() else null
            while (hasMore) {
                val rawPageResponse = RetrofitClient.api.getProducts(
                    page = page,
                    perPage = pageSize,
                    categoryId = categoryId,
                    cacheBust = cb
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

        if (forceRefresh) {
            AppCache.clearProductCaches()
        }

        val cb = if (forceRefresh) System.currentTimeMillis() else null

        try {
            // Paginate ALL categories (with hide_empty=false so out-of-sync WP term counts don't drop categories)
            val allRawCategories = mutableListOf<Category>()
            val seenCatIds = mutableSetOf<Int>()
            var catPage = 1
            while (catPage <= 5) {
                val pageCats = RetrofitClient.api.getCategories(
                    perPage = 100,
                    page = catPage,
                    hideEmpty = false,
                    cacheBust = cb
                )
                if (pageCats.isEmpty()) break
                pageCats.filter { seenCatIds.add(it.id) }.forEach { allRawCategories.add(it) }
                if (pageCats.size < 100) break
                catPage++
            }

            val publishedProducts = fetchAllPublishedProductsSafe(cacheBust = cb)

            val resultList = if (publishedProducts != null) {
                val productsByCat = mutableMapOf<Int, MutableList<Product>>()
                val refLookup = mutableMapOf<Int, Category>()

                publishedProducts.forEach { product ->
                    AppCache.productDetails[product.id] = product
                    product.categories.forEach { catRef ->
                        productsByCat.getOrPut(catRef.id) { mutableListOf() }.add(product)
                        if (!seenCatIds.contains(catRef.id) && !refLookup.containsKey(catRef.id)) {
                            refLookup[catRef.id] = Category(
                                id = catRef.id,
                                name = catRef.name,
                                slug = catRef.slug,
                                count = 0
                            )
                        }
                    }
                }

                AppCache.allPublishedProducts = publishedProducts
                val merged = allRawCategories + refLookup.values

                // For any category whose WooCommerce term count differs from the product.categories count
                // (e.g. Sweet where Store API omits product.categories [], or Dairy/Drafts where WP count is stale),
                // verify live directly via /products?category={id}.
                val mismatchCats = merged.filter { cat ->
                    val taggedCount = productsByCat[cat.id]?.size ?: 0
                    cat.count > 0 && taggedCount != cat.count
                }
                if (mismatchCats.isNotEmpty()) {
                    coroutineScope {
                        mismatchCats.chunked(6).forEach { batch ->
                            batch.map { cat ->
                                async {
                                    try {
                                        val directProds = RetrofitClient.api.getProducts(
                                            page = 1,
                                            perPage = 100,
                                            categoryId = cat.id,
                                            cacheBust = cb
                                        ).filter { !it.isExcludedProduct() }
                                        productsByCat[cat.id] = directProds.toMutableList()
                                        directProds.forEach { AppCache.productDetails[it.id] = it }
                                    } catch (_: Exception) {
                                        // Keep existing map on transient failure
                                    }
                                }
                            }.awaitAll()
                        }
                    }
                }

                // Cache exact per-category product lists when complete (<100 items) for instant Home & Category loading
                productsByCat.forEach { (catId, list) ->
                    if (list.isNotEmpty() && list.size < 100) {
                        AppCache.productsByCategory["cat_all_$catId"] = list
                    }
                }

                merged.map { cat ->
                    cat.copy(count = productsByCat[cat.id]?.size ?: 0)
                }.filter { it.count > 0 }.sortedByDescending { it.count }
            } else if (allRawCategories.isNotEmpty()) {
                val activeCategories = allRawCategories.filter { it.count > 0 }.sortedByDescending { it.count }
                if (activeCategories.isNotEmpty()) activeCategories else allRawCategories
            } else {
                emptyList()
            }

            if (resultList.isNotEmpty()) {
                AppCache.publishCategories(resultList)
                Result.success(resultList)
            } else {
                AppCache.publishCategories(MockDataProvider.fallbackCategories)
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

    private suspend fun fetchAllPublishedProductsSafe(cacheBust: Long? = null): List<Product>? {
        return try {
            val allProducts = mutableListOf<Product>()
            val seenIds = mutableSetOf<Int>()
            var page = 1
            val pageSize = 100
            while (page <= 20) {
                val pageResponse = RetrofitClient.api.getProducts(
                    page = page,
                    perPage = pageSize,
                    cacheBust = cacheBust
                )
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

    suspend fun getProductBySlug(slug: String, originalUrl: String? = null): Result<Product> = withContext(Dispatchers.IO) {
        try {
            val rawSlug = slug.trim().trim('/')
            if (rawSlug.isBlank()) return@withContext Result.failure(IllegalArgumentException("Empty slug"))

            val decodedSlug = try {
                java.net.URLDecoder.decode(rawSlug, "UTF-8").trim().trim('/')
            } catch (_: Exception) {
                rawSlug
            }

            fun decodeSlug(s: String): String = try {
                java.net.URLDecoder.decode(s, "UTF-8").trim().trim('/')
            } catch (_: Exception) {
                s.trim().trim('/')
            }

            fun matchesSlug(product: Product): Boolean {
                val pSlug = product.slug?.trim()?.trim('/') ?: return false
                if (pSlug.equals(rawSlug, ignoreCase = true) || pSlug.equals(decodedSlug, ignoreCase = true)) {
                    return true
                }
                val pDecoded = decodeSlug(pSlug)
                return pDecoded.equals(decodedSlug, ignoreCase = true) ||
                    decodedSlug.startsWith("$pDecoded-", ignoreCase = true)
            }

            // 1. Check in-memory product cache first (exact or prefix old-slug match)
            AppCache.productDetails.values.firstOrNull { !it.isExcludedProduct() && matchesSlug(it) }?.let {
                return@withContext Result.success(it)
            }

            suspend fun lookupByExactSlug(candidateSlug: String): Product? {
                if (candidateSlug.isBlank()) return null
                return RetrofitClient.api.getProducts(slug = candidateSlug, perPage = 1)
                    .firstOrNull { !it.isExcludedProduct() }
            }

            // 2. Direct Store API lookup by raw or decoded slug
            val directMatch = lookupByExactSlug(rawSlug)
                ?: if (decodedSlug != rawSlug) lookupByExactSlug(decodedSlug) else null
            if (directMatch != null) {
                AppCache.productDetails[directMatch.id] = directMatch
                return@withContext Result.success(directMatch)
            }

            // 3. Follow WordPress _wp_old_slug redirect if banner still points to an older product permalink
            if (!originalUrl.isNullOrBlank()) {
                try {
                    val conn = (java.net.URL(originalUrl).openConnection() as java.net.HttpURLConnection).apply {
                        requestMethod = "HEAD"
                        instanceFollowRedirects = true
                        connectTimeout = 5000
                        readTimeout = 5000
                        setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android; BaniachongMartApp)")
                    }
                    conn.responseCode
                    val finalUrl = conn.url?.toString().orEmpty()
                    conn.disconnect()
                    val redirectedMatch = Regex("""/(?:product|shop)/([^/?#]+)/?""", RegexOption.IGNORE_CASE)
                        .find(finalUrl)?.groupValues?.getOrNull(1)?.trim()
                    if (!redirectedMatch.isNullOrBlank() && !redirectedMatch.equals(rawSlug, ignoreCase = true)) {
                        val resolved = lookupByExactSlug(redirectedMatch)
                            ?: lookupByExactSlug(decodeSlug(redirectedMatch))
                        if (resolved != null) {
                            AppCache.productDetails[resolved.id] = resolved
                            return@withContext Result.success(resolved)
                        }
                    }
                } catch (_: Exception) {}
            }

            // 4. Progressive fallback search (shrinking token count handles changed/long slugs cleanly)
            val slugTokens = decodedSlug.split("-").filter { it.isNotBlank() }
            val asciiTokens = slugTokens.filter { token ->
                token.length >= 2 && token.all { ch -> ch.code in 32..126 }
            }

            val queries = listOfNotNull(
                asciiTokens.take(3).joinToString(" ").takeIf { it.isNotBlank() },
                asciiTokens.take(2).joinToString(" ").takeIf { it.isNotBlank() },
                slugTokens.take(3).joinToString(" ").takeIf { it.isNotBlank() },
                slugTokens.take(2).joinToString(" ").takeIf { it.isNotBlank() }
            ).distinct()

            for (query in queries) {
                val candidates = RetrofitClient.api.getProducts(search = query, perPage = 10)
                    .filter { !it.isExcludedProduct() }
                if (candidates.isNotEmpty()) {
                    val match = candidates.firstOrNull { matchesSlug(it) } ?: candidates.first()
                    AppCache.productDetails[match.id] = match
                    return@withContext Result.success(match)
                }
            }

            Result.failure(NoSuchElementException("পণ্য পাওয়া যায়নি"))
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

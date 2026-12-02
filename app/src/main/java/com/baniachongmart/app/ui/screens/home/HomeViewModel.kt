package com.baniachongmart.app.ui.screens.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.baniachongmart.app.data.model.Category
import com.baniachongmart.app.data.model.Product
import com.baniachongmart.app.data.repository.AppCache
import com.baniachongmart.app.data.repository.CartRepository
import com.baniachongmart.app.data.repository.MockDataProvider
import com.baniachongmart.app.data.repository.ProductRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class CategoryWithProducts(
    val category: Category,
    val products: List<Product>
)

data class HomeUiState(
    val isLoading: Boolean = true,
    val categories: List<Category> = emptyList(),
    val categoryProducts: List<CategoryWithProducts> = emptyList(),
    val singleCategoryProducts: List<Product> = emptyList(),
    val searchResults: List<Product> = emptyList(),
    val searchQuery: String = "",
    val selectedCategory: Category? = null,
    val errorMessage: String? = null
)

class HomeViewModel(
    private val repository: ProductRepository = ProductRepository()
) : ViewModel() {

    @Suppress("UNCHECKED_CAST")
    private val initialCachedGroups = AppCache.homeFeaturedGroups as? List<CategoryWithProducts>
    private val initialCachedCategories = AppCache.categories

    private val _uiState = MutableStateFlow(
        if (initialCachedGroups != null && initialCachedCategories != null) {
            HomeUiState(
                isLoading = false,
                categories = initialCachedCategories,
                categoryProducts = initialCachedGroups
            )
        } else {
            HomeUiState(isLoading = true)
        }
    )
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    init {
        // If not cached or empty, load initial data
        if (initialCachedGroups == null || initialCachedCategories == null) {
            loadInitialData()
        }
    }

    fun loadInitialData(forceRefresh: Boolean = false) = viewModelScope.launch {
        if (_uiState.value.categoryProducts.isEmpty() || forceRefresh) {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
        }

        val categoriesResult = repository.getCategories(forceRefresh = forceRefresh)
        val allCategories = categoriesResult.getOrDefault(MockDataProvider.fallbackCategories)

        // Fetch a full batch of products from WooCommerce store to provide a large pool for randomization
        val allProductsResult = repository.getProducts(perPage = 100, forceRefresh = forceRefresh)
        val allProducts = allProductsResult.getOrDefault(emptyList()).ifEmpty { MockDataProvider.fallbackProducts }

        // For the home screen "সব পণ্য" sections, take active categories with products
        val featuredCategories = allCategories.filter { it.count > 0 }

        val categoryProductsList = coroutineScope {
            featuredCategories.map { category ->
                async {
                    // Fetch products strictly for this specific category from WooCommerce
                    val res = repository.getProducts(categoryId = category.id, perPage = 20, forceRefresh = forceRefresh)
                    val rawProds = res.getOrDefault(emptyList())

                    // Filter to ensure strict category fidelity
                    val categoryProds = if (category.id == 66) {
                        // Food must never show Restaurant Menu fast-food/burger items
                        rawProds.filter { p -> !p.categories.any { it.id == 62 } }
                    } else {
                        rawProds
                    }

                    // Pick random products strictly from this category's own products
                    val selectedProds = if (categoryProds.size > 2) {
                        categoryProds.shuffled().take(2)
                    } else if (categoryProds.isNotEmpty()) {
                        categoryProds
                    } else {
                        val fallback = MockDataProvider.fallbackProducts
                            .filter { p -> p.categories.any { it.id == category.id } }
                        if (fallback.isNotEmpty()) fallback.shuffled().take(2) else emptyList()
                    }

                    if (selectedProds.isNotEmpty()) {
                        CategoryWithProducts(category = category, products = selectedProds)
                    } else null
                }
            }.awaitAll().filterNotNull()
        }

        // Save to AppCache so returning to Home is instantaneous
        AppCache.homeFeaturedGroups = categoryProductsList

        _uiState.value = _uiState.value.copy(
            isLoading = false,
            categories = allCategories,
            categoryProducts = categoryProductsList
        )
    }

    fun refresh() {
        viewModelScope.launch {
            _isRefreshing.value = true
            loadInitialData(forceRefresh = true).join()
            _isRefreshing.value = false
        }
    }

    fun onSearchQueryChanged(query: String) {
        _uiState.value = _uiState.value.copy(searchQuery = query)
        if (query.isBlank()) {
            _uiState.value = _uiState.value.copy(searchResults = emptyList())
        }
    }

    fun performSearch() {
        val query = _uiState.value.searchQuery.trim()
        if (query.isBlank()) return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)
            val result = repository.getProducts(searchQuery = query)
            _uiState.value = _uiState.value.copy(
                isLoading = false,
                searchResults = result.getOrDefault(emptyList()),
                selectedCategory = null
            )
        }
    }

    fun filterByCategory(category: Category?) {
        _uiState.value = _uiState.value.copy(selectedCategory = category, searchQuery = "")
        if (category == null) {
            return
        }
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)
            repository.getAllProductsForCategory(
                categoryId = category.id,
                onProgress = { loadedList, _ ->
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        singleCategoryProducts = loadedList
                    )
                }
            )
            _uiState.value = _uiState.value.copy(isLoading = false)
        }
    }

    fun addToCart(product: Product) {
        CartRepository.addToCart(product)
    }
}

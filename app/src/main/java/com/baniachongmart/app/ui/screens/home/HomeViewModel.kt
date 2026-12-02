package com.baniachongmart.app.ui.screens.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.baniachongmart.app.data.model.Category
import com.baniachongmart.app.data.model.Product
import com.baniachongmart.app.data.repository.AppCache
import com.baniachongmart.app.data.repository.CartRepository
import com.baniachongmart.app.data.repository.MockDataProvider
import com.baniachongmart.app.data.repository.ProductRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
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
    val isSearching: Boolean = false,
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

    private var searchJob: Job? = null

    init {
        viewModelScope.launch {
            AppCache.categoriesFlow.collect { syncedCats ->
                if (syncedCats.isNotEmpty() && _uiState.value.categories != syncedCats) {
                    _uiState.value = _uiState.value.copy(categories = syncedCats)
                }
            }
        }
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

        // For the home screen "সব পণ্য" sections, take active categories with products
        val featuredCategories = allCategories.filter { it.count > 0 }
        val preloadedAll = AppCache.allPublishedProducts

        val categoryProductsList = if (!preloadedAll.isNullOrEmpty()) {
            featuredCategories.mapNotNull { category ->
                val cachedCatProds = AppCache.productsByCategory["cat_all_${category.id}"]
                val rawProds = if (!cachedCatProds.isNullOrEmpty()) {
                    cachedCatProds
                } else {
                    preloadedAll.filter { p -> p.categories.any { it.id == category.id } }
                }
                val categoryProds = if (category.id == 66) {
                    rawProds.filter { p -> !p.categories.any { it.id == 62 } }
                } else {
                    rawProds
                }
                val selectedProds = if (categoryProds.size > 2) {
                    categoryProds.shuffled().take(2)
                } else {
                    categoryProds
                }
                if (selectedProds.isNotEmpty()) {
                    CategoryWithProducts(category = category, products = selectedProds)
                } else null
            }
        } else {
            coroutineScope {
                featuredCategories.map { category ->
                    async {
                        val res = repository.getProducts(categoryId = category.id, perPage = 20, forceRefresh = forceRefresh)
                        val rawProds = res.getOrDefault(emptyList())

                        val categoryProds = if (category.id == 66) {
                            rawProds.filter { p -> !p.categories.any { it.id == 62 } }
                        } else {
                            rawProds
                        }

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
        }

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
        searchJob?.cancel()
        if (query.isBlank()) {
            _uiState.value = _uiState.value.copy(
                searchQuery = query,
                searchResults = emptyList(),
                isSearching = false
            )
            return
        }

        _uiState.value = _uiState.value.copy(
            searchQuery = query,
            isSearching = true
        )

        searchJob = viewModelScope.launch {
            delay(400)
            executeSearch(query.trim())
        }
    }

    fun performSearch() {
        val query = _uiState.value.searchQuery.trim()
        if (query.isBlank()) return
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isSearching = true)
            executeSearch(query)
        }
    }

    private suspend fun executeSearch(query: String) {
        val result = repository.getProducts(searchQuery = query)
        if (_uiState.value.searchQuery.trim() == query) {
            _uiState.value = _uiState.value.copy(
                isSearching = false,
                searchResults = result.getOrDefault(emptyList()),
                selectedCategory = null
            )
        }
    }

    fun filterByCategory(category: Category?) {
        searchJob?.cancel()
        _uiState.value = _uiState.value.copy(
            selectedCategory = category,
            searchQuery = "",
            isSearching = false
        )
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

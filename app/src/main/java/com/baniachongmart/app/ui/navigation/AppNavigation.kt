package com.baniachongmart.app.ui.navigation

import android.net.Uri
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.*
import androidx.navigation.navArgument
import com.baniachongmart.app.R
import com.baniachongmart.app.data.repository.CartRepository
import com.baniachongmart.app.data.repository.ProductRepository
import com.baniachongmart.app.ui.screens.account.MyAccountScreen
import com.baniachongmart.app.ui.screens.cart.CartScreen
import com.baniachongmart.app.ui.screens.categories.CategoriesScreen
import com.baniachongmart.app.ui.screens.categories.CategoryProductsScreen
import com.baniachongmart.app.ui.screens.checkout.CheckoutScreen
import com.baniachongmart.app.ui.screens.home.HomeScreen
import com.baniachongmart.app.ui.screens.productdetail.ProductDetailScreen
import com.baniachongmart.app.ui.screens.profile.ProfileScreen
import com.baniachongmart.app.ui.screens.splash.SplashScreen
import com.baniachongmart.app.ui.screens.wishlist.WishlistScreen
import com.baniachongmart.app.ui.theme.AmberContainer
import com.baniachongmart.app.ui.theme.AmberSecondary
import com.baniachongmart.app.ui.theme.GreenContainer
import com.baniachongmart.app.ui.theme.GreenPrimary
import com.baniachongmart.app.ui.theme.OutlineColor
import com.baniachongmart.app.ui.theme.Surface
import com.baniachongmart.app.ui.theme.TextSecondary

sealed class Screen(val route: String, val titleBn: String, val icon: ImageVector? = null) {
    object Splash : Screen("splash", "স্প্ল্যাশ")
    object Home : Screen("home", "হোম", Icons.Default.Home)
    object Categories : Screen("categories", "ক্যাটাগরি", Icons.Default.Category)
    object Cart : Screen("cart", "কার্ট", Icons.Default.ShoppingCart)
    object Profile : Screen("profile", "অ্যাকাউন্ট", Icons.Default.Person)
    object Wishlist : Screen("wishlist", "পছন্দের তালিকা")
    object MyAccount : Screen("my_account", "আমার অ্যাকাউন্ট")

    object ProductDetail : Screen("product_detail/{productId}", "পণ্যের বিবরণ") {
        fun createRoute(productId: Int) = "product_detail/$productId"
    }

    object CategoryProducts : Screen("category_products/{categoryId}/{categoryName}", "ক্যাটাগরি পণ্য") {
        fun createRoute(categoryId: Int, categoryName: String) =
            "category_products/$categoryId/${Uri.encode(categoryName)}"
    }

    object Checkout : Screen("checkout", "চেকআউট")
}

@Composable
fun AppNavigation(
    deepLinkUri: Uri? = null,
    onDeepLinkConsumed: () -> Unit = {}
) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    // Resolve shared baniachongmart.com/product/... or /product-category/... links once past Splash
    LaunchedEffect(deepLinkUri, currentRoute) {
        if (deepLinkUri != null && currentRoute != null && currentRoute != Screen.Splash.route) {
            val path = deepLinkUri.path.orEmpty()
            onDeepLinkConsumed()
            val repo = ProductRepository()

            val productMatch = Regex("""/product/([^/?#]+)""").find(path)
            val categoryMatch = Regex("""/product-category/(?:[^/]+/)*([^/?#]+)""").find(path)

            if (productMatch != null) {
                val slug = Uri.decode(productMatch.groupValues[1])
                repo.getProductBySlug(slug).getOrNull()?.let { p ->
                    navController.navigate(Screen.ProductDetail.createRoute(p.id))
                }
            } else if (categoryMatch != null) {
                val catSlug = Uri.decode(categoryMatch.groupValues[1]).lowercase()
                val categories = repo.getCategories().getOrDefault(emptyList())
                val matched = categories.find { it.slug.equals(catSlug, ignoreCase = true) }
                if (matched != null) {
                    navController.navigate(Screen.CategoryProducts.createRoute(matched.id, matched.cleanName))
                }
            }
        }
    }

    val bottomNavItems = listOf(
        Screen.Home,
        Screen.Categories,
        Screen.Cart,
        Screen.Profile
    )

    val cartItems by CartRepository.cartItems.collectAsState()
    val totalCartCount = cartItems.sumOf { it.quantity }

    val showBottomBar = currentRoute in bottomNavItems.map { it.route }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (showBottomBar) {
                Column {
                    HorizontalDivider(thickness = 0.8.dp, color = OutlineColor)
                    NavigationBar(
                        containerColor = Color.White,
                        tonalElevation = 0.dp
                    ) {
                        bottomNavItems.forEach { screen ->
                            val isSelected = currentRoute == screen.route
                            NavigationBarItem(
                                selected = isSelected,
                                onClick = {
                                    navController.navigate(screen.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    if (screen == Screen.Cart && totalCartCount > 0) {
                                        BadgedBox(
                                            badge = {
                                                Badge(
                                                    containerColor = Color(0xFFEF4444),
                                                    contentColor = Color.White
                                                ) {
                                                    Text(text = totalCartCount.toString(), fontSize = 10.sp)
                                                }
                                            }
                                        ) {
                                            screen.icon?.let { Icon(it, contentDescription = screen.titleBn) }
                                        }
                                    } else if (screen == Screen.Categories) {
                                        Icon(
                                            painter = painterResource(id = R.drawable.ic_nav_categories),
                                            contentDescription = screen.titleBn
                                        )
                                    } else {
                                        screen.icon?.let { Icon(it, contentDescription = screen.titleBn) }
                                    }
                                },
                                label = {
                                    Text(
                                        text = screen.titleBn,
                                        fontSize = 11.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = GreenPrimary,
                                    selectedTextColor = GreenPrimary,
                                    indicatorColor = GreenContainer,
                                    unselectedIconColor = TextSecondary,
                                    unselectedTextColor = TextSecondary
                                )
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Screen.Splash.route,
            modifier = Modifier
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
        ) {
            composable(Screen.Splash.route) {
                SplashScreen(
                    onSplashFinished = {
                        navController.navigate(Screen.Home.route) {
                            popUpTo(Screen.Splash.route) { inclusive = true }
                        }
                    }
                )
            }

            composable(Screen.Home.route) {
                HomeScreen(
                    onProductClick = { productId ->
                        navController.navigate(Screen.ProductDetail.createRoute(productId))
                    },
                    onNavigateToCart = {
                        navController.navigate(Screen.Cart.route)
                    },
                    onNavigateToCategory = { categoryId, categoryName ->
                        navController.navigate(Screen.CategoryProducts.createRoute(categoryId, categoryName))
                    },
                    onNavigateToWishlist = {
                        navController.navigate(Screen.Wishlist.route)
                    },
                    onNavigateToCategories = {
                        navController.navigate(Screen.Categories.route) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                )
            }

            composable(Screen.Categories.route) {
                CategoriesScreen(
                    onCategoryClick = { categoryId, categoryName ->
                        navController.navigate(Screen.CategoryProducts.createRoute(categoryId, categoryName))
                    },
                    onNavigateToCart = {
                        navController.navigate(Screen.Cart.route)
                    },
                    onNavigateToWishlist = {
                        navController.navigate(Screen.Wishlist.route)
                    }
                )
            }

            composable(Screen.Cart.route) {
                CartScreen(
                    onNavigateToHome = {
                        navController.navigate(Screen.Home.route)
                    },
                    onNavigateToCheckout = {
                        navController.navigate(Screen.Checkout.route)
                    }
                )
            }

            composable(Screen.Profile.route) {
                ProfileScreen(
                    onNavigateToWishlist = {
                        navController.navigate(Screen.Wishlist.route)
                    },
                    onNavigateToMyAccount = {
                        navController.navigate(Screen.MyAccount.route)
                    },
                    onNavigateToCart = {
                        navController.navigate(Screen.Cart.route)
                    }
                )
            }

            composable(Screen.MyAccount.route) {
                MyAccountScreen(
                    onBackClick = { navController.popBackStack() }
                )
            }

            composable(Screen.Wishlist.route) {
                WishlistScreen(
                    onBackClick = { navController.popBackStack() },
                    onProductClick = { productId ->
                        navController.navigate(Screen.ProductDetail.createRoute(productId))
                    },
                    onNavigateToCart = { navController.navigate(Screen.Cart.route) },
                    onNavigateToHome = { navController.navigate(Screen.Home.route) }
                )
            }

            composable(
                route = Screen.CategoryProducts.route,
                arguments = listOf(
                    navArgument("categoryId") { type = NavType.IntType },
                    navArgument("categoryName") { type = NavType.StringType }
                )
            ) { backStackEntry ->
                val categoryId = backStackEntry.arguments?.getInt("categoryId") ?: 0
                val categoryName = backStackEntry.arguments?.getString("categoryName") ?: ""
                CategoryProductsScreen(
                    categoryId = categoryId,
                    categoryName = categoryName,
                    onBackClick = { navController.popBackStack() },
                    onProductClick = { productId ->
                        navController.navigate(Screen.ProductDetail.createRoute(productId))
                    },
                    onNavigateToCart = { navController.navigate(Screen.Cart.route) },
                    onNavigateToWishlist = { navController.navigate(Screen.Wishlist.route) }
                )
            }

            composable(
                route = Screen.ProductDetail.route,
                arguments = listOf(navArgument("productId") { type = NavType.IntType })
            ) { backStackEntry ->
                val productId = backStackEntry.arguments?.getInt("productId") ?: 0
                ProductDetailScreen(
                    productId = productId,
                    onBackClick = { navController.popBackStack() },
                    onNavigateToCart = { navController.navigate(Screen.Cart.route) },
                    onNavigateToCheckout = { navController.navigate(Screen.Checkout.route) },
                    onProductClick = { clickedId ->
                        navController.navigate(Screen.ProductDetail.createRoute(clickedId))
                    }
                )
            }

            composable(Screen.Checkout.route) {
                CheckoutScreen(
                    onBackClick = { navController.popBackStack() },
                    onOrderComplete = {
                        navController.navigate(Screen.Home.route) {
                            popUpTo(Screen.Home.route) { inclusive = true }
                        }
                    }
                )
            }
        }
    }
}

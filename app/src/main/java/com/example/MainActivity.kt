package com.example

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.auth.WebCredentialSyncHelper
import com.example.data.AppTab
import com.example.data.SupplementCategory
import com.example.data.TrainingGoal
import com.example.ui.MuscleTonikUiState
import com.example.ui.MuscleTonikViewModel
import com.example.ui.components.MuscleTonikBottomBar
import com.example.ui.components.MuscleTonikLogoMark
import com.example.ui.components.MuscleTonikTopHeader
import com.example.ui.screens.AdminDashboardOverlay
import com.example.ui.screens.AlertsScreen
import com.example.ui.screens.AuthOverlay
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MuscleHubScreen
import com.example.ui.screens.OrdersCartScreen
import com.example.ui.screens.ProductDetailOverlay
import com.example.ui.screens.WishlistScreen
import com.example.ui.theme.BottomNavDark
import com.example.ui.theme.CoolGrey
import com.example.ui.theme.DarkGraphite
import com.example.ui.theme.DeepCharcoal
import com.example.ui.theme.ElectricLime
import com.example.ui.theme.ElectricLimeContainer
import com.example.ui.theme.GraphiteBorder
import com.example.ui.theme.InkBlack
import com.example.ui.theme.MuscleTonikTheme
import com.example.ui.theme.PureWhite
import com.example.ui.theme.VerifiedBlue
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )
        setContent {
            MuscleTonikTheme {
                MuscleTonikApp()
            }
        }
    }
}

@Composable
fun MuscleTonikApp(
    viewModel: MuscleTonikViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.onAppForegrounded()
    }

    LaunchedEffect(uiState.authUi.pendingSaveCredential) {
        val pending = uiState.authUi.pendingSaveCredential
        if (pending != null) {
            viewModel.consumePendingSaveCredential()
            WebCredentialSyncHelper.saveLoginToPasswordManager(
                activityContext = context,
                identifier = pending.first,
                password = pending.second
            )
        }
    }

    LaunchedEffect(uiState.snackbarMessage) {
        val message = uiState.snackbarMessage
        if (message != null) {
            snackbarHostState.showSnackbar(message)
            viewModel.clearSnackbar()
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            MuscleTonikDrawerContent(
                uiState = uiState,
                onSelectCategory = { cat ->
                    viewModel.selectCategory(cat)
                    scope.launch { drawerState.close() }
                },
                onSelectGoal = { goal ->
                    viewModel.selectGoalFilter(goal)
                    scope.launch { drawerState.close() }
                },
                onOpenAuth = {
                    scope.launch { drawerState.close() }
                    viewModel.openAuthSheet()
                },
                onOpenTab = { tab ->
                    viewModel.selectTab(tab)
                    scope.launch { drawerState.close() }
                }
            )
        }
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(DeepCharcoal)
        ) {
            val isExpandedWidth = maxWidth >= 840.dp

            if (isExpandedWidth) {
                Row(modifier = Modifier.fillMaxSize()) {
                    MuscleTonikNavigationRail(
                        currentTab = uiState.currentTab,
                        cartCount = uiState.cartItemCount,
                        onSelectTab = viewModel::selectTab
                    )
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    ) {
                        MuscleTonikTopHeader(
                            announcements = uiState.announcements,
                            unreadAlertsCount = uiState.unreadAlertsCount,
                            onMenuClick = { scope.launch { drawerState.open() } },
                            onSearchClick = { viewModel.toggleSearchActive(!uiState.isSearchActive) },
                            onNotificationsClick = { viewModel.selectTab(AppTab.ALERTS) },
                            onLogoClick = {
                                viewModel.resetFilters()
                                viewModel.selectTab(AppTab.HOME)
                            }
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            contentAlignment = Alignment.TopCenter
                        ) {
                            TabContentHost(
                                uiState = uiState,
                                viewModel = viewModel,
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .widthIn(max = 820.dp)
                            )
                        }
                    }
                }
            } else {
                Scaffold(
                    containerColor = DeepCharcoal,
                    topBar = {
                        MuscleTonikTopHeader(
                            announcements = uiState.announcements,
                            unreadAlertsCount = uiState.unreadAlertsCount,
                            onMenuClick = { scope.launch { drawerState.open() } },
                            onSearchClick = { viewModel.toggleSearchActive(!uiState.isSearchActive) },
                            onNotificationsClick = { viewModel.selectTab(AppTab.ALERTS) },
                            onLogoClick = {
                                viewModel.resetFilters()
                                viewModel.selectTab(AppTab.HOME)
                            }
                        )
                    },
                    bottomBar = {
                        MuscleTonikBottomBar(
                            currentTab = uiState.currentTab,
                            cartCount = uiState.cartItemCount,
                            unreadAlertsCount = uiState.unreadAlertsCount,
                            onSelectTab = viewModel::selectTab
                        )
                    },
                    snackbarHost = {
                        SnackbarHost(hostState = snackbarHostState) { data ->
                            Snackbar(
                                snackbarData = data,
                                containerColor = DarkGraphite,
                                contentColor = PureWhite,
                                actionColor = ElectricLime,
                                shape = RoundedCornerShape(14.dp)
                            )
                        }
                    }
                ) { innerPadding ->
                    TabContentHost(
                        uiState = uiState,
                        viewModel = viewModel,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    )
                }
            }

            // Full-screen Product Detail Overlay
            AnimatedVisibility(
                visible = uiState.selectedProduct != null,
                enter = fadeIn() + slideInVertically { it / 6 },
                exit = fadeOut() + slideOutVertically { it / 6 }
            ) {
                uiState.selectedProduct?.let { product ->
                    val related = remember(product.id, uiState.allProducts) {
                        uiState.allProducts
                            .filter { it.id != product.id }
                            .sortedByDescending { it.category == product.category || it.goals.any { g -> g in product.goals } }
                            .take(4)
                    }
                    ProductDetailOverlay(
                        product = product,
                        relatedProducts = related,
                        favoriteIds = uiState.favoriteIds,
                        isFavorite = product.id in uiState.favoriteIds,
                        pincodeCheck = uiState.pincodeCheck,
                        onBack = viewModel::closeProductDetail,
                        onToggleFavorite = viewModel::toggleFavorite,
                        onUpdatePincode = viewModel::updateDeliveryPincode,
                        onAddToBag = { variant, qty, buyNow ->
                            viewModel.addToCart(product, variant, qty, openCartCheckout = buyNow)
                        },
                        onOpenRelatedProduct = viewModel::openProductDetail,
                        onQuickAddRelated = { rel -> viewModel.addToCart(rel) }
                    )
                }
            }

            // Unified muscletonik.com Hostinger VPS Auth Overlay
            AnimatedVisibility(
                visible = uiState.authUi.isSheetOpen,
                enter = fadeIn() + slideInVertically { it / 5 },
                exit = fadeOut() + slideOutVertically { it / 5 }
            ) {
                AuthOverlay(
                    authUi = uiState.authUi,
                    savedAccounts = uiState.savedAccounts,
                    onClose = viewModel::closeAuthSheet,
                    onSignInPassword = viewModel::signInWithPassword,
                    onRegister = viewModel::registerAccount,
                    onRequestOtp = viewModel::requestOtp,
                    onVerifyOtp = viewModel::verifyOtp,
                    onResetOtpFlow = viewModel::resetOtpFlow,
                    onForgotPassword = viewModel::requestPasswordReset,
                    onVerifyForgotOtp = viewModel::verifyPasswordResetOtp,
                    onConfirmForgotReset = viewModel::confirmPasswordReset,
                    onResetForgotFlow = viewModel::resetForgotFlow,
                    onRemoveSavedAccount = viewModel::removeSavedAccount,
                    onClearFeedback = viewModel::clearAuthFeedback
                )
            }

            // Server-Authorized Mobile Admin Dashboard Overlay
            AnimatedVisibility(
                visible = uiState.isAdminModeOpen && uiState.memberProfile.isAdmin,
                enter = fadeIn() + slideInVertically { it / 6 },
                exit = fadeOut() + slideOutVertically { it / 6 }
            ) {
                AdminDashboardOverlay(
                    onClose = viewModel::closeAdminDashboard,
                    onStorefrontSynced = { viewModel.syncAllFromVps(isManualRefresh = false) }
                )
            }
        }
    }
}

@Composable
private fun MuscleTonikDrawerContent(
    uiState: MuscleTonikUiState,
    onSelectCategory: (SupplementCategory) -> Unit,
    onSelectGoal: (TrainingGoal) -> Unit,
    onOpenAuth: () -> Unit,
    onOpenTab: (AppTab) -> Unit
) {
    val itemColors = NavigationDrawerItemDefaults.colors(
        selectedContainerColor = ElectricLimeContainer,
        selectedTextColor = ElectricLime,
        unselectedContainerColor = DeepCharcoal,
        unselectedTextColor = PureWhite
    )

    ModalDrawerSheet(
        drawerContainerColor = DeepCharcoal,
        drawerContentColor = PureWhite
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .verticalScroll(rememberScrollState())
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(DarkGraphite)
                    .statusBarsPadding()
                    .padding(20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MuscleTonikLogoMark(size = 44.dp, cornerRadius = 12.dp)
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = "MUSCLE TONIK",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black),
                        color = ElectricLime
                    )
                    Text(
                        text = if (uiState.memberProfile.isSignedIn) {
                            "${uiState.memberProfile.fullName} • Synced"
                        } else {
                            "FUEL YOUR FITNESS. OWN YOUR JOURNEY."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = CoolGrey
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            NavigationDrawerItem(
                label = {
                    Text(
                        if (uiState.memberProfile.isSignedIn) "Muscle Hub & QR Pass" else "Sign In / Register",
                        fontWeight = FontWeight.Bold
                    )
                },
                selected = false,
                onClick = {
                    if (uiState.memberProfile.isSignedIn) onOpenTab(AppTab.MUSCLE) else onOpenAuth()
                },
                colors = itemColors,
                modifier = Modifier.padding(horizontal = 12.dp)
            )
            NavigationDrawerItem(
                label = { Text("Cart & Order Tracking") },
                selected = false,
                onClick = { onOpenTab(AppTab.CART) },
                colors = itemColors,
                modifier = Modifier.padding(horizontal = 12.dp)
            )

            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = GraphiteBorder)

            Text(
                text = "SHOP BY FITNESS GOALS",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black),
                color = ElectricLime,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 6.dp)
            )
            TrainingGoal.entries.forEach { goal ->
                NavigationDrawerItem(
                    label = { Text(goal.label) },
                    selected = uiState.filterState.selectedGoal == goal,
                    onClick = { onSelectGoal(goal) },
                    colors = itemColors,
                    modifier = Modifier.padding(horizontal = 12.dp)
                )
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = GraphiteBorder)

            Text(
                text = "EXPLORE CATEGORIES",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black),
                color = ElectricLime,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 6.dp)
            )
            SupplementCategory.entries.forEach { cat ->
                NavigationDrawerItem(
                    label = { Text(cat.label) },
                    selected = uiState.selectedCategory == cat,
                    onClick = { onSelectCategory(cat) },
                    colors = itemColors,
                    modifier = Modifier.padding(horizontal = 12.dp)
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun TabContentHost(
    uiState: MuscleTonikUiState,
    viewModel: MuscleTonikViewModel,
    modifier: Modifier = Modifier
) {
    AnimatedContent(
        targetState = uiState.currentTab,
        transitionSpec = { fadeIn() togetherWith fadeOut() },
        label = "tab_transition",
        modifier = modifier
    ) { tab ->
        when (tab) {
            AppTab.HOME -> HomeScreen(
                uiState = uiState,
                onRefresh = { viewModel.syncAllFromVps(isManualRefresh = true) },
                onSearchQueryChange = viewModel::updateSearchQuery,
                onSubmitSearch = viewModel::submitSearchQuery,
                onClearRecentSearches = viewModel::clearRecentSearches,
                onCloseSearch = { viewModel.toggleSearchActive(false) },
                onSelectCategory = viewModel::selectCategory,
                onSelectGoal = viewModel::selectGoalFilter,
                onSelectBrand = viewModel::filterByBrand,
                onUpdateFilter = viewModel::updateFilterState,
                onResetFilters = viewModel::resetFilters,
                onOpenProduct = viewModel::openProductDetail,
                onToggleFavorite = viewModel::toggleFavorite,
                onAddToCart = { viewModel.addToCart(it) },
                onOpenTrackOrders = { viewModel.selectTab(AppTab.CART) }
            )
            AppTab.WISHLIST -> WishlistScreen(
                uiState = uiState,
                onOpenProduct = viewModel::openProductDetail,
                onToggleFavorite = viewModel::toggleFavorite,
                onMoveToCart = { product ->
                    viewModel.addToCart(product)
                    viewModel.toggleFavorite(product.id)
                },
                onExploreOffers = { viewModel.selectTab(AppTab.HOME) }
            )
            AppTab.CART -> OrdersCartScreen(
                uiState = uiState,
                onUpdateQuantity = viewModel::updateCartQuantity,
                onRemoveItem = viewModel::removeCartItem,
                onValidateCoupon = viewModel::validateCoupon,
                onClearCoupon = viewModel::clearCoupon,
                onUpdatePincode = viewModel::updateDeliveryPincode,
                onSelectPayment = viewModel::selectPaymentMethod,
                onSetCheckoutStep = viewModel::setCheckoutStep,
                onOpenAuth = viewModel::openAuthSheet,
                onPlaceOrder = viewModel::placeOrder,
                onTrackOrder = viewModel::trackOrderById,
                onExploreCatalog = { viewModel.selectTab(AppTab.HOME) }
            )
            AppTab.ALERTS -> AlertsScreen(
                uiState = uiState,
                onRefreshAlerts = { viewModel.syncAllFromVps(isManualRefresh = true) },
                onAlertClick = { alertId, productId, orderNum ->
                    viewModel.markAlertRead(alertId)
                    when {
                        productId != null -> viewModel.openProductDetail(productId)
                        orderNum != null -> {
                            viewModel.selectTab(AppTab.CART)
                            viewModel.trackOrderById(orderNum)
                        }
                    }
                },
                onToggleIntakeSlot = viewModel::toggleIntakeSlot
            )
            AppTab.MUSCLE -> MuscleHubScreen(
                uiState = uiState,
                onOpenAuth = viewModel::openAuthSheet,
                onSignOut = viewModel::signOut,
                onOpenOrders = { viewModel.selectTab(AppTab.CART) },
                onOpenAdminDashboard = viewModel::openAdminDashboard,
                onRefreshPass = viewModel::refreshMemberPass,
                onVerifySeal = viewModel::verifyBatchSeal,
                onUpdateProfile = viewModel::updateMemberProfile
            )
        }
    }
}

@Composable
private fun MuscleTonikNavigationRail(
    currentTab: AppTab,
    cartCount: Int,
    onSelectTab: (AppTab) -> Unit
) {
    NavigationRail(
        containerColor = BottomNavDark,
        modifier = Modifier.statusBarsPadding()
    ) {
        val items = listOf(
            Triple(AppTab.HOME, "Home", Pair(Icons.Filled.Home, Icons.Outlined.Home)),
            Triple(AppTab.WISHLIST, "Wishlist", Pair(Icons.Filled.Favorite, Icons.Outlined.FavoriteBorder)),
            Triple(AppTab.CART, "Cart", Pair(Icons.Filled.ShoppingCart, Icons.Outlined.ShoppingCart)),
            Triple(AppTab.ALERTS, "Alerts", Pair(Icons.Filled.Notifications, Icons.Outlined.NotificationsNone)),
            Triple(AppTab.MUSCLE, "Muscle", Pair(Icons.Filled.CheckCircle, Icons.Filled.CheckCircle))
        )

        items.forEach { (tab, label, icons) ->
            val selected = currentTab == tab
            NavigationRailItem(
                selected = selected,
                onClick = { onSelectTab(tab) },
                icon = {
                    if (tab == AppTab.CART && cartCount > 0) {
                        BadgedBox(
                            badge = {
                                Badge(containerColor = ElectricLime) {
                                    Text("$cartCount", color = InkBlack, fontWeight = FontWeight.Black)
                                }
                            }
                        ) {
                            Icon(
                                imageVector = if (selected) icons.first else icons.second,
                                contentDescription = label
                            )
                        }
                    } else {
                        Icon(
                            imageVector = if (selected) icons.first else icons.second,
                            contentDescription = label,
                            tint = if (tab == AppTab.MUSCLE) VerifiedBlue else if (selected) ElectricLime else CoolGrey
                        )
                    }
                },
                label = { Text(label) },
                colors = NavigationRailItemDefaults.colors(
                    selectedIconColor = ElectricLime,
                    selectedTextColor = ElectricLime,
                    indicatorColor = ElectricLimeContainer,
                    unselectedIconColor = CoolGrey,
                    unselectedTextColor = CoolGrey
                )
            )
        }
    }
}

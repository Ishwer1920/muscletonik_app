package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.UserRole
import com.example.data.formatInr
import com.example.network.AdminBannerUpsertRequest
import com.example.network.AdminCouponUpsertRequest
import com.example.network.AdminStoreSettingsDto
import com.example.network.RemoteProductDto
import com.example.ui.AdminSectionTab
import com.example.ui.AdminViewModel
import com.example.ui.theme.CoolGrey
import com.example.ui.theme.DarkGraphite
import com.example.ui.theme.DeepCharcoal
import com.example.ui.theme.DiscountOrange
import com.example.ui.theme.ElectricLime
import com.example.ui.theme.FreshGreen
import com.example.ui.theme.GraphiteBorder
import com.example.ui.theme.InkBlack
import com.example.ui.theme.PureWhite

@Composable
fun AdminDashboardOverlay(
    onClose: () -> Unit,
    onStorefrontSynced: () -> Unit,
    adminViewModel: AdminViewModel = viewModel()
) {
    BackHandler(onBack = onClose)
    val state by adminViewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        adminViewModel.verifyAndLoadAll()
    }

    var editingProduct by remember { mutableStateOf<RemoteProductDto?>(null) }
    var showCreateProduct by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DeepCharcoal)
            .statusBarsPadding()
            .testTag("admin_dashboard_overlay")
    ) {
        // Admin Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(DarkGraphite)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IconButton(onClick = onClose, modifier = Modifier.testTag("admin_close_button")) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Exit Admin", tint = PureWhite)
                }
                Icon(Icons.Outlined.AdminPanelSettings, contentDescription = null, tint = ElectricLime)
                Column {
                    Text(
                        text = "MUSCLE TONIK ADMIN",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                        color = PureWhite
                    )
                    Text(
                        text = if (state.isServerAuthorized) {
                            "${state.verifiedRole.displayName} • Live Central DB"
                        } else {
                            "Server RBAC Verification Required"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = ElectricLime
                    )
                }
            }
            IconButton(onClick = { adminViewModel.verifyAndLoadAll() }) {
                Icon(Icons.Outlined.Refresh, contentDescription = "Refresh Admin", tint = ElectricLime)
            }
        }

        // Status Feedback Banner
        state.statusBanner?.let { banner ->
            Surface(
                color = ElectricLime.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, ElectricLime.copy(alpha = 0.6f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    text = banner,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                    color = ElectricLime,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        if (state.isVerifyingAuth) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    CircularProgressIndicator(color = ElectricLime)
                    Text("Verifying admin role with muscletonik.com...", color = CoolGrey)
                }
            }
            return
        }

        if (!state.isServerAuthorized) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = DarkGraphite,
                    border = BorderStroke(1.dp, DiscountOrange.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Outlined.Lock, contentDescription = null, tint = DiscountOrange, modifier = Modifier.size(40.dp))
                        Text(
                            text = "SERVER AUTHORIZATION REQUIRED",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                            color = PureWhite
                        )
                        Text(
                            text = state.authError ?: "Your account could not be verified as an administrator on https://muscletonik.com/api/v1/admin/session/verify.",
                            style = MaterialTheme.typography.bodySmall,
                            color = CoolGrey
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(onClick = onClose, border = BorderStroke(1.dp, GraphiteBorder)) {
                                Text("Back to Store", color = PureWhite)
                            }
                            Button(
                                onClick = { adminViewModel.verifyAndLoadAll() },
                                colors = ButtonDefaults.buttonColors(containerColor = ElectricLime)
                            ) {
                                Text("Retry Verification", color = InkBlack, fontWeight = FontWeight.Black)
                            }
                        }
                    }
                }
            }
            return
        }

        // Section Tabs
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(AdminSectionTab.entries) { tab ->
                val selected = state.activeTab == tab
                FilterChip(
                    selected = selected,
                    onClick = { adminViewModel.selectTab(tab) },
                    label = { Text(tab.label, fontWeight = FontWeight.Bold) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ElectricLime,
                        selectedLabelColor = InkBlack,
                        containerColor = DarkGraphite,
                        labelColor = PureWhite
                    ),
                    modifier = Modifier.testTag("admin_tab_${tab.name.lowercase()}")
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (state.activeTab) {
                AdminSectionTab.OVERVIEW -> {
                    val d = state.dashboard
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            AdminKpiCard("Total Revenue", formatInr(d?.totalRevenueInr ?: 0), ElectricLime, Modifier.weight(1f))
                            AdminKpiCard("Today's Sales", formatInr(d?.todaySalesInr ?: 0), FreshGreen, Modifier.weight(1f))
                        }
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            AdminKpiCard("Total Orders", "${d?.totalOrders ?: 0}", PureWhite, Modifier.weight(1f))
                            AdminKpiCard("Pending", "${d?.pendingOrders ?: 0}", DiscountOrange, Modifier.weight(1f))
                            AdminKpiCard("Delivered", "${d?.deliveredOrders ?: 0}", FreshGreen, Modifier.weight(1f))
                        }
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            AdminKpiCard("Customers", "${d?.totalCustomers ?: 0}", PureWhite, Modifier.weight(1f))
                            AdminKpiCard("Products", "${d?.totalProducts ?: 0}", PureWhite, Modifier.weight(1f))
                            AdminKpiCard("Low Stock", "${d?.lowStockProducts ?: 0}", DiscountOrange, Modifier.weight(1f))
                        }
                    }
                    item {
                        AdminSalesBarChart(points = d?.salesChart.orEmpty())
                    }
                    item {
                        Text(
                            text = "RECENT TRANSACTIONS",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
                            color = PureWhite
                        )
                    }
                    items(d?.recentTransactions.orEmpty()) { tx ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = DarkGraphite,
                            border = BorderStroke(1.dp, GraphiteBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(tx.orderNumber, color = ElectricLime, fontWeight = FontWeight.Bold)
                                    Text("${tx.customerName} • ${tx.orderStatus}", style = MaterialTheme.typography.bodySmall, color = CoolGrey)
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(formatInr(tx.totalInr), color = PureWhite, fontWeight = FontWeight.Black)
                                    Text(tx.paymentStatus, style = MaterialTheme.typography.labelSmall, color = FreshGreen)
                                }
                            }
                        }
                    }
                }

                AdminSectionTab.PRODUCTS -> {
                    item {
                        Button(
                            onClick = { showCreateProduct = true },
                            colors = ButtonDefaults.buttonColors(containerColor = ElectricLime),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_add_product_button")
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = null, tint = InkBlack)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Add New Product to Central DB", color = InkBlack, fontWeight = FontWeight.Black)
                        }
                    }
                    items(state.products, key = { it.id }) { prod ->
                        AdminProductRowCard(
                            product = prod,
                            onEdit = { editingProduct = prod },
                            onAdjustStock = { nextStock ->
                                adminViewModel.adjustStock(prod.id, nextStock, onStorefrontSynced)
                            },
                            onArchive = {
                                adminViewModel.archiveProduct(prod.id, onStorefrontSynced)
                            }
                        )
                    }
                }

                AdminSectionTab.ORDERS -> {
                    if (state.orders.isEmpty()) {
                        item {
                            Text("No central orders fetched yet.", color = CoolGrey)
                        }
                    } else {
                        items(state.orders, key = { it.orderNumber }) { order ->
                            AdminOrderRowCard(
                                order = order,
                                onUpdateStatus = { nextStatus, courier, tracking ->
                                    adminViewModel.updateOrderStatus(
                                        orderNumber = order.orderNumber,
                                        newStatus = nextStatus,
                                        courierName = courier,
                                        trackingNumber = tracking,
                                        onSynced = onStorefrontSynced
                                    )
                                }
                            )
                        }
                    }
                }

                AdminSectionTab.MARKETING -> {
                    item {
                        AdminCategoryAndBannerCreator(
                            onCreateCategory = { name, sort ->
                                adminViewModel.createCategory(name, sort, onStorefrontSynced)
                            },
                            onCreateBanner = { req ->
                                adminViewModel.createBanner(req, onStorefrontSynced)
                            }
                        )
                    }
                    items(state.banners, key = { it.id }) { banner ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = DarkGraphite,
                            border = BorderStroke(1.dp, GraphiteBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(banner.eyebrow, style = MaterialTheme.typography.labelSmall, color = ElectricLime)
                                Text(banner.headline, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black), color = PureWhite)
                                Text("${banner.priceHighlight} • CTA: ${banner.ctaLabel}", style = MaterialTheme.typography.bodySmall, color = CoolGrey)
                            }
                        }
                    }
                }

                AdminSectionTab.OPS -> {
                    item {
                        AdminOpsControlPanel(
                            isSuperAdmin = state.verifiedRole == UserRole.SUPER_ADMIN,
                            settings = state.settings,
                            onCreateCoupon = { adminViewModel.createCoupon(it) },
                            onCreateBatch = { code, prod, imp -> adminViewModel.createBatchCode(code, prod, imp) },
                            onBroadcast = { t, b -> adminViewModel.broadcastNotification(t, b, "OFFER") },
                            onSaveSettings = { adminViewModel.saveSettings(it) }
                        )
                    }
                    items(state.coupons, key = { it.id }) { coupon ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = DarkGraphite,
                            border = BorderStroke(1.dp, GraphiteBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(coupon.code, color = ElectricLime, fontWeight = FontWeight.Black)
                                    Text(
                                        "${coupon.discountValue} ${coupon.discountType} • Min ₹${coupon.minOrderInr} • Used ${coupon.usedCount}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = CoolGrey
                                    )
                                }
                                Switch(
                                    checked = coupon.active,
                                    onCheckedChange = { adminViewModel.toggleCoupon(coupon.id) },
                                    colors = SwitchDefaults.colors(checkedThumbColor = InkBlack, checkedTrackColor = ElectricLime)
                                )
                            }
                        }
                    }
                    if (state.auditLogs.isNotEmpty()) {
                        item {
                            Text(
                                text = "ADMIN AUDIT LOG",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
                                color = PureWhite
                            )
                        }
                        items(state.auditLogs.take(10), key = { it.id }) { log ->
                            Text(
                                text = "${log.createdAt} • ${log.actorEmail} • ${log.action} (${log.entityType}#${log.entityId})",
                                style = MaterialTheme.typography.labelSmall,
                                color = CoolGrey
                            )
                        }
                    }
                }
            }
            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }

    if (showCreateProduct || editingProduct != null) {
        AdminProductEditorDialog(
            initial = editingProduct,
            onDismiss = {
                showCreateProduct = false
                editingProduct = null
            },
            onSave = { req, imageUri ->
                val targetId = editingProduct?.id
                showCreateProduct = false
                editingProduct = null
                adminViewModel.upsertProduct(targetId, req, imageUri, onStorefrontSynced)
            }
        )
    }
}

@Composable
private fun AdminCategoryAndBannerCreator(
    onCreateCategory: (String, Int) -> Unit,
    onCreateBanner: (AdminBannerUpsertRequest) -> Unit
) {
    var catName by remember { mutableStateOf("") }
    var bannerHeadline by remember { mutableStateOf("") }
    var bannerPrice by remember { mutableStateOf("") }
    var bannerCta by remember { mutableStateOf("Shop Now") }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(shape = RoundedCornerShape(16.dp), color = DarkGraphite, border = BorderStroke(1.dp, GraphiteBorder)) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("CREATE CATEGORY", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black), color = PureWhite)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = catName,
                        onValueChange = { catName = it },
                        label = { Text("Category Name") },
                        singleLine = true,
                        colors = adminFieldColors(),
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            onCreateCategory(catName, 10)
                            catName = ""
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricLime)
                    ) {
                        Text("Add", color = InkBlack, fontWeight = FontWeight.Black)
                    }
                }
            }
        }

        Surface(shape = RoundedCornerShape(16.dp), color = DarkGraphite, border = BorderStroke(1.dp, GraphiteBorder)) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("PUBLISH LIVE HERO BANNER (NO APK UPDATE)", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black), color = ElectricLime)
                OutlinedTextField(value = bannerHeadline, onValueChange = { bannerHeadline = it }, label = { Text("Headline (e.g. CREATINE DEAL)") }, singleLine = true, colors = adminFieldColors(), modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = bannerPrice, onValueChange = { bannerPrice = it }, label = { Text("Price Highlight") }, singleLine = true, colors = adminFieldColors(), modifier = Modifier.weight(1f))
                    OutlinedTextField(value = bannerCta, onValueChange = { bannerCta = it }, label = { Text("CTA Label") }, singleLine = true, colors = adminFieldColors(), modifier = Modifier.weight(1f))
                }
                Button(
                    onClick = {
                        onCreateBanner(
                            AdminBannerUpsertRequest(
                                eyebrow = "LIVE CAMPAIGN",
                                headline = bannerHeadline.trim(),
                                priceHighlight = bannerPrice.trim(),
                                subtitle = "Synced live across web & Android",
                                ctaLabel = bannerCta.trim().ifBlank { "Shop Now" },
                                active = true
                            )
                        )
                        bannerHeadline = ""
                        bannerPrice = ""
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricLime),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Publish Banner Everywhere", color = InkBlack, fontWeight = FontWeight.Black)
                }
            }
        }
    }
}

@Composable
private fun AdminOpsControlPanel(
    isSuperAdmin: Boolean,
    settings: AdminStoreSettingsDto?,
    onCreateCoupon: (AdminCouponUpsertRequest) -> Unit,
    onCreateBatch: (String, String, String) -> Unit,
    onBroadcast: (String, String) -> Unit,
    onSaveSettings: (AdminStoreSettingsDto) -> Unit
) {
    var couponCode by remember { mutableStateOf("") }
    var couponPct by remember { mutableStateOf("10") }
    var batchCode by remember { mutableStateOf("") }
    var batchProd by remember { mutableStateOf("") }
    var notifTitle by remember { mutableStateOf("") }
    var notifBody by remember { mutableStateOf("") }
    var freeShipThreshold by remember(settings) { mutableStateOf((settings?.freeShippingThresholdInr ?: 1999).toString()) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(shape = RoundedCornerShape(16.dp), color = DarkGraphite, border = BorderStroke(1.dp, GraphiteBorder)) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("CREATE COUPON", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black), color = PureWhite)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = couponCode, onValueChange = { couponCode = it.uppercase() }, label = { Text("Code") }, singleLine = true, colors = adminFieldColors(), modifier = Modifier.weight(1f))
                    OutlinedTextField(
                        value = couponPct,
                        onValueChange = { couponPct = it.filter(Char::isDigit) },
                        label = { Text("% Off") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = adminFieldColors(),
                        modifier = Modifier.width(90.dp)
                    )
                }
                Button(
                    onClick = {
                        onCreateCoupon(
                            AdminCouponUpsertRequest(
                                code = couponCode.trim().uppercase(),
                                discountType = "PERCENT",
                                discountValue = couponPct.toIntOrNull() ?: 10
                            )
                        )
                        couponCode = ""
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricLime),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Activate Coupon", color = InkBlack, fontWeight = FontWeight.Black)
                }
            }
        }

        Surface(shape = RoundedCornerShape(16.dp), color = DarkGraphite, border = BorderStroke(1.dp, GraphiteBorder)) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("REGISTER AUTHENTICITY BATCH", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black), color = PureWhite)
                OutlinedTextField(value = batchCode, onValueChange = { batchCode = it.uppercase() }, label = { Text("Batch Code") }, singleLine = true, colors = adminFieldColors(), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = batchProd, onValueChange = { batchProd = it }, label = { Text("Product Name") }, singleLine = true, colors = adminFieldColors(), modifier = Modifier.fillMaxWidth())
                Button(
                    onClick = {
                        onCreateBatch(batchCode, batchProd, "Muscle Tonik Official Importer")
                        batchCode = ""
                        batchProd = ""
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricLime),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Register Batch Code", color = InkBlack, fontWeight = FontWeight.Black)
                }
            }
        }

        Surface(shape = RoundedCornerShape(16.dp), color = DarkGraphite, border = BorderStroke(1.dp, GraphiteBorder)) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("CUSTOMER BROADCAST ALERT", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black), color = PureWhite)
                OutlinedTextField(value = notifTitle, onValueChange = { notifTitle = it }, label = { Text("Alert Title") }, singleLine = true, colors = adminFieldColors(), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = notifBody, onValueChange = { notifBody = it }, label = { Text("Message") }, maxLines = 2, colors = adminFieldColors(), modifier = Modifier.fillMaxWidth())
                Button(
                    onClick = {
                        onBroadcast(notifTitle, notifBody)
                        notifTitle = ""
                        notifBody = ""
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricLime),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Send Notification", color = InkBlack, fontWeight = FontWeight.Black)
                }
            }
        }

        if (isSuperAdmin && settings != null) {
            Surface(shape = RoundedCornerShape(16.dp), color = DarkGraphite, border = BorderStroke(1.dp, ElectricLime.copy(alpha = 0.5f))) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("SUPER ADMIN STORE SETTINGS", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black), color = ElectricLime)
                    Text("Payment gateway secrets stay exclusively on the VPS server — never stored in Android.", style = MaterialTheme.typography.labelSmall, color = CoolGrey)
                    OutlinedTextField(
                        value = freeShipThreshold,
                        onValueChange = { freeShipThreshold = it.filter(Char::isDigit) },
                        label = { Text("Free Shipping Threshold (₹)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = adminFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            onSaveSettings(
                                settings.copy(freeShippingThresholdInr = freeShipThreshold.toIntOrNull() ?: settings.freeShippingThresholdInr)
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricLime),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Save Store Settings", color = InkBlack, fontWeight = FontWeight.Black)
                    }
                }
            }
        }
    }
}

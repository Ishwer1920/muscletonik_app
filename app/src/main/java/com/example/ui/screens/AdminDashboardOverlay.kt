package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.outlined.AddPhotoAlternate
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
import com.example.data.formatInr
import com.example.network.AdminBannerUpsertRequest
import com.example.network.AdminCouponUpsertRequest
import com.example.network.RemoteProductDto
import com.example.ui.AdminSectionTab
import com.example.ui.AdminViewModel
import com.example.ui.components.MuscleTonikLogoMark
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
                MuscleTonikLogoMark(size = 34.dp, cornerRadius = 9.dp)
                Column {
                    Text(
                        text = "MUSCLE TONIK ADMIN",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                        color = PureWhite
                    )
                    Text(
                        text = if (state.isServerAuthorized) {
                            "${state.verifiedRole.displayName} • Live MongoDB Sync"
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
                            text = state.authError ?: "Your account could not be verified as an administrator on api.muscletonik.com.",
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
                            AdminKpiCard("Total Revenue", formatInr(d?.resolvedTotalRevenue ?: 0), ElectricLime, Modifier.weight(1f))
                            AdminKpiCard("Today's Sales", formatInr(d?.resolvedTodaySales ?: 0), FreshGreen, Modifier.weight(1f))
                        }
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            AdminKpiCard("Total Orders", "${d?.resolvedTotalOrders ?: 0}", PureWhite, Modifier.weight(1f))
                            AdminKpiCard("Pending", "${d?.resolvedPendingOrders ?: 0}", DiscountOrange, Modifier.weight(1f))
                            AdminKpiCard("Delivered", "${d?.resolvedDeliveredOrders ?: 0}", FreshGreen, Modifier.weight(1f))
                        }
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            AdminKpiCard("Customers", "${d?.resolvedTotalCustomers ?: state.customers.size}", PureWhite, Modifier.weight(1f))
                            AdminKpiCard("Products", "${d?.resolvedTotalProducts ?: state.products.size}", PureWhite, Modifier.weight(1f))
                            AdminKpiCard("Low Stock", "${d?.resolvedLowStock ?: 0}", DiscountOrange, Modifier.weight(1f))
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
                                    Text(tx.resolvedOrderNumber, color = ElectricLime, fontWeight = FontWeight.Bold)
                                    Text("${tx.resolvedCustomerName} • ${tx.resolvedStatus}", style = MaterialTheme.typography.bodySmall, color = CoolGrey)
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(formatInr(tx.resolvedTotalInr), color = PureWhite, fontWeight = FontWeight.Black)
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
                            Text("Quick Add Product", color = InkBlack, fontWeight = FontWeight.Black)
                        }
                    }
                    items(state.products, key = { it.resolvedId }) { prod ->
                        AdminProductRowCard(
                            product = prod,
                            onEdit = { editingProduct = prod },
                            onToggleActive = { active ->
                                adminViewModel.toggleProductStatus(prod.resolvedId, active, onStorefrontSynced)
                            },
                            onAdjustStock = { nextStock ->
                                adminViewModel.adjustStock(prod.resolvedId, nextStock, onStorefrontSynced)
                            },
                            onDelete = {
                                adminViewModel.deleteProduct(prod.resolvedId, onStorefrontSynced)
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
                        items(state.orders, key = { it.resolvedId }) { order ->
                            AdminOrderRowCard(
                                order = order,
                                onUpdateStatus = { nextStatus, courier, tracking ->
                                    adminViewModel.updateOrderStatus(
                                        orderId = order.resolvedId,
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
                        AdminBannerCreator(
                            onCreateBanner = { req, imageUri ->
                                adminViewModel.createBanner(req, imageUri, onStorefrontSynced)
                            }
                        )
                    }
                    items(state.banners, key = { it.resolvedId.ifBlank { it.resolvedHeadline } }) { banner ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = DarkGraphite,
                            border = BorderStroke(1.dp, GraphiteBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text(banner.resolvedHeadline.ifBlank { banner.alt.ifBlank { "Home Banner" } }, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black), color = PureWhite)
                                    Text(banner.ctaUrl.ifBlank { banner.resolvedCtaLabel }, style = MaterialTheme.typography.bodySmall, color = CoolGrey)
                                }
                                Switch(
                                    checked = banner.active,
                                    onCheckedChange = { next ->
                                        adminViewModel.toggleBanner(banner.resolvedId, next, onStorefrontSynced)
                                    },
                                    colors = SwitchDefaults.colors(checkedThumbColor = InkBlack, checkedTrackColor = ElectricLime)
                                )
                            }
                        }
                    }
                }

                AdminSectionTab.OPS -> {
                    item {
                        AdminOpsControlPanel(
                            onCreateCoupon = { adminViewModel.createCoupon(it) },
                            onBroadcast = { t, b -> adminViewModel.broadcastNotification(t, b, "OFFER") }
                        )
                    }
                    items(state.coupons, key = { it.resolvedId }) { coupon ->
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
                                Text(
                                    text = if (coupon.active) "ACTIVE" else "INACTIVE",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (coupon.active) FreshGreen else CoolGrey
                                )
                            }
                        }
                    }
                    if (state.alerts.isNotEmpty()) {
                        item {
                            Text(
                                text = "ACTIVE ALERTS (${state.alerts.size})",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
                                color = PureWhite
                            )
                        }
                        items(state.alerts, key = { it.resolvedId }) { alert ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = DarkGraphite,
                                border = BorderStroke(1.dp, GraphiteBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(alert.title, color = PureWhite, fontWeight = FontWeight.Bold)
                                        Text(alert.resolvedBody, style = MaterialTheme.typography.labelSmall, color = CoolGrey)
                                    }
                                    Switch(
                                        checked = alert.active,
                                        onCheckedChange = { next -> adminViewModel.toggleAlert(alert.resolvedId, next) },
                                        colors = SwitchDefaults.colors(checkedThumbColor = InkBlack, checkedTrackColor = ElectricLime)
                                    )
                                }
                            }
                        }
                    }
                    if (state.customers.isNotEmpty()) {
                        item {
                            Text(
                                text = "CUSTOMERS (${state.customers.size})",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
                                color = PureWhite
                            )
                        }
                        items(state.customers.take(25), key = { it.resolvedId }) { cust ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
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
                                        Text(cust.resolvedName, color = PureWhite, fontWeight = FontWeight.Bold)
                                        Text("${cust.email} • ${cust.phone}", style = MaterialTheme.typography.labelSmall, color = CoolGrey)
                                    }
                                    Text("${cust.ordersCount} orders", style = MaterialTheme.typography.labelSmall, color = ElectricLime)
                                }
                            }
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
            brands = state.brands,
            categories = state.categories,
            onDismiss = {
                showCreateProduct = false
                editingProduct = null
            },
            onSave = { req, imageUri ->
                val targetId = editingProduct?.resolvedId
                showCreateProduct = false
                editingProduct = null
                adminViewModel.upsertProduct(targetId, req, imageUri, onStorefrontSynced)
            }
        )
    }
}

@Composable
private fun AdminBannerCreator(
    onCreateBanner: (AdminBannerUpsertRequest, Uri?) -> Unit
) {
    var bannerTitle by remember { mutableStateOf("") }
    var bannerCtaUrl by remember { mutableStateOf("") }
    var bannerCta by remember { mutableStateOf("Shop Now") }
    var pickedImageUri by remember { mutableStateOf<Uri?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) pickedImageUri = uri
    }

    Surface(shape = RoundedCornerShape(16.dp), color = DarkGraphite, border = BorderStroke(1.dp, GraphiteBorder)) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("PUBLISH LIVE BANNER (WEBSITE + APP)", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black), color = ElectricLime)
            OutlinedTextField(value = bannerTitle, onValueChange = { bannerTitle = it }, label = { Text("Banner Title / Alt") }, singleLine = true, colors = adminFieldColors(), modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = bannerCtaUrl, onValueChange = { bannerCtaUrl = it }, label = { Text("Link (e.g. product.html?id=3058)") }, singleLine = true, colors = adminFieldColors(), modifier = Modifier.weight(1f))
                OutlinedTextField(value = bannerCta, onValueChange = { bannerCta = it }, label = { Text("CTA Label") }, singleLine = true, colors = adminFieldColors(), modifier = Modifier.weight(1f))
            }
            OutlinedButton(
                onClick = {
                    photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                border = BorderStroke(1.dp, ElectricLime),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Outlined.AddPhotoAlternate, contentDescription = null, tint = ElectricLime)
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (pickedImageUri != null) "Banner Photo Selected" else "Pick Banner Image from Gallery",
                    color = ElectricLime,
                    fontWeight = FontWeight.Bold
                )
            }
            Button(
                onClick = {
                    onCreateBanner(
                        AdminBannerUpsertRequest(
                            title = bannerTitle.trim(),
                            ctaText = bannerCta.trim().ifBlank { "Shop Now" },
                            ctaUrl = bannerCtaUrl.trim(),
                            active = true
                        ),
                        pickedImageUri
                    )
                    bannerTitle = ""
                    bannerCtaUrl = ""
                    pickedImageUri = null
                },
                colors = ButtonDefaults.buttonColors(containerColor = ElectricLime),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Publish Banner Everywhere", color = InkBlack, fontWeight = FontWeight.Black)
            }
        }
    }
}

@Composable
private fun AdminOpsControlPanel(
    onCreateCoupon: (AdminCouponUpsertRequest) -> Unit,
    onBroadcast: (String, String) -> Unit
) {
    var couponCode by remember { mutableStateOf("") }
    var couponPct by remember { mutableStateOf("10") }
    var notifTitle by remember { mutableStateOf("") }
    var notifBody by remember { mutableStateOf("") }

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
    }
}

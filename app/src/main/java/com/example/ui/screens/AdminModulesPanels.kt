package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.formatInr
import com.example.network.AdminDailySalesPoint
import com.example.network.AdminOrderDto
import com.example.network.AdminProductUpsertRequest
import com.example.network.RemoteProductDto
import com.example.ui.theme.CoolGrey
import com.example.ui.theme.DarkGraphite
import com.example.ui.theme.DeepCharcoal
import com.example.ui.theme.DiscountOrange
import com.example.ui.theme.ElectricLime
import com.example.ui.theme.ElevatedGraphite
import com.example.ui.theme.FreshGreen
import com.example.ui.theme.GraphiteBorder
import com.example.ui.theme.InkBlack
import com.example.ui.theme.PureWhite

@Composable
internal fun adminFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = ElectricLime,
    unfocusedBorderColor = GraphiteBorder,
    focusedTextColor = PureWhite,
    unfocusedTextColor = PureWhite,
    focusedLabelColor = ElectricLime,
    unfocusedLabelColor = CoolGrey,
    focusedContainerColor = DeepCharcoal,
    unfocusedContainerColor = DeepCharcoal
)

@Composable
internal fun AdminKpiCard(
    label: String,
    value: String,
    accentColor: Color = ElectricLime,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = DarkGraphite,
        border = BorderStroke(1.dp, GraphiteBorder),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.6.sp),
                color = CoolGrey,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black),
                color = accentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
internal fun AdminSalesBarChart(
    points: List<AdminDailySalesPoint>,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = DarkGraphite,
        border = BorderStroke(1.dp, GraphiteBorder),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "7-DAY REVENUE TREND",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
                color = PureWhite
            )
            if (points.isEmpty()) {
                Text(
                    text = "No sales data recorded in the central database yet.",
                    style = MaterialTheme.typography.bodySmall,
                    color = CoolGrey
                )
            } else {
                val maxVal = (points.maxOfOrNull { it.revenueInr } ?: 1).coerceAtLeast(1)
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                ) {
                    val barCount = points.size
                    val spacing = 12.dp.toPx()
                    val totalSpacing = spacing * (barCount - 1).coerceAtLeast(0)
                    val barWidth = ((size.width - totalSpacing) / barCount.coerceAtLeast(1)).coerceAtLeast(12f)
                    points.forEachIndexed { idx, pt ->
                        val ratio = (pt.revenueInr.toFloat() / maxVal.toFloat()).coerceIn(0.05f, 1f)
                        val barH = size.height * ratio
                        val x = idx * (barWidth + spacing)
                        drawRoundRect(
                            color = ElevatedGraphite,
                            topLeft = Offset(x, 0f),
                            size = Size(barWidth, size.height),
                            cornerRadius = CornerRadius(10f, 10f)
                        )
                        drawRoundRect(
                            color = ElectricLime,
                            topLeft = Offset(x, size.height - barH),
                            size = Size(barWidth, barH),
                            cornerRadius = CornerRadius(10f, 10f)
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    points.forEach { pt ->
                        Text(
                            text = pt.dayLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = CoolGrey
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun AdminProductRowCard(
    product: RemoteProductDto,
    onEdit: () -> Unit,
    onAdjustStock: (Int) -> Unit,
    onArchive: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = DarkGraphite,
        border = BorderStroke(
            1.dp,
            if (product.stockQuantity <= 5) DiscountOrange.copy(alpha = 0.7f) else GraphiteBorder
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "${product.brand} • ${product.category}",
                        style = MaterialTheme.typography.labelSmall,
                        color = ElectricLime
                    )
                    Text(
                        text = product.name,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = PureWhite,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${formatInr(product.priceInr)}  (MRP ${formatInr(product.mrpInr)}) • ${product.weightLabel}",
                        style = MaterialTheme.typography.bodySmall,
                        color = CoolGrey
                    )
                }
                Row {
                    IconButton(onClick = onEdit, modifier = Modifier.testTag("admin_edit_product_${product.resolvedId}")) {
                        Icon(Icons.Outlined.Edit, contentDescription = "Edit product", tint = ElectricLime)
                    }
                    IconButton(onClick = onArchive) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Archive product", tint = DiscountOrange)
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        Icons.Outlined.Inventory2,
                        contentDescription = null,
                        tint = if (product.stockQuantity <= 5) DiscountOrange else FreshGreen,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (product.stockQuantity == 0) "OUT OF STOCK" else "Stock: ${product.stockQuantity}",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (product.stockQuantity <= 5) DiscountOrange else FreshGreen
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(
                        onClick = { if (product.stockQuantity > 0) onAdjustStock(product.stockQuantity - 1) },
                        enabled = product.stockQuantity > 0,
                        border = BorderStroke(1.dp, GraphiteBorder),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(Icons.Outlined.Remove, contentDescription = "Decrease stock", tint = PureWhite, modifier = Modifier.size(16.dp))
                    }
                    OutlinedButton(
                        onClick = { onAdjustStock(product.stockQuantity + 5) },
                        border = BorderStroke(1.dp, ElectricLime),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = "Add 5 stock", tint = ElectricLime, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(2.dp))
                        Text("5", color = ElectricLime, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
internal fun AdminOrderRowCard(
    order: AdminOrderDto,
    onUpdateStatus: (newStatus: String, courier: String?, tracking: String?) -> Unit
) {
    var courier by remember(order.orderNumber) { mutableStateOf(order.courierName) }
    var tracking by remember(order.orderNumber) { mutableStateOf(order.trackingNumber) }
    val statusSteps = listOf("CONFIRMED", "PROCESSING", "SHIPPED", "DELIVERED", "CANCELLED")

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = DarkGraphite,
        border = BorderStroke(1.dp, GraphiteBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = order.orderNumber,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
                    color = ElectricLime
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = ElevatedGraphite
                ) {
                    Text(
                        text = "${order.status} • ${order.paymentStatus}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = PureWhite,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
            Text(
                text = "${order.customerName} (${order.customerPhone}) • ${formatInr(order.totalInr)}",
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                color = PureWhite
            )
            if (order.itemsSummary.isNotBlank()) {
                Text(text = order.itemsSummary, style = MaterialTheme.typography.bodySmall, color = CoolGrey)
            }
            if (order.shippingAddress.isNotBlank()) {
                Text(
                    text = "Ship to: ${order.shippingAddress} (${order.pincode})",
                    style = MaterialTheme.typography.labelSmall,
                    color = CoolGrey
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = courier,
                    onValueChange = { courier = it },
                    label = { Text("Courier") },
                    singleLine = true,
                    colors = adminFieldColors(),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = tracking,
                    onValueChange = { tracking = it },
                    label = { Text("AWB / Tracking #") },
                    singleLine = true,
                    colors = adminFieldColors(),
                    modifier = Modifier.weight(1f)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                statusSteps.take(4).forEach { target ->
                    val isCurrent = order.status.equals(target, ignoreCase = true)
                    OutlinedButton(
                        onClick = { onUpdateStatus(target, courier, tracking) },
                        border = BorderStroke(1.dp, if (isCurrent) ElectricLime else GraphiteBorder),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = target.take(4),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (isCurrent) ElectricLime else PureWhite,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun AdminProductEditorDialog(
    initial: RemoteProductDto?,
    onDismiss: () -> Unit,
    onSave: (AdminProductUpsertRequest, Uri?) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var brand by remember { mutableStateOf(initial?.brand.orEmpty()) }
    var category by remember { mutableStateOf(initial?.category ?: "WHEY_PROTEIN") }
    var priceText by remember { mutableStateOf(initial?.priceInr?.toString().orEmpty()) }
    var mrpText by remember { mutableStateOf(initial?.mrpInr?.toString().orEmpty()) }
    var stockText by remember { mutableStateOf((initial?.stockQuantity ?: 20).toString()) }
    var weight by remember { mutableStateOf(initial?.weightLabel ?: "1 kg") }
    var description by remember { mutableStateOf(initial?.description.orEmpty()) }
    var isOffer by remember { mutableStateOf(initial?.isLaunchingOffer ?: false) }
    var isTrending by remember { mutableStateOf(initial?.isTrending ?: false) }
    var isNew by remember { mutableStateOf(initial?.isNew ?: true) }
    var pickedImageUri by remember { mutableStateOf<Uri?>(null) }

    // Zero-permission Android Photo Picker (Google Play Policy compliant)
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) pickedImageUri = uri
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DarkGraphite,
        titleContentColor = PureWhite,
        textContentColor = PureWhite,
        title = {
            Text(
                text = if (initial == null) "Create Product (Central DB)" else "Edit Product",
                fontWeight = FontWeight.Black
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Product Name") }, singleLine = true, colors = adminFieldColors())
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(value = brand, onValueChange = { brand = it }, label = { Text("Brand") }, singleLine = true, colors = adminFieldColors(), modifier = Modifier.weight(1f))
                    OutlinedTextField(value = category, onValueChange = { category = it.uppercase() }, label = { Text("Category") }, singleLine = true, colors = adminFieldColors(), modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = priceText,
                        onValueChange = { priceText = it.filter(Char::isDigit) },
                        label = { Text("Price ₹") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = adminFieldColors(),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = mrpText,
                        onValueChange = { mrpText = it.filter(Char::isDigit) },
                        label = { Text("MRP ₹") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = adminFieldColors(),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = stockText,
                        onValueChange = { stockText = it.filter(Char::isDigit) },
                        label = { Text("Stock") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = adminFieldColors(),
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(value = weight, onValueChange = { weight = it }, label = { Text("Weight / Size") }, singleLine = true, colors = adminFieldColors())
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Description") }, maxLines = 2, colors = adminFieldColors())

                OutlinedButton(
                    onClick = {
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    border = BorderStroke(1.dp, ElectricLime),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_pick_product_image")
                ) {
                    Icon(Icons.Outlined.AddPhotoAlternate, contentDescription = null, tint = ElectricLime)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (pickedImageUri != null) "Photo Selected (Ready to Upload)" else "Upload Product Image (Photo Picker)",
                        color = ElectricLime,
                        fontWeight = FontWeight.Bold
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = isOffer, onCheckedChange = { isOffer = it }, colors = CheckboxDefaults.colors(checkedColor = ElectricLime, checkmarkColor = InkBlack))
                        Text("Offer", style = MaterialTheme.typography.labelSmall, color = PureWhite)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = isTrending, onCheckedChange = { isTrending = it }, colors = CheckboxDefaults.colors(checkedColor = ElectricLime, checkmarkColor = InkBlack))
                        Text("Trending", style = MaterialTheme.typography.labelSmall, color = PureWhite)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Switch(checked = isNew, onCheckedChange = { isNew = it }, colors = SwitchDefaults.colors(checkedThumbColor = InkBlack, checkedTrackColor = ElectricLime))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("New", style = MaterialTheme.typography.labelSmall, color = PureWhite)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val price = priceText.toIntOrNull() ?: 0
                    val mrp = (mrpText.toIntOrNull() ?: price).coerceAtLeast(price)
                    val stock = (stockText.toIntOrNull() ?: 0).coerceAtLeast(0)
                    onSave(
                        AdminProductUpsertRequest(
                            name = name.trim(),
                            brand = brand.trim().ifBlank { "Muscle Tonik" },
                            category = category.trim().ifBlank { "WHEY_PROTEIN" },
                            priceInr = price,
                            mrpInr = mrp,
                            stockQuantity = stock,
                            weightLabel = weight.trim(),
                            description = description.trim(),
                            isLaunchingOffer = isOffer,
                            isTrending = isTrending,
                            isNew = isNew,
                            imageUrl = initial?.imageUrl
                        ),
                        pickedImageUri
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = ElectricLime),
                modifier = Modifier.testTag("admin_save_product_button")
            ) {
                Text("Save & Sync", color = InkBlack, fontWeight = FontWeight.Black)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = CoolGrey) }
        }
    )
}

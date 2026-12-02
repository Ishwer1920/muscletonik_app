package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.OrderEntity
import com.example.data.TrackedOrderStatus
import com.example.data.formatInr
import com.example.ui.CartLineItem
import com.example.ui.CheckoutFormInput
import com.example.ui.MuscleTonikUiState
import com.example.ui.components.ProductRemoteOrLocalImage
import com.example.ui.theme.CoolGrey
import com.example.ui.theme.DarkGraphite
import com.example.ui.theme.DeepCharcoal
import com.example.ui.theme.DiscountOrange
import com.example.ui.theme.ElectricLime
import com.example.ui.theme.ElectricLimeContainer
import com.example.ui.theme.ElevatedGraphite
import com.example.ui.theme.FreshGreen
import com.example.ui.theme.GraphiteBorder
import com.example.ui.theme.InkBlack
import com.example.ui.theme.MutedGrey
import com.example.ui.theme.PureWhite
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun OrdersCartScreen(
    uiState: MuscleTonikUiState,
    onUpdateQuantity: (String, Int) -> Unit,
    onRemoveItem: (String) -> Unit,
    onValidateCoupon: (String) -> Unit,
    onClearCoupon: () -> Unit,
    onUpdatePincode: (String) -> Unit,
    onSelectPayment: (String) -> Unit,
    onSetCheckoutStep: (Boolean) -> Unit,
    onOpenAuth: () -> Unit,
    onPlaceOrder: (CheckoutFormInput) -> Unit,
    onTrackOrder: (String) -> Unit,
    onExploreCatalog: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedSegment by remember { mutableIntStateOf(0) }
    var promoInput by remember { mutableStateOf(uiState.couponState.code ?: "") }
    var trackOrderInput by remember { mutableStateOf("") }

    // Checkout form fields prefilled from saved profile
    var customerName by remember(uiState.memberProfile.fullName) { mutableStateOf(uiState.memberProfile.fullName) }
    var customerPhone by remember(uiState.memberProfile.phone) { mutableStateOf(uiState.memberProfile.phone) }
    var customerEmail by remember(uiState.memberProfile.email) { mutableStateOf(uiState.memberProfile.email) }
    var shippingAddress by remember(uiState.memberProfile.addressLine) { mutableStateOf(uiState.memberProfile.addressLine) }
    var shippingCity by remember(uiState.memberProfile.city) { mutableStateOf(uiState.memberProfile.city) }
    var shippingState by remember(uiState.memberProfile.state) { mutableStateOf(uiState.memberProfile.state) }
    var pincodeInput by remember(uiState.memberProfile.pincode) { mutableStateOf(uiState.memberProfile.pincode) }

    LaunchedEffect(uiState.openCheckoutStep) {
        if (uiState.openCheckoutStep) selectedSegment = 0
    }

    val darkFieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = ElectricLime,
        unfocusedBorderColor = GraphiteBorder,
        focusedTextColor = PureWhite,
        unfocusedTextColor = PureWhite,
        focusedLabelColor = ElectricLime,
        unfocusedLabelColor = CoolGrey,
        focusedContainerColor = DeepCharcoal,
        unfocusedContainerColor = DeepCharcoal
    )

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(DeepCharcoal)
            .testTag("orders_cart_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = if (uiState.openCheckoutStep && selectedSegment == 0) "SECURE CHECKOUT" else "CART & ORDERS",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Black),
                        color = PureWhite
                    )
                    Text(
                        text = "Server-authoritative totals • Real-time tracking",
                        style = MaterialTheme.typography.bodySmall,
                        color = CoolGrey
                    )
                }
                if (uiState.openCheckoutStep && selectedSegment == 0) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = DarkGraphite,
                        border = BorderStroke(1.dp, GraphiteBorder),
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onSetCheckoutStep(false) }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                contentDescription = "Back to Cart",
                                tint = ElectricLime,
                                modifier = Modifier.size(16.dp)
                            )
                            Text("Cart", style = MaterialTheme.typography.labelMedium, color = PureWhite)
                        }
                    }
                }
            }
        }

        // Segmented Toggle
        item {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = DarkGraphite,
                border = BorderStroke(1.dp, GraphiteBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CartSegmentButton(
                        label = "Cart (${uiState.cartItemCount})",
                        selected = selectedSegment == 0,
                        onClick = { selectedSegment = 0 },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("segment_bag")
                    )
                    CartSegmentButton(
                        label = "Orders & Track (${uiState.orders.size})",
                        selected = selectedSegment == 1,
                        onClick = { selectedSegment = 1 },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("segment_orders")
                    )
                }
            }
        }

        if (selectedSegment == 0) {
            if (uiState.cartLines.isEmpty()) {
                item { EmptyCartState(onExploreCatalog = onExploreCatalog) }
            } else if (!uiState.openCheckoutStep) {
                // STEP 1: SHOPPING CART
                items(uiState.cartLines, key = { it.entity.key }) { line ->
                    CartItemRowCard(
                        line = line,
                        onDecrement = { onUpdateQuantity(line.entity.key, line.entity.quantity - 1) },
                        onIncrement = { onUpdateQuantity(line.entity.key, line.entity.quantity + 1) },
                        onRemove = { onRemoveItem(line.entity.key) }
                    )
                }

                // Server-Validated Coupon Card (TONIK10)
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = DarkGraphite,
                        border = BorderStroke(1.dp, GraphiteBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "COUPON CODE",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black),
                                color = ElectricLime
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = promoInput,
                                    onValueChange = { promoInput = it.uppercase() },
                                    placeholder = {
                                        Text(
                                            text = stringResource(R.string.bag_promo_hint),
                                            color = MutedGrey
                                        )
                                    },
                                    singleLine = true,
                                    colors = darkFieldColors,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("promo_code_input")
                                )
                                Button(
                                    onClick = { onValidateCoupon(promoInput) },
                                    enabled = !uiState.couponState.isValidating,
                                    colors = ButtonDefaults.buttonColors(containerColor = ElevatedGraphite),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .height(52.dp)
                                        .testTag("promo_apply_button")
                                ) {
                                    if (uiState.couponState.isValidating) {
                                        CircularProgressIndicator(
                                            color = ElectricLime,
                                            strokeWidth = 2.dp,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    } else {
                                        Text(
                                            stringResource(R.string.bag_apply),
                                            color = ElectricLime,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                            uiState.couponState.message?.let { msg ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = msg,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (uiState.couponState.isServerVerified) FreshGreen else DiscountOrange,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (uiState.couponState.isServerVerified) {
                                        Text(
                                            text = "Remove",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = CoolGrey,
                                            modifier = Modifier.clickable {
                                                promoInput = ""
                                                onClearCoupon()
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Price Breakdown & Proceed to Checkout
                item {
                    PriceBreakdownCard(
                        uiState = uiState,
                        primaryCtaLabel = "Proceed to Checkout • ${formatInr(uiState.cartGrandTotalInr)}",
                        isLoading = false,
                        onPrimaryClick = { onSetCheckoutStep(true) },
                        secondaryCtaLabel = "Continue Shopping",
                        onSecondaryClick = onExploreCatalog
                    )
                }
            } else {
                // STEP 2: FULL CHECKOUT FLOW
                if (!uiState.memberProfile.isSignedIn) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = ElectricLimeContainer,
                            border = BorderStroke(1.dp, ElectricLime.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Checkout as Guest or Sign In",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = PureWhite
                                    )
                                    Text(
                                        text = "Sign in to sync orders with your muscletonik.com account.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = CoolGrey
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Button(
                                    onClick = onOpenAuth,
                                    colors = ButtonDefaults.buttonColors(containerColor = ElectricLime),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text("Sign In", color = InkBlack, fontWeight = FontWeight.Black)
                                }
                            }
                        }
                    }
                }

                // Customer & Shipping Form
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = DarkGraphite,
                        border = BorderStroke(1.dp, GraphiteBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.LocationOn,
                                    contentDescription = null,
                                    tint = ElectricLime,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "SHIPPING DETAILS",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
                                    color = PureWhite
                                )
                            }

                            OutlinedTextField(
                                value = customerName,
                                onValueChange = { customerName = it },
                                label = { Text("Full Name") },
                                singleLine = true,
                                colors = darkFieldColors,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = customerPhone,
                                onValueChange = { customerPhone = it.filter { c -> c.isDigit() || c == '+' || c == ' ' }.take(15) },
                                label = { Text("Mobile Number") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                colors = darkFieldColors,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = customerEmail,
                                onValueChange = { customerEmail = it },
                                label = { Text("Email Address") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                colors = darkFieldColors,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = shippingAddress,
                                onValueChange = { shippingAddress = it },
                                label = { Text("Street Address / House No.") },
                                singleLine = true,
                                colors = darkFieldColors,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = shippingCity,
                                    onValueChange = { shippingCity = it },
                                    label = { Text("City") },
                                    singleLine = true,
                                    colors = darkFieldColors,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = shippingState,
                                    onValueChange = { shippingState = it },
                                    label = { Text("State") },
                                    singleLine = true,
                                    colors = darkFieldColors,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = pincodeInput,
                                    onValueChange = { next ->
                                        val digits = next.filter { it.isDigit() }.take(6)
                                        pincodeInput = digits
                                        if (digits.length == 6) onUpdatePincode(digits)
                                    },
                                    label = { Text("6-Digit PIN Code") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    colors = darkFieldColors,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("checkout_pincode_input")
                                )
                                Button(
                                    onClick = { onUpdatePincode(pincodeInput) },
                                    colors = ButtonDefaults.buttonColors(containerColor = ElevatedGraphite),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.height(52.dp)
                                ) {
                                    Text("Check", color = ElectricLime, fontWeight = FontWeight.Bold)
                                }
                            }
                            val pinStatus = uiState.pincodeCheck
                            Text(
                                text = pinStatus.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (!pinStatus.isValid) DiscountOrange else if (pinStatus.isPunjabCodEligible) FreshGreen else CoolGrey
                            )
                        }
                    }
                }

                // Payment Methods
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = DarkGraphite,
                        border = BorderStroke(1.dp, GraphiteBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "PAYMENT METHOD",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
                                color = PureWhite
                            )
                            val methods = listOf(
                                "UPI (GPay / PhonePe)" to "Instant Razorpay UPI",
                                "Credit / Debit Card" to "Visa, Mastercard, RuPay",
                                "Net Banking" to "All major Indian banks",
                                "Cash on Delivery" to if (uiState.pincodeCheck.isPunjabCodEligible) {
                                    "Preliminary Punjab PIN match (backend confirms)"
                                } else {
                                    "Punjab PINs only (140xxx–160xxx)"
                                }
                            )
                            methods.forEach { (method, subtitle) ->
                                val isCod = method == "Cash on Delivery"
                                val enabled = !isCod || uiState.pincodeCheck.isPunjabCodEligible
                                val selected = uiState.selectedPaymentMethod == method
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selected) ElectricLimeContainer else DeepCharcoal,
                                    border = BorderStroke(
                                        1.dp,
                                        if (selected) ElectricLime else GraphiteBorder
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { onSelectPayment(method) }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = method,
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                color = if (selected) ElectricLime else if (enabled) PureWhite else MutedGrey
                                            )
                                            Text(
                                                text = subtitle,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = if (isCod && enabled) FreshGreen else CoolGrey
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .size(18.dp)
                                                .clip(CircleShape)
                                                .background(if (selected) ElectricLime else GraphiteBorder)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Final Order Summary & Confirm Button
                item {
                    PriceBreakdownCard(
                        uiState = uiState,
                        primaryCtaLabel = "${stringResource(R.string.bag_place_order)} • ${formatInr(uiState.cartGrandTotalInr)}",
                        isLoading = uiState.isPlacingOrder,
                        onPrimaryClick = {
                            onPlaceOrder(
                                CheckoutFormInput(
                                    fullName = customerName,
                                    phone = customerPhone,
                                    email = customerEmail,
                                    addressLine = shippingAddress,
                                    city = shippingCity,
                                    state = shippingState,
                                    pincode = pincodeInput
                                )
                            )
                        }
                    )
                }
            }
        } else {
            // SEGMENT 1: 4-STAGE ORDER TRACKING & ORDER HISTORY
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = DarkGraphite,
                    border = BorderStroke(1.dp, GraphiteBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "TRACK YOUR ORDER",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                            color = PureWhite
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = trackOrderInput,
                                onValueChange = { trackOrderInput = it },
                                placeholder = { Text("Order ID (e.g. MT-123456)", color = MutedGrey) },
                                singleLine = true,
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Outlined.Search,
                                        contentDescription = null,
                                        tint = ElectricLime
                                    )
                                },
                                colors = darkFieldColors,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("track_order_input")
                            )
                            Button(
                                onClick = { onTrackOrder(trackOrderInput) },
                                enabled = !uiState.isTrackingLoading,
                                colors = ButtonDefaults.buttonColors(containerColor = ElectricLime),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .height(52.dp)
                                    .testTag("track_order_button")
                            ) {
                                if (uiState.isTrackingLoading) {
                                    CircularProgressIndicator(
                                        color = InkBlack,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(18.dp)
                                    )
                                } else {
                                    Text("Track", color = InkBlack, fontWeight = FontWeight.Black)
                                }
                            }
                        }

                        AnimatedVisibility(visible = uiState.trackedOrder != null) {
                            uiState.trackedOrder?.let { tracked ->
                                FourStageOrderTimelineCard(tracked = tracked)
                            }
                        }
                    }
                }
            }

            if (uiState.orders.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = DarkGraphite,
                        border = BorderStroke(1.dp, GraphiteBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.LocalShipping,
                                contentDescription = null,
                                tint = ElectricLime,
                                modifier = Modifier.size(38.dp)
                            )
                            Text(
                                text = "No orders placed yet",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = PureWhite
                            )
                            Text(
                                text = "Confirmed orders from the app or muscletonik.com appear here with live four-stage tracking.",
                                style = MaterialTheme.typography.bodySmall,
                                color = CoolGrey,
                                textAlign = TextAlign.Center
                            )
                            Button(
                                onClick = onExploreCatalog,
                                colors = ButtonDefaults.buttonColors(containerColor = ElectricLime),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Continue Shopping", color = InkBlack, fontWeight = FontWeight.Black)
                            }
                        }
                    }
                }
            } else {
                items(uiState.orders, key = { it.id }) { order ->
                    OrderHistoryRowCard(
                        order = order,
                        onTrackClick = {
                            trackOrderInput = order.orderNumber
                            onTrackOrder(order.orderNumber)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun PriceBreakdownCard(
    uiState: MuscleTonikUiState,
    primaryCtaLabel: String,
    isLoading: Boolean,
    onPrimaryClick: () -> Unit,
    secondaryCtaLabel: String? = null,
    onSecondaryClick: (() -> Unit)? = null
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = DarkGraphite,
        border = BorderStroke(1.dp, GraphiteBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "ORDER SUMMARY",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                color = PureWhite
            )
            SummaryRow("Items Subtotal", formatInr(uiState.cartSubtotalInr))
            if (uiState.promoDiscountInr > 0) {
                SummaryRow(
                    label = "Verified Coupon (${uiState.couponState.code})",
                    value = "-${formatInr(uiState.promoDiscountInr)}",
                    highlightColor = FreshGreen
                )
            }
            SummaryRow(
                label = "Shipping Charges",
                value = if (uiState.deliveryFeeInr == 0) "FREE" else formatInr(uiState.deliveryFeeInr),
                highlightColor = if (uiState.deliveryFeeInr == 0) FreshGreen else PureWhite
            )
            HorizontalDivider(color = GraphiteBorder)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Total Payable",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = PureWhite
                    )
                    if (uiState.totalSavingsInr > 0) {
                        Text(
                            text = "You save ${formatInr(uiState.totalSavingsInr)} on MRP",
                            style = MaterialTheme.typography.bodySmall,
                            color = FreshGreen
                        )
                    }
                }
                Text(
                    text = formatInr(uiState.cartGrandTotalInr),
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Black),
                    color = ElectricLime
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Lock,
                    contentDescription = null,
                    tint = CoolGrey,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "Final payable totals & delivery eligibility are confirmed by muscletonik.com",
                    style = MaterialTheme.typography.labelSmall,
                    color = CoolGrey
                )
            }

            Spacer(modifier = Modifier.height(2.dp))

            Button(
                onClick = onPrimaryClick,
                enabled = !isLoading,
                colors = ButtonDefaults.buttonColors(containerColor = ElectricLime),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("place_order_button")
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        color = InkBlack,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(20.dp)
                    )
                } else {
                    Text(
                        text = primaryCtaLabel,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
                        color = InkBlack
                    )
                }
            }

            if (secondaryCtaLabel != null && onSecondaryClick != null) {
                OutlinedButton(
                    onClick = onSecondaryClick,
                    border = BorderStroke(1.dp, GraphiteBorder),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                ) {
                    Text(secondaryCtaLabel, color = PureWhite, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun FourStageOrderTimelineCard(tracked: TrackedOrderStatus) {
    val steps = listOf("Order Placed", "Processing", "Shipped", "Delivered")
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = DeepCharcoal,
        border = BorderStroke(1.dp, ElectricLime.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = tracked.orderNumber,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                    color = PureWhite
                )
                if (tracked.estimatedDelivery.isNotBlank()) {
                    Text(
                        text = tracked.estimatedDelivery,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = ElectricLime
                    )
                }
            }

            Text(
                text = tracked.statusLabel,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = FreshGreen
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                steps.forEachIndexed { idx, label ->
                    val done = idx <= tracked.currentStep
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(if (done) ElectricLime else ElevatedGraphite),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${idx + 1}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                                color = if (done) InkBlack else MutedGrey
                            )
                        }
                        Spacer(modifier = Modifier.height(5.dp))
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (done) PureWhite else MutedGrey,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            if (tracked.courierName.isNotBlank() || tracked.trackingNumber.isNotBlank()) {
                Text(
                    text = listOfNotNull(
                        tracked.courierName.takeIf { it.isNotBlank() }?.let { "Courier: $it" },
                        tracked.trackingNumber.takeIf { it.isNotBlank() }?.let { "AWB: $it" }
                    ).joinToString(" • "),
                    style = MaterialTheme.typography.bodySmall,
                    color = PureWhite
                )
            }

            Text(
                text = listOfNotNull(
                    tracked.detailNote.takeIf { it.isNotBlank() },
                    tracked.updatedAtLabel.takeIf { it.isNotBlank() }?.let { "Updated: $it" },
                    tracked.sourceLabel.takeIf { it.isNotBlank() }
                ).joinToString(" • "),
                style = MaterialTheme.typography.bodySmall,
                color = CoolGrey
            )
        }
    }
}

@Composable
private fun CartSegmentButton(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (selected) ElectricLime else Color.Transparent,
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black),
            color = if (selected) InkBlack else CoolGrey,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(vertical = 11.dp)
        )
    }
}

@Composable
private fun CartItemRowCard(
    line: CartLineItem,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    onRemove: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = DarkGraphite,
        border = BorderStroke(1.dp, GraphiteBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ProductRemoteOrLocalImage(
                imageUrl = line.product.imageUrl,
                fallbackResId = line.product.imageResId,
                contentDescription = line.product.name,
                modifier = Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(ElevatedGraphite)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = line.product.name,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = PureWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${line.entity.flavor} • ${line.product.weightLabel}",
                    style = MaterialTheme.typography.bodySmall,
                    color = CoolGrey,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = formatInr(line.lineTotalInr),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                    color = ElectricLime
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onRemove),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = "Remove item",
                        tint = CoolGrey,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = DeepCharcoal,
                    border = BorderStroke(1.dp, GraphiteBorder)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clickable(onClick = onDecrement),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Remove,
                                contentDescription = stringResource(R.string.cd_remove_quantity),
                                tint = PureWhite,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Text(
                            text = "${line.entity.quantity}",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = PureWhite,
                            modifier = Modifier.padding(horizontal = 6.dp)
                        )
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clickable(onClick = onIncrement),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Add,
                                contentDescription = stringResource(R.string.cd_add_quantity),
                                tint = ElectricLime,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyCartState(onExploreCatalog: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = DarkGraphite,
        border = BorderStroke(1.dp, GraphiteBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(ElectricLimeContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.ShoppingCart,
                    contentDescription = null,
                    tint = ElectricLime,
                    modifier = Modifier.size(30.dp)
                )
            }
            Text(
                text = stringResource(R.string.bag_empty_title),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = PureWhite,
                textAlign = TextAlign.Center
            )
            Text(
                text = stringResource(R.string.bag_empty_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = CoolGrey,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            Button(
                onClick = onExploreCatalog,
                colors = ButtonDefaults.buttonColors(containerColor = ElectricLime),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.testTag("empty_bag_browse_button")
            ) {
                Text(stringResource(R.string.bag_explore_cta), color = InkBlack, fontWeight = FontWeight.Black)
            }
        }
    }
}

@Composable
private fun OrderHistoryRowCard(
    order: OrderEntity,
    onTrackClick: () -> Unit
) {
    val dateLabel = remember(order.createdAt) {
        SimpleDateFormat("dd MMM yyyy • hh:mm a", Locale.US).format(Date(order.createdAt))
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = DarkGraphite,
        border = BorderStroke(1.dp, GraphiteBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onTrackClick)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = order.orderNumber,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
                    color = PureWhite
                )
                Text(
                    text = formatInr(order.totalInr),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
                    color = ElectricLime
                )
            }
            Text(
                text = order.itemsSummary,
                style = MaterialTheme.typography.bodySmall,
                color = PureWhite.copy(alpha = 0.9f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CheckCircle,
                        contentDescription = null,
                        tint = FreshGreen,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = order.status,
                        style = MaterialTheme.typography.labelMedium,
                        color = FreshGreen
                    )
                }
                Text(
                    text = "Track >",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = ElectricLime
                )
            }
            Text(
                text = "${order.paymentMethod} • ${order.deliveryCity} • $dateLabel",
                style = MaterialTheme.typography.bodySmall,
                color = MutedGrey
            )
        }
    }
}

@Composable
private fun SummaryRow(
    label: String,
    value: String,
    highlightColor: Color = PureWhite
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium, color = CoolGrey)
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
            color = highlightColor
        )
    }
}

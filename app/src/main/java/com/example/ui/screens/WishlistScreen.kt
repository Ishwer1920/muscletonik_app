package com.example.ui.screens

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.Product
import com.example.data.formatInr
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

@Composable
fun WishlistScreen(
    uiState: MuscleTonikUiState,
    onOpenProduct: (String) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onMoveToCart: (Product) -> Unit,
    onExploreOffers: () -> Unit,
    modifier: Modifier = Modifier
) {
    val wishlistProducts = uiState.allProducts.filter { it.id in uiState.favoriteIds }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(DeepCharcoal)
            .testTag("wishlist_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "MY WISHLIST",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Black),
                    color = PureWhite
                )
                Text(
                    text = "${wishlistProducts.size} saved products • Track availability & price drops",
                    style = MaterialTheme.typography.bodySmall,
                    color = CoolGrey
                )
            }
        }

        if (wishlistProducts.isEmpty()) {
            item {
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
                                imageVector = Icons.Outlined.FavoriteBorder,
                                contentDescription = null,
                                tint = ElectricLime,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                        Text(
                            text = "Your wishlist is empty",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = PureWhite
                        )
                        Text(
                            text = "Save supplements you want to track for pricing, restocks, and quick Move to Cart.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = CoolGrey,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Button(
                            onClick = onExploreOffers,
                            colors = ButtonDefaults.buttonColors(containerColor = ElectricLime),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Explore Supplements", color = InkBlack, fontWeight = FontWeight.Black)
                        }
                    }
                }
            }
        } else {
            items(wishlistProducts, key = { it.id }) { product ->
                WishlistProductRowCard(
                    product = product,
                    onOpen = { onOpenProduct(product.id) },
                    onMoveToCart = { onMoveToCart(product) },
                    onRemove = { onToggleFavorite(product.id) }
                )
            }
        }
    }
}

@Composable
private fun WishlistProductRowCard(
    product: Product,
    onOpen: () -> Unit,
    onMoveToCart: () -> Unit,
    onRemove: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = DarkGraphite,
        border = BorderStroke(1.dp, GraphiteBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onOpen)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(88.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(ElevatedGraphite)
            ) {
                ProductRemoteOrLocalImage(
                    imageUrl = product.imageUrl,
                    fallbackResId = product.imageResId,
                    contentDescription = product.name,
                    modifier = Modifier.fillMaxSize()
                )
                if (product.discountPercent > 0) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = DiscountOrange,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(5.dp)
                    ) {
                        Text(
                            text = "${product.discountPercent}% OFF",
                            color = PureWhite,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Black,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = product.brand.uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = CoolGrey
                    )
                    Text(
                        text = if (product.inStock) "In Stock" else "Out of Stock",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (product.inStock) FreshGreen else DiscountOrange
                    )
                }

                Text(
                    text = product.name,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = PureWhite,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = formatInr(product.priceInr),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                        color = ElectricLime
                    )
                    if (product.mrpInr > product.priceInr) {
                        Text(
                            text = formatInr(product.mrpInr),
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedGrey,
                            textDecoration = TextDecoration.LineThrough
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = onMoveToCart,
                        enabled = product.inStock,
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricLime),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(38.dp)
                    ) {
                        Text("Move to Cart", color = InkBlack, fontWeight = FontWeight.Black, fontSize = 12.sp)
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = ElevatedGraphite,
                        border = BorderStroke(1.dp, GraphiteBorder),
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onRemove)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = "Remove from wishlist",
                                tint = CoolGrey,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

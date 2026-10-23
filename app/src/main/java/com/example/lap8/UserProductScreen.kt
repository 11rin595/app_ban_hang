package com.example.lap8

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
import coil.compose.AsyncImage

// Model cho mục trong giỏ hàng
data class CartItem(
    val product: Product,
    var quantity: Int
)

@Composable
fun UserProductScreen(navController: NavController, viewModel: ProductViewModel = viewModel()) {
    val products by viewModel.products.collectAsState()
    val context = LocalContext.current

    // State cho tìm kiếm và bộ lọc danh mục
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("Tất cả") }

    // State cho giỏ hàng
    val cartItems = remember { mutableStateListOf<CartItem>() }
    var showCartDialog by remember { mutableStateOf(false) }

    // State cho Dialog chọn số lượng khi click "Chọn mua"
    var selectedProductForDialog by remember { mutableStateOf<Product?>(null) }
    var dialogQuantity by remember { mutableIntStateOf(1) }

    // Tính toán tổng số lượng sản phẩm và tổng tiền trong giỏ hàng
    val totalQuantity = cartItems.sumOf { it.quantity }
    val totalPrice = cartItems.sumOf { it.product.price * it.quantity }

    // Danh sách các loại sản phẩm lấy động từ danh sách dữ liệu
    val categories = remember(products) {
        listOf("Tất cả") + products.map { it.category }.filter { it.isNotBlank() }.distinct()
    }

    // Lọc danh sách sản phẩm theo kết quả tìm kiếm và danh mục đang chọn
    val filteredProducts = remember(products, searchQuery, selectedCategory) {
        products.filter { product ->
            val matchesSearch = searchQuery.isEmpty() ||
                    product.name.contains(searchQuery, ignoreCase = true) ||
                    product.category.contains(searchQuery, ignoreCase = true)
            val matchesCategory = selectedCategory == "Tất cả" ||
                    product.category.equals(selectedCategory, ignoreCase = true)
            matchesSearch && matchesCategory
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Top Bar kèm Nút Giỏ Hàng & Badge
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 40.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { navController.popBackStack() }) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Text(
                text = "Danh sách sản phẩm",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = 4.dp)
            )

            Spacer(modifier = Modifier.weight(1f))

            // Icon Giỏ Hàng có hiển thị badge tổng số lượng
            BadgedBox(
                badge = {
                    if (totalQuantity > 0) {
                        Badge(
                            containerColor = Color(0xFFD32F2F),
                            contentColor = Color.White
                        ) {
                            Text(text = if (totalQuantity > 99) "99+" else totalQuantity.toString())
                        }
                    }
                }
            ) {
                IconButton(onClick = { showCartDialog = true }) {
                    Icon(
                        Icons.Default.ShoppingCart,
                        contentDescription = "Giỏ hàng",
                        tint = Color(0xFF2196F3)
                    )
                }
            }
        }

        // 1. Thanh tìm kiếm (Search Bar)
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Tìm kiếm sản phẩm hoặc loại...") },
            leadingIcon = {
                Icon(Icons.Default.Search, contentDescription = "Tìm kiếm", tint = Color.Gray)
            },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(Icons.Default.Clear, contentDescription = "Xóa nội dung tìm kiếm")
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp)
        )

        // 2. Bộ lọc loại sản phẩm (Category Filter - Row cuộn ngang)
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items(categories) { category ->
                val isSelected = category == selectedCategory
                FilterChip(
                    selected = isSelected,
                    onClick = { selectedCategory = category },
                    label = { Text(category) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Color(0xFF2196F3),
                        selectedLabelColor = Color.White
                    )
                )
            }
        }

        // Danh sách sản phẩm
        if (filteredProducts.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (products.isEmpty()) "Chưa có sản phẩm nào" else "Không tìm thấy sản phẩm phù hợp",
                    fontSize = 16.sp,
                    color = Color.Gray
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                items(filteredProducts) { product ->
                    UserProductItem(
                        product = product,
                        onBuyClick = {
                            selectedProductForDialog = product
                            dialogQuantity = 1
                        }
                    )
                }
            }
        }
    }

    // 1. AlertDialog Chọn số lượng khi bấm "Chọn mua"
    selectedProductForDialog?.let { product ->
        AlertDialog(
            onDismissRequest = { selectedProductForDialog = null },
            title = {
                Text(
                    text = "Chọn số lượng",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
            },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = product.name,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 16.sp,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                    Text(
                        text = "Đơn giá: ${product.price.toLong()} VNĐ",
                        color = Color(0xFFD32F2F),
                        fontSize = 14.sp,
                        modifier = Modifier.padding(bottom = 16.dp)
                    )

                    // Nút tăng/giảm số lượng (+ -)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        OutlinedIconButton(
                            onClick = { if (dialogQuantity > 1) dialogQuantity-- },
                            enabled = dialogQuantity > 1,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(Icons.Default.Remove, contentDescription = "Giảm")
                        }

                        Text(
                            text = dialogQuantity.toString(),
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 20.dp)
                        )

                        OutlinedIconButton(
                            onClick = { dialogQuantity++ },
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "Tăng")
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val existingIndex = cartItems.indexOfFirst { it.product.id == product.id }
                        if (existingIndex >= 0) {
                            val currentItem = cartItems[existingIndex]
                            cartItems[existingIndex] = currentItem.copy(quantity = currentItem.quantity + dialogQuantity)
                        } else {
                            cartItems.add(CartItem(product = product, quantity = dialogQuantity))
                        }
                        Toast.makeText(context, "Đã thêm $dialogQuantity ${product.name} vào giỏ hàng", Toast.LENGTH_SHORT).show()
                        selectedProductForDialog = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50))
                ) {
                    Text("Thêm vào giỏ", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { selectedProductForDialog = null }) {
                    Text("Hủy")
                }
            }
        )
    }

    // 2 & 3 & 4. Dialog / Màn hình Giỏ hàng & Thanh toán
    if (showCartDialog) {
        Dialog(onDismissRequest = { showCartDialog = false }) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .wrapContentHeight(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 8.dp
            ) {
                Column(
                    modifier = Modifier
                        .padding(20.dp)
                        .fillMaxWidth()
                ) {
                    // Tiêu đề Giỏ hàng
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "🛒 Giỏ hàng của bạn",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold
                        )
                        IconButton(onClick = { showCartDialog = false }) {
                            Icon(Icons.Default.Clear, contentDescription = "Đóng")
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

                    if (cartItems.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(150.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(text = "Giỏ hàng đang trống", color = Color.Gray, fontSize = 16.sp)
                        }
                    } else {
                        // Danh sách món trong giỏ hàng
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 280.dp)
                        ) {
                            items(cartItems, key = { it.product.id }) { item ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    AsyncImage(
                                        model = item.product.imageUrl.takeIf { it.isNotEmpty() } ?: "https://via.placeholder.com/150",
                                        contentDescription = item.product.name,
                                        modifier = Modifier
                                            .size(50.dp)
                                            .clip(RoundedCornerShape(6.dp)),
                                        contentScale = ContentScale.Crop
                                    )

                                    Spacer(modifier = Modifier.width(10.dp))

                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = item.product.name,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp
                                        )
                                        Text(
                                            text = "${(item.product.price * item.quantity).toLong()} VNĐ",
                                            color = Color(0xFFD32F2F),
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }

                                    // Nút điều chỉnh số lượng trong giỏ hàng
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(
                                            onClick = {
                                                val index = cartItems.indexOf(item)
                                                if (index >= 0) {
                                                    if (item.quantity > 1) {
                                                        cartItems[index] = item.copy(quantity = item.quantity - 1)
                                                    } else {
                                                        cartItems.removeAt(index)
                                                    }
                                                }
                                            },
                                            modifier = Modifier.size(28.dp)
                                        ) {
                                            Icon(Icons.Default.Remove, contentDescription = "Giảm", modifier = Modifier.size(16.dp))
                                        }

                                        Text(
                                            text = item.quantity.toString(),
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            modifier = Modifier.padding(horizontal = 6.dp)
                                        )

                                        IconButton(
                                            onClick = {
                                                val index = cartItems.indexOf(item)
                                                if (index >= 0) {
                                                    cartItems[index] = item.copy(quantity = item.quantity + 1)
                                                }
                                            },
                                            modifier = Modifier.size(28.dp)
                                        ) {
                                            Icon(Icons.Default.Add, contentDescription = "Tăng", modifier = Modifier.size(16.dp))
                                        }

                                        IconButton(
                                            onClick = { cartItems.remove(item) },
                                            modifier = Modifier.size(28.dp)
                                        ) {
                                            Icon(
                                                Icons.Default.Delete,
                                                contentDescription = "Xóa",
                                                tint = Color.Red,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                                HorizontalDivider(color = Color(0xFFEEEEEE))
                            }
                        }

                        HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

                        // 3. Hiển thị Tổng số lượng & Tổng tiền
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(text = "Tổng số lượng:", fontSize = 14.sp, color = Color.Gray)
                                Text(
                                    text = "$totalQuantity sản phẩm",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(text = "Tổng thanh toán:", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                Text(
                                    text = "${totalPrice.toLong()} VNĐ",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFD32F2F)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // 4. Nút Xác nhận Thanh toán
                        Button(
                            onClick = {
                                Toast.makeText(
                                    context,
                                    "Thanh toán thành công! Tổng tiền: ${totalPrice.toLong()} VNĐ. Cảm ơn bạn đã mua hàng!",
                                    Toast.LENGTH_LONG
                                ).show()
                                cartItems.clear()
                                showCartDialog = false
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Text(
                                text = "THANH TOÁN (${totalPrice.toLong()} VNĐ)",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun UserProductItem(product: Product, onBuyClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AsyncImage(
                model = product.imageUrl.takeIf { it.isNotEmpty() } ?: "https://via.placeholder.com/150",
                contentDescription = "Hình sản phẩm",
                modifier = Modifier
                    .size(70.dp)
                    .clip(RoundedCornerShape(8.dp)),
                contentScale = ContentScale.Crop
            )

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(text = product.name, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${product.price.toLong()} VNĐ",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFFD32F2F)
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Loại: ${product.category}",
                    fontSize = 12.sp,
                    color = Color.Gray
                )
            }

            // Nút "Chọn mua"
            Button(
                onClick = onBuyClick,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50)),
                shape = RoundedCornerShape(8.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.ShoppingCart,
                        contentDescription = "Chọn mua",
                        modifier = Modifier.size(16.dp),
                        tint = Color.White
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(text = "Chọn mua", fontSize = 13.sp, color = Color.White)
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun UserProductScreenPreview() {
    UserProductScreen(navController = rememberNavController())
}

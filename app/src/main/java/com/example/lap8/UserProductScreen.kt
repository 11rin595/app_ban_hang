package com.example.lap8

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingBag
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
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
import coil.compose.AsyncImage
import com.google.firebase.firestore.FirebaseFirestore

@Composable
fun UserProductScreen(navController: NavController) {
    val context = LocalContext.current
    val db = remember { FirebaseFirestore.getInstance() }

    val realTimeProducts = remember { mutableStateListOf<Product>() }

    // Đọc dữ liệu thời gian thực (addSnapshotListener) từ collection "products" trên Cloud Firestore
    DisposableEffect(Unit) {
        val listener = db.collection("products").addSnapshotListener { snapshot, _ ->
            if (snapshot != null) {
                realTimeProducts.clear()
                for (doc in snapshot.documents) {
                    val p = doc.toObject(Product::class.java)
                    if (p != null) {
                        p.id = doc.id
                        p.name = p.name.trim()
                        p.category = p.category.trim()
                        p.description = p.description.trim()
                        realTimeProducts.add(p)
                    }
                }
            }
        }
        onDispose { listener.remove() }
    }

    // State cho tìm kiếm và bộ lọc danh mục
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("Tất cả") }

    // State cho Chi tiết sản phẩm khi click vào Card
    var selectedProductForDetail by remember { mutableStateOf<Product?>(null) }

    // State cho Dialog chọn số lượng và size khi click "Chọn mua"
    var selectedProductForDialog by remember { mutableStateOf<Product?>(null) }
    var dialogQuantity by remember { mutableIntStateOf(1) }
    val sizes = listOf("S", "M", "L", "XL")
    var selectedSize by remember { mutableStateOf("M") }

    // Tính toán tổng số lượng trong CartManager
    val totalQuantity = CartManager.totalQuantity()

    // Danh sách các loại sản phẩm lấy động từ dữ liệu thật
    val categories = remember(realTimeProducts.toList()) {
        listOf("Tất cả") + realTimeProducts.map { it.category.trim() }.filter { it.isNotBlank() }.distinct()
    }

    // Lọc danh sách sản phẩm theo kết quả tìm kiếm và danh mục đang chọn
    val filteredProducts = remember(realTimeProducts.toList(), searchQuery, selectedCategory) {
        realTimeProducts.filter { product ->
            val matchesSearch = searchQuery.isEmpty() ||
                    product.name.trim().contains(searchQuery.trim(), ignoreCase = true) ||
                    product.category.trim().contains(searchQuery.trim(), ignoreCase = true)
            val matchesCategory = selectedCategory == "Tất cả" ||
                    product.category.trim().equals(selectedCategory.trim(), ignoreCase = true)
            matchesSearch && matchesCategory
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Top Bar kèm Nút Đơn hàng của tôi & Nút Giỏ hàng có Badge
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
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = 4.dp)
            )

            Spacer(modifier = Modifier.weight(1f))

            // Icon Đơn hàng của tôi
            IconButton(onClick = { navController.navigate(Screen.MyOrders.rout) }) {
                Icon(
                    Icons.Default.ShoppingBag,
                    contentDescription = "Đơn hàng của tôi",
                    tint = Color(0xFF4CAF50)
                )
            }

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
                IconButton(onClick = { navController.navigate(Screen.Cart.rout) }) {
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
                    text = if (realTimeProducts.isEmpty()) "Chưa có sản phẩm nào" else "Không tìm thấy sản phẩm phù hợp",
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
                        onItemClick = {
                            selectedProductForDetail = product
                        },
                        onBuyClick = {
                            selectedSize = "M"
                            dialogQuantity = 1
                            selectedProductForDialog = product
                        }
                    )
                }
            }
        }
    }

    // 1. Hộp thoại Chi tiết sản phẩm khi nhấn vào Card
    selectedProductForDetail?.let { product ->
        AlertDialog(
            onDismissRequest = { selectedProductForDetail = null },
            title = {
                Text(text = product.name.trim(), fontWeight = FontWeight.Bold, fontSize = 18.sp)
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AsyncImage(
                        model = product.imageUrl.takeIf { it.isNotEmpty() } ?: "https://via.placeholder.com/150",
                        contentDescription = product.name,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(160.dp)
                            .clip(RoundedCornerShape(8.dp)),
                        contentScale = ContentScale.Crop
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(text = "Loại: ${product.category.trim()}", fontSize = 14.sp, color = Color.Gray)
                        Text(
                            text = "${product.price.toLong()} VNĐ",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFD32F2F)
                        )
                    }

                    HorizontalDivider()

                    Text(text = "Giới thiệu sản phẩm:", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Text(
                        text = product.description.takeIf { it.isNotBlank() } ?: "Chưa có mô tả chi tiết cho sản phẩm này.",
                        fontSize = 13.sp,
                        color = Color.DarkGray,
                        lineHeight = 18.sp
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        selectedProductForDetail = null
                        selectedSize = "M"
                        dialogQuantity = 1
                        selectedProductForDialog = product
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50)),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("Chọn mua", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { selectedProductForDetail = null }) {
                    Text("Đóng")
                }
            }
        )
    }

    // 2. AlertDialog Chọn số lượng & Size giống Shopee khi bấm "Chọn mua"
    selectedProductForDialog?.let { product ->
        AlertDialog(
            onDismissRequest = { selectedProductForDialog = null },
            title = {
                Text(
                    text = "Chọn kích thước & số lượng",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = product.name.trim(),
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 16.sp
                    )
                    Text(
                        text = "Đơn giá: ${product.price.toLong()} VNĐ",
                        color = Color(0xFFD32F2F),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )

                    HorizontalDivider()

                    // Chọn Size giống Shopee
                    Text(text = "Chọn Size:", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        sizes.forEach { size ->
                            val isSelected = (size == selectedSize)
                            OutlinedButton(
                                onClick = { selectedSize = size },
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = if (isSelected) Color(0xFF2196F3) else Color.Transparent,
                                    contentColor = if (isSelected) Color.White else Color.Black
                                ),
                                border = BorderStroke(1.dp, if (isSelected) Color(0xFF2196F3) else Color.LightGray),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(40.dp),
                                contentPadding = PaddingValues(0.dp)
                            ) {
                                Text(text = size, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                        }
                    }

                    // Chọn số lượng (+ -)
                    Text(text = "Số lượng:", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.fillMaxWidth()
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
                            modifier = Modifier.padding(horizontal = 24.dp)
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
                        CartManager.addProduct(product, dialogQuantity, selectedSize)
                        Toast.makeText(
                            context,
                            "Đã thêm $dialogQuantity ${product.name.trim()} (Size $selectedSize) vào giỏ hàng",
                            Toast.LENGTH_SHORT
                        ).show()
                        selectedProductForDialog = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50)),
                    shape = RoundedCornerShape(8.dp)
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
}

@Composable
fun UserProductItem(product: Product, onItemClick: () -> Unit, onBuyClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
            .clickable { onItemClick() },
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
                Text(text = product.name.trim(), fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${product.price.toLong()} VNĐ",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFFD32F2F)
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Loại: ${product.category.trim()}",
                    fontSize = 12.sp,
                    color = Color.Gray
                )
                if (product.description.isNotBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = product.description.trim(),
                        fontSize = 12.sp,
                        color = Color.DarkGray,
                        maxLines = 1
                    )
                }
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

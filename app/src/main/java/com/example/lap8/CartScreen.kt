package com.example.lap8

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Remove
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
import coil.compose.AsyncImage
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// Reactive state container cho Giỏ Hàng
object CartManager {
    val cartItems = mutableStateListOf<CartItem>()

    fun addProduct(product: Product, quantity: Int, size: String = "M") {
        val existingIndex = cartItems.indexOfFirst { it.product.id == product.id && it.selectedSize == size }
        if (existingIndex >= 0) {
            val current = cartItems[existingIndex]
            cartItems[existingIndex] = current.copy(quantity = current.quantity + quantity)
        } else {
            cartItems.add(CartItem(product = product, quantity = quantity, selectedSize = size))
        }
    }

    fun removeProduct(cartItem: CartItem) {
        cartItems.remove(cartItem)
    }

    fun clearCart() {
        cartItems.clear()
    }

    fun totalQuantity(): Int = cartItems.sumOf { it.quantity }
    fun totalPrice(): Double = cartItems.sumOf { it.product.price * it.quantity }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CartScreen(navController: NavController) {
    val context = LocalContext.current
    val db = remember { FirebaseFirestore.getInstance() }
    val firebaseAuth = remember { FirebaseAuth.getInstance() }

    val cartItems = CartManager.cartItems
    val totalQuantity = CartManager.totalQuantity()
    val totalPrice = CartManager.totalPrice()

    // Form thông tin giao hàng
    var recipientName by remember { mutableStateOf("") }
    var phoneNumber by remember { mutableStateOf("") }
    var shippingAddress by remember { mutableStateOf("") }

    // Trạng thái hiển thị lỗi nhập liệu
    var nameError by remember { mutableStateOf(false) }
    var phoneError by remember { mutableStateOf(false) }
    var addressError by remember { mutableStateOf(false) }

    // Phương thức thanh toán (mặc định COD)
    val paymentMethods = listOf("Thanh toán tiền mặt (COD)", "Chuyển khoản ngân hàng", "Ví trả sau")
    var selectedPaymentMethod by remember { mutableStateOf(paymentMethods[0]) }

    var isPlacingOrder by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Giỏ hàng của bạn", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White)
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(Color(0xFFF7F8FA))
        ) {
            if (cartItems.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            Icons.Default.ShoppingCart,
                            contentDescription = null,
                            modifier = Modifier.size(64.dp),
                            tint = Color.Gray
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("Giỏ hàng đang trống", fontSize = 16.sp, color = Color.Gray)
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = { navController.navigate(Screen.UserProduct.rout) },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2196F3))
                        ) {
                            Text("Mua sắm ngay")
                        }
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // 1. Danh sách sản phẩm trong giỏ
                    Text("Danh sách sản phẩm", fontWeight = FontWeight.Bold, fontSize = 16.sp)

                    cartItems.forEach { item ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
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
                                    model = item.product.imageUrl.takeIf { it.isNotEmpty() } ?: "https://via.placeholder.com/150",
                                    contentDescription = item.product.name,
                                    modifier = Modifier
                                        .size(60.dp)
                                        .clip(RoundedCornerShape(8.dp)),
                                    contentScale = ContentScale.Crop
                                )

                                Spacer(modifier = Modifier.width(12.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(text = item.product.name.trim(), fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(text = "Size: ${item.selectedSize}", fontSize = 13.sp, color = Color.Gray, fontWeight = FontWeight.Medium)
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "${(item.product.price * item.quantity).toLong()} VNĐ",
                                        color = Color(0xFFD32F2F),
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 14.sp
                                    )
                                }

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = {
                                            val index = cartItems.indexOf(item)
                                            if (index >= 0) {
                                                if (item.quantity > 1) {
                                                    cartItems[index] = item.copy(quantity = item.quantity - 1)
                                                } else {
                                                    CartManager.removeProduct(item)
                                                }
                                            }
                                        },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(Icons.Default.Remove, contentDescription = "Giảm", modifier = Modifier.size(18.dp))
                                    }

                                    Text(
                                        text = item.quantity.toString(),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                        modifier = Modifier.padding(horizontal = 8.dp)
                                    )

                                    IconButton(
                                        onClick = {
                                            val index = cartItems.indexOf(item)
                                            if (index >= 0) {
                                                cartItems[index] = item.copy(quantity = item.quantity + 1)
                                            }
                                        },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(Icons.Default.Add, contentDescription = "Tăng", modifier = Modifier.size(18.dp))
                                    }

                                    IconButton(
                                        onClick = { CartManager.removeProduct(item) },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(Icons.Default.Delete, contentDescription = "Xóa", tint = Color.Red, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }

                    // 2. Form thông tin giao hàng
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text("Thông tin giao hàng", fontWeight = FontWeight.Bold, fontSize = 16.sp)

                            OutlinedTextField(
                                value = recipientName,
                                onValueChange = {
                                    recipientName = it
                                    nameError = false
                                },
                                label = { Text("Họ và tên người nhận") },
                                isError = nameError,
                                supportingText = { if (nameError) Text("Vui lòng nhập họ tên người nhận", color = Color.Red) },
                                singleLine = true,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            )

                            OutlinedTextField(
                                value = phoneNumber,
                                onValueChange = {
                                    phoneNumber = it
                                    phoneError = false
                                },
                                label = { Text("Số điện thoại") },
                                isError = phoneError,
                                supportingText = { if (phoneError) Text("Vui lòng nhập số điện thoại", color = Color.Red) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                singleLine = true,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            )

                            OutlinedTextField(
                                value = shippingAddress,
                                onValueChange = {
                                    shippingAddress = it
                                    addressError = false
                                },
                                label = { Text("Địa chỉ giao hàng") },
                                isError = addressError,
                                supportingText = { if (addressError) Text("Vui lòng nhập địa chỉ giao hàng", color = Color.Red) },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    // 3. Phương thức thanh toán (RadioButton)
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("Phương thức thanh toán", fontWeight = FontWeight.Bold, fontSize = 16.sp)

                            paymentMethods.forEach { method ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { selectedPaymentMethod = method }
                                        .padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    RadioButton(
                                        selected = (method == selectedPaymentMethod),
                                        onClick = { selectedPaymentMethod = method }
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(text = method, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                                }
                            }
                        }
                    }

                    // 4. Bảng tổng hợp & Đặt hàng lên Firestore
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Tổng số lượng:", color = Color.Gray, fontSize = 14.sp)
                                Text("$totalQuantity sản phẩm", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Tổng thanh toán:", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                Text(
                                    text = "${totalPrice.toLong()} VNĐ",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp,
                                    color = Color(0xFFD32F2F)
                                )
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            Button(
                                onClick = {
                                    // Validation nhập liệu
                                    val isNameBlank = recipientName.isBlank()
                                    val isPhoneBlank = phoneNumber.isBlank()
                                    val isAddressBlank = shippingAddress.isBlank()

                                    nameError = isNameBlank
                                    phoneError = isPhoneBlank
                                    addressError = isAddressBlank

                                    if (isNameBlank || isPhoneBlank || isAddressBlank) {
                                        Toast.makeText(context, "Vui lòng điền đầy đủ thông tin giao hàng!", Toast.LENGTH_SHORT).show()
                                        return@Button
                                    }

                                    val user = firebaseAuth.currentUser
                                    val clientEmail = user?.email ?: "Khách hàng"
                                    val uid = user?.uid ?: ""
                                    val summary = cartItems.joinToString(", ") { "${it.quantity}x ${it.product.name.trim()} (Size ${it.selectedSize})" }
                                    val currentDate = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date())

                                    val orderData = hashMapOf(
                                        "customerName" to recipientName.trim(),
                                        "clientName" to recipientName.trim(),
                                        "phoneNumber" to phoneNumber.trim(),
                                        "shippingAddress" to shippingAddress.trim(),
                                        "paymentMethod" to selectedPaymentMethod,
                                        "userEmail" to clientEmail,
                                        "userId" to uid,
                                        "productSummary" to summary,
                                        "totalPrice" to totalPrice,
                                        "status" to "Chờ xác nhận",
                                        "orderDate" to currentDate,
                                        "createdAt" to currentDate
                                    )

                                    isPlacingOrder = true

                                    db.collection("orders").add(orderData)
                                        .addOnSuccessListener {
                                            isPlacingOrder = false
                                            CartManager.clearCart()
                                            Toast.makeText(context, "Đặt hàng thành công!", Toast.LENGTH_LONG).show()
                                            navController.navigate(Screen.MyOrders.rout) {
                                                popUpTo(Screen.UserProduct.rout) { inclusive = false }
                                            }
                                        }
                                        .addOnFailureListener { e ->
                                            isPlacingOrder = false
                                            Toast.makeText(context, "Đặt hàng thất bại: ${e.message}", Toast.LENGTH_SHORT).show()
                                        }
                                },
                                enabled = !isPlacingOrder,
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50)),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                            ) {
                                if (isPlacingOrder) {
                                    CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp))
                                } else {
                                    Text(
                                        text = "ĐẶT HÀNG NGAY (${totalPrice.toLong()} VNĐ)",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun CartScreenPreview() {
    CartScreen(navController = rememberNavController())
}

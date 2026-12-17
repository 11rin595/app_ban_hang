package com.example.lap8

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class UserOrder(
    val id: String,
    val productSummary: String,
    val totalPrice: Double,
    val orderDate: String,
    val status: String,
    val cancelReason: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyOrdersScreen(navController: NavController) {
    val context = LocalContext.current
    val db = remember { FirebaseFirestore.getInstance() }
    val firebaseAuth = remember { FirebaseAuth.getInstance() }
    val currentUser = firebaseAuth.currentUser

    val myOrders = remember { mutableStateListOf<UserOrder>() }

    // State cho dialog hủy đơn hàng giống Shopee
    var orderToCancelId by remember { mutableStateOf<String?>(null) }
    val cancelReasons = listOf(
        "Muốn thay đổi địa chỉ giao hàng",
        "Muốn thay đổi sản phẩm trong đơn hàng (size, màu sắc, số lượng...)",
        "Thủ tục thanh toán quá rắc rối",
        "Tìm thấy giá rẻ hơn ở chỗ khác",
        "Đổi ý, không muốn mua nữa",
        "Lý do khác"
    )
    var selectedReason by remember { mutableStateOf("") }
    var customReasonInput by remember { mutableStateOf("") }

    // State cho dialog Đánh giá sản phẩm
    var orderToReview by remember { mutableStateOf<UserOrder?>(null) }
    var reviewRating by remember { mutableIntStateOf(5) }
    var reviewComment by remember { mutableStateOf("") }

    // Lắng nghe dữ liệu đơn hàng thời gian thực từ Cloud Firestore cho người dùng hiện tại
    DisposableEffect(currentUser?.uid, currentUser?.email) {
        val listener = db.collection("orders").addSnapshotListener { snapshot, _ ->
            if (snapshot != null) {
                myOrders.clear()
                val userEmail = currentUser?.email?.trim() ?: ""
                val uid = currentUser?.uid ?: ""

                for (doc in snapshot.documents) {
                    val docUserId = doc.getString("userId") ?: ""
                    val docUserEmail = doc.getString("userEmail") ?: doc.getString("clientName") ?: ""

                    // Đơn hàng thuộc người dùng hiện tại (hoặc tất cả nếu tài khoản chưa gán email)
                    val isUserOrder = (uid.isNotEmpty() && uid == docUserId) ||
                            (userEmail.isNotEmpty() && docUserEmail.contains(userEmail, ignoreCase = true)) ||
                            (uid.isEmpty() && userEmail.isEmpty())

                    if (isUserOrder) {
                        val id = doc.id
                        val products = doc.getString("productSummary") ?: doc.getString("products") ?: "Sản phẩm thời trang"
                        val price = doc.getDouble("totalPrice") ?: doc.getDouble("totalAmount") ?: doc.getDouble("price") ?: 0.0
                        val date = doc.getString("orderDate") ?: doc.getString("createdAt") ?: "Hôm nay"
                        val status = doc.getString("status") ?: "Chờ xác nhận"
                        val cancelReason = doc.getString("cancelReason") ?: ""

                        myOrders.add(UserOrder(id, products, price, date, status, cancelReason))
                    }
                }
            }
        }
        onDispose { listener.remove() }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Đơn hàng của tôi", fontWeight = FontWeight.Bold) },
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
                .padding(16.dp)
        ) {
            if (myOrders.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            Icons.Default.ShoppingBag,
                            contentDescription = null,
                            modifier = Modifier.size(64.dp),
                            tint = Color.Gray
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("Bạn chưa có đơn hàng nào", fontSize = 16.sp, color = Color.Gray)
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = { navController.navigate(Screen.UserProduct.rout) },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2196F3))
                        ) {
                            Text("Khám phá sản phẩm")
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    items(myOrders, key = { it.id }) { order ->
                        val statusColor = when (order.status) {
                            "Hoàn thành" -> Color(0xFF4CAF50)
                            "Đang giao" -> Color(0xFF2196F3)
                            "Đã hủy" -> Color(0xFFF44336)
                            else -> Color(0xFFFF9800)
                        }

                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Mã đơn: #${order.id.take(8)}",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                        color = Color.Black
                                    )

                                    Box(
                                        modifier = Modifier
                                            .background(statusColor.copy(alpha = 0.15f), RoundedCornerShape(16.dp))
                                            .padding(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = order.status,
                                            color = statusColor,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp
                                        )
                                    }
                                }

                                Text(
                                    text = "Sản phẩm: ${order.productSummary}",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Color.DarkGray
                                )

                                // Nếu đơn đã hủy, hiển thị lý do hủy
                                if (order.status.equals("Đã hủy", ignoreCase = true) && order.cancelReason.isNotBlank()) {
                                    Text(
                                        text = "Lý do hủy: ${order.cancelReason}",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = Color(0xFFD32F2F)
                                    )
                                }

                                HorizontalDivider(color = Color(0xFFEEEEEE), modifier = Modifier.padding(vertical = 4.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Tổng tiền: ${order.totalPrice.toLong()} VNĐ",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFFD32F2F)
                                    )

                                    Text(
                                        text = order.orderDate,
                                        fontSize = 12.sp,
                                        color = Color.Gray
                                    )
                                }

                                // Nút Hủy đơn hàng (Chỉ hiển thị khi "Chờ xác nhận") hoặc Đánh giá (khi "Hoàn thành")
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    if (order.status.equals("Chờ xác nhận", ignoreCase = true)) {
                                        OutlinedButton(
                                            onClick = {
                                                selectedReason = ""
                                                customReasonInput = ""
                                                orderToCancelId = order.id
                                            },
                                            shape = RoundedCornerShape(8.dp),
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFF44336)),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                            modifier = Modifier.height(34.dp)
                                        ) {
                                            Text("Hủy đơn hàng", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                        }
                                    } else if (order.status.equals("Hoàn thành", ignoreCase = true)) {
                                        Button(
                                            onClick = {
                                                reviewRating = 5
                                                reviewComment = ""
                                                orderToReview = order
                                            },
                                            shape = RoundedCornerShape(8.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50)),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                            modifier = Modifier.height(34.dp)
                                        ) {
                                            Text("Đánh giá", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Hộp thoại chọn lý do hủy đơn (Shopee style)
    orderToCancelId?.let { targetOrderId ->
        val isConfirmEnabled = selectedReason.isNotBlank() && (selectedReason != "Lý do khác" || customReasonInput.isNotBlank())

        AlertDialog(
            onDismissRequest = { orderToCancelId = null },
            title = {
                Text(text = "Chọn lý do hủy đơn", fontWeight = FontWeight.Bold, fontSize = 18.sp)
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 350.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    cancelReasons.forEach { reason ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { selectedReason = reason }
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = (selectedReason == reason),
                                onClick = { selectedReason = reason }
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(text = reason, fontSize = 14.sp)
                        }
                    }

                    if (selectedReason == "Lý do khác") {
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = customReasonInput,
                            onValueChange = { customReasonInput = it },
                            placeholder = { Text("Nhập lý do cụ thể...") },
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val finalReason = if (selectedReason == "Lý do khác") customReasonInput.trim() else selectedReason

                        db.collection("orders").document(targetOrderId)
                            .update(
                                mapOf(
                                    "status" to "Đã hủy",
                                    "cancelReason" to finalReason
                                )
                            )
                            .addOnSuccessListener {
                                Toast.makeText(context, "Đã hủy đơn hàng thành công", Toast.LENGTH_SHORT).show()
                                orderToCancelId = null
                            }
                            .addOnFailureListener { e ->
                                Toast.makeText(context, "Hủy đơn thất bại: ${e.message}", Toast.LENGTH_SHORT).show()
                            }
                    },
                    enabled = isConfirmEnabled,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF44336)),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("Xác nhận hủy", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { orderToCancelId = null }) {
                    Text("Đóng")
                }
            }
        )
    }

    // Hộp thoại Đánh giá sản phẩm (1 đến 5 sao & nhận xét)
    orderToReview?.let { order ->
        AlertDialog(
            onDismissRequest = { orderToReview = null },
            title = { Text("Đánh giá sản phẩm", fontWeight = FontWeight.Bold, fontSize = 18.sp) },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(text = order.productSummary, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = Color.DarkGray)

                    Spacer(modifier = Modifier.height(4.dp))

                    // Chọn số sao (1-5)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        for (star in 1..5) {
                            TextButton(
                                onClick = { reviewRating = star },
                                contentPadding = PaddingValues(0.dp),
                                modifier = Modifier.size(40.dp)
                            ) {
                                Text(
                                    text = if (star <= reviewRating) "★" else "☆",
                                    fontSize = 28.sp,
                                    color = Color(0xFFFFB300)
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = reviewComment,
                        onValueChange = { reviewComment = it },
                        placeholder = { Text("Hãy chia sẻ cảm nhận về sản phẩm...") },
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(110.dp),
                        maxLines = 4
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val currentDate = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date())
                        val userEmail = currentUser?.email ?: "Khách hàng"

                        val reviewData = hashMapOf(
                            "productName" to order.productSummary,
                            "productSummary" to order.productSummary,
                            "userEmail" to userEmail,
                            "rating" to reviewRating,
                            "comment" to reviewComment.trim(),
                            "timestamp" to currentDate,
                            "adminReply" to ""
                        )

                        db.collection("reviews").add(reviewData)
                            .addOnSuccessListener {
                                Toast.makeText(context, "Cảm ơn bạn đã đánh giá sản phẩm!", Toast.LENGTH_SHORT).show()
                                orderToReview = null
                            }
                            .addOnFailureListener { e ->
                                Toast.makeText(context, "Gửi đánh giá thất bại: ${e.message}", Toast.LENGTH_SHORT).show()
                            }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50)),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("Gửi đánh giá", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { orderToReview = null }) {
                    Text("Đóng")
                }
            }
        )
    }
}

@Preview(showBackground = true)
@Composable
fun MyOrdersScreenPreview() {
    MyOrdersScreen(navController = rememberNavController())
}

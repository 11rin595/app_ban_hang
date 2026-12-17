package com.example.lap8

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
import com.google.firebase.firestore.FirebaseFirestore

data class OrderItem(
    val id: String,
    val clientName: String,
    val phoneNumber: String,
    val shippingAddress: String,
    val paymentMethod: String,
    val productSummary: String,
    val totalPrice: Double,
    val orderDate: String,
    var status: String,
    val cancelReason: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ManageOrdersScreen(navController: NavController) {
    val context = LocalContext.current
    val db = remember { FirebaseFirestore.getInstance() }

    var selectedFilter by remember { mutableStateOf("Tất cả") }
    val filters = listOf("Tất cả", "Chờ xác nhận", "Đang giao", "Hoàn thành", "Đã hủy")

    val realTimeOrders = remember { mutableStateListOf<OrderItem>() }

    // Lắng nghe dữ liệu thời gian thực từ collection "orders" trên Cloud Firestore
    DisposableEffect(Unit) {
        val listener = db.collection("orders").addSnapshotListener { snapshot, _ ->
            realTimeOrders.clear()
            if (snapshot != null && !snapshot.isEmpty) {
                for (doc in snapshot.documents) {
                    val id = doc.id
                    val client = doc.getString("customerName") ?: doc.getString("clientName") ?: doc.getString("userName") ?: "Khách hàng"
                    val phone = doc.getString("phoneNumber") ?: "Chưa có SĐT"
                    val address = doc.getString("shippingAddress") ?: "Chưa có địa chỉ"
                    val payment = doc.getString("paymentMethod") ?: "Thanh toán tiền mặt (COD)"
                    val products = doc.getString("productSummary") ?: doc.getString("products") ?: "Sản phẩm thời trang"
                    val price = doc.getDouble("totalPrice") ?: doc.getDouble("totalAmount") ?: doc.getDouble("price") ?: 0.0
                    val date = doc.getString("orderDate") ?: doc.getString("createdAt") ?: "Hôm nay"
                    val status = doc.getString("status") ?: "Chờ xác nhận"
                    val cancelReason = doc.getString("cancelReason") ?: ""
                    realTimeOrders.add(OrderItem(id, client, phone, address, payment, products, price, date, status, cancelReason))
                }
            }
        }
        onDispose { listener.remove() }
    }

    // Lọc danh sách theo trạng thái
    val filteredOrders = realTimeOrders.filter { order ->
        if (selectedFilter == "Tất cả") true else order.status.equals(selectedFilter, ignoreCase = true)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Quản lý đơn hàng", fontWeight = FontWeight.Bold) },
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
                .padding(horizontal = 16.dp)
        ) {
            // Thanh lọc trạng thái đơn hàng (LazyRow)
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filters) { filter ->
                    val isSelected = filter == selectedFilter
                    FilterChip(
                        selected = isSelected,
                        onClick = { selectedFilter = filter },
                        label = { Text(filter) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Color(0xFF2196F3),
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }

            // Danh sách đơn hàng (Hiển thị thông báo khi rỗng)
            if (filteredOrders.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Chưa có đơn hàng nào", color = Color.Gray, fontSize = 16.sp, fontWeight = FontWeight.Medium)
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    items(filteredOrders, key = { it.id }) { order ->
                        OrderCardItem(
                            order = order,
                            onStatusChange = { newStatus ->
                                // Cập nhật trạng thái thời gian thực lên Firebase Firestore
                                db.collection("orders").document(order.id)
                                    .update("status", newStatus)
                                    .addOnSuccessListener {
                                        Toast.makeText(context, "Đã cập nhật trạng thái đơn #${order.id.take(6)}", Toast.LENGTH_SHORT).show()
                                    }
                                    .addOnFailureListener { e ->
                                        Toast.makeText(context, "Lỗi cập nhật: ${e.message}", Toast.LENGTH_SHORT).show()
                                    }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun OrderCardItem(order: OrderItem, onStatusChange: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val statusOptions = listOf("Chờ xác nhận", "Đang giao", "Hoàn thành", "Đã hủy")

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
            verticalArrangement = Arrangement.spacedBy(6.dp)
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

                // Nhãn trạng thái màu sắc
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
                text = "Khách hàng: ${order.clientName}",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = Color.Black
            )

            Text(
                text = "SĐT: ${order.phoneNumber}",
                fontSize = 13.sp,
                color = Color.DarkGray
            )

            Text(
                text = "Địa chỉ: ${order.shippingAddress}",
                fontSize = 13.sp,
                color = Color.DarkGray
            )

            Text(
                text = "Thanh toán: ${order.paymentMethod}",
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = Color(0xFF1976D2)
            )

            Text(
                text = "Sản phẩm: ${order.productSummary}",
                fontSize = 13.sp,
                color = Color.Gray
            )

            // Nếu đơn đã hủy, hiển thị lý do hủy cho Admin thấy
            if (order.status.equals("Đã hủy", ignoreCase = true) && order.cancelReason.isNotBlank()) {
                Text(
                    text = "Lý do hủy: ${order.cancelReason}",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color(0xFFD32F2F)
                )
            }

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

            HorizontalDivider(color = Color(0xFFEEEEEE), modifier = Modifier.padding(vertical = 2.dp))

            // Dropdown để Admin thay đổi trạng thái trực tiếp
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = "Đổi trạng thái: ", fontSize = 13.sp, color = Color.Gray)
                Box {
                    OutlinedButton(
                        onClick = { expanded = true },
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.height(34.dp)
                    ) {
                        Text(order.status, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        Icon(Icons.Default.ArrowDropDown, contentDescription = null, modifier = Modifier.size(16.dp))
                    }

                    DropdownMenu(
                        expanded = expanded,
                        onDismissRequest = { expanded = false }
                    ) {
                        statusOptions.forEach { statusOption ->
                            DropdownMenuItem(
                                text = { Text(statusOption, fontSize = 13.sp) },
                                onClick = {
                                    expanded = false
                                    onStatusChange(statusOption)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun ManageOrdersScreenPreview() {
    ManageOrdersScreen(navController = rememberNavController())
}

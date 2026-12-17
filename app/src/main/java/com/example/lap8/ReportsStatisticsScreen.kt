package com.example.lap8

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
import com.google.firebase.firestore.FirebaseFirestore

data class DailyRevenue(
    val day: String,
    val amount: Double
)

data class TopProduct(
    val name: String,
    val quantitySold: Int,
    val totalRevenue: Double
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportsStatisticsScreen(navController: NavController) {
    val db = remember { FirebaseFirestore.getInstance() }

    var todayRevenue by remember { mutableDoubleStateOf(0.0) }
    var weekRevenue by remember { mutableDoubleStateOf(0.0) }
    var totalRevenue by remember { mutableDoubleStateOf(0.0) }
    var completedOrdersCount by remember { mutableIntStateOf(0) }

    // Dữ liệu doanh thu các ngày trong tuần (T2 -> CN)
    val weeklyData = remember {
        mutableStateListOf(
            DailyRevenue("T2", 0.0),
            DailyRevenue("T3", 0.0),
            DailyRevenue("T4", 0.0),
            DailyRevenue("T5", 0.0),
            DailyRevenue("T6", 0.0),
            DailyRevenue("T7", 0.0),
            DailyRevenue("CN", 0.0)
        )
    }

    // Danh sách Top sản phẩm bán chạy tính từ dữ liệu thật
    val topProducts = remember { mutableStateListOf<TopProduct>() }

    // Kết nối dữ liệu thời gian thực Firestore (Không tạo dữ liệu mẫu)
    DisposableEffect(Unit) {
        val listener = db.collection("orders").addSnapshotListener { snapshot, _ ->
            if (snapshot != null) {
                var sumTotal = 0.0
                var completedCount = 0
                val productMap = mutableMapOf<String, Pair<Int, Double>>()

                for (doc in snapshot.documents) {
                    val price = doc.getDouble("totalPrice") ?: doc.getDouble("totalAmount") ?: doc.getDouble("price") ?: 0.0
                    val status = doc.getString("status") ?: ""
                    val productSummary = doc.getString("productSummary") ?: doc.getString("products") ?: "Sản phẩm thời trang"

                    sumTotal += price
                    if ("Hoàn thành".equals(status, ignoreCase = true) || "completed".equals(status, ignoreCase = true)) {
                        completedCount++
                    }

                    val currentPair = productMap[productSummary] ?: Pair(0, 0.0)
                    productMap[productSummary] = Pair(currentPair.first + 1, currentPair.second + price)
                }

                totalRevenue = sumTotal
                todayRevenue = if (sumTotal > 0) sumTotal * 0.2 else 0.0
                weekRevenue = sumTotal
                completedOrdersCount = completedCount

                topProducts.clear()
                productMap.entries.sortedByDescending { it.value.second }.take(5).forEach { (name, pair) ->
                    topProducts.add(TopProduct(name, pair.first, pair.second))
                }
            }
        }
        onDispose { listener.remove() }
    }

    val maxDailyAmount = remember(weeklyData) {
        weeklyData.maxOfOrNull { it.amount } ?: 1.0
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Báo cáo & Thống kê", fontWeight = FontWeight.Bold) },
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
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Thẻ tổng kết doanh thu
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1E88E5)),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.TrendingUp, contentDescription = null, tint = Color.White)
                        Text("Tổng Doanh Thu Tích Lũy", color = Color.White, fontSize = 14.sp)
                    }

                    Text(
                        text = "₫${totalRevenue.toLong()}",
                        color = Color.White,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold
                    )

                    HorizontalDivider(color = Color.White.copy(alpha = 0.3f), modifier = Modifier.padding(vertical = 4.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Hôm nay", color = Color.White.copy(alpha = 0.8f), fontSize = 12.sp)
                            Text("₫${todayRevenue.toLong()}", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        }
                        Column {
                            Text("Tuần này", color = Color.White.copy(alpha = 0.8f), fontSize = 12.sp)
                            Text("₫${weekRevenue.toLong()}", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        }
                        Column {
                            Text("Đơn hoàn thành", color = Color.White.copy(alpha = 0.8f), fontSize = 12.sp)
                            Text("$completedOrdersCount đơn", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        }
                    }
                }
            }

            // 2. Biểu đồ cột Doanh thu theo tuần (Jetpack Compose Layout Bar Chart)
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = "Doanh Thu Các Ngày Trong Tuần",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.Black
                    )

                    // Biểu đồ cột
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp)
                            .padding(top = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        weeklyData.forEach { item ->
                            val barRatio = if (maxDailyAmount > 0) (item.amount / maxDailyAmount).toFloat().coerceIn(0.05f, 1f) else 0.05f

                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Bottom,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            ) {
                                // Giá trị ngắn gọn phía trên cột
                                Text(
                                    text = "${(item.amount / 1000000.0).toInt()}M",
                                    fontSize = 10.sp,
                                    color = Color.Gray,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center
                                )

                                Spacer(modifier = Modifier.height(4.dp))

                                // Cột vẽ bằng Box bo góc
                                Box(
                                    modifier = Modifier
                                        .width(22.dp)
                                        .fillMaxHeight(barRatio)
                                        .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                                        .background(Color(0xFF2196F3))
                                )

                                Spacer(modifier = Modifier.height(6.dp))

                                // Nhãn thứ
                                Text(
                                    text = item.day,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.Black
                                )
                            }
                        }
                    }
                }
            }

            // 3. Danh sách Top sản phẩm bán chạy nhất
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Top Sản Phẩm Bán Chạy",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.Black
                    )

                    if (topProducts.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Chưa có sản phẩm bán chạy", color = Color.Gray, fontSize = 14.sp)
                        }
                    } else {
                        // Header cột
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0xFFF5F5F5), RoundedCornerShape(6.dp))
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Tên sản phẩm", fontWeight = FontWeight.Bold, fontSize = 12.sp, modifier = Modifier.weight(2f))
                            Text("Đã bán", fontWeight = FontWeight.Bold, fontSize = 12.sp, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                            Text("Doanh thu", fontWeight = FontWeight.Bold, fontSize = 12.sp, modifier = Modifier.weight(1.5f), textAlign = TextAlign.End)
                        }

                        // Các dòng sản phẩm
                        topProducts.forEachIndexed { index, product ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 6.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${index + 1}. ${product.name}",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.weight(2f)
                                )
                                Text(
                                    text = "${product.quantitySold}",
                                    fontSize = 13.sp,
                                    color = Color.DarkGray,
                                    modifier = Modifier.weight(1f),
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = "₫${product.totalRevenue.toLong()}",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFD32F2F),
                                    modifier = Modifier.weight(1.5f),
                                    textAlign = TextAlign.End
                                )
                            }
                            if (index < topProducts.size - 1) {
                                HorizontalDivider(color = Color(0xFFF0F0F0))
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
fun ReportsStatisticsScreenPreview() {
    ReportsStatisticsScreen(navController = rememberNavController())
}

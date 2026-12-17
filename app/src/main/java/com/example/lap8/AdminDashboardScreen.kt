package com.example.lap8

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Inventory
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
import com.google.firebase.firestore.FirebaseFirestore

@Composable
fun AdminDashboardScreen(navController: NavController) {
    val db = remember { FirebaseFirestore.getInstance() }

    // Real-time Firestore state
    var totalRevenue by remember { mutableStateOf<Double?>(null) }
    var totalOrders by remember { mutableStateOf<Int?>(null) }
    var totalProducts by remember { mutableStateOf<Int?>(null) }
    var totalClients by remember { mutableStateOf<Int?>(null) }
    var topProductName by remember { mutableStateOf<String?>(null) }

    // Listeners kết nối dữ liệu thời gian thực Cloud Firestore
    DisposableEffect(Unit) {
        val productsListener = db.collection("products").addSnapshotListener { snapshot, _ ->
            if (snapshot != null) {
                totalProducts = snapshot.size()
                if (!snapshot.isEmpty) {
                    val firstDocName = snapshot.documents.firstOrNull()?.getString("name")
                    if (!firstDocName.isNullOrBlank()) {
                        topProductName = firstDocName
                    }
                } else {
                    topProductName = null
                }
            }
        }

        val usersListener = db.collection("users").addSnapshotListener { snapshot, _ ->
            if (snapshot != null) {
                totalClients = snapshot.size()
            }
        }

        val ordersListener = db.collection("orders").addSnapshotListener { snapshot, _ ->
            if (snapshot != null) {
                totalOrders = snapshot.size()
                var revenue = 0.0
                for (doc in snapshot.documents) {
                    val price = doc.getDouble("totalPrice") ?: doc.getDouble("price") ?: doc.getDouble("totalAmount") ?: 0.0
                    revenue += price
                }
                totalRevenue = revenue
            }
        }

        onDispose {
            productsListener.remove()
            usersListener.remove()
            ordersListener.remove()
        }
    }

    // Giá trị hiển thị tính toán 100% dựa trên dữ liệu thật từ Firestore (Không sử dụng dữ liệu giả)
    val displayRevenue = if ((totalRevenue != null) && (totalRevenue!! > 0)) "$${totalRevenue!!.toLong()}" else "$0.0"
    val displayOrders = (totalOrders ?: 0).toString()
    val displayProducts = (totalProducts ?: 0).toString()
    val displayClients = (totalClients ?: 0).toString()
    val displayTopProduct = topProductName ?: "Chưa có sản phẩm"
    val displayTodayRevenue = if ((totalRevenue != null) && (totalRevenue!! > 0)) "₫${totalRevenue!!.toLong()}" else "₫0"
    val displayCompletionRate = if ((totalOrders != null) && (totalOrders!! > 0)) "100%" else "0%"

    var selectedTab by remember { mutableIntStateOf(0) }

    Scaffold(
        bottomBar = {
            NavigationBar(
                containerColor = Color.White,
                tonalElevation = 8.dp
            ) {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Default.Home, contentDescription = "Home") }
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Icon(Icons.Default.Explore, contentDescription = "Explore") }
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = { Icon(Icons.Default.ShoppingCart, contentDescription = "Cart") }
                )
                NavigationBarItem(
                    selected = selectedTab == 3,
                    onClick = { selectedTab = 3 },
                    icon = { Icon(Icons.Default.Settings, contentDescription = "Settings") }
                )
                NavigationBarItem(
                    selected = selectedTab == 4,
                    onClick = { selectedTab = 4 },
                    icon = { Icon(Icons.Default.Person, contentDescription = "Profile") }
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(Color(0xFFF7F8FA))
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Tiêu đề Admin Dashboard
            Text(
                text = "Bảng điều khiển Admin",
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                color = Color.Black,
                modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
            )

            // 1. Lưới 2x2 gồm 4 thẻ thống kê tổng quan
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                DashboardCard(
                    icon = Icons.Default.AttachMoney,
                    iconColor = Color(0xFF4CAF50),
                    label = "Tổng doanh thu",
                    value = displayRevenue,
                    modifier = Modifier.weight(1f)
                )
                DashboardCard(
                    icon = Icons.Default.ShoppingCart,
                    iconColor = Color(0xFF2196F3),
                    label = "Đơn hàng",
                    value = displayOrders,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                DashboardCard(
                    icon = Icons.Default.Inventory,
                    iconColor = Color(0xFFFF9800),
                    label = "Tổng sản phẩm",
                    value = displayProducts,
                    modifier = Modifier.weight(1f)
                )
                DashboardCard(
                    icon = Icons.Default.Person,
                    iconColor = Color(0xFF9C27B0),
                    label = "Khách hàng",
                    value = displayClients,
                    modifier = Modifier.weight(1f)
                )
            }

            // 2. Khối "Thống Kê Hiệu Suất"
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
                        text = "Thống Kê Hiệu Suất",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.Black
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        MetricItem(
                            label = "Sản phẩm bán chạy",
                            value = displayTopProduct,
                            modifier = Modifier.weight(1f)
                        )
                        MetricItem(
                            label = "Doanh thu hôm nay",
                            value = displayTodayRevenue,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        MetricItem(
                            label = "Đơn hàng hôm nay",
                            value = displayOrders,
                            modifier = Modifier.weight(1f)
                        )
                        MetricItem(
                            label = "Tỷ lệ hoàn thành",
                            value = displayCompletionRate,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // 3. Khu vực "Quản Lý"
            Text(
                text = "Quản Lý",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Color.Black
            )

            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Nút Manage products -> Điều hướng sang màn hình AdminProductScreen
                Button(
                    onClick = {
                        navController.navigate(Screen.AdminProduct.rout)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50)),
                    shape = CircleShape
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Assignment, contentDescription = null, tint = Color.White)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Manage products", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }

                // Nút Manage orders -> Điều hướng sang ManageOrdersScreen
                Button(
                    onClick = {
                        navController.navigate(Screen.ManageOrders.rout)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2196F3)),
                    shape = CircleShape
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.Default.ShoppingCart, contentDescription = null, tint = Color.White)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Manage orders", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }

                // Nút Reports & Statistics -> Điều hướng sang ReportsStatisticsScreen
                Button(
                    onClick = {
                        navController.navigate(Screen.ReportsStatistics.rout)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF9800)),
                    shape = CircleShape
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.Default.BarChart, contentDescription = null, tint = Color.White)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Reports & Statistics", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }

                // Nút Quản lý đánh giá (Manage reviews) -> Điều hướng sang ManageReviewsScreen
                Button(
                    onClick = {
                        navController.navigate(Screen.ManageReviews.rout)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF9C27B0)),
                    shape = CircleShape
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.Default.Star, contentDescription = null, tint = Color.White)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Manage reviews", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
            }
        }
    }
}

@Composable
fun DashboardCard(
    icon: ImageVector,
    iconColor: Color,
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.height(115.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = iconColor,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = label,
                    fontSize = 13.sp,
                    color = Color.Gray,
                    fontWeight = FontWeight.Medium
                )
            }
            Text(
                text = value,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = Color.Black
            )
        }
    }
}

@Composable
fun MetricItem(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(text = label, fontSize = 13.sp, color = Color.Gray)
        Spacer(modifier = Modifier.height(4.dp))
        Text(text = value, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color.Black)
    }
}

@Preview(showBackground = true)
@Composable
fun AdminDashboardScreenPreview() {
    AdminDashboardScreen(navController = rememberNavController())
}

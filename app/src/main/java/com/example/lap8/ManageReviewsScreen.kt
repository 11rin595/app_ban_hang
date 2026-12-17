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
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.filled.Delete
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ManageReviewsScreen(navController: NavController) {
    val context = LocalContext.current
    val db = remember { FirebaseFirestore.getInstance() }

    var selectedFilter by remember { mutableStateOf("Tất cả") }
    val filters = listOf("Tất cả", "5★", "4★", "3★", "2★", "1★")

    val realTimeReviews = remember { mutableStateListOf<ReviewItem>() }

    // State cho dialog phản hồi của Shop
    var reviewToReply by remember { mutableStateOf<ReviewItem?>(null) }
    var replyInput by remember { mutableStateOf("") }

    // Lắng nghe dữ liệu thời gian thực từ collection "reviews" trên Cloud Firestore
    DisposableEffect(Unit) {
        val listener = db.collection("reviews").addSnapshotListener { snapshot, _ ->
            realTimeReviews.clear()
            if (snapshot != null && !snapshot.isEmpty) {
                for (doc in snapshot.documents) {
                    val review = doc.toObject(ReviewItem::class.java)
                    if (review != null) {
                        review.id = doc.id
                        realTimeReviews.add(review)
                    }
                }
            }
        }
        onDispose { listener.remove() }
    }

    // Lọc theo số sao
    val filteredReviews = realTimeReviews.filter { review ->
        if (selectedFilter == "Tất cả") {
            true
        } else {
            val starCount = selectedFilter.take(1).toIntOrNull() ?: 0
            review.rating == starCount
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Quản lý đánh giá", fontWeight = FontWeight.Bold) },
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
            // Thanh lọc theo số sao (LazyRow)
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

            if (filteredReviews.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Chưa có đánh giá nào", color = Color.Gray, fontSize = 16.sp, fontWeight = FontWeight.Medium)
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    items(filteredReviews, key = { it.id }) { review ->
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
                                        text = review.productName.takeIf { it.isNotBlank() } ?: review.productSummary,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                        color = Color.Black,
                                        modifier = Modifier.weight(1f)
                                    )

                                    // Hiển thị số sao (★)
                                    Text(
                                        text = "★".repeat(review.rating.coerceIn(1, 5)) + "☆".repeat(5 - review.rating.coerceIn(1, 5)),
                                        color = Color(0xFFFFB300),
                                        fontSize = 15.sp
                                    )
                                }

                                Text(
                                    text = "Khách hàng: ${review.userEmail}",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Color.DarkGray
                                )

                                Text(
                                    text = "\"${review.comment}\"",
                                    fontSize = 14.sp,
                                    color = Color.Black
                                )

                                if (review.adminReply.isNotBlank()) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(Color(0xFFE3F2FD), RoundedCornerShape(8.dp))
                                            .padding(10.dp)
                                    ) {
                                        Column {
                                            Text(
                                                text = "Phản hồi của Shop:",
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.sp,
                                                color = Color(0xFF1976D2)
                                            )
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = review.adminReply,
                                                fontSize = 13.sp,
                                                color = Color.DarkGray
                                            )
                                        }
                                    }
                                }

                                Text(
                                    text = review.timestamp,
                                    fontSize = 11.sp,
                                    color = Color.Gray
                                )

                                HorizontalDivider(color = Color(0xFFEEEEEE), modifier = Modifier.padding(vertical = 2.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            reviewToReply = review
                                            replyInput = review.adminReply
                                        },
                                        shape = RoundedCornerShape(8.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        modifier = Modifier.height(34.dp)
                                    ) {
                                        Icon(Icons.AutoMirrored.Filled.Reply, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Phản hồi", fontSize = 12.sp)
                                    }

                                    Spacer(modifier = Modifier.width(8.dp))

                                    OutlinedButton(
                                        onClick = {
                                            db.collection("reviews").document(review.id).delete()
                                                .addOnSuccessListener {
                                                    Toast.makeText(context, "Đã xóa đánh giá", Toast.LENGTH_SHORT).show()
                                                }
                                                .addOnFailureListener { e ->
                                                    Toast.makeText(context, "Lỗi xóa: ${e.message}", Toast.LENGTH_SHORT).show()
                                                }
                                        },
                                        shape = RoundedCornerShape(8.dp),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.Red),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        modifier = Modifier.height(34.dp)
                                    ) {
                                        Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Xóa", fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Dialog phản hồi của Shop
    reviewToReply?.let { review ->
        AlertDialog(
            onDismissRequest = { reviewToReply = null },
            title = { Text("Phản hồi đánh giá", fontWeight = FontWeight.Bold, fontSize = 18.sp) },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Đánh giá của khách: \"${review.comment}\"", fontSize = 13.sp, color = Color.Gray)
                    OutlinedTextField(
                        value = replyInput,
                        onValueChange = { replyInput = it },
                        placeholder = { Text("Nhập câu trả lời của shop...") },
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
                        db.collection("reviews").document(review.id)
                            .update("adminReply", replyInput.trim())
                            .addOnSuccessListener {
                                Toast.makeText(context, "Đã gửi phản hồi thành công", Toast.LENGTH_SHORT).show()
                                reviewToReply = null
                            }
                            .addOnFailureListener { e ->
                                Toast.makeText(context, "Lỗi: ${e.message}", Toast.LENGTH_SHORT).show()
                            }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2196F3)),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("Gửi phản hồi", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { reviewToReply = null }) {
                    Text("Hủy")
                }
            }
        )
    }
}

@Preview(showBackground = true)
@Composable
fun ManageReviewsScreenPreview() {
    ManageReviewsScreen(navController = rememberNavController())
}

package com.example.lap8

import android.widget.Toast
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Folder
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
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
import coil.compose.AsyncImage

@Composable
fun AdminProductScreen(navController: NavController, viewModel: ProductViewModel = viewModel()) {
    val products by viewModel.products.collectAsState()
    val context = LocalContext.current

    // State cho Form
    var id by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("") }
    var price by remember { mutableStateOf("") }
    var imageUrl by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var isEditing by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Dữ liệu sản phẩm",
            fontSize = 26.sp,
            fontWeight = FontWeight.Normal,
            modifier = Modifier.padding(top = 40.dp, bottom = 24.dp)
        )

        // Các trường nhập liệu
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            placeholder = { Text("Tên sản phẩm") },
            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
            singleLine = true,
            shape = RoundedCornerShape(8.dp)
        )

        OutlinedTextField(
            value = category,
            onValueChange = { category = it },
            placeholder = { Text("Loại sản phẩm") },
            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
            singleLine = true,
            shape = RoundedCornerShape(8.dp)
        )

        OutlinedTextField(
            value = price,
            onValueChange = { price = it },
            placeholder = { Text("Giá sản phẩm") },
            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            shape = RoundedCornerShape(8.dp)
        )

        OutlinedTextField(
            value = imageUrl,
            onValueChange = { imageUrl = it },
            placeholder = { Text("Đường dẫn hình ảnh") },
            leadingIcon = { Icon(Icons.Default.Folder, contentDescription = null, tint = Color.Black) },
            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
            singleLine = true,
            shape = RoundedCornerShape(8.dp)
        )

        // Ô nhập Giới thiệu sản phẩm (multiline)
        OutlinedTextField(
            value = description,
            onValueChange = { description = it },
            placeholder = { Text("Giới thiệu sản phẩm") },
            modifier = Modifier
                .fillMaxWidth()
                .height(110.dp)
                .padding(bottom = 16.dp),
            maxLines = 4,
            shape = RoundedCornerShape(8.dp)
        )

        // Nút Thêm/Cập nhật
        Button(
            onClick = {
                if (name.isNotEmpty() && category.isNotEmpty() && price.isNotEmpty()) {
                    val product = Product(
                        id = id,
                        name = name,
                        category = category,
                        price = price.toDoubleOrNull() ?: 0.0,
                        imageUrl = imageUrl,
                        description = description.trim()
                    )

                    if (isEditing) {
                        viewModel.updateProduct(product) { success ->
                            if (success) {
                                Toast.makeText(context, "Cập nhật thành công", Toast.LENGTH_SHORT).show()
                                isEditing = false
                                id = ""; name = ""; category = ""; price = ""; imageUrl = ""; description = ""
                            }
                        }
                    } else {
                        viewModel.addProduct(product) { success ->
                            if (success) {
                                Toast.makeText(context, "Thêm thành công", Toast.LENGTH_SHORT).show()
                                name = ""; category = ""; price = ""; imageUrl = ""; description = ""
                            }
                        }
                    }
                } else {
                    Toast.makeText(context, "Vui lòng nhập đủ thông tin", Toast.LENGTH_SHORT).show()
                }
            },
            modifier = Modifier.fillMaxWidth().height(50.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2196F3)),
            shape = RoundedCornerShape(8.dp)
        ) {
            Text(
                text = if (isEditing) "CẬP NHẬT SẢN PHẨM" else "THÊM SẢN PHẨM",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = "Danh sách sản phẩm:",
            fontWeight = FontWeight.Bold,
            fontSize = 18.sp,
            modifier = Modifier.padding(bottom = 8.dp)
        )

        // Danh sách sản phẩm
        LazyColumn(modifier = Modifier.fillMaxSize()) {
            items(products) { product ->
                ProductItem(
                    product = product,
                    onEdit = {
                        isEditing = true
                        id = product.id
                        name = product.name
                        category = product.category
                        price = product.price.toLong().toString()
                        imageUrl = product.imageUrl
                        description = product.description
                    },
                    onDelete = {
                        viewModel.deleteProduct(product.id)
                    }
                )
            }
        }
    }
}

@Composable
fun ProductItem(product: Product, onEdit: () -> Unit, onDelete: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        shape = RoundedCornerShape(8.dp),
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
                    .size(60.dp)
                    .clip(RoundedCornerShape(4.dp)),
                contentScale = ContentScale.Crop
            )

            Spacer(modifier = Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(text = "Tên sp: ${product.name}", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Spacer(modifier = Modifier.height(2.dp))
                Text(text = "Giá sp: ${product.price.toLong()} VNĐ", fontSize = 14.sp, color = Color(0xFFD32F2F))
                Spacer(modifier = Modifier.height(2.dp))
                Text(text = "Loại: ${product.category}", fontSize = 13.sp, color = Color.Gray)
                if (product.description.isNotBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Mô tả: ${product.description}",
                        fontSize = 12.sp,
                        color = Color.DarkGray,
                        maxLines = 2
                    )
                }
            }

            Column {
                IconButton(
                    onClick = onEdit,
                    modifier = Modifier.border(1.dp, Color(0xFFFFC107), RoundedCornerShape(4.dp)).size(36.dp)
                ) {
                    Icon(Icons.Default.Edit, contentDescription = "Sửa", tint = Color(0xFFFFC107), modifier = Modifier.size(20.dp))
                }
                Spacer(modifier = Modifier.height(8.dp))
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.border(1.dp, Color.Red, RoundedCornerShape(4.dp)).size(36.dp)
                ) {
                    Icon(Icons.Default.Delete, contentDescription = "Xóa", tint = Color.Red, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun AdminProductScreenPreview() {
    AdminProductScreen(navController = rememberNavController())
}

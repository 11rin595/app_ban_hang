package com.example.lap8

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

@Composable
fun SignIn(navController: NavController) {
    val context = LocalContext.current
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }

    // State cho Quên mật khẩu
    var showForgotPasswordDialog by remember { mutableStateOf(false) }
    var forgotPasswordEmail by remember { mutableStateOf("") }

    val firebaseAuth = FirebaseAuth.getInstance()
    val db = FirebaseFirestore.getInstance()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFFFFDF9)),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(260.dp)
                .background(Color(0xFF221111)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = " HANI.STUDIO ",
                color = Color.White,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = "Wellcome Back HANI.STUDIO!",
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF8B0000)
        )

        Spacer(modifier = Modifier.height(32.dp))

        OutlinedTextField(
            value = email,
            onValueChange = { email = it },
            placeholder = { Text("Email", color = Color(0xFFB00020)) },
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Color(0xFFB00020),
                unfocusedBorderColor = Color(0xFFB00020)
            ),
            modifier = Modifier.width(320.dp)
        )

        Spacer(modifier = Modifier.height(16.dp))

        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            placeholder = { Text("Mật Khẩu", color = Color(0xFFB00020)) },
            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = {
                IconButton(onClick = { passwordVisible = !passwordVisible }) {
                    Icon(
                        imageVector = if (passwordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                        contentDescription = if (passwordVisible) "Ẩn mật khẩu" else "Hiện mật khẩu",
                        tint = Color(0xFFB00020)
                    )
                }
            },
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Color(0xFFB00020),
                unfocusedBorderColor = Color(0xFFB00020)
            ),
            modifier = Modifier.width(320.dp)
        )

        Spacer(modifier = Modifier.height(6.dp))

        // Dòng Quên mật khẩu? canh phải ngay dưới ô nhập Password
        Row(
            modifier = Modifier.width(320.dp),
            horizontalArrangement = Arrangement.End
        ) {
            Text(
                text = "Quên mật khẩu?",
                color = Color(0xFFB00020),
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.clickable {
                    forgotPasswordEmail = email.trim()
                    showForgotPasswordDialog = true
                }
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Button(
            onClick = {
                if (email.isNotBlank() && password.isNotBlank()) {
                    isLoading = true
                    errorMessage = ""
                    firebaseAuth.signInWithEmailAndPassword(email.trim(), password)
                        .addOnCompleteListener { task ->
                            if (task.isSuccessful) {
                                val uid = firebaseAuth.currentUser?.uid
                                if (uid != null) {
                                    // Bắt buộc kiểm tra role trong collection "users" trên Firestore bằng uid
                                    db.collection("users").document(uid).get()
                                        .addOnSuccessListener { document ->
                                            isLoading = false
                                            val role = document.getString("role")?.trim()
                                            if (document.exists() && "admin".equals(role, ignoreCase = true)) {
                                                // CHỈ khi role == "admin" -> Điều hướng sang màn hình Admin Dashboard
                                                navController.navigate(Screen.AdminDashboard.rout) {
                                                    popUpTo(Screen.Signin.rout) { inclusive = true }
                                                }
                                            } else {
                                                // Khi role == "user" hoặc không tìm thấy role -> Điều hướng sang màn hình Khách hàng (Home)
                                                navController.navigate(Screen.Home.rout) {
                                                    popUpTo(Screen.Signin.rout) { inclusive = true }
                                                }
                                            }
                                        }
                                        .addOnFailureListener {
                                            isLoading = false
                                            // Nếu lỗi kết nối Firestore -> Mặc định điều hướng về màn hình Khách hàng
                                            navController.navigate(Screen.Home.rout) {
                                                popUpTo(Screen.Signin.rout) { inclusive = true }
                                            }
                                        }
                                } else {
                                    isLoading = false
                                    errorMessage = "Không tìm thấy UID của tài khoản."
                                }
                            } else {
                                isLoading = false
                                val exception = task.exception
                                errorMessage = when {
                                    exception?.message?.contains("password", ignoreCase = true) == true ->
                                        "Mật khẩu không chính xác."
                                    (exception?.message?.contains("no user record", ignoreCase = true) == true) ||
                                    (exception?.message?.contains("user-not-found", ignoreCase = true) == true) ->
                                        "Tài khoản không tồn tại."
                                    (exception?.message?.contains("badly formatted", ignoreCase = true) == true) ||
                                    (exception?.message?.contains("email", ignoreCase = true) == true) ->
                                        "Định dạng email không hợp lệ."
                                    else -> "Đăng nhập thất bại. Vui lòng kiểm tra lại thông tin."
                                }
                            }
                        }
                } else {
                    errorMessage = "Vui lòng nhập đầy đủ Email và Mật khẩu!"
                }
            },
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFB00020)),
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier
                .width(320.dp)
                .height(50.dp),
            enabled = !isLoading
        ) {
            if (isLoading) {
                CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp))
            } else {
                Text(
                    text = "ĐĂNG NHẬP",
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        if (errorMessage.isNotEmpty()) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = errorMessage,
                color = Color.Red,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(horizontal = 24.dp)
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = "Chưa có tài khoản?", color = Color.Gray, fontSize = 14.sp)
            Text(
                text = "Đăng ký ngay!",
                color = Color(0xFFB00020),
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                modifier = Modifier.clickable {
                    navController.navigate(Screen.Signup.rout)
                }
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text(text = "Hoặc đăng nhập bằng", color = Color.Gray, fontSize = 12.sp)

        Spacer(modifier = Modifier.height(16.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(24.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(Color.White),
                contentAlignment = Alignment.Center
            ) {
                Text("G", fontWeight = FontWeight.Bold, color = Color.Blue)
            }
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(Color.White),
                contentAlignment = Alignment.Center
            ) {
                Text("f", fontWeight = FontWeight.Bold, color = Color.Blue)
            }
        }
    }

    // Hộp thoại Quên mật khẩu
    if (showForgotPasswordDialog) {
        AlertDialog(
            onDismissRequest = { showForgotPasswordDialog = false },
            title = { Text(text = "Quên mật khẩu", fontWeight = FontWeight.Bold, fontSize = 18.sp) },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(text = "Nhập email của bạn để nhận liên kết đặt lại mật khẩu:", fontSize = 14.sp)
                    OutlinedTextField(
                        value = forgotPasswordEmail,
                        onValueChange = { forgotPasswordEmail = it },
                        placeholder = { Text("Email") },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val targetEmail = forgotPasswordEmail.trim()
                        if (targetEmail.isBlank()) {
                            Toast.makeText(context, "Vui lòng nhập địa chỉ email!", Toast.LENGTH_SHORT).show()
                            return@Button
                        }

                        firebaseAuth.sendPasswordResetEmail(targetEmail)
                            .addOnCompleteListener { task ->
                                if (task.isSuccessful) {
                                    Toast.makeText(
                                        context,
                                        "Đã gửi email đặt lại mật khẩu. Vui lòng kiểm tra hộp thư (cả mục Spam/Thư rác)!",
                                        Toast.LENGTH_LONG
                                    ).show()
                                    showForgotPasswordDialog = false
                                } else {
                                    val error = task.exception?.localizedMessage ?: "Gửi email thất bại"
                                    Toast.makeText(context, "Lỗi: $error", Toast.LENGTH_SHORT).show()
                                }
                            }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFB00020)),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("Gửi link", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showForgotPasswordDialog = false }) {
                    Text("Hủy")
                }
            }
        )
    }
}

@Preview(showBackground = true)
@Composable
fun SignInPreview() {
    SignIn(navController = rememberNavController())
}

package com.example.lap8

import androidx.lifecycle.ViewModel
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

class ProductViewModel : ViewModel() {
    private val db = FirebaseFirestore.getInstance()
    private val _products = MutableStateFlow<List<Product>>(emptyList())
    val products: StateFlow<List<Product>> = _products

    init {
        loadProducts()
    }

    // Lấy danh sách sản phẩm (Real-time updates)
    private fun loadProducts() {
        db.collection("products").addSnapshotListener { snapshot, error ->
            if (error != null) return@addSnapshotListener
            if (snapshot != null) {
                val productList = snapshot.documents.mapNotNull { doc ->
                    doc.toObject(Product::class.java)?.apply { id = doc.id }
                }
                _products.value = productList
            }
        }
    }

    // Thêm sản phẩm
    fun addProduct(product: Product, onComplete: (Boolean) -> Unit) {
        db.collection("products").add(product)
            .addOnSuccessListener { onComplete(true) }
            .addOnFailureListener { onComplete(false) }
    }

    // Sửa/Cập nhật sản phẩm
    fun updateProduct(product: Product, onComplete: (Boolean) -> Unit) {
        db.collection("products").document(product.id).set(product)
            .addOnSuccessListener { onComplete(true) }
            .addOnFailureListener { onComplete(false) }
    }

    // Xóa sản phẩm
    fun deleteProduct(productId: String) {
        db.collection("products").document(productId).delete()
    }
}

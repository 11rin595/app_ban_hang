package com.example.lap8

data class Product(
    var id: String = "",
    var name: String = "",
    var category: String = "",
    var price: Double = 0.0,
    var imageUrl: String = "",
    var description: String = ""
)

data class CartItem(
    val product: Product,
    var quantity: Int,
    var selectedSize: String = "M"
)

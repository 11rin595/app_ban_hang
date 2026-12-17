package com.example.lap8

data class ReviewItem(
    var id: String = "",
    var productName: String = "",
    var productSummary: String = "",
    var userEmail: String = "",
    var rating: Int = 5,
    var comment: String = "",
    var timestamp: String = "",
    var adminReply: String = ""
)

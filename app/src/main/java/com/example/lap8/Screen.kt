package com.example.lap8

sealed class Screen(val rout: String) {
    object Home : Screen(rout = "home")
    object Signin : Screen(rout = "signin")
    object Signup : Screen(rout = "signup")
    object AdminProduct : Screen(rout = "admin_product")
    object AdminDashboard : Screen(rout = "admin_dashboard")
    object ManageOrders : Screen(rout = "manage_orders")
    object ReportsStatistics : Screen(rout = "reports_statistics")
    object UserProduct : Screen(rout = "user_product")
    object Cart : Screen(rout = "cart")
    object MyOrders : Screen(rout = "my_orders")
    object ManageReviews : Screen(rout = "manage_reviews")
}
package com.example.lap8

sealed class Screen(val rout: String) {
    object Home : Screen(rout = "home")
    object Signin : Screen(rout = "signin")
    object Signup : Screen(rout = "signup")
    object AdminProduct : Screen(rout = "admin_product")
    object UserProduct : Screen(rout = "user_product")
}
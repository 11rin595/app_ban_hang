package com.example.lap8

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.lap8.ui.theme.Lap8Theme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            Lap8Theme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    Box(modifier = Modifier.padding(innerPadding).fillMaxSize()) {
                        Mynavigation()
                    }
                }
            }
        }
    }
}

@Composable
fun Mynavigation() {
    val navController = rememberNavController()
    NavHost(
        navController = navController,
        startDestination = Screen.Signin.rout
    ) {
        composable(Screen.Signin.rout) {
            SignIn(navController = navController)
        }
        composable(Screen.Home.rout) {
            HomeScreen(navController = navController)
        }
        composable(Screen.Signup.rout) {
            SignUp(navController = navController)
        }
        composable(Screen.AdminProduct.rout) {
            AdminProductScreen(navController = navController)
        }
        composable(Screen.AdminDashboard.rout) {
            AdminDashboardScreen(navController = navController)
        }
        composable(Screen.ManageOrders.rout) {
            ManageOrdersScreen(navController = navController)
        }
        composable(Screen.ReportsStatistics.rout) {
            ReportsStatisticsScreen(navController = navController)
        }
        composable(Screen.UserProduct.rout) {
            UserProductScreen(navController = navController)
        }
        composable(Screen.Cart.rout) {
            CartScreen(navController = navController)
        }
        composable(Screen.MyOrders.rout) {
            MyOrdersScreen(navController = navController)
        }
        composable(Screen.ManageReviews.rout) {
            ManageReviewsScreen(navController = navController)
        }
    }
}

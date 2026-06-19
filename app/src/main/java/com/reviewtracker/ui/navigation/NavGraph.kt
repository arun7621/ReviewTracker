package com.reviewtracker.ui.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.reviewtracker.ui.screens.addorder.AddOrderScreen
import com.reviewtracker.ui.screens.home.HomeScreen
import com.reviewtracker.ui.screens.orderdetail.OrderDetailScreen
import com.reviewtracker.ui.screens.settings.SettingsScreen

object Routes {
    const val HOME = "home"
    const val ADD_ORDER = "add_order"
    const val ADD_ORDER_PREFILL = "add_order?productName={productName}&deliveryDate={deliveryDate}&amountPaid={amountPaid}"
    const val ORDER_DETAIL = "order_detail/{orderId}"
    const val SETTINGS = "settings"
    const val AMAZON_SYNC = "amazon_sync"
}

@Composable
fun NavGraph(navController: NavHostController) {
    NavHost(
        navController = navController,
        startDestination = Routes.HOME
    ) {
        composable(Routes.HOME) {
            HomeScreen(
                onAddOrder = { navController.navigate(Routes.ADD_ORDER) },
                onOrderClick = { orderId ->
                    navController.navigate("order_detail/$orderId")
                },
                onSettingsClick = { navController.navigate(Routes.SETTINGS) },
                onAmazonSyncClick = { navController.navigate(Routes.AMAZON_SYNC) }
            )
        }

        composable(
            route = "add_order?productName={productName}&deliveryDate={deliveryDate}&amountPaid={amountPaid}",
            arguments = listOf(
                navArgument("productName") {
                    type = NavType.StringType
                    defaultValue = ""
                },
                navArgument("deliveryDate") {
                    type = NavType.LongType
                    defaultValue = 0L
                },
                navArgument("amountPaid") {
                    type = NavType.FloatType
                    defaultValue = 0f
                }
            )
        ) { backStackEntry ->
            val productName = backStackEntry.arguments?.getString("productName")?.ifEmpty { null }
            val deliveryDate = backStackEntry.arguments?.getLong("deliveryDate")?.let {
                if (it > 0L) it else null
            }
            val amountPaid = backStackEntry.arguments?.getFloat("amountPaid")?.let {
                if (it > 0f) it.toDouble() else null
            }
            AddOrderScreen(
                onBack = { navController.popBackStack(Routes.HOME, false) },
                prefilledProductName = productName,
                prefilledDeliveryDate = deliveryDate,
                prefilledAmountPaid = amountPaid
            )
        }

        composable(Routes.ADD_ORDER) {
            AddOrderScreen(
                onBack = { navController.popBackStack() }
            )
        }

        composable(
            route = Routes.ORDER_DETAIL,
            arguments = listOf(
                navArgument("orderId") { type = NavType.IntType }
            )
        ) {
            OrderDetailScreen(
                onBack = { navController.popBackStack() }
            )
        }

        composable(Routes.SETTINGS) {
            SettingsScreen(
                onBack = { navController.popBackStack() }
            )
        }
        composable(Routes.AMAZON_SYNC) {
            com.reviewtracker.ui.screens.amazon.AmazonSyncScreen(
                onBack = { navController.popBackStack() },
                onOrderSelected = { order ->
                    val encodedName = android.net.Uri.encode(order.productName)
                    navController.navigate("add_order?productName=$encodedName&deliveryDate=${order.orderDateMillis}&amountPaid=${order.price}")
                }
            )
        }
    }
}

package com.reviewtracker

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.rememberNavController
import com.reviewtracker.notification.AmazonNotificationListener
import com.reviewtracker.ui.navigation.NavGraph
import com.reviewtracker.ui.theme.*
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.reviewtracker.worker.AmazonSyncWorker
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.Calendar
import java.util.concurrent.TimeUnit

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Schedule Amazon Background Sync
        scheduleAmazonSync()

        setContent {
            ReviewTrackerTheme {
                val navController = rememberNavController()
                var pendingProducts by remember { mutableStateOf<List<String>>(emptyList()) }
                var currentProductIndex by remember { mutableIntStateOf(0) }

                // Check for pending Amazon notifications
                LaunchedEffect(Unit) {
                    val prefs = getSharedPreferences("amazon_notifications", MODE_PRIVATE)
                    val products = AmazonNotificationListener.getPendingProducts(prefs)
                    if (products.isNotEmpty()) {
                        pendingProducts = products
                        currentProductIndex = 0
                    }
                }

                Box(modifier = Modifier.fillMaxSize()) {
                    NavGraph(navController = navController)

                    // Amazon detection popup
                    if (pendingProducts.isNotEmpty() && currentProductIndex < pendingProducts.size) {
                        val productInfo = pendingProducts[currentProductIndex]
                        val parts = productInfo.split("::")
                        val type = parts.getOrNull(0) ?: "ORDERED"
                        val productName = parts.getOrNull(1) ?: "Unknown Product"

                        AlertDialog(
                            onDismissRequest = {
                                currentProductIndex++
                                if (currentProductIndex >= pendingProducts.size) {
                                    val prefs = getSharedPreferences("amazon_notifications", MODE_PRIVATE)
                                    AmazonNotificationListener.clearPendingProducts(prefs)
                                    pendingProducts = emptyList()
                                }
                            },
                            title = {
                                Text(
                                    if (type == "DELIVERED") "📦 Delivery Detected!" else "🛒 New Order Detected!",
                                    color = Amber500,
                                    fontWeight = FontWeight.Bold
                                )
                            },
                            text = {
                                Text(
                                    "\"$productName\"\n\nAdd this to ReviewTracker?",
                                    color = TextSecondary
                    
                                )
                            },
                            confirmButton = {
                                Button(
                                    onClick = {
                                        val encodedName = URLEncoder.encode(productName, StandardCharsets.UTF_8.toString())
                                        val deliveryDate = if (type == "DELIVERED") System.currentTimeMillis() else 0L
                                        navController.navigate("add_order?productName=$encodedName&deliveryDate=$deliveryDate")

                                        currentProductIndex++
                                        if (currentProductIndex >= pendingProducts.size) {
                                            val prefs = getSharedPreferences("amazon_notifications", MODE_PRIVATE)
                                            AmazonNotificationListener.clearPendingProducts(prefs)
                                            pendingProducts = emptyList()
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Amber500,
                                        contentColor = DarkSurface
                                    ),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text("Add to Tracker", fontWeight = FontWeight.Bold)
                                }
                            },
                            dismissButton = {
                                TextButton(onClick = {
                                    currentProductIndex++
                                    if (currentProductIndex >= pendingProducts.size) {
                                        val prefs = getSharedPreferences("amazon_notifications", MODE_PRIVATE)
                                        AmazonNotificationListener.clearPendingProducts(prefs)
                                        pendingProducts = emptyList()
                                    }
                                }) {
                                    Text("Skip", color = TextMuted)
                                }
                            },
                            containerColor = DarkSurfaceVariant
                        )
                    }
                }
            }
        }
    }

    private fun scheduleAmazonSync() {
        val calendar = Calendar.getInstance()
        val currentHour = calendar.get(Calendar.HOUR_OF_DAY)
        val targetHour = if (currentHour < 9) 9 else if (currentHour < 21) 21 else 33
        
        calendar.set(Calendar.HOUR_OF_DAY, targetHour % 24)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        
        var delay = calendar.timeInMillis - System.currentTimeMillis()
        if (delay < 0) {
            delay += TimeUnit.DAYS.toMillis(1)
        }

        val syncRequest = PeriodicWorkRequestBuilder<AmazonSyncWorker>(12, TimeUnit.HOURS)
            .setInitialDelay(delay, TimeUnit.MILLISECONDS)
            .build()
            
        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            "amazon_sync",
            ExistingPeriodicWorkPolicy.KEEP,
            syncRequest
        )
    }
}

package com.reviewtracker.worker

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.webkit.CookieManager
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.reviewtracker.data.amazon.AmazonOrderDto
import com.reviewtracker.data.amazon.AmazonScraper
import com.reviewtracker.data.amazon.AmazonScraperInterface
import com.reviewtracker.data.database.AppDatabase
import com.reviewtracker.data.model.OrderStatus
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

class AmazonSyncWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result = withContext(Dispatchers.Main) {
        try {
            // Check if we have cookies for Amazon.in
            val cookies = CookieManager.getInstance().getCookie("https://www.amazon.in/")
            if (cookies == null || !cookies.contains("session-id")) {
                return@withContext Result.success() // Not logged in, skip silently
            }

            val dao = AppDatabase.getDatabase(applicationContext).orderDao()

            val deferredOrders = CompletableDeferred<List<AmazonOrderDto>>()

            val scraperInterface = AmazonScraperInterface { orders ->
                deferredOrders.complete(orders)
            }

            val webView = WebView(applicationContext)
            webView.settings.javaScriptEnabled = true
            webView.settings.domStorageEnabled = true
            webView.addJavascriptInterface(scraperInterface, "AndroidScraper")

            webView.webViewClient = object : WebViewClient() {
                override fun onPageFinished(view: WebView?, url: String?) {
                    super.onPageFinished(view, url)
                    // Wait a moment for JS to render, then scrape
                    Handler(Looper.getMainLooper()).postDelayed({
                        view?.evaluateJavascript(AmazonScraper.SCRAPE_SCRIPT, null)
                    }, 2000)
                }
            }
            webView.loadUrl("https://www.amazon.in/your-orders/orders")

            // Wait for results with a timeout
            val scrapedOrders = withContext(Dispatchers.IO) {
                try {
                    kotlinx.coroutines.withTimeout(30000) {
                        deferredOrders.await()
                    }
                } catch (e: Exception) {
                    emptyList()
                }
            }

            // Now update matching orders in the database
            withContext(Dispatchers.IO) {
                val pendingOrders = dao.getAllOrdersOnce()
                    .filter { it.status == OrderStatus.ORDERED }

                scrapedOrders.forEach { dto ->
                    if (dto.isDelivered) {
                        val matchingOrder = pendingOrders.find {
                            it.productName.equals(dto.productName, ignoreCase = true) ||
                            (it.notes?.contains(dto.orderId) == true && dto.orderId.isNotBlank())
                        }

                        if (matchingOrder != null) {
                            val deliveryTime = dto.orderDateMillis
                            val returnWindowEnd = deliveryTime + (matchingOrder.returnWindowDays * 24 * 60 * 60 * 1000L)
                            dao.updateOrder(
                                matchingOrder.copy(
                                    deliveryDate = deliveryTime,
                                    returnWindowEndDate = returnWindowEnd,
                                    status = OrderStatus.DELIVERED
                                )
                            )
                        }
                    }
                }
            }

            webView.destroy()
            Result.success()
        } catch (e: Exception) {
            e.printStackTrace()
            Result.retry()
        }
    }
}

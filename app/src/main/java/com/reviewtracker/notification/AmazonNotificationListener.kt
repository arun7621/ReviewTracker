package com.reviewtracker.notification

import android.content.SharedPreferences
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log
import androidx.core.content.edit

class AmazonNotificationListener : NotificationListenerService() {

    companion object {
        private const val TAG = "AmazonNotifListener"
        private const val PREFS_NAME = "amazon_notifications"
        private const val KEY_PENDING_PRODUCTS = "pending_products"

        // Amazon Shopping app package names (India + Global)
        private val AMAZON_PACKAGES = setOf(
            "in.amazon.mShop.android.shopping",
            "com.amazon.mShop.android.shopping",
            "com.amazon.avod.thirdpartyclient"
        )

        // Keywords that indicate delivery
        private val DELIVERY_KEYWORDS = listOf(
            "delivered", "has been delivered", "was delivered",
            "out for delivery", "arriving today"
        )

        private val ORDER_KEYWORDS = listOf(
            "order", "placed", "confirmed", "shipped"
        )

        fun getPendingProducts(prefs: SharedPreferences): List<String> {
            val raw = prefs.getString(KEY_PENDING_PRODUCTS, "") ?: ""
            return if (raw.isEmpty()) emptyList() else raw.split("|||")
        }

        fun clearPendingProducts(prefs: SharedPreferences) {
            prefs.edit { putString(KEY_PENDING_PRODUCTS, "") }
        }

        fun addPendingProduct(prefs: SharedPreferences, productInfo: String) {
            val existing = getPendingProducts(prefs).toMutableList()
            if (productInfo !in existing) {
                existing.add(productInfo)
                prefs.edit { putString(KEY_PENDING_PRODUCTS, existing.joinToString("|||")) }
            }
        }
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        sbn ?: return
        val packageName = sbn.packageName ?: return

        if (packageName !in AMAZON_PACKAGES) return

        val extras = sbn.notification?.extras ?: return
        val title = extras.getCharSequence("android.title")?.toString() ?: ""
        val text = extras.getCharSequence("android.text")?.toString() ?: ""
        val bigText = extras.getCharSequence("android.bigText")?.toString() ?: ""

        val fullText = "$title $text $bigText".lowercase()

        Log.d(TAG, "Amazon notification: title=$title, text=$text")

        val isDelivery = DELIVERY_KEYWORDS.any { it in fullText }
        val isOrder = ORDER_KEYWORDS.any { it in fullText }

        if (isDelivery || isOrder) {
            // Extract product name from notification
            val productName = extractProductName(title, text, bigText)
            val type = if (isDelivery) "DELIVERED" else "ORDERED"
            val productInfo = "$type::$productName::${System.currentTimeMillis()}"

            val prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
            addPendingProduct(prefs, productInfo)

            Log.d(TAG, "Queued Amazon event: $productInfo")
        }
    }

    private fun extractProductName(title: String, text: String, bigText: String): String {
        // Try to extract product name from notification text
        // Amazon notifications typically have format:
        // "Your order of [Product Name] has been delivered"
        // or "Delivered: [Product Name]"
        // or title contains product info

        val patterns = listOf(
            Regex("(?:order of |ordered )(.+?)(?:\\s*has been|\\s*was|\\s*is)", RegexOption.IGNORE_CASE),
            Regex("(?:delivered|delivery)[:.]?\\s*(.+?)(?:\\.|$)", RegexOption.IGNORE_CASE),
            Regex("\"(.+?)\""),
            Regex("'(.+?)'")
        )

        val searchText = "$text $bigText"
        for (pattern in patterns) {
            val match = pattern.find(searchText)
            if (match != null && match.groupValues[1].length > 3) {
                return match.groupValues[1].trim().take(100)
            }
        }

        // Fallback: use the text content, cleaned up
        val fallback = text.ifEmpty { bigText }.ifEmpty { title }
        return fallback.take(100).trim()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        // No action needed
    }
}

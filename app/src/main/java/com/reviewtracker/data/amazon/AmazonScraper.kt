package com.reviewtracker.data.amazon

import android.webkit.JavascriptInterface
import org.json.JSONArray
import java.text.SimpleDateFormat
import java.util.Locale

class AmazonScraperInterface(
    private val onResult: (List<AmazonOrderDto>) -> Unit
) {
    @JavascriptInterface
    fun onOrdersScraped(jsonString: String) {
        try {
            val jsonArray = JSONArray(jsonString)
            val orders = mutableListOf<AmazonOrderDto>()
            for (i in 0 until jsonArray.length()) {
                val obj = jsonArray.getJSONObject(i)
                orders.add(
                    AmazonOrderDto(
                        orderId = obj.optString("orderId", ""),
                        productName = obj.optString("productName", "Unknown Product"),
                        price = parsePrice(obj.optString("price", "0")),
                        orderDateMillis = parseDate(obj.optString("orderDate", "")),
                        deliveryStatus = obj.optString("deliveryStatus", ""),
                        isDelivered = obj.optString("deliveryStatus", "").lowercase().contains("delivered")
                    )
                )
            }
            onResult(orders)
        } catch (e: Exception) {
            e.printStackTrace()
            onResult(emptyList())
        }
    }

    private fun parsePrice(priceStr: String): Double {
        return priceStr.replace(Regex("[^\\d.]"), "").toDoubleOrNull() ?: 0.0
    }

    private fun parseDate(dateStr: String): Long {
        if (dateStr.isBlank()) return System.currentTimeMillis()
        val lowerDate = dateStr.lowercase(java.util.Locale.ENGLISH)

        // Try to match days of the week like "Arriving Saturday"
        val daysOfWeek = mapOf(
            "sunday" to java.util.Calendar.SUNDAY,
            "monday" to java.util.Calendar.MONDAY,
            "tuesday" to java.util.Calendar.TUESDAY,
            "wednesday" to java.util.Calendar.WEDNESDAY,
            "thursday" to java.util.Calendar.THURSDAY,
            "friday" to java.util.Calendar.FRIDAY,
            "saturday" to java.util.Calendar.SATURDAY
        )

        for ((dayName, dayConstant) in daysOfWeek) {
            if (lowerDate.contains(dayName)) {
                val calendar = java.util.Calendar.getInstance()
                val currentDay = calendar.get(java.util.Calendar.DAY_OF_WEEK)
                var daysToAdd = dayConstant - currentDay
                if (daysToAdd <= 0) {
                    daysToAdd += 7 // Next occurrence
                }
                calendar.add(java.util.Calendar.DAY_OF_YEAR, daysToAdd)
                return calendar.timeInMillis
            }
        }

        return try {
            // Try multiple date formats Amazon India uses
            val formats = listOf(
                SimpleDateFormat("d MMMM yyyy", Locale.ENGLISH),
                SimpleDateFormat("d MMM yyyy", Locale.ENGLISH),
                SimpleDateFormat("dd-MM-yyyy", Locale.ENGLISH),
                SimpleDateFormat("MMMM d, yyyy", Locale.ENGLISH),
                SimpleDateFormat("d MMMM", Locale.ENGLISH),
                SimpleDateFormat("d MMM", Locale.ENGLISH)
            )
            
            // Clean string before parsing
            val cleanStr = dateStr
                .replace(Regex("Arriving|Delivered|Expected|by|on", RegexOption.IGNORE_CASE), "")
                .trim()
                
            for (format in formats) {
                try {
                    val date = format.parse(cleanStr)
                    if (date != null) {
                        val calendar = java.util.Calendar.getInstance()
                        val currentYear = calendar.get(java.util.Calendar.YEAR)
                        calendar.time = date
                        
                        // If format didn't have year (defaults to 1970)
                        if (calendar.get(java.util.Calendar.YEAR) == 1970) {
                            calendar.set(java.util.Calendar.YEAR, currentYear)
                        }
                        
                        return calendar.timeInMillis
                    }
                } catch (_: Exception) { }
            }
            System.currentTimeMillis()
        } catch (e: Exception) {
            System.currentTimeMillis()
        }
    }
}

object AmazonScraper {

    val SCRAPE_SCRIPT = """
        (function() {
            try {
                let orders = [];
                
                let allElements = document.querySelectorAll('span, div, h1, h2, h3, h4, b, strong, p, a');
                
                // 3. Get Delivery Date / Status
                let status = 'Unknown';
                let date = '';
                
                // Scan all elements for date/status. Looking for short text indicating arrival/delivery.
                for (let i = 0; i < allElements.length; i++) {
                    let text = allElements[i].innerText;
                    if (text) {
                        text = text.trim();
                        let lower = text.toLowerCase();
                        if ((lower.startsWith('arriving ') || 
                             lower.startsWith('delivered ') || 
                             lower.startsWith('expected ')) && text.length < 40) {
                            status = text;
                            date = text;
                            break;
                        }
                    }
                }
                
                // 1. Get Product Name
                let name = 'Unknown Product';
                // Strategy: look for "Sold by:". The name is usually the line right above it.
                for (let i = 0; i < allElements.length; i++) {
                    let text = allElements[i].innerText;
                    if (text && text.includes('Sold by:')) {
                        let lines = text.split('\n');
                        for (let j = 0; j < lines.length; j++) {
                            if (lines[j].includes('Sold by:')) {
                                if (j > 0 && lines[j-1].trim().length > 3) {
                                    name = lines[j-1].trim();
                                    break;
                                }
                            }
                        }
                        if (name !== 'Unknown Product') break;
                    }
                }
                
                // Fallback for Product Name: find the first product link
                if (name === 'Unknown Product') {
                    let nameEl = document.querySelector('a[href*="/dp/"], a[href*="/gp/product/"], .yohtmlc-product-title');
                    if (nameEl) {
                        name = nameEl.innerText.trim();
                        let lines = name.split('\n');
                        if (lines.length > 0) name = lines[0].trim();
                    }
                }
                
                // Clean up name
                if (name.includes('Sold by:')) {
                    name = name.split('Sold by:')[0].trim();
                }
                
                // 2. Get Grand Total
                let price = '0';
                let summaryContainer = document.querySelector('#od-subtotals');
                if (summaryContainer) {
                    let rows = summaryContainer.querySelectorAll('.a-row');
                    rows.forEach(row => {
                        if (row.innerText.toLowerCase().includes('grand total')) {
                            let priceEl = row.querySelector('.a-span-last, .a-text-right, .a-color-price');
                            if (priceEl) {
                                price = priceEl.innerText.trim();
                            } else {
                                price = row.innerText.replace(/.*Grand Total:/i, '').trim();
                            }
                        }
                    });
                }
                
                // Fallback for Grand Total
                if (price === '0') {
                    // Try searching all text for Grand Total
                    for (let i = 0; i < allElements.length; i++) {
                        let row = allElements[i];
                        let text = row.innerText;
                        if (text && text.toLowerCase().includes('grand total') && text.length < 100) {
                            let priceEl = row.querySelector('.a-color-price, .a-span-last');
                            if (priceEl) {
                                price = priceEl.innerText.trim();
                            } else {
                                // Extract price using regex if it's in the same text node
                                let match = text.match(/Grand Total:?\s*(₹?\s*[\d,]+\.?\d*)/i);
                                if (match && match[1]) {
                                    price = match[1].trim();
                                }
                            }
                        }
                    }
                }

                if (name !== 'Unknown Product' || price !== '0') {
                    orders.push({
                        orderId: '',
                        productName: name.substring(0, 150),
                        price: price,
                        deliveryStatus: status,
                        orderDate: date
                    });
                }

                AndroidScraper.onOrdersScraped(JSON.stringify(orders));
            } catch (e) {
                AndroidScraper.onOrdersScraped('[]');
            }
        })();
    """.trimIndent()
}

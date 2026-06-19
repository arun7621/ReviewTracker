package com.reviewtracker.data.amazon

data class AmazonOrderDto(
    val orderId: String,
    val productName: String,
    val price: Double,
    val orderDateMillis: Long,
    val deliveryStatus: String,
    val isDelivered: Boolean
)

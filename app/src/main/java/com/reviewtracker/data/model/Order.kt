package com.reviewtracker.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class OrderStatus {
    ORDERED,
    DELIVERED,
    REVIEW_POSTED,
    RETURN_WINDOW_CLOSED,
    REFUND_FORM_SUBMITTED,
    PAYMENT_RECEIVED
}

enum class RefundType {
    FULL,
    PARTIAL
}

@Entity(tableName = "orders")
data class Order(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val productName: String,
    val amountPaid: Double,
    val refundType: RefundType = RefundType.FULL,
    val deductionAmount: Double = 0.0,
    val orderDate: Long = System.currentTimeMillis(),
    val deliveryDate: Long? = null,
    val reviewReminderDays: Int = 3,
    val reviewPostedDate: Long? = null,
    val returnWindowDays: Int = 10,
    val returnWindowEndDate: Long? = null,
    val refundFormSubmittedDate: Long? = null,
    val paymentReceivedDate: Long? = null,
    val actualAmountReceived: Double? = null,
    val status: OrderStatus = OrderStatus.ORDERED,
    val notes: String? = null
) {
    val expectedRefund: Double
        get() = amountPaid - deductionAmount

    val profit: Double?
        get() = actualAmountReceived?.let { it - amountPaid }
}

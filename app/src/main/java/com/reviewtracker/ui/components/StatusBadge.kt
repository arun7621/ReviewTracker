package com.reviewtracker.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.reviewtracker.data.model.OrderStatus
import com.reviewtracker.ui.theme.*

@Composable
fun StatusBadge(status: OrderStatus, modifier: Modifier = Modifier) {
    val color by animateColorAsState(
        targetValue = getStatusColor(status),
        label = "statusColor"
    )

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = color.copy(alpha = 0.15f)
    ) {
        Text(
            text = getStatusLabel(status),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            color = color,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
fun UrgencyIndicator(
    daysLeft: Long,
    modifier: Modifier = Modifier
) {
    val color = when {
        daysLeft < 0 -> UrgentRed
        daysLeft <= 1 -> WarningOrange
        else -> SafeGreen
    }

    Box(
        modifier = modifier
            .size(8.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(color)
    )
}

fun getStatusColor(status: OrderStatus): Color = when (status) {
    OrderStatus.ORDERED -> StatusOrdered
    OrderStatus.DELIVERED -> StatusDelivered
    OrderStatus.REVIEW_POSTED -> StatusReviewPosted
    OrderStatus.RETURN_WINDOW_CLOSED -> StatusReturnClosed
    OrderStatus.REFUND_FORM_SUBMITTED -> StatusRefundPending
    OrderStatus.PAYMENT_RECEIVED -> StatusPaymentDone
}

fun getStatusLabel(status: OrderStatus): String = when (status) {
    OrderStatus.ORDERED -> "Ordered"
    OrderStatus.DELIVERED -> "Delivered"
    OrderStatus.REVIEW_POSTED -> "Review Posted"
    OrderStatus.RETURN_WINDOW_CLOSED -> "Return Closed"
    OrderStatus.REFUND_FORM_SUBMITTED -> "Payment Pending"
    OrderStatus.PAYMENT_RECEIVED -> "Completed"
}

fun getNextAction(status: OrderStatus): String = when (status) {
    OrderStatus.ORDERED -> "Waiting for delivery"
    OrderStatus.DELIVERED -> "Post review"
    OrderStatus.REVIEW_POSTED -> "Wait for return window"
    OrderStatus.RETURN_WINDOW_CLOSED -> "Submit refund form"
    OrderStatus.REFUND_FORM_SUBMITTED -> "Waiting for payment"
    OrderStatus.PAYMENT_RECEIVED -> "All done!"
}

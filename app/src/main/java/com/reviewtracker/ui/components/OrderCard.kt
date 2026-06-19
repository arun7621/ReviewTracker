package com.reviewtracker.ui.components

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.reviewtracker.data.model.Order
import com.reviewtracker.data.model.OrderStatus
import com.reviewtracker.ui.theme.*
import com.reviewtracker.util.DateUtils

@Composable
fun OrderCard(
    order: Order,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = DarkCard
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            // Top row: Product name + Status badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = order.productName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                StatusBadge(status = order.status)
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Amount info
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "Paid",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                    Text(
                        text = "₹${String.format("%.0f", order.amountPaid)}",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "Expected Back",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                    Text(
                        text = "₹${String.format("%.0f", order.expectedRefund)}",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Bold,
                        color = Amber500
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Deadline / next action row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val deadlineInfo = getDeadlineInfo(order)
                if (deadlineInfo != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        UrgencyIndicator(daysLeft = deadlineInfo.second)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = deadlineInfo.first,
                            style = MaterialTheme.typography.bodySmall,
                            color = when {
                                deadlineInfo.second < 0 -> UrgentRed
                                deadlineInfo.second <= 1 -> WarningOrange
                                else -> TextSecondary
                            }
                        )
                    }
                } else {
                    Text(
                        text = getNextAction(order.status),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = "View details",
                    tint = TextMuted,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

private fun getDeadlineInfo(order: Order): Pair<String, Long>? {
    return when (order.status) {
        OrderStatus.DELIVERED -> {
            val deliveryDate = order.deliveryDate ?: return null
            val reviewDeadline = DateUtils.addDays(deliveryDate, order.reviewReminderDays)
            val daysLeft = DateUtils.daysFromNow(reviewDeadline)
            "Review: ${DateUtils.getDeadlineText(reviewDeadline)}" to daysLeft
        }
        OrderStatus.REVIEW_POSTED -> {
            val returnEnd = order.returnWindowEndDate ?: return null
            val daysLeft = DateUtils.daysFromNow(returnEnd)
            "Return window: ${DateUtils.getDeadlineText(returnEnd)}" to daysLeft
        }
        OrderStatus.RETURN_WINDOW_CLOSED -> {
            "Submit refund form now!" to -1L
        }
        else -> null
    }
}

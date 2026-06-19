package com.reviewtracker.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.reviewtracker.data.model.Order
import com.reviewtracker.data.model.OrderStatus
import com.reviewtracker.ui.theme.*
import com.reviewtracker.util.DateUtils

data class TimelineStep(
    val label: String,
    val date: String?,
    val icon: ImageVector,
    val status: StepStatus,
    val color: Color
)

enum class StepStatus { COMPLETED, CURRENT, UPCOMING }

@Composable
fun OrderTimeline(
    order: Order,
    modifier: Modifier = Modifier
) {
    val steps = buildTimelineSteps(order)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(0.dp)
    ) {
        steps.forEachIndexed { index, step ->
            TimelineStepItem(
                step = step,
                isLast = index == steps.lastIndex
            )
        }
    }
}

@Composable
fun TimelineStepItem(
    step: TimelineStep,
    isLast: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
        verticalAlignment = Alignment.Top
    ) {
        // Timeline line + dot
        Column(
            modifier = Modifier.width(40.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                modifier = Modifier.size(32.dp),
                shape = CircleShape,
                color = when (step.status) {
                    StepStatus.COMPLETED -> step.color.copy(alpha = 0.2f)
                    StepStatus.CURRENT -> step.color.copy(alpha = 0.3f)
                    StepStatus.UPCOMING -> Color(0xFF333333)
                }
            ) {
                Icon(
                    imageVector = step.icon,
                    contentDescription = step.label,
                    tint = when (step.status) {
                        StepStatus.COMPLETED -> step.color
                        StepStatus.CURRENT -> step.color
                        StepStatus.UPCOMING -> TextMuted
                    },
                    modifier = Modifier
                        .padding(6.dp)
                        .size(20.dp)
                )
            }

            if (!isLast) {
                val lineColor = when (step.status) {
                    StepStatus.COMPLETED -> step.color.copy(alpha = 0.3f)
                    else -> Color(0xFF333333)
                }
                Canvas(
                    modifier = Modifier
                        .width(2.dp)
                        .height(40.dp)
                ) {
                    val pathEffect = if (step.status != StepStatus.COMPLETED) {
                        PathEffect.dashPathEffect(floatArrayOf(8f, 8f))
                    } else null

                    drawLine(
                        color = lineColor,
                        start = Offset(size.width / 2, 0f),
                        end = Offset(size.width / 2, size.height),
                        strokeWidth = 2f,
                        pathEffect = pathEffect
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        // Content
        Column(
            modifier = Modifier.padding(bottom = if (!isLast) 16.dp else 0.dp)
        ) {
            Text(
                text = step.label,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = if (step.status == StepStatus.CURRENT) FontWeight.Bold else FontWeight.Medium,
                color = when (step.status) {
                    StepStatus.COMPLETED -> TextPrimary
                    StepStatus.CURRENT -> step.color
                    StepStatus.UPCOMING -> TextMuted
                }
            )
            if (step.date != null) {
                Text(
                    text = step.date,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        }
    }
}

private fun buildTimelineSteps(order: Order): List<TimelineStep> {
    val currentOrdinal = order.status.ordinal

    return listOf(
        TimelineStep(
            label = "Ordered",
            date = DateUtils.formatDate(order.orderDate),
            icon = Icons.Rounded.ShoppingCart,
            status = when {
                currentOrdinal > 0 -> StepStatus.COMPLETED
                currentOrdinal == 0 -> StepStatus.CURRENT
                else -> StepStatus.UPCOMING
            },
            color = StatusOrdered
        ),
        TimelineStep(
            label = "Delivered",
            date = order.deliveryDate?.let { DateUtils.formatDate(it) },
            icon = Icons.Rounded.LocalShipping,
            status = when {
                currentOrdinal > 1 -> StepStatus.COMPLETED
                currentOrdinal == 1 -> StepStatus.CURRENT
                else -> StepStatus.UPCOMING
            },
            color = StatusDelivered
        ),
        TimelineStep(
            label = "Review Posted",
            date = order.reviewPostedDate?.let { DateUtils.formatDate(it) },
            icon = Icons.Rounded.RateReview,
            status = when {
                currentOrdinal > 2 -> StepStatus.COMPLETED
                currentOrdinal == 2 -> StepStatus.CURRENT
                else -> StepStatus.UPCOMING
            },
            color = StatusReviewPosted
        ),
        TimelineStep(
            label = "Return Window Closed",
            date = order.returnWindowEndDate?.let {
                if (currentOrdinal >= 3) "Closed on ${DateUtils.formatDate(it)}"
                else "Closes on ${DateUtils.formatDate(it)}"
            },
            icon = Icons.Rounded.Lock,
            status = when {
                currentOrdinal > 3 -> StepStatus.COMPLETED
                currentOrdinal == 3 -> StepStatus.CURRENT
                else -> StepStatus.UPCOMING
            },
            color = StatusReturnClosed
        ),
        TimelineStep(
            label = "Refund Form Submitted",
            date = order.refundFormSubmittedDate?.let { DateUtils.formatDate(it) },
            icon = Icons.Rounded.Description,
            status = when {
                currentOrdinal > 4 -> StepStatus.COMPLETED
                currentOrdinal == 4 -> StepStatus.CURRENT
                else -> StepStatus.UPCOMING
            },
            color = StatusRefundPending
        ),
        TimelineStep(
            label = "Payment Received",
            date = order.paymentReceivedDate?.let {
                "₹${String.format("%.0f", order.actualAmountReceived ?: 0.0)} on ${DateUtils.formatDate(it)}"
            },
            icon = Icons.Rounded.CheckCircle,
            status = when {
                currentOrdinal >= 5 -> StepStatus.COMPLETED
                else -> StepStatus.UPCOMING
            },
            color = StatusPaymentDone
        )
    )
}

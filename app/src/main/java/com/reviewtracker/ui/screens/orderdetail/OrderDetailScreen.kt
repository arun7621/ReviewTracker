package com.reviewtracker.ui.screens.orderdetail

import androidx.compose.animation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.reviewtracker.data.model.OrderStatus
import com.reviewtracker.data.model.RefundType
import com.reviewtracker.ui.components.*
import com.reviewtracker.ui.theme.*
import com.reviewtracker.util.DateUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrderDetailScreen(
    onBack: () -> Unit,
    viewModel: OrderDetailViewModel = viewModel()
) {
    val order by viewModel.order.collectAsStateWithLifecycle()
    val deleted by viewModel.deleted.collectAsStateWithLifecycle()

    var showDatePicker by remember { mutableStateOf(false) }
    var showPaymentDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(deleted) {
        if (deleted) onBack()
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = System.currentTimeMillis()
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let {
                        viewModel.markDelivered(it)
                    }
                    showDatePicker = false
                }) { Text("OK", color = Amber500) }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        ) {
            DatePicker(
                state = datePickerState,
                colors = DatePickerDefaults.colors(
                    containerColor = DarkSurfaceVariant,
                    selectedDayContainerColor = Amber500,
                    todayDateBorderColor = Amber500
                )
            )
        }
    }

    if (showPaymentDialog) {
        var paymentAmount by remember {
            mutableStateOf(
                String.format("%.0f", order?.expectedRefund ?: 0.0)
            )
        }
        AlertDialog(
            onDismissRequest = { showPaymentDialog = false },
            title = { Text("Payment Received", color = TextPrimary) },
            text = {
                Column {
                    Text(
                        "Expected: ₹${String.format("%.0f", order?.expectedRefund ?: 0.0)}",
                        color = TextSecondary,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = paymentAmount,
                        onValueChange = { paymentAmount = it.filter { c -> c.isDigit() || c == '.' } },
                        label = { Text("Actual Amount Received (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Amber500,
                            focusedLabelColor = Amber500,
                            cursorColor = Amber500,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        ),
                        shape = RoundedCornerShape(12.dp)
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    paymentAmount.toDoubleOrNull()?.let {
                        viewModel.markPaymentReceived(it)
                    }
                    showPaymentDialog = false
                }) { Text("Confirm", color = Amber500) }
            },
            dismissButton = {
                TextButton(onClick = { showPaymentDialog = false }) {
                    Text("Cancel", color = TextSecondary)
                }
            },
            containerColor = DarkSurfaceVariant
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete Order?", color = TextPrimary) },
            text = {
                Text(
                    "This will permanently delete \"${order?.productName}\". This cannot be undone.",
                    color = TextSecondary
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteOrder()
                    showDeleteConfirm = false
                }) { Text("Delete", color = UrgentRed) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancel", color = TextSecondary)
                }
            },
            containerColor = DarkSurfaceVariant
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Order Details", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { showDeleteConfirm = true }) {
                        Icon(Icons.Rounded.Delete, "Delete", tint = UrgentRed.copy(alpha = 0.7f))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = DarkSurface,
                    titleContentColor = TextPrimary,
                    navigationIconContentColor = TextSecondary
                )
            )
        },
        containerColor = DarkSurface
    ) { padding ->
        val currentOrder = order
        if (currentOrder == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = Amber500)
            }
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Product header
            Card(
                colors = CardDefaults.cardColors(containerColor = DarkCard),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            currentOrder.productName,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        StatusBadge(currentOrder.status)
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Financial info
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        FinancialItem("Paid", "₹${String.format("%.0f", currentOrder.amountPaid)}", TextPrimary)
                        FinancialItem(
                            "Deduction",
                            if (currentOrder.refundType == RefundType.PARTIAL) "-₹${String.format("%.0f", currentOrder.deductionAmount)}" else "₹0",
                            if (currentOrder.deductionAmount > 0) UrgentRed else SafeGreen
                        )
                        FinancialItem("Expected", "₹${String.format("%.0f", currentOrder.expectedRefund)}", Amber500)
                        if (currentOrder.actualAmountReceived != null) {
                            FinancialItem(
                                "Received",
                                "₹${String.format("%.0f", currentOrder.actualAmountReceived)}",
                                SafeGreen
                            )
                        }
                    }
                }
            }

            // Timeline
            Card(
                colors = CardDefaults.cardColors(containerColor = DarkCard),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        "Timeline",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    OrderTimeline(order = currentOrder)
                }
            }

            // Action buttons based on status
            ActionSection(
                order = currentOrder,
                onMarkDelivered = { showDatePicker = true },
                onMarkReviewPosted = { viewModel.markReviewPosted() },
                onMarkReturnClosed = { viewModel.markReturnWindowClosed() },
                onMarkRefundSubmitted = { viewModel.markRefundFormSubmitted() },
                onMarkPaymentReceived = { showPaymentDialog = true }
            )

            // Notes
            if (!currentOrder.notes.isNullOrBlank()) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = DarkCard),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text(
                            "Notes",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            currentOrder.notes!!,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

@Composable
private fun FinancialItem(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextMuted)
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = color
        )
    }
}

@Composable
private fun ActionSection(
    order: com.reviewtracker.data.model.Order,
    onMarkDelivered: () -> Unit,
    onMarkReviewPosted: () -> Unit,
    onMarkReturnClosed: () -> Unit,
    onMarkRefundSubmitted: () -> Unit,
    onMarkPaymentReceived: () -> Unit
) {
    if (order.status == OrderStatus.REVIEW_POSTED) {
        val returnWindowEnd = order.returnWindowEndDate
        val dateStr = if (returnWindowEnd != null) DateUtils.formatDate(returnWindowEnd) else "unknown date"
        Card(
            colors = CardDefaults.cardColors(containerColor = Amber500.copy(alpha = 0.1f)),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(Icons.Rounded.PendingActions, contentDescription = null, tint = Amber500)
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    "Waiting for return window to close\n($dateStr)",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Amber500,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
            }
        }
        return
    }

    val isOrdered = order.status == OrderStatus.ORDERED

    var buttonText = ""
    var buttonAction: () -> Unit = {}
    var buttonColor = Color.Transparent
    var isEnabled = true

    when (order.status) {
        OrderStatus.ORDERED -> {
            buttonText = "📦 Mark as Delivered"
            buttonAction = onMarkDelivered
            buttonColor = StatusDelivered
        }
        OrderStatus.DELIVERED -> {
            buttonText = "⭐ Mark Review Posted"
            buttonAction = onMarkReviewPosted
            buttonColor = StatusReviewPosted
        }
        OrderStatus.RETURN_WINDOW_CLOSED -> {
            buttonText = "📋 Mark Refund Form Submitted"
            buttonAction = onMarkRefundSubmitted
            buttonColor = StatusRefundPending
        }
        OrderStatus.REFUND_FORM_SUBMITTED -> {
            buttonText = "💰 Mark Payment Received"
            buttonAction = onMarkPaymentReceived
            buttonColor = StatusPaymentDone
        }
        OrderStatus.PAYMENT_RECEIVED -> {
            buttonText = "✅ All Done!"
            buttonColor = SafeGreen
            isEnabled = false
        }
        else -> {}
    }

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Button(
            onClick = buttonAction,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            enabled = isEnabled,
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = buttonColor,
                contentColor = Color.White,
                disabledContainerColor = buttonColor.copy(alpha = 0.3f),
                disabledContentColor = Color.White.copy(alpha = 0.5f)
            )
        ) {
            Text(
                buttonText,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

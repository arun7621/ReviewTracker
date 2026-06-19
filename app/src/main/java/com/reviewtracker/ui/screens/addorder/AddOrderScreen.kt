package com.reviewtracker.ui.screens.addorder

import androidx.compose.animation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.reviewtracker.data.model.RefundType
import com.reviewtracker.ui.theme.*
import com.reviewtracker.util.DateUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddOrderScreen(
    onBack: () -> Unit,
    prefilledProductName: String? = null,
    prefilledDeliveryDate: Long? = null,
    prefilledAmountPaid: Double? = null,
    viewModel: AddOrderViewModel = viewModel()
) {
    val saved by viewModel.saved.collectAsStateWithLifecycle()

    var productName by remember { mutableStateOf(prefilledProductName ?: "") }
    var amountPaid by remember { mutableStateOf(prefilledAmountPaid?.let { if (it > 0) it.toString() else "" } ?: "") }
    var refundType by remember { mutableStateOf(RefundType.PARTIAL) }
    var deductionAmount by remember { mutableStateOf("") }
    var hasDeliveryDate by remember { mutableStateOf(prefilledDeliveryDate != null) }
    var deliveryDate by remember { mutableStateOf(prefilledDeliveryDate) }
    var returnWindowDays by remember { mutableStateOf("10") }
    var reviewReminderDays by remember { mutableStateOf("3") }
    var notes by remember { mutableStateOf("") }
    var showDatePicker by remember { mutableStateOf(false) }

    LaunchedEffect(saved) {
        if (saved) onBack()
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = deliveryDate ?: System.currentTimeMillis()
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    deliveryDate = datePickerState.selectedDateMillis
                    hasDeliveryDate = deliveryDate != null
                    showDatePicker = false
                }) {
                    Text("OK", color = Amber500)
                }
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

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Add Order", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Product Name
            OutlinedTextField(
                value = productName,
                onValueChange = { productName = it },
                label = { Text("Product Name") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = textFieldColors(),
                singleLine = true
            )

            // Amount Paid
            OutlinedTextField(
                value = amountPaid,
                onValueChange = { amountPaid = it.filter { c -> c.isDigit() || c == '.' } },
                label = { Text("Amount Paid (₹)") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = textFieldColors(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true
            )

            // Refund Type
            Text(
                "Refund Type",
                style = MaterialTheme.typography.labelLarge,
                color = TextSecondary
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                FilterChip(
                    selected = refundType == RefundType.FULL,
                    onClick = {
                        refundType = RefundType.FULL
                        deductionAmount = ""
                    },
                    label = { Text("Full Refund") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Amber500.copy(alpha = 0.2f),
                        selectedLabelColor = Amber500
                    ),
                    modifier = Modifier.weight(1f)
                )
                FilterChip(
                    selected = refundType == RefundType.PARTIAL,
                    onClick = { refundType = RefundType.PARTIAL },
                    label = { Text("Less Amount") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Amber500.copy(alpha = 0.2f),
                        selectedLabelColor = Amber500
                    ),
                    modifier = Modifier.weight(1f)
                )
            }

            // Deduction amount (shown only for partial)
            AnimatedVisibility(visible = refundType == RefundType.PARTIAL) {
                OutlinedTextField(
                    value = deductionAmount,
                    onValueChange = { deductionAmount = it.filter { c -> c.isDigit() || c == '.' } },
                    label = { Text("Deduction Amount (₹)") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = textFieldColors(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true
                )
            }

            // Expected refund preview
            val paid = amountPaid.toDoubleOrNull() ?: 0.0
            val deduction = if (refundType == RefundType.PARTIAL) {
                deductionAmount.toDoubleOrNull() ?: 0.0
            } else 0.0
            if (paid > 0) {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = Amber500.copy(alpha = 0.08f)
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Expected Refund", color = TextSecondary)
                        Text(
                            "₹${String.format("%.0f", paid - deduction)}",
                            fontWeight = FontWeight.Bold,
                            color = Amber500
                        )
                    }
                }
            }

            HorizontalDivider(color = DarkSurfaceElevated)

            // Delivery Date
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        "Delivery Date",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextSecondary
                    )
                    if (deliveryDate != null) {
                        Text(
                            DateUtils.formatDate(deliveryDate!!),
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextPrimary
                        )
                    } else {
                        Text(
                            "Not delivered yet",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { showDatePicker = true },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Amber500),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            Icons.Rounded.CalendarToday,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Set Date")
                    }
                    if (deliveryDate != null) {
                        TextButton(onClick = {
                            deliveryDate = null
                            hasDeliveryDate = false
                        }) {
                            Text("Clear", color = TextMuted)
                        }
                    }
                }
            }

            // Return Window Days
            OutlinedTextField(
                value = returnWindowDays,
                onValueChange = { returnWindowDays = it.filter { c -> c.isDigit() } },
                label = { Text("Return Window (days)") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = textFieldColors(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                supportingText = { Text("Default: 10 days after delivery") }
            )

            // Review Reminder Days
            OutlinedTextField(
                value = reviewReminderDays,
                onValueChange = { reviewReminderDays = it.filter { c -> c.isDigit() } },
                label = { Text("Review Reminder (days after delivery)") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = textFieldColors(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                supportingText = { Text("Default: 3 days after delivery") }
            )

            // Notes
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Notes (optional)") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = textFieldColors(),
                minLines = 2,
                maxLines = 4
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Save button
            Button(
                onClick = {
                    viewModel.saveOrder(
                        productName = productName.trim(),
                        amountPaid = amountPaid.toDoubleOrNull() ?: 0.0,
                        refundType = refundType,
                        deductionAmount = deduction,
                        deliveryDate = deliveryDate,
                        returnWindowDays = returnWindowDays.toIntOrNull() ?: 10,
                        reviewReminderDays = reviewReminderDays.toIntOrNull() ?: 3,
                        notes = notes.ifBlank { null }
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                enabled = productName.isNotBlank() && (amountPaid.toDoubleOrNull() ?: 0.0) > 0,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Amber500,
                    contentColor = DarkSurface,
                    disabledContainerColor = Amber500.copy(alpha = 0.3f)
                )
            ) {
                Text(
                    "Save Order",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

@Composable
private fun textFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = Amber500,
    unfocusedBorderColor = DarkSurfaceElevated,
    focusedLabelColor = Amber500,
    unfocusedLabelColor = TextMuted,
    cursorColor = Amber500,
    focusedTextColor = TextPrimary,
    unfocusedTextColor = TextPrimary,
    focusedSupportingTextColor = TextMuted,
    unfocusedSupportingTextColor = TextMuted
)

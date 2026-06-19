package com.reviewtracker.ui.screens.addorder

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.reviewtracker.data.database.AppDatabase
import com.reviewtracker.data.model.Order
import com.reviewtracker.data.model.OrderStatus
import com.reviewtracker.data.model.RefundType
import com.reviewtracker.data.repository.OrderRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class AddOrderViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: OrderRepository

    private val _saved = MutableStateFlow(false)
    val saved = _saved.asStateFlow()

    init {
        val dao = AppDatabase.getDatabase(application).orderDao()
        repository = OrderRepository(dao)
    }

    fun saveOrder(
        productName: String,
        amountPaid: Double,
        refundType: RefundType,
        deductionAmount: Double,
        deliveryDate: Long?,
        returnWindowDays: Int,
        reviewReminderDays: Int,
        notes: String?
    ) {
        viewModelScope.launch {
            val returnWindowEnd = deliveryDate?.let {
                it + (returnWindowDays.toLong() * 24 * 60 * 60 * 1000)
            }

            val order = Order(
                productName = productName,
                amountPaid = amountPaid,
                refundType = refundType,
                deductionAmount = deductionAmount,
                orderDate = System.currentTimeMillis(),
                deliveryDate = deliveryDate,
                reviewReminderDays = reviewReminderDays,
                returnWindowDays = returnWindowDays,
                returnWindowEndDate = returnWindowEnd,
                status = OrderStatus.ORDERED,
                notes = notes?.ifBlank { null }
            )
            repository.insertOrder(order)
            _saved.value = true
        }
    }
}

package com.reviewtracker.ui.screens.orderdetail

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.reviewtracker.data.database.AppDatabase
import com.reviewtracker.data.model.Order
import com.reviewtracker.data.repository.OrderRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class OrderDetailViewModel(
    application: Application,
    savedStateHandle: SavedStateHandle
) : AndroidViewModel(application) {
    private val repository: OrderRepository
    private val orderId: Int = savedStateHandle.get<Int>("orderId") ?: 0

    val order: StateFlow<Order?>

    private val _deleted = MutableStateFlow(false)
    val deleted = _deleted.asStateFlow()

    init {
        val dao = AppDatabase.getDatabase(application).orderDao()
        repository = OrderRepository(dao)
        order = repository.getOrderById(orderId)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
    }

    fun markDelivered(deliveryDate: Long) {
        viewModelScope.launch {
            repository.markDelivered(orderId, deliveryDate)
        }
    }

    fun markReviewPosted() {
        viewModelScope.launch {
            repository.markReviewPosted(orderId)
        }
    }

    fun markReturnWindowClosed() {
        viewModelScope.launch {
            repository.markReturnWindowClosed(orderId)
        }
    }

    fun markRefundFormSubmitted() {
        viewModelScope.launch {
            repository.markRefundFormSubmitted(orderId)
        }
    }

    fun markPaymentReceived(amount: Double) {
        viewModelScope.launch {
            repository.markPaymentReceived(orderId, amount)
        }
    }

    fun deleteOrder() {
        viewModelScope.launch {
            val currentOrder = repository.getOrderByIdSync(orderId)
            if (currentOrder != null) {
                repository.deleteOrder(currentOrder)
                _deleted.value = true
            }
        }
    }
}

package com.reviewtracker.ui.screens.home

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.reviewtracker.data.database.AppDatabase
import com.reviewtracker.data.model.Order
import com.reviewtracker.data.repository.OrderRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class HomeViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: OrderRepository

    val orderedOrders: StateFlow<List<Order>>
    val reviewOrders: StateFlow<List<Order>>
    val refundFormOrders: StateFlow<List<Order>>
    val paymentPendingOrders: StateFlow<List<Order>>
    val completedOrders: StateFlow<List<Order>>
    
    val totalOrderCount: StateFlow<Int>
    val totalPendingAmount: StateFlow<Double>
    val refundFormCount: StateFlow<Int>
    val totalEarnings: StateFlow<Double>

    init {
        val dao = AppDatabase.getDatabase(application).orderDao()
        repository = OrderRepository(dao)

        orderedOrders = repository.getOrderedOrders()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

        reviewOrders = repository.getReviewOrders()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

        refundFormOrders = repository.getRefundFormOrders()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

        paymentPendingOrders = repository.getPaymentPendingOrders()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

        completedOrders = repository.getCompletedOrders()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

        totalOrderCount = repository.getTotalOrderCount()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

        totalPendingAmount = repository.getTotalPendingAmount()
            .map { it ?: 0.0 }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

        refundFormCount = repository.getRefundFormCount()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

        totalEarnings = repository.getTotalEarnings()
            .map { it ?: 0.0 }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)
    }

    fun deleteOrder(order: Order) {
        viewModelScope.launch {
            repository.deleteOrder(order)
        }
    }
}

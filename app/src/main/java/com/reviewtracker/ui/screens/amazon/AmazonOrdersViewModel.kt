package com.reviewtracker.ui.screens.amazon

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.reviewtracker.data.amazon.AmazonOrderDto
import com.reviewtracker.data.database.AppDatabase
import com.reviewtracker.data.model.Order
import com.reviewtracker.data.model.OrderStatus
import com.reviewtracker.data.model.RefundType
import com.reviewtracker.data.repository.OrderRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class AmazonOrdersViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: OrderRepository

    private val _scrapedOrders = MutableStateFlow<List<AmazonOrderDto>>(emptyList())
    val scrapedOrders: StateFlow<List<AmazonOrderDto>> = _scrapedOrders

    private val _screenState = MutableStateFlow(AmazonScreenState.BROWSING)
    val screenState: StateFlow<AmazonScreenState> = _screenState

    init {
        val dao = AppDatabase.getDatabase(application).orderDao()
        repository = OrderRepository(dao)
    }

    fun setScrapedOrders(orders: List<AmazonOrderDto>) {
        _scrapedOrders.value = orders
        _screenState.value = if (orders.isEmpty()) AmazonScreenState.NO_RESULTS else AmazonScreenState.RESULTS
    }

    fun setScanning() {
        _screenState.value = AmazonScreenState.SCANNING
    }

    fun resetToBrowsing() {
        _screenState.value = AmazonScreenState.BROWSING
        _scrapedOrders.value = emptyList()
    }

    fun importOrders(orders: List<AmazonOrderDto>, onComplete: () -> Unit) {
        viewModelScope.launch {
            orders.forEach { dto ->
                val returnWindowEnd = System.currentTimeMillis() + (10L * 24 * 60 * 60 * 1000)
                val order = Order(
                    productName = dto.productName,
                    amountPaid = dto.price,
                    refundType = RefundType.PARTIAL,
                    deductionAmount = 0.0,
                    deliveryDate = if (dto.isDelivered) dto.orderDateMillis else null,
                    reviewReminderDays = 3,
                    returnWindowDays = 10,
                    returnWindowEndDate = returnWindowEnd,
                    status = if (dto.isDelivered) OrderStatus.DELIVERED else OrderStatus.ORDERED,
                    notes = if (dto.orderId.isNotBlank()) "Amazon Order: ${dto.orderId}" else "Imported from Amazon"
                )
                repository.insertOrder(order)
            }
            onComplete()
        }
    }
}

enum class AmazonScreenState {
    BROWSING,   // User sees the WebView, navigates/logs in
    SCANNING,   // JS is running
    RESULTS,    // Orders found, show the list
    NO_RESULTS  // Scraper ran but found nothing
}

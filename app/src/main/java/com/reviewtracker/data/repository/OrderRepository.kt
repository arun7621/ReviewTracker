package com.reviewtracker.data.repository

import com.reviewtracker.data.database.OrderDao
import com.reviewtracker.data.model.Order
import com.reviewtracker.data.model.OrderStatus
import kotlinx.coroutines.flow.Flow

class OrderRepository(private val orderDao: OrderDao) {

    fun getAllOrders(): Flow<List<Order>> = orderDao.getAllOrders()

    fun getOrderedOrders(): Flow<List<Order>> = orderDao.getOrdersByStatus(OrderStatus.ORDERED)

    fun getReviewOrders(): Flow<List<Order>> = orderDao.getOrdersByStatuses(
        listOf(
            OrderStatus.DELIVERED,
            OrderStatus.REVIEW_POSTED
        )
    )

    fun getRefundFormOrders(): Flow<List<Order>> = orderDao.getOrdersByStatus(
        OrderStatus.RETURN_WINDOW_CLOSED
    )

    fun getPaymentPendingOrders(): Flow<List<Order>> =
        orderDao.getOrdersByStatus(OrderStatus.REFUND_FORM_SUBMITTED)

    fun getCompletedOrders(): Flow<List<Order>> =
        orderDao.getOrdersByStatus(OrderStatus.PAYMENT_RECEIVED)

    fun getOrderById(id: Int): Flow<Order?> = orderDao.getOrderById(id)

    suspend fun getOrderByIdSync(id: Int): Order? = orderDao.getOrderByIdSync(id)

    suspend fun insertOrder(order: Order): Long = orderDao.insertOrder(order)

    suspend fun updateOrder(order: Order) = orderDao.updateOrder(order)

    suspend fun deleteOrder(order: Order) = orderDao.deleteOrder(order)

    fun getTotalOrderCount(): Flow<Int> = orderDao.getTotalOrderCount()

    fun getTotalPendingAmount(): Flow<Double?> = orderDao.getTotalPendingAmount()

    fun getRefundFormCount(): Flow<Int> = orderDao.getRefundFormCount()

    fun getPaymentPendingCount(): Flow<Int> = orderDao.getPaymentPendingCount()

    fun getTotalEarnings(): Flow<Double?> = orderDao.getTotalEarnings()

    suspend fun getOrdersNeedingReview(): List<Order> = orderDao.getOrdersNeedingReview()

    suspend fun getOrdersWithClosedReturnWindow(currentTime: Long): List<Order> =
        orderDao.getOrdersWithClosedReturnWindow(currentTime)

    suspend fun getOrdersNeedingRefundForm(): List<Order> = orderDao.getOrdersNeedingRefundForm()

    suspend fun markDelivered(orderId: Int, deliveryDate: Long) {
        val order = orderDao.getOrderByIdSync(orderId) ?: return
        val returnWindowEnd = deliveryDate + (order.returnWindowDays.toLong() * 24 * 60 * 60 * 1000)
        orderDao.updateOrder(
            order.copy(
                deliveryDate = deliveryDate,
                returnWindowEndDate = returnWindowEnd,
                status = OrderStatus.DELIVERED
            )
        )
    }

    suspend fun markReviewPosted(orderId: Int) {
        val order = orderDao.getOrderByIdSync(orderId) ?: return
        orderDao.updateOrder(
            order.copy(
                reviewPostedDate = System.currentTimeMillis(),
                status = OrderStatus.REVIEW_POSTED
            )
        )
    }

    suspend fun markReturnWindowClosed(orderId: Int) {
        val order = orderDao.getOrderByIdSync(orderId) ?: return
        orderDao.updateOrder(
            order.copy(status = OrderStatus.RETURN_WINDOW_CLOSED)
        )
    }

    suspend fun markRefundFormSubmitted(orderId: Int) {
        val order = orderDao.getOrderByIdSync(orderId) ?: return
        orderDao.updateOrder(
            order.copy(
                refundFormSubmittedDate = System.currentTimeMillis(),
                status = OrderStatus.REFUND_FORM_SUBMITTED
            )
        )
    }

    suspend fun markPaymentReceived(orderId: Int, actualAmount: Double) {
        val order = orderDao.getOrderByIdSync(orderId) ?: return
        orderDao.updateOrder(
            order.copy(
                paymentReceivedDate = System.currentTimeMillis(),
                actualAmountReceived = actualAmount,
                status = OrderStatus.PAYMENT_RECEIVED
            )
        )
    }
}

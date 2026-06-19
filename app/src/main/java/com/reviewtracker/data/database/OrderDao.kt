package com.reviewtracker.data.database

import androidx.room.*
import com.reviewtracker.data.model.Order
import com.reviewtracker.data.model.OrderStatus
import kotlinx.coroutines.flow.Flow

@Dao
interface OrderDao {
    @Query("SELECT * FROM orders ORDER BY orderDate DESC")
    fun getAllOrders(): Flow<List<Order>>

    @Query("SELECT * FROM orders ORDER BY orderDate DESC")
    suspend fun getAllOrdersOnce(): List<Order>

    @Query("SELECT * FROM orders WHERE status IN (:statuses) ORDER BY orderDate DESC")
    fun getOrdersByStatuses(statuses: List<OrderStatus>): Flow<List<Order>>

    @Query("SELECT * FROM orders WHERE status = :status ORDER BY orderDate DESC")
    fun getOrdersByStatus(status: OrderStatus): Flow<List<Order>>

    @Query("SELECT * FROM orders WHERE id = :id")
    fun getOrderById(id: Int): Flow<Order?>

    @Query("SELECT * FROM orders WHERE id = :id")
    suspend fun getOrderByIdSync(id: Int): Order?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrder(order: Order): Long

    @Update
    suspend fun updateOrder(order: Order)

    @Delete
    suspend fun deleteOrder(order: Order)

    @Query("SELECT COUNT(*) FROM orders")
    fun getTotalOrderCount(): Flow<Int>

    @Query("SELECT SUM(amountPaid - deductionAmount) FROM orders WHERE status != 'PAYMENT_RECEIVED'")
    fun getTotalPendingAmount(): Flow<Double?>

    @Query("SELECT COUNT(*) FROM orders WHERE status = 'RETURN_WINDOW_CLOSED'")
    fun getRefundFormCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM orders WHERE status = 'REFUND_FORM_SUBMITTED'")
    fun getPaymentPendingCount(): Flow<Int>

    @Query("SELECT SUM(actualAmountReceived) FROM orders WHERE status = 'PAYMENT_RECEIVED'")
    fun getTotalEarnings(): Flow<Double?>

    // For notification worker - get orders needing attention
    @Query("SELECT * FROM orders WHERE status = 'DELIVERED' AND reviewPostedDate IS NULL")
    suspend fun getOrdersNeedingReview(): List<Order>

    @Query("SELECT * FROM orders WHERE status IN ('REVIEW_POSTED') AND returnWindowEndDate IS NOT NULL AND returnWindowEndDate <= :currentTime")
    suspend fun getOrdersWithClosedReturnWindow(currentTime: Long): List<Order>

    @Query("SELECT * FROM orders WHERE status = 'RETURN_WINDOW_CLOSED' AND refundFormSubmittedDate IS NULL")
    suspend fun getOrdersNeedingRefundForm(): List<Order>
}

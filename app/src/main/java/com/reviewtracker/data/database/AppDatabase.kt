package com.reviewtracker.data.database

import android.content.Context
import androidx.room.*
import com.reviewtracker.data.model.Order
import com.reviewtracker.data.model.OrderStatus
import com.reviewtracker.data.model.RefundType

class Converters {
    @TypeConverter
    fun fromOrderStatus(status: OrderStatus): String = status.name

    @TypeConverter
    fun toOrderStatus(value: String): OrderStatus = OrderStatus.valueOf(value)

    @TypeConverter
    fun fromRefundType(type: RefundType): String = type.name

    @TypeConverter
    fun toRefundType(value: String): RefundType = RefundType.valueOf(value)
}

@Database(entities = [Order::class], version = 1, exportSchema = false)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun orderDao(): OrderDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "review_tracker_database"
                ).build()
                INSTANCE = instance
                instance
            }
        }
    }
}

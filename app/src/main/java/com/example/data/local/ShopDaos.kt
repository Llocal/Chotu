package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ProductDao {
    @Query("SELECT * FROM products ORDER BY isFeatured DESC, updatedAt DESC")
    fun observeAllProducts(): Flow<List<ProductEntity>>

    @Query("SELECT COUNT(*) FROM products")
    suspend fun countProducts(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProduct(product: ProductEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(products: List<ProductEntity>)

    @Update
    suspend fun updateProduct(product: ProductEntity)

    @Delete
    suspend fun deleteProduct(product: ProductEntity)

    @Query("UPDATE products SET stockCount = MAX(0, stockCount - :qty), updatedAt = :now WHERE id = :productId")
    suspend fun decrementStock(productId: Long, qty: Int, now: Long = System.currentTimeMillis())
}

@Dao
interface RepairOrderDao {
    @Query("SELECT * FROM repair_orders ORDER BY updatedAt DESC")
    fun observeAllRepairs(): Flow<List<RepairOrderEntity>>

    @Query("SELECT * FROM repair_orders WHERE UPPER(jobSheetId) = UPPER(:jobSheetId) LIMIT 1")
    fun observeByJobSheetId(jobSheetId: String): Flow<RepairOrderEntity?>

    @Query("SELECT COUNT(*) FROM repair_orders")
    suspend fun countRepairs(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRepair(order: RepairOrderEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(orders: List<RepairOrderEntity>)

    @Update
    suspend fun updateRepair(order: RepairOrderEntity)

    @Delete
    suspend fun deleteRepair(order: RepairOrderEntity)
}

@Dao
interface CustomerDao {
    @Query("SELECT * FROM customers ORDER BY lastVisitAt DESC")
    fun observeAllCustomers(): Flow<List<CustomerEntity>>

    @Query("SELECT * FROM customers WHERE phone = :phone LIMIT 1")
    suspend fun findByPhone(phone: String): CustomerEntity?

    @Query("SELECT COUNT(*) FROM customers")
    suspend fun countCustomers(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCustomer(customer: CustomerEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(customers: List<CustomerEntity>)

    @Update
    suspend fun updateCustomer(customer: CustomerEntity)

    @Delete
    suspend fun deleteCustomer(customer: CustomerEntity)
}

@Dao
interface BillDao {
    @Query("SELECT * FROM bills ORDER BY createdAt DESC")
    fun observeAllBills(): Flow<List<BillEntity>>

    @Query("SELECT COUNT(*) FROM bills")
    suspend fun countBills(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBill(bill: BillEntity): Long

    @Delete
    suspend fun deleteBill(bill: BillEntity)
}

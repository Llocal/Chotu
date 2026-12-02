package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverter

enum class ProductCategory(val labelHi: String) {
    NEW_PHONE("नए फोन"),
    USED_PHONE("सेकंड-हैंड फोन"),
    ACCESSORY("एक्सेसरीज़"),
}

enum class RepairStatus(val labelHi: String, val labelEn: String) {
    PENDING("पेंडिंग", "Pending"),
    IN_PROGRESS("रिपेयर जारी", "In Progress"),
    READY("तैयार है", "Ready"),
}

@Entity(tableName = "products")
data class ProductEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val brand: String,
    val category: ProductCategory,
    val priceInr: Double,
    val mrpInr: Double,
    val stockCount: Int,
    val specs: String,
    val conditionNote: String,
    val imageKey: String,
    val isFeatured: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "repair_orders")
data class RepairOrderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val jobSheetId: String,
    val customerName: String,
    val customerPhone: String,
    val deviceBrandModel: String,
    val issueType: String,
    val issueDescription: String,
    val status: RepairStatus = RepairStatus.PENDING,
    val estimatedCostInr: Double = 0.0,
    val technicianNote: String = "",
    val pickupAddress: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "customers")
data class CustomerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val phone: String,
    val cityOrAddress: String = "",
    val notes: String = "",
    val totalSpentInr: Double = 0.0,
    val visitCount: Int = 1,
    val lastVisitAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "bills")
data class BillEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val billNumber: String,
    val customerName: String,
    val customerPhone: String,
    val itemsSummary: String,
    val subtotalInr: Double,
    val discountInr: Double,
    val totalInr: Double,
    val paymentMode: String,
    val createdAt: Long = System.currentTimeMillis(),
)

data class BillLineItem(
    val title: String,
    val qty: Int,
    val unitPriceInr: Double,
) {
    val lineTotal: Double get() = qty * unitPriceInr
}

fun List<BillLineItem>.serializeItems(): String =
    joinToString(";;") { item ->
        val safeTitle = item.title.replace("|", " ").replace(";;", " ")
        "$safeTitle|${item.qty}|${item.unitPriceInr}"
    }

fun String.deserializeBillItems(): List<BillLineItem> {
    if (isBlank()) return emptyList()
    return split(";;").mapNotNull { part ->
        val cols = part.split("|")
        if (cols.size >= 3) {
            BillLineItem(
                title = cols[0],
                qty = cols[1].toIntOrNull() ?: 1,
                unitPriceInr = cols[2].toDoubleOrNull() ?: 0.0,
            )
        } else {
            null
        }
    }
}

class ShopTypeConverters {
    @TypeConverter
    fun fromCategory(value: ProductCategory): String = value.name

    @TypeConverter
    fun toCategory(value: String): ProductCategory =
        ProductCategory.entries.firstOrNull { it.name == value } ?: ProductCategory.NEW_PHONE

    @TypeConverter
    fun fromRepairStatus(value: RepairStatus): String = value.name

    @TypeConverter
    fun toRepairStatus(value: String): RepairStatus =
        RepairStatus.entries.firstOrNull { it.name == value } ?: RepairStatus.PENDING
}

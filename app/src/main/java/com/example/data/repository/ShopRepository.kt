package com.example.data.repository

import com.example.data.local.AppDatabase
import com.example.data.local.BillEntity
import com.example.data.local.BillLineItem
import com.example.data.local.CustomerEntity
import com.example.data.local.ProductCategory
import com.example.data.local.ProductEntity
import com.example.data.local.RepairOrderEntity
import com.example.data.local.RepairStatus
import com.example.data.local.serializeItems
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import kotlin.random.Random

class ShopRepository(private val db: AppDatabase) {
    private val productDao = db.productDao()
    private val repairOrderDao = db.repairOrderDao()
    private val customerDao = db.customerDao()
    private val billDao = db.billDao()

    val productsFlow: Flow<List<ProductEntity>> = productDao.observeAllProducts()
    val repairsFlow: Flow<List<RepairOrderEntity>> = repairOrderDao.observeAllRepairs()
    val customersFlow: Flow<List<CustomerEntity>> = customerDao.observeAllCustomers()
    val billsFlow: Flow<List<BillEntity>> = billDao.observeAllBills()

    fun observeRepairByJobSheetId(jobSheetId: String): Flow<RepairOrderEntity?> =
        repairOrderDao.observeByJobSheetId(jobSheetId.trim())

    suspend fun seedInitialDataIfEmpty() = withContext(Dispatchers.IO) {
        if (productDao.countProducts() == 0) {
            productDao.insertAll(defaultCatalogProducts())
        }
        if (repairOrderDao.countRepairs() == 0) {
            repairOrderDao.insertAll(defaultRepairOrders())
        }
        if (customerDao.countCustomers() == 0) {
            customerDao.insertAll(defaultCustomers())
        }
        if (billDao.countBills() == 0) {
            billDao.insertBill(defaultSampleBill())
        }
    }

    suspend fun saveProduct(product: ProductEntity) = withContext(Dispatchers.IO) {
        if (product.id == 0L) {
            productDao.insertProduct(product.copy(updatedAt = System.currentTimeMillis()))
        } else {
            productDao.updateProduct(product.copy(updatedAt = System.currentTimeMillis()))
        }
    }

    suspend fun adjustStock(product: ProductEntity, delta: Int) = withContext(Dispatchers.IO) {
        val nextCount = (product.stockCount + delta).coerceAtLeast(0)
        productDao.updateProduct(product.copy(stockCount = nextCount, updatedAt = System.currentTimeMillis()))
    }

    suspend fun deleteProduct(product: ProductEntity) = withContext(Dispatchers.IO) {
        productDao.deleteProduct(product)
    }

    suspend fun bookRepairOrder(
        customerName: String,
        customerPhone: String,
        deviceBrandModel: String,
        issueType: String,
        issueDescription: String,
        estimatedCostInr: Double,
        pickupAddress: String,
    ): RepairOrderEntity = withContext(Dispatchers.IO) {
        val codeSuffix = Random.nextInt(1000, 9999)
        val jobId = "JS-2026-$codeSuffix"
        val now = System.currentTimeMillis()
        val order = RepairOrderEntity(
            jobSheetId = jobId,
            customerName = customerName.trim(),
            customerPhone = customerPhone.trim(),
            deviceBrandModel = deviceBrandModel.trim(),
            issueType = issueType,
            issueDescription = issueDescription.trim(),
            status = RepairStatus.PENDING,
            estimatedCostInr = estimatedCostInr,
            technicianNote = "बुकिंग प्राप्त हुई — जांच बाकी है",
            pickupAddress = pickupAddress.trim(),
            createdAt = now,
            updatedAt = now,
        )
        val rowId = repairOrderDao.insertRepair(order)
        upsertCustomerRecord(
            name = customerName,
            phone = customerPhone,
            address = pickupAddress,
            spentDelta = 0.0,
            note = "रिपेयर: $deviceBrandModel ($jobId)",
        )
        order.copy(id = rowId)
    }

    suspend fun updateRepairStatus(
        order: RepairOrderEntity,
        newStatus: RepairStatus,
        technicianNote: String,
        updatedCostInr: Double,
    ) = withContext(Dispatchers.IO) {
        repairOrderDao.updateRepair(
            order.copy(
                status = newStatus,
                technicianNote = technicianNote.trim(),
                estimatedCostInr = updatedCostInr,
                updatedAt = System.currentTimeMillis(),
            ),
        )
    }

    suspend fun deleteRepairOrder(order: RepairOrderEntity) = withContext(Dispatchers.IO) {
        repairOrderDao.deleteRepair(order)
    }

    suspend fun saveCustomer(customer: CustomerEntity) = withContext(Dispatchers.IO) {
        if (customer.id == 0L) {
            customerDao.insertCustomer(customer.copy(lastVisitAt = System.currentTimeMillis()))
        } else {
            customerDao.updateCustomer(customer.copy(lastVisitAt = System.currentTimeMillis()))
        }
    }

    suspend fun deleteCustomer(customer: CustomerEntity) = withContext(Dispatchers.IO) {
        customerDao.deleteCustomer(customer)
    }

    suspend fun createBill(
        customerName: String,
        customerPhone: String,
        lineItems: List<BillLineItem>,
        productDeductions: Map<Long, Int>,
        discountInr: Double,
        paymentMode: String,
    ): BillEntity = withContext(Dispatchers.IO) {
        val subtotal = lineItems.sumOf { it.lineTotal }
        val safeDiscount = discountInr.coerceIn(0.0, subtotal)
        val total = (subtotal - safeDiscount).coerceAtLeast(0.0)
        val billNumber = "INV-2026-${Random.nextInt(100, 999)}"
        val bill = BillEntity(
            billNumber = billNumber,
            customerName = customerName.trim(),
            customerPhone = customerPhone.trim(),
            itemsSummary = lineItems.serializeItems(),
            subtotalInr = subtotal,
            discountInr = safeDiscount,
            totalInr = total,
            paymentMode = paymentMode,
            createdAt = System.currentTimeMillis(),
        )
        val id = billDao.insertBill(bill)

        productDeductions.forEach { (productId, qty) ->
            if (qty > 0) {
                productDao.decrementStock(productId, qty)
            }
        }

        upsertCustomerRecord(
            name = customerName,
            phone = customerPhone,
            address = "",
            spentDelta = total,
            note = "बिल #$billNumber",
        )
        bill.copy(id = id)
    }

    suspend fun deleteBill(bill: BillEntity) = withContext(Dispatchers.IO) {
        billDao.deleteBill(bill)
    }

    private suspend fun upsertCustomerRecord(
        name: String,
        phone: String,
        address: String,
        spentDelta: Double,
        note: String,
    ) {
        val cleanPhone = phone.trim()
        if (cleanPhone.isBlank()) return
        val existing = customerDao.findByPhone(cleanPhone)
        val now = System.currentTimeMillis()
        if (existing == null) {
            customerDao.insertCustomer(
                CustomerEntity(
                    name = name.trim().ifBlank { "ग्राहक" },
                    phone = cleanPhone,
                    cityOrAddress = address.trim(),
                    notes = note,
                    totalSpentInr = spentDelta,
                    visitCount = 1,
                    lastVisitAt = now,
                ),
            )
        } else {
            customerDao.updateCustomer(
                existing.copy(
                    name = name.trim().ifBlank { existing.name },
                    cityOrAddress = address.trim().ifBlank { existing.cityOrAddress },
                    notes = note.ifBlank { existing.notes },
                    totalSpentInr = existing.totalSpentInr + spentDelta,
                    visitCount = existing.visitCount + 1,
                    lastVisitAt = now,
                ),
            )
        }
    }

    private fun defaultCatalogProducts(): List<ProductEntity> = listOf(
        ProductEntity(
            name = "Samsung Galaxy S25 Ultra 5G",
            brand = "Samsung",
            category = ProductCategory.NEW_PHONE,
            priceInr = 119999.0,
            mrpInr = 129999.0,
            stockCount = 4,
            specs = "12GB RAM • 256GB • 200MP कैमरा • टाइटेनियम",
            conditionNote = "नया सील पैक • 1 साल ब्रांड वारंटी",
            imageKey = "flagship",
            isFeatured = true,
        ),
        ProductEntity(
            name = "OnePlus 13R 5G",
            brand = "OnePlus",
            category = ProductCategory.NEW_PHONE,
            priceInr = 42999.0,
            mrpInr = 44999.0,
            stockCount = 7,
            specs = "12GB RAM • 256GB • 6000mAh • 80W चार्जर",
            conditionNote = "नया सील पैक • तुरंत GST बिल",
            imageKey = "flagship",
            isFeatured = true,
        ),
        ProductEntity(
            name = "Redmi Note 14 Pro 5G",
            brand = "Xiaomi",
            category = ProductCategory.NEW_PHONE,
            priceInr = 23999.0,
            mrpInr = 26999.0,
            stockCount = 9,
            specs = "8GB RAM • 128GB • AMOLED डिस्प्ले",
            conditionNote = "नया सील पैक • टेम्पर्ड ग्लास फ्री",
            imageKey = "flagship",
            isFeatured = false,
        ),
        ProductEntity(
            name = "iPhone 14 (128GB Midnight)",
            brand = "Apple",
            category = ProductCategory.USED_PHONE,
            priceInr = 38500.0,
            mrpInr = 59900.0,
            stockCount = 2,
            specs = "128GB • बैटरी हेल्थ 92% • TrueTone OK",
            conditionNote = "A+ कंडीशन सेकंड-हैंड • 6 माह शॉप वारंटी",
            imageKey = "refurb",
            isFeatured = true,
        ),
        ProductEntity(
            name = "iPhone 13 (128GB Starlight)",
            brand = "Apple",
            category = ProductCategory.USED_PHONE,
            priceInr = 31500.0,
            mrpInr = 49900.0,
            stockCount = 3,
            specs = "128GB • बैटरी हेल्थ 89% • बिल व बॉक्स",
            conditionNote = "टेस्टेड सेकंड-हैंड • 3 माह शॉप वारंटी",
            imageKey = "refurb",
            isFeatured = false,
        ),
        ProductEntity(
            name = "65W GaN सुपरफास्ट चार्जर + केबल",
            brand = "Anker / Original",
            category = ProductCategory.ACCESSORY,
            priceInr = 1299.0,
            mrpInr = 1999.0,
            stockCount = 18,
            specs = "Type-C PD • ओवरहीट प्रोटेक्शन • 1m केबल",
            conditionNote = "6 माह रिप्लेसमेंट वारंटी",
            imageKey = "accessories",
            isFeatured = true,
        ),
        ProductEntity(
            name = "ANC वायरलेस ईयरबड्स Pro",
            brand = "Boat / Realme",
            category = ProductCategory.ACCESSORY,
            priceInr = 1499.0,
            mrpInr = 2999.0,
            stockCount = 12,
            specs = "38 घंटे बैकअप • एक्टिव नॉइज़ कैंसलेशन",
            conditionNote = "1 साल ब्रांड वारंटी",
            imageKey = "accessories",
            isFeatured = false,
        ),
        ProductEntity(
            name = "मैग्नेटिक मैट प्रोटेक्टिव बैक कवर",
            brand = "Spigen Style",
            category = ProductCategory.ACCESSORY,
            priceInr = 399.0,
            mrpInr = 799.0,
            stockCount = 2,
            specs = "शॉकप्रूफ किनारे • कैमरा लेंस गार्ड",
            conditionNote = "सभी प्रमुख मॉडल्स के लिए उपलब्ध",
            imageKey = "accessories",
            isFeatured = false,
        ),
    )

    private fun defaultRepairOrders(): List<RepairOrderEntity> {
        val now = System.currentTimeMillis()
        return listOf(
            RepairOrderEntity(
                jobSheetId = "JS-2026-1041",
                customerName = "राहुल शर्मा",
                customerPhone = "9829011223",
                deviceBrandModel = "iPhone 13",
                issueType = "स्क्रीन बदलना",
                issueDescription = "ऊपरी कोने से ग्लास टूटा है, टच काम नहीं कर रहा",
                status = RepairStatus.READY,
                estimatedCostInr = 4800.0,
                technicianNote = "ओरिजिनल OLED डिस्प्ले लग गया है। टेस्टिंग पूरी, डिलीवरी के लिए तैयार।",
                pickupAddress = "शॉप विज़िट",
                createdAt = now - 86_400_000L,
                updatedAt = now - 3_600_000L,
            ),
            RepairOrderEntity(
                jobSheetId = "JS-2026-1042",
                customerName = "प्रिया वर्मा",
                customerPhone = "9784522334",
                deviceBrandModel = "OnePlus Nord CE 3",
                issueType = "बैटरी बदलना",
                issueDescription = "बैटरी जल्दी खत्म हो रही है और फोन गर्म होता है",
                status = RepairStatus.IN_PROGRESS,
                estimatedCostInr = 1650.0,
                technicianNote = "नई OEM बैटरी फिट की जा रही है, चार्जिंग टेस्ट जारी है।",
                pickupAddress = "मालवीय नगर सेक्टर 4",
                createdAt = now - 21_600_000L,
                updatedAt = now - 1_800_000L,
            ),
            RepairOrderEntity(
                jobSheetId = "JS-2026-1043",
                customerName = "अमित पटेल",
                customerPhone = "9911223344",
                deviceBrandModel = "Redmi Note 12",
                issueType = "चार्जिंग जैक",
                issueDescription = "चार्जर लगाने पर लूज़ कनेक्शन दिखता है",
                status = RepairStatus.PENDING,
                estimatedCostInr = 550.0,
                technicianNote = "क्यू में है — आज शाम तक जांच शुरू होगी।",
                pickupAddress = "शॉप विज़िट",
                createdAt = now - 3_600_000L,
                updatedAt = now - 3_600_000L,
            ),
        )
    }

    private fun defaultCustomers(): List<CustomerEntity> {
        val now = System.currentTimeMillis()
        return listOf(
            CustomerEntity(
                name = "राहुल शर्मा",
                phone = "9829011223",
                cityOrAddress = "वैशाली नगर, जयपुर",
                notes = "रेगुलर ग्राहक • iPhone 13 रिपेयर",
                totalSpentInr = 6100.0,
                visitCount = 2,
                lastVisitAt = now - 3_600_000L,
            ),
            CustomerEntity(
                name = "प्रिया वर्मा",
                phone = "9784522334",
                cityOrAddress = "मालवीय नगर सेक्टर 4",
                notes = "OnePlus Nord बैटरी रिप्लेसमेंट",
                totalSpentInr = 1499.0,
                visitCount = 1,
                lastVisitAt = now - 21_600_000L,
            ),
            CustomerEntity(
                name = "विकास मीणा",
                phone = "9610099887",
                cityOrAddress = "टोंक रोड",
                notes = "OnePlus 13R खरीदा",
                totalSpentInr = 42999.0,
                visitCount = 1,
                lastVisitAt = now - 172_800_000L,
            ),
        )
    }

    private fun defaultSampleBill(): BillEntity {
        val items = listOf(
            BillLineItem("65W GaN सुपरफास्ट चार्जर + केबल", 1, 1299.0),
            BillLineItem("मैग्नेटिक मैट प्रोटेक्टिव बैक कवर", 1, 399.0),
        )
        return BillEntity(
            billNumber = "INV-2026-101",
            customerName = "राहुल शर्मा",
            customerPhone = "9829011223",
            itemsSummary = items.serializeItems(),
            subtotalInr = 1698.0,
            discountInr = 98.0,
            totalInr = 1600.0,
            paymentMode = "UPI / PhonePe",
            createdAt = System.currentTimeMillis() - 86_400_000L,
        )
    }
}

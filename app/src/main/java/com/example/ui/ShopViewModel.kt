package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.local.BillEntity
import com.example.data.local.BillLineItem
import com.example.data.local.CustomerEntity
import com.example.data.local.ProductCategory
import com.example.data.local.ProductEntity
import com.example.data.local.RepairOrderEntity
import com.example.data.local.RepairStatus
import com.example.data.local.ShopSettings
import com.example.data.local.ShopSettingsRepository
import com.example.data.repository.ShopRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class ShopViewModel(application: Application) : AndroidViewModel(application) {
    private val db = AppDatabase.getInstance(application)
    private val repository = ShopRepository(db)
    private val settingsRepository = ShopSettingsRepository(application)

    val shopSettings: StateFlow<ShopSettings> = settingsRepository.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ShopSettings())

    val allProducts: StateFlow<List<ProductEntity>> = repository.productsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allRepairs: StateFlow<List<RepairOrderEntity>> = repository.repairsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allCustomers: StateFlow<List<CustomerEntity>> = repository.customersFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allBills: StateFlow<List<BillEntity>> = repository.billsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _catalogSearchQuery = MutableStateFlow("")
    val catalogSearchQuery: StateFlow<String> = _catalogSearchQuery.asStateFlow()

    private val _selectedCategory = MutableStateFlow<ProductCategory?>(null)
    val selectedCategory: StateFlow<ProductCategory?> = _selectedCategory.asStateFlow()

    val filteredProducts: StateFlow<List<ProductEntity>> = combine(
        allProducts,
        _catalogSearchQuery,
        _selectedCategory,
    ) { products, query, category ->
        val q = query.trim().lowercase()
        products.filter { item ->
            val matchesCategory = category == null || item.category == category
            val matchesQuery = q.isEmpty() ||
                item.name.lowercase().contains(q) ||
                item.brand.lowercase().contains(q) ||
                item.specs.lowercase().contains(q)
            matchesCategory && matchesQuery
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _jobSheetQuery = MutableStateFlow("JS-2026-1041")
    val jobSheetQuery: StateFlow<String> = _jobSheetQuery.asStateFlow()

    val trackedRepairOrder: StateFlow<RepairOrderEntity?> = _jobSheetQuery
        .flatMapLatest { query ->
            val clean = query.trim()
            if (clean.isEmpty()) flowOf(null) else repository.observeRepairByJobSheetId(clean)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private val _latestBookedOrder = MutableStateFlow<RepairOrderEntity?>(null)
    val latestBookedOrder: StateFlow<RepairOrderEntity?> = _latestBookedOrder.asStateFlow()

    private val _latestGeneratedBill = MutableStateFlow<BillEntity?>(null)
    val latestGeneratedBill: StateFlow<BillEntity?> = _latestGeneratedBill.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    init {
        viewModelScope.launch {
            repository.seedInitialDataIfEmpty()
        }
    }

    fun updateCatalogSearch(query: String) {
        _catalogSearchQuery.value = query
    }

    fun selectCategory(category: ProductCategory?) {
        _selectedCategory.value = category
    }

    fun updateJobSheetQuery(query: String) {
        _jobSheetQuery.value = query
    }

    fun clearLatestBookedOrder() {
        _latestBookedOrder.value = null
    }

    fun clearLatestGeneratedBill() {
        _latestGeneratedBill.value = null
    }

    fun consumeStatusMessage() {
        _statusMessage.value = null
    }

    fun saveProduct(product: ProductEntity) {
        viewModelScope.launch {
            repository.saveProduct(product)
            _statusMessage.value = if (product.id == 0L) "नया प्रोडक्ट स्टॉक में जोड़ा गया" else "प्रोडक्ट अपडेट किया गया"
        }
    }

    fun adjustStock(product: ProductEntity, delta: Int) {
        viewModelScope.launch {
            repository.adjustStock(product, delta)
        }
    }

    fun deleteProduct(product: ProductEntity) {
        viewModelScope.launch {
            repository.deleteProduct(product)
            _statusMessage.value = "प्रोडक्ट हटाया गया"
        }
    }

    fun bookRepair(
        customerName: String,
        customerPhone: String,
        deviceBrandModel: String,
        issueType: String,
        issueDescription: String,
        estimatedCostInr: Double,
        pickupAddress: String,
    ) {
        viewModelScope.launch {
            val created = repository.bookRepairOrder(
                customerName = customerName,
                customerPhone = customerPhone,
                deviceBrandModel = deviceBrandModel,
                issueType = issueType,
                issueDescription = issueDescription,
                estimatedCostInr = estimatedCostInr,
                pickupAddress = pickupAddress,
            )
            _latestBookedOrder.value = created
            _jobSheetQuery.value = created.jobSheetId
            _statusMessage.value = "रिपेयर बुक हो गई! Job Sheet ID: ${created.jobSheetId}"
        }
    }

    fun updateRepairStatus(
        order: RepairOrderEntity,
        status: RepairStatus,
        technicianNote: String,
        estimatedCostInr: Double,
    ) {
        viewModelScope.launch {
            repository.updateRepairStatus(order, status, technicianNote, estimatedCostInr)
            _statusMessage.value = "${order.jobSheetId} का स्टेटस '${status.labelHi}' अपडेट हुआ"
        }
    }

    fun deleteRepairOrder(order: RepairOrderEntity) {
        viewModelScope.launch {
            repository.deleteRepairOrder(order)
            _statusMessage.value = "जॉब शीट हटाई गई"
        }
    }

    fun saveCustomer(customer: CustomerEntity) {
        viewModelScope.launch {
            repository.saveCustomer(customer)
            _statusMessage.value = "ग्राहक रिकॉर्ड सेव किया गया"
        }
    }

    fun deleteCustomer(customer: CustomerEntity) {
        viewModelScope.launch {
            repository.deleteCustomer(customer)
            _statusMessage.value = "ग्राहक रिकॉर्ड हटाया गया"
        }
    }

    fun createBill(
        customerName: String,
        customerPhone: String,
        lineItems: List<BillLineItem>,
        productDeductions: Map<Long, Int>,
        discountInr: Double,
        paymentMode: String,
    ) {
        viewModelScope.launch {
            val bill = repository.createBill(
                customerName = customerName,
                customerPhone = customerPhone,
                lineItems = lineItems,
                productDeductions = productDeductions,
                discountInr = discountInr,
                paymentMode = paymentMode,
            )
            _latestGeneratedBill.value = bill
            _statusMessage.value = "डिजिटल बिल #${bill.billNumber} तैयार है"
        }
    }

    fun deleteBill(bill: BillEntity) {
        viewModelScope.launch {
            repository.deleteBill(bill)
            _statusMessage.value = "बिल हटाया गया"
        }
    }

    fun saveShopSettings(settings: ShopSettings) {
        viewModelScope.launch {
            settingsRepository.saveSettings(settings)
            _statusMessage.value = "दुकान सेटिंग्स अपडेट की गईं"
        }
    }
}

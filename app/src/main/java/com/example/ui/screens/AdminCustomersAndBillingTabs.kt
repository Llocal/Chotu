package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.BillEntity
import com.example.data.local.BillLineItem
import com.example.data.local.CustomerEntity
import com.example.data.local.ProductEntity
import com.example.data.local.ShopSettings
import com.example.data.local.deserializeBillItems
import com.example.ui.theme.WhatsAppGreen
import com.example.util.Formatters
import com.example.util.IntentHelpers

@Composable
fun AdminCustomersTab(
    customers: List<CustomerEntity>,
    onSaveCustomer: (CustomerEntity) -> Unit,
    onDeleteCustomer: (CustomerEntity) -> Unit,
) {
    val context = LocalContext.current
    var search by remember { mutableStateOf("") }
    var showAddCustomer by remember { mutableStateOf(false) }

    val filtered = remember(customers, search) {
        val q = search.trim().lowercase()
        if (q.isEmpty()) customers else customers.filter {
            it.name.lowercase().contains(q) || it.phone.contains(q)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text("ग्राहक का नाम या मोबाइल नंबर खोजें...") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            )
        }

        item {
            Button(
                onClick = { showAddCustomer = true },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Filled.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text("नया ग्राहक रिकॉर्ड जोड़ें")
            }
        }

        items(filtered, key = { it.id }) { customer ->
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = customer.name,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = customer.phone,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(999.dp),
                        ) {
                            Text(
                                text = "${customer.visitCount} विज़िट • ${Formatters.formatInr(customer.totalSpentInr)}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }

                    if (customer.cityOrAddress.isNotBlank()) {
                        Text(
                            text = "पता: ${customer.cityOrAddress}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (customer.notes.isNotBlank()) {
                        Text(
                            text = "विवरण: ${customer.notes}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { IntentHelpers.dialShop(context, customer.phone) },
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Filled.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("कॉल")
                        }
                        Button(
                            onClick = {
                                val target = customer.phone.filter { it.isDigit() }.let {
                                    if (it.length == 10) "91$it" else it
                                }
                                IntentHelpers.openWhatsAppChat(
                                    context = context,
                                    whatsappNumber = target,
                                    message = "नमस्ते ${customer.name} जी, PhoneCare Hub में आपका स्वागत है।",
                                )
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = WhatsAppGreen,
                                contentColor = Color.White,
                            ),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("WhatsApp")
                        }
                        IconButton(onClick = { onDeleteCustomer(customer) }) {
                            Icon(
                                Icons.Filled.Delete,
                                contentDescription = "हटाएं",
                                tint = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAddCustomer) {
        AddCustomerDialog(
            onDismiss = { showAddCustomer = false },
            onSave = {
                onSaveCustomer(it)
                showAddCustomer = false
            },
        )
    }
}

@Composable
private fun AddCustomerDialog(
    onDismiss: () -> Unit,
    onSave: (CustomerEntity) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("नया ग्राहक जोड़ें", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        error = null
                    },
                    label = { Text("ग्राहक का नाम *") },
                    singleLine = true,
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = {
                        phone = it.filter { ch -> ch.isDigit() || ch == '+' }.take(13)
                        error = null
                    },
                    label = { Text("मोबाइल नंबर *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                )
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text("पता / क्षेत्र") },
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("नोट (जैसे खरीदा गया मॉडल)") },
                )
                if (error != null) {
                    Text(error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isBlank() || phone.length < 10) {
                        error = "सही नाम और 10 अंकों का नंबर भरें"
                        return@Button
                    }
                    onSave(
                        CustomerEntity(
                            name = name.trim(),
                            phone = phone.trim(),
                            cityOrAddress = address.trim(),
                            notes = notes.trim(),
                        ),
                    )
                },
            ) { Text("सेव करें") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("रद्द करें") }
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminBillingTab(
    products: List<ProductEntity>,
    customers: List<CustomerEntity>,
    bills: List<BillEntity>,
    latestGeneratedBill: BillEntity?,
    shopSettings: ShopSettings,
    onCreateBill: (String, String, List<BillLineItem>, Map<Long, Int>, Double, String) -> Unit,
    onDeleteBill: (BillEntity) -> Unit,
    onClearLatestBill: () -> Unit,
) {
    val context = LocalContext.current
    var customerName by remember { mutableStateOf("") }
    var customerPhone by remember { mutableStateOf("") }
    var discountText by remember { mutableStateOf("0") }
    var paymentMode by remember { mutableStateOf("UPI / PhonePe") }
    var customItemTitle by remember { mutableStateOf("") }
    var customItemPrice by remember { mutableStateOf("") }
    var showStockPicker by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val lineItems = remember { mutableStateListOf<BillLineItem>() }
    val productDeductions = remember { mutableStateMapOf<Long, Int>() }

    val subtotal = lineItems.sumOf { it.lineTotal }
    val discount = discountText.toDoubleOrNull() ?: 0.0
    val grandTotal = (subtotal - discount).coerceAtLeast(0.0)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            AnimatedVisibility(visible = latestGeneratedBill != null) {
                latestGeneratedBill?.let { bill ->
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("latest_bill_banner"),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Text(
                                    text = "डिजिटल बिल तैयार! #${bill.billNumber}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            Text(
                                text = "${bill.customerName} • कुल देय: ${Formatters.formatInr(bill.totalInr)}",
                                style = MaterialTheme.typography.bodyMedium,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { IntentHelpers.generateAndShareBillPdf(context, bill, shopSettings, previewOnly = false) },
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("PDF शेयर")
                                }
                                Button(
                                    onClick = { IntentHelpers.shareBillTextWhatsApp(context, bill, shopSettings) },
                                    colors = ButtonDefaults.buttonColors(containerColor = WhatsAppGreen, contentColor = Color.White),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("WhatsApp बिल")
                                }
                            }
                        }
                    }
                }
            }
        }

        // Invoice Builder Card
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "नया डिजिटल बिल बनाएँ",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )

                    if (customers.isNotEmpty()) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            customers.take(4).forEach { cust ->
                                FilterChip(
                                    selected = customerPhone == cust.phone,
                                    onClick = {
                                        customerName = cust.name
                                        customerPhone = cust.phone
                                    },
                                    label = { Text(cust.name) },
                                )
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = customerName,
                            onValueChange = {
                                customerName = it
                                errorMsg = null
                            },
                            label = { Text("ग्राहक का नाम *") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("bill_customer_name"),
                        )
                        OutlinedTextField(
                            value = customerPhone,
                            onValueChange = {
                                customerPhone = it.filter { ch -> ch.isDigit() || ch == '+' }.take(13)
                                errorMsg = null
                            },
                            label = { Text("मोबाइल नं. *") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("bill_customer_phone"),
                        )
                    }

                    OutlinedButton(
                        onClick = { showStockPicker = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("bill_pick_stock_button"),
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("स्टॉक से फोन / एक्सेसरी चुनें")
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OutlinedTextField(
                            value = customItemTitle,
                            onValueChange = { customItemTitle = it },
                            label = { Text("रिपेयर / कस्टम आइटम") },
                            placeholder = { Text("जैसे स्क्रीन रिप्लेसमेंट") },
                            singleLine = true,
                            modifier = Modifier.weight(1.2f),
                        )
                        OutlinedTextField(
                            value = customItemPrice,
                            onValueChange = { customItemPrice = it.filter { ch -> ch.isDigit() } },
                            label = { Text("₹ राशि") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(0.7f),
                        )
                        Button(
                            onClick = {
                                val priceVal = customItemPrice.toDoubleOrNull()
                                if (customItemTitle.isNotBlank() && priceVal != null && priceVal > 0) {
                                    lineItems.add(BillLineItem(customItemTitle.trim(), 1, priceVal))
                                    customItemTitle = ""
                                    customItemPrice = ""
                                    errorMsg = null
                                }
                            },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp),
                        ) {
                            Text("जोड़ें")
                        }
                    }

                    if (lineItems.isNotEmpty()) {
                        HorizontalDivider()
                        lineItems.forEachIndexed { idx, item ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "${idx + 1}. ${item.title} x${item.qty}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    text = Formatters.formatInr(item.lineTotal),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                                IconButton(onClick = { lineItems.removeAt(idx) }) {
                                    Icon(Icons.Filled.Delete, contentDescription = "हटाएं", modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                        HorizontalDivider()
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = discountText,
                            onValueChange = { discountText = it.filter { ch -> ch.isDigit() } },
                            label = { Text("छूट (Discount ₹)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text("अंतिम देय राशि", style = MaterialTheme.typography.labelSmall)
                                Text(
                                    text = Formatters.formatInr(grandTotal),
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }

                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("UPI / PhonePe", "नकद (Cash)", "कार्ड (Card)").forEach { mode ->
                            FilterChip(
                                selected = paymentMode == mode,
                                onClick = { paymentMode = mode },
                                label = { Text(mode) },
                            )
                        }
                    }

                    if (errorMsg != null) {
                        Text(errorMsg!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }

                    Button(
                        onClick = {
                            if (customerName.isBlank() || customerPhone.length < 10 || lineItems.isEmpty()) {
                                errorMsg = "कृपया ग्राहक का नाम, नंबर और कम से कम 1 आइटम जोड़ें।"
                                return@Button
                            }
                            onClearLatestBill()
                            onCreateBill(
                                customerName,
                                customerPhone,
                                lineItems.toList(),
                                productDeductions.toMap(),
                                discount,
                                paymentMode,
                            )
                            lineItems.clear()
                            productDeductions.clear()
                            customerName = ""
                            customerPhone = ""
                            discountText = "0"
                            errorMsg = null
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("generate_bill_button"),
                    ) {
                        Icon(Icons.Filled.ReceiptLong, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("बिल सेव और जनरेट करें")
                    }
                }
            }
        }

        // Saved Bills History
        item {
            Text(
                text = "बनाए गए डिजिटल बिल (${bills.size})",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
        }

        items(bills, key = { it.id }) { bill ->
            val items = remember(bill.itemsSummary) { bill.itemsSummary.deserializeBillItems() }
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "#${bill.billNumber} • ${bill.customerName}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "${bill.customerPhone} • ${Formatters.formatDateTime(bill.createdAt)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(
                            text = Formatters.formatInr(bill.totalInr),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }

                    Text(
                        text = items.joinToString(", ") { "${it.title} x${it.qty}" },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = "भुगतान: ${bill.paymentMode}",
                        style = MaterialTheme.typography.labelMedium,
                    )

                    Spacer(modifier = Modifier.height(2.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(
                            onClick = { IntentHelpers.generateAndShareBillPdf(context, bill, shopSettings, previewOnly = true) },
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("PDF देखें")
                        }
                        OutlinedButton(
                            onClick = { IntentHelpers.generateAndShareBillPdf(context, bill, shopSettings, previewOnly = false) },
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("PDF शेयर")
                        }
                        Button(
                            onClick = { IntentHelpers.shareBillTextWhatsApp(context, bill, shopSettings) },
                            colors = ButtonDefaults.buttonColors(containerColor = WhatsAppGreen, contentColor = Color.White),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("WhatsApp")
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                    ) {
                        TextButton(onClick = { onDeleteBill(bill) }) {
                            Text("बिल हटाएं", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }

    if (showStockPicker) {
        StockPickerDialog(
            products = products.filter { it.stockCount > 0 },
            onDismiss = { showStockPicker = false },
            onPickProduct = { product ->
                lineItems.add(BillLineItem(product.name, 1, product.priceInr))
                productDeductions[product.id] = (productDeductions[product.id] ?: 0) + 1
                showStockPicker = false
            },
        )
    }
}

@Composable
private fun StockPickerDialog(
    products: List<ProductEntity>,
    onDismiss: () -> Unit,
    onPickProduct: (ProductEntity) -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("स्टॉक से आइटम चुनें", fontWeight = FontWeight.Bold) },
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (products.isEmpty()) {
                    item {
                        Text("स्टॉक में कोई उपलब्ध आइटम नहीं है।")
                    }
                } else {
                    items(products, key = { it.id }) { item ->
                        Surface(
                            onClick = { onPickProduct(item) },
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.name, fontWeight = FontWeight.Bold)
                                    Text(
                                        text = "स्टॉक: ${item.stockCount}",
                                        style = MaterialTheme.typography.bodySmall,
                                    )
                                }
                                Text(
                                    text = Formatters.formatInr(item.priceInr),
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("बंद करें") }
        },
    )
}

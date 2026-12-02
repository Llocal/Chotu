package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.ProductCategory
import com.example.data.local.ProductEntity
import com.example.data.local.RepairOrderEntity
import com.example.data.local.RepairStatus
import com.example.data.local.ShopSettings
import com.example.ui.components.ProductThumbnail
import com.example.ui.components.RepairStatusBadge
import com.example.ui.components.StockBadge
import com.example.ui.theme.AlertRed
import com.example.ui.theme.AlertRedBg
import com.example.util.Formatters
import com.example.util.IntentHelpers

@Composable
fun AdminStockTab(
    products: List<ProductEntity>,
    onSaveProduct: (ProductEntity) -> Unit,
    onAdjustStock: (ProductEntity, Int) -> Unit,
    onDeleteProduct: (ProductEntity) -> Unit,
) {
    var editingProduct by remember { mutableStateOf<ProductEntity?>(null) }
    var showAddProductDialog by remember { mutableStateOf(false) }

    val totalUnits = remember(products) { products.sumOf { it.stockCount } }
    val lowStockCount = remember(products) { products.count { it.stockCount <= 3 } }
    val stockValuation = remember(products) { products.sumOf { it.priceInr * it.stockCount } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                MetricTile(
                    label = "कुल स्टॉक पीस",
                    value = "$totalUnits",
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.weight(1f),
                )
                MetricTile(
                    label = "लो-स्टॉक अलर्ट",
                    value = "$lowStockCount आइटम",
                    containerColor = if (lowStockCount > 0) AlertRedBg else MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = if (lowStockCount > 0) AlertRed else MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.weight(1f),
                )
                MetricTile(
                    label = "स्टॉक मूल्य",
                    value = Formatters.formatInr(stockValuation),
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        item {
            Button(
                onClick = { showAddProductDialog = true },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_add_product_button"),
            ) {
                Icon(Icons.Filled.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("नया फोन / एक्सेसरी स्टॉक जोड़ें")
            }
        }

        items(products, key = { it.id }) { product ->
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ProductThumbnail(
                        imageKey = product.imageKey,
                        contentDescription = product.name,
                        modifier = Modifier.size(72.dp),
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = product.name,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${product.category.labelHi} • ${Formatters.formatInr(product.priceInr)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            StockBadge(stockCount = product.stockCount)
                            IconButton(
                                onClick = { onAdjustStock(product, -1) },
                                modifier = Modifier.size(32.dp),
                            ) {
                                Icon(Icons.Filled.Remove, contentDescription = "स्टॉक घटाएं")
                            }
                            IconButton(
                                onClick = { onAdjustStock(product, 1) },
                                modifier = Modifier.size(32.dp),
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = "स्टॉक बढ़ाएं")
                            }
                        }
                    }
                    Column {
                        IconButton(onClick = { editingProduct = product }) {
                            Icon(Icons.Filled.Edit, contentDescription = "संपादित करें")
                        }
                        IconButton(onClick = { onDeleteProduct(product) }) {
                            Icon(
                                imageVector = Icons.Filled.Delete,
                                contentDescription = "हटाएं",
                                tint = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAddProductDialog || editingProduct != null) {
        ProductEditorDialog(
            initial = editingProduct,
            onDismiss = {
                showAddProductDialog = false
                editingProduct = null
            },
            onSave = { saved ->
                onSaveProduct(saved)
                showAddProductDialog = false
                editingProduct = null
            },
        )
    }
}

@Composable
private fun MetricTile(
    label: String,
    value: String,
    containerColor: androidx.compose.ui.graphics.Color,
    contentColor: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        color = containerColor,
        shape = RoundedCornerShape(16.dp),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = contentColor.copy(alpha = 0.85f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProductEditorDialog(
    initial: ProductEntity?,
    onDismiss: () -> Unit,
    onSave: (ProductEntity) -> Unit,
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var brand by remember { mutableStateOf(initial?.brand ?: "") }
    var category by remember { mutableStateOf(initial?.category ?: ProductCategory.NEW_PHONE) }
    var price by remember { mutableStateOf(initial?.priceInr?.toLong()?.toString() ?: "") }
    var mrp by remember { mutableStateOf(initial?.mrpInr?.toLong()?.toString() ?: "") }
    var stock by remember { mutableStateOf(initial?.stockCount?.toString() ?: "1") }
    var specs by remember { mutableStateOf(initial?.specs ?: "") }
    var conditionNote by remember { mutableStateOf(initial?.conditionNote ?: "") }
    var isFeatured by remember { mutableStateOf(initial?.isFeatured ?: false) }
    var imageKey by remember { mutableStateOf(initial?.imageKey ?: "flagship") }
    var validationError by remember { mutableStateOf<String?>(null) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri ->
            if (uri != null) {
                imageKey = uri.toString()
            }
        },
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (initial == null) "नया प्रोडक्ट जोड़ें" else "प्रोडक्ट अपडेट करें",
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    ProductThumbnail(
                        imageKey = imageKey,
                        contentDescription = "Preview",
                        modifier = Modifier.size(64.dp),
                    )
                    OutlinedButton(
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                            )
                        },
                    ) {
                        Icon(Icons.Filled.PhotoLibrary, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("गैलरी से फोटो चुनें")
                    }
                }

                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        "flagship" to "नया फोन फोटो",
                        "refurb" to "सेकंड-हैंड फोटो",
                        "accessories" to "एक्सेसरी फोटो",
                    ).forEach { (key, label) ->
                        FilterChip(
                            selected = imageKey == key,
                            onClick = { imageKey = key },
                            label = { Text(label) },
                        )
                    }
                }

                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ProductCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.labelHi) },
                        )
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        validationError = null
                    },
                    label = { Text("प्रोडक्ट का नाम *") },
                    singleLine = true,
                )
                OutlinedTextField(
                    value = brand,
                    onValueChange = { brand = it },
                    label = { Text("ब्रांड (जैसे Apple, Samsung)") },
                    singleLine = true,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = price,
                        onValueChange = { price = it.filter { ch -> ch.isDigit() } },
                        label = { Text("बिक्री मूल्य ₹ *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = mrp,
                        onValueChange = { mrp = it.filter { ch -> ch.isDigit() } },
                        label = { Text("MRP ₹") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }
                OutlinedTextField(
                    value = stock,
                    onValueChange = { stock = it.filter { ch -> ch.isDigit() } },
                    label = { Text("उपलब्ध स्टॉक संख्या") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                )
                OutlinedTextField(
                    value = specs,
                    onValueChange = { specs = it },
                    label = { Text("स्पेसिफिकेशन (RAM/Storage/Watt)") },
                )
                OutlinedTextField(
                    value = conditionNote,
                    onValueChange = { conditionNote = it },
                    label = { Text("वारंटी / कंडीशन नोट") },
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = isFeatured, onCheckedChange = { isFeatured = it })
                    Text("होम स्क्रीन पर फ़ीचर करें")
                }

                if (validationError != null) {
                    Text(
                        text = validationError!!,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val parsedPrice = price.toDoubleOrNull()
                    if (name.isBlank() || parsedPrice == null || parsedPrice <= 0.0) {
                        validationError = "कृपया सही नाम और मूल्य दर्ज करें"
                        return@Button
                    }
                    onSave(
                        ProductEntity(
                            id = initial?.id ?: 0L,
                            name = name.trim(),
                            brand = brand.trim().ifBlank { "Generic" },
                            category = category,
                            priceInr = parsedPrice,
                            mrpInr = mrp.toDoubleOrNull()?.coerceAtLeast(parsedPrice) ?: parsedPrice,
                            stockCount = stock.toIntOrNull() ?: 1,
                            specs = specs.trim().ifBlank { "स्टैंडर्ड वारंटी के साथ उपलब्ध" },
                            conditionNote = conditionNote.trim().ifBlank { "दुकान पर उपलब्ध" },
                            imageKey = imageKey,
                            isFeatured = isFeatured,
                        ),
                    )
                },
            ) {
                Text("सेव करें")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("रद्द करें")
            }
        },
    )
}

@Composable
fun AdminJobsTab(
    repairs: List<RepairOrderEntity>,
    shopSettings: ShopSettings,
    onUpdateStatus: (RepairOrderEntity, RepairStatus, String, Double) -> Unit,
    onDeleteRepair: (RepairOrderEntity) -> Unit,
) {
    val context = LocalContext.current
    var statusFilter by remember { mutableStateOf<RepairStatus?>(null) }
    var editingOrder by remember { mutableStateOf<RepairOrderEntity?>(null) }

    val filteredRepairs = remember(repairs, statusFilter) {
        if (statusFilter == null) repairs else repairs.filter { it.status == statusFilter }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = statusFilter == null,
                        onClick = { statusFilter = null },
                        label = { Text("सभी (${repairs.size})") },
                    )
                }
                items(RepairStatus.entries) { status ->
                    FilterChip(
                        selected = statusFilter == status,
                        onClick = { statusFilter = status },
                        label = { Text("${status.labelHi} (${repairs.count { it.status == status }})") },
                    )
                }
            }
        }

        items(filteredRepairs, key = { it.id }) { order ->
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${order.jobSheetId} • ${order.deviceBrandModel}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "${order.customerName} (${order.customerPhone})",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        RepairStatusBadge(status = order.status)
                    }

                    Text(
                        text = "समस्या: ${order.issueType} • खर्च: ${Formatters.formatInr(order.estimatedCostInr)}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                    )
                    if (order.technicianNote.isNotBlank()) {
                        Text(
                            text = "नोट: ${order.technicianNote}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        RepairStatus.entries.forEach { targetStatus ->
                            val isSelected = order.status == targetStatus
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    onUpdateStatus(
                                        order,
                                        targetStatus,
                                        order.technicianNote,
                                        order.estimatedCostInr,
                                    )
                                },
                                label = { Text(targetStatus.labelHi) },
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = { editingOrder = order },
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("नोट / खर्च बदलें")
                        }
                        Button(
                            onClick = {
                                val targetPhone = order.customerPhone.filter { it.isDigit() }.let {
                                    if (it.length == 10) "91$it" else it
                                }
                                IntentHelpers.openWhatsAppChat(
                                    context = context,
                                    whatsappNumber = targetPhone,
                                    message = "नमस्ते ${order.customerName} जी, ${shopSettings.shopName} से अपडेट:\nJob Sheet ID: ${order.jobSheetId}\nमोबाइल: ${order.deviceBrandModel}\nताज़ा स्टेटस: ${order.status.labelHi} (${order.status.labelEn})\nअनुमानित खर्च: ${Formatters.formatInr(order.estimatedCostInr)}\n${order.technicianNote}",
                                )
                            },
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("WhatsApp सूचित")
                        }
                        IconButton(onClick = { onDeleteRepair(order) }) {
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

    editingOrder?.let { order ->
        RepairUpdateDialog(
            order = order,
            onDismiss = { editingOrder = null },
            onSave = { status, note, cost ->
                onUpdateStatus(order, status, note, cost)
                editingOrder = null
            },
        )
    }
}

@Composable
private fun RepairUpdateDialog(
    order: RepairOrderEntity,
    onDismiss: () -> Unit,
    onSave: (RepairStatus, String, Double) -> Unit,
) {
    var status by remember { mutableStateOf(order.status) }
    var note by remember { mutableStateOf(order.technicianNote) }
    var cost by remember { mutableStateOf(order.estimatedCostInr.toLong().toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("जॉब अपडेट: ${order.jobSheetId}", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    RepairStatus.entries.forEach { st ->
                        FilterChip(
                            selected = status == st,
                            onClick = { status = st },
                            label = { Text(st.labelHi) },
                        )
                    }
                }
                OutlinedTextField(
                    value = cost,
                    onValueChange = { cost = it.filter { ch -> ch.isDigit() } },
                    label = { Text("फाइनल / अनुमानित खर्च (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("टेक्नीशियन नोट") },
                    minLines = 2,
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(status, note, cost.toDoubleOrNull() ?: order.estimatedCostInr)
                },
            ) {
                Text("अपडेट सेव करें")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("रद्द करें") }
        },
    )
}

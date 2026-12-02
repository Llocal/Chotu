package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Inventory
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.BillEntity
import com.example.data.local.BillLineItem
import com.example.data.local.CustomerEntity
import com.example.data.local.ProductEntity
import com.example.data.local.RepairOrderEntity
import com.example.data.local.RepairStatus
import com.example.data.local.ShopSettings

enum class AdminSubTab(val title: String) {
    STOCK("स्टॉक"),
    JOBS("जॉब शीट्स"),
    CUSTOMERS("ग्राहक"),
    BILLING("बिलिंग"),
}

@Composable
fun AdminScreen(
    products: List<ProductEntity>,
    repairs: List<RepairOrderEntity>,
    customers: List<CustomerEntity>,
    bills: List<BillEntity>,
    latestGeneratedBill: BillEntity?,
    shopSettings: ShopSettings,
    onSaveProduct: (ProductEntity) -> Unit,
    onAdjustStock: (ProductEntity, Int) -> Unit,
    onDeleteProduct: (ProductEntity) -> Unit,
    onUpdateRepairStatus: (RepairOrderEntity, RepairStatus, String, Double) -> Unit,
    onDeleteRepair: (RepairOrderEntity) -> Unit,
    onSaveCustomer: (CustomerEntity) -> Unit,
    onDeleteCustomer: (CustomerEntity) -> Unit,
    onCreateBill: (String, String, List<BillLineItem>, Map<Long, Int>, Double, String) -> Unit,
    onDeleteBill: (BillEntity) -> Unit,
    onClearLatestBill: () -> Unit,
    onSaveShopSettings: (ShopSettings) -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedTab by remember { mutableStateOf(AdminSubTab.STOCK) }
    var showSettingsDialog by remember { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "दुकानदार एडमिन पैनल",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "स्टॉक, रिपेयर जॉब्स, ग्राहक रिकॉर्ड और डिजिटल बिलिंग",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            FilledTonalIconButton(
                onClick = { showSettingsDialog = true },
                modifier = Modifier.testTag("admin_settings_button"),
            ) {
                Icon(
                    imageVector = Icons.Filled.Settings,
                    contentDescription = "दुकान सेटिंग्स",
                )
            }
        }

        ScrollableTabRow(
            selectedTabIndex = selectedTab.ordinal,
            edgePadding = 16.dp,
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            AdminSubTab.entries.forEach { tab ->
                val icon = when (tab) {
                    AdminSubTab.STOCK -> Icons.Filled.Inventory
                    AdminSubTab.JOBS -> Icons.Filled.Build
                    AdminSubTab.CUSTOMERS -> Icons.Filled.People
                    AdminSubTab.BILLING -> Icons.Filled.ReceiptLong
                }
                Tab(
                    selected = selectedTab == tab,
                    onClick = { selectedTab = tab },
                    modifier = Modifier.testTag("admin_tab_${tab.name}"),
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(icon, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(tab.title, fontWeight = FontWeight.SemiBold)
                        }
                    },
                )
            }
        }

        when (selectedTab) {
            AdminSubTab.STOCK -> AdminStockTab(
                products = products,
                onSaveProduct = onSaveProduct,
                onAdjustStock = onAdjustStock,
                onDeleteProduct = onDeleteProduct,
            )

            AdminSubTab.JOBS -> AdminJobsTab(
                repairs = repairs,
                shopSettings = shopSettings,
                onUpdateStatus = onUpdateRepairStatus,
                onDeleteRepair = onDeleteRepair,
            )

            AdminSubTab.CUSTOMERS -> AdminCustomersTab(
                customers = customers,
                onSaveCustomer = onSaveCustomer,
                onDeleteCustomer = onDeleteCustomer,
            )

            AdminSubTab.BILLING -> AdminBillingTab(
                products = products,
                customers = customers,
                bills = bills,
                latestGeneratedBill = latestGeneratedBill,
                shopSettings = shopSettings,
                onCreateBill = onCreateBill,
                onDeleteBill = onDeleteBill,
                onClearLatestBill = onClearLatestBill,
            )
        }
    }

    if (showSettingsDialog) {
        ShopSettingsDialog(
            initialSettings = shopSettings,
            onDismiss = { showSettingsDialog = false },
            onSave = {
                onSaveShopSettings(it)
                showSettingsDialog = false
            },
        )
    }
}

@Composable
private fun ShopSettingsDialog(
    initialSettings: ShopSettings,
    onDismiss: () -> Unit,
    onSave: (ShopSettings) -> Unit,
) {
    var shopName by remember { mutableStateOf(initialSettings.shopName) }
    var tagline by remember { mutableStateOf(initialSettings.shopTagline) }
    var phone by remember { mutableStateOf(initialSettings.phoneNumber) }
    var whatsapp by remember { mutableStateOf(initialSettings.whatsappNumber) }
    var address by remember { mutableStateOf(initialSettings.shopAddress) }
    var footer by remember { mutableStateOf(initialSettings.billFooterNote) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("दुकान व संपर्क सेटिंग्स", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = shopName,
                    onValueChange = { shopName = it },
                    label = { Text("दुकान का नाम") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                )
                OutlinedTextField(
                    value = tagline,
                    onValueChange = { tagline = it },
                    label = { Text("टैगलाइन") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("कॉल नंबर") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                )
                OutlinedTextField(
                    value = whatsapp,
                    onValueChange = { whatsapp = it.filter { ch -> ch.isDigit() } },
                    label = { Text("WhatsApp नंबर (91 सहित)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                )
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text("दुकान का पता") },
                    shape = RoundedCornerShape(12.dp),
                )
                OutlinedTextField(
                    value = footer,
                    onValueChange = { footer = it },
                    label = { Text("बिल वारंटी / फुटर नोट") },
                    shape = RoundedCornerShape(12.dp),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        ShopSettings(
                            shopName = shopName.ifBlank { initialSettings.shopName },
                            shopTagline = tagline.ifBlank { initialSettings.shopTagline },
                            phoneNumber = phone.ifBlank { initialSettings.phoneNumber },
                            whatsappNumber = whatsapp.ifBlank { initialSettings.whatsappNumber },
                            shopAddress = address.ifBlank { initialSettings.shopAddress },
                            billFooterNote = footer.ifBlank { initialSettings.billFooterNote },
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

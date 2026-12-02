package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.RepairOrderEntity
import com.example.data.local.RepairStatus
import com.example.data.local.ShopSettings
import com.example.ui.components.DirectContactRow
import com.example.ui.components.RepairStatusBadge
import com.example.ui.theme.StatusReadyFg
import com.example.util.Formatters
import com.example.util.IntentHelpers

enum class RepairTabMode {
    TRACKER,
    BOOKING,
}

private data class RepairServicePreset(
    val title: String,
    val defaultCost: String,
)

private val REPAIR_SERVICE_PRESETS = listOf(
    RepairServicePreset("स्क्रीन बदलना", "2500"),
    RepairServicePreset("बैटरी बदलना", "1200"),
    RepairServicePreset("चार्जिंग जैक", "550"),
    RepairServicePreset("सॉफ्टवेयर / अपडेट", "400"),
    RepairServicePreset("स्पीकर / माइक", "650"),
    RepairServicePreset("वाटर डैमेज / अन्य", "900"),
)

@Composable
fun RepairScreen(
    activeMode: RepairTabMode,
    onModeChange: (RepairTabMode) -> Unit,
    jobSheetQuery: String,
    onJobSheetQueryChange: (String) -> Unit,
    trackedOrder: RepairOrderEntity?,
    recentOrders: List<RepairOrderEntity>,
    latestBookedOrder: RepairOrderEntity?,
    shopSettings: ShopSettings,
    onBookRepair: (
        customerName: String,
        customerPhone: String,
        deviceBrandModel: String,
        issueType: String,
        issueDescription: String,
        estimatedCostInr: Double,
        pickupAddress: String,
    ) -> Unit,
    onClearBookedBanner: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
    ) {
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "मोबाइल रिपेयरिंग सेंटर",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
        )
        Text(
            text = "घर बैठे रिपेयर बुक करें या Job Sheet ID से लाइव स्टेटस देखें",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(12.dp))

        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            SegmentedButton(
                selected = activeMode == RepairTabMode.TRACKER,
                onClick = { onModeChange(RepairTabMode.TRACKER) },
                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                modifier = Modifier.testTag("repair_tab_tracker"),
            ) {
                Text("लाइव ट्रैकर", fontWeight = FontWeight.SemiBold)
            }
            SegmentedButton(
                selected = activeMode == RepairTabMode.BOOKING,
                onClick = { onModeChange(RepairTabMode.BOOKING) },
                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                modifier = Modifier.testTag("repair_tab_booking"),
            ) {
                Text("रिपेयर बुक करें", fontWeight = FontWeight.SemiBold)
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        when (activeMode) {
            RepairTabMode.TRACKER -> RepairTrackerContent(
                jobSheetQuery = jobSheetQuery,
                onJobSheetQueryChange = onJobSheetQueryChange,
                trackedOrder = trackedOrder,
                recentOrders = recentOrders,
                shopSettings = shopSettings,
            )

            RepairTabMode.BOOKING -> RepairBookingContent(
                latestBookedOrder = latestBookedOrder,
                shopSettings = shopSettings,
                onBookRepair = onBookRepair,
                onTrackOrder = { id ->
                    onJobSheetQueryChange(id)
                    onClearBookedBanner()
                    onModeChange(RepairTabMode.TRACKER)
                },
                onClearBookedBanner = onClearBookedBanner,
            )
        }
    }
}

@Composable
private fun RepairTrackerContent(
    jobSheetQuery: String,
    onJobSheetQueryChange: (String) -> Unit,
    trackedOrder: RepairOrderEntity?,
    recentOrders: List<RepairOrderEntity>,
    shopSettings: ShopSettings,
) {
    val context = LocalContext.current

    LazyColumn(
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item {
            OutlinedTextField(
                value = jobSheetQuery,
                onValueChange = { onJobSheetQueryChange(it.uppercase()) },
                label = { Text("Job Sheet ID दर्ज करें") },
                placeholder = { Text("उदाहरण: JS-2026-1041") },
                leadingIcon = { Icon(Icons.Filled.QrCode2, contentDescription = null) },
                trailingIcon = {
                    if (jobSheetQuery.isNotEmpty()) {
                        IconButton(onClick = { onJobSheetQueryChange("") }) {
                            Icon(Icons.Filled.Clear, contentDescription = "साफ़ करें")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tracker_jobsheet_input"),
            )
        }

        if (recentOrders.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "त्वरित Job Sheets चुनें:",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(recentOrders.take(6), key = { it.id }) { order ->
                            FilterChip(
                                selected = jobSheetQuery.equals(order.jobSheetId, ignoreCase = true),
                                onClick = { onJobSheetQueryChange(order.jobSheetId) },
                                label = { Text(order.jobSheetId) },
                            )
                        }
                    }
                }
            }
        }

        item {
            if (trackedOrder == null) {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(40.dp),
                        )
                        Text(
                            text = if (jobSheetQuery.isBlank()) {
                                "ऊपर अपनी Job Sheet ID डालें"
                            } else {
                                "'$jobSheetQuery' के लिए कोई रिकॉर्ड नहीं मिला"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "सही ID जांचें या दुकान से WhatsApp पर संपर्क करें",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            } else {
                LiveJobSheetCard(
                    order = trackedOrder,
                    onWhatsAppClick = {
                        IntentHelpers.openWhatsAppChat(
                            context = context,
                            whatsappNumber = shopSettings.whatsappNumber,
                            message = "नमस्ते ${shopSettings.shopName}, मेरी Job Sheet ID ${trackedOrder.jobSheetId} (${trackedOrder.deviceBrandModel}) के रिपेयर स्टेटस की जानकारी चाहिए।",
                        )
                    },
                    onCallClick = { IntentHelpers.dialShop(context, shopSettings.phoneNumber) },
                )
            }
        }
    }
}

@Composable
private fun LiveJobSheetCard(
    order: RepairOrderEntity,
    onWhatsAppClick: () -> Unit,
    onCallClick: () -> Unit,
) {
    val progress = when (order.status) {
        RepairStatus.PENDING -> 0.33f
        RepairStatus.IN_PROGRESS -> 0.68f
        RepairStatus.READY -> 1.0f
    }

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("tracked_order_card"),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = order.jobSheetId,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = order.deviceBrandModel,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                RepairStatusBadge(status = order.status)
            }

            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(999.dp)),
                color = if (order.status == RepairStatus.READY) StatusReadyFg else MaterialTheme.colorScheme.primary,
            )

            // 3-step Visual Timeline
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                StepTimelineRow(
                    title = "1. बुकिंग प्राप्त (Pending)",
                    subtitle = "फोन रिपेयर क्यू में दर्ज हो गया है",
                    isCompleted = true,
                    isActive = order.status == RepairStatus.PENDING,
                )
                StepTimelineRow(
                    title = "2. रिपेयरिंग जारी (In Progress)",
                    subtitle = "टेक्नीशियन द्वारा पार्ट्स व हार्डवेयर जांच जारी",
                    isCompleted = order.status == RepairStatus.IN_PROGRESS || order.status == RepairStatus.READY,
                    isActive = order.status == RepairStatus.IN_PROGRESS,
                )
                StepTimelineRow(
                    title = "3. रिपेयर तैयार (Ready)",
                    subtitle = "टेस्टिंग पूरी — शॉप से फोन प्राप्त करें",
                    isCompleted = order.status == RepairStatus.READY,
                    isActive = order.status == RepairStatus.READY,
                )
            }

            HorizontalDivider()

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                DetailPairRow(label = "ग्राहक का नाम", value = order.customerName)
                DetailPairRow(label = "समस्या प्रकार", value = order.issueType)
                if (order.issueDescription.isNotBlank()) {
                    DetailPairRow(label = "विवरण", value = order.issueDescription)
                }
                DetailPairRow(label = "अनुमानित खर्च", value = Formatters.formatInr(order.estimatedCostInr))
                DetailPairRow(label = "अंतिम अपडेट", value = Formatters.formatDateTime(order.updatedAt))
            }

            if (order.technicianNote.isNotBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = "टेक्नीशियन नोट:",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        Text(
                            text = order.technicianNote,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                }
            }

            DirectContactRow(
                onWhatsAppClick = onWhatsAppClick,
                onCallClick = onCallClick,
                whatsAppTestTag = "tracker_whatsapp_button",
                callTestTag = "tracker_call_button",
            )
        }
    }
}

@Composable
private fun StepTimelineRow(
    title: String,
    subtitle: String,
    isCompleted: Boolean,
    isActive: Boolean,
) {
    val activeColor = MaterialTheme.colorScheme.primary
    val mutedColor = MaterialTheme.colorScheme.outline

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(if (isCompleted) activeColor else Color.Transparent)
                .border(
                    width = 2.dp,
                    color = if (isCompleted) activeColor else mutedColor,
                    shape = CircleShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (isCompleted) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(16.dp),
                )
            } else {
                Icon(
                    imageVector = Icons.Filled.Schedule,
                    contentDescription = null,
                    tint = mutedColor,
                    modifier = Modifier.size(14.dp),
                )
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = if (isActive || isCompleted) FontWeight.Bold else FontWeight.Medium,
                color = if (isCompleted) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun DetailPairRow(
    label: String,
    value: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(0.42f),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(0.58f),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RepairBookingContent(
    latestBookedOrder: RepairOrderEntity?,
    shopSettings: ShopSettings,
    onBookRepair: (
        customerName: String,
        customerPhone: String,
        deviceBrandModel: String,
        issueType: String,
        issueDescription: String,
        estimatedCostInr: Double,
        pickupAddress: String,
    ) -> Unit,
    onTrackOrder: (String) -> Unit,
    onClearBookedBanner: () -> Unit,
) {
    val context = LocalContext.current
    var selectedPreset by remember { mutableStateOf(REPAIR_SERVICE_PRESETS.first()) }
    var customerName by remember { mutableStateOf("") }
    var customerPhone by remember { mutableStateOf("") }
    var deviceBrandModel by remember { mutableStateOf("") }
    var issueDescription by remember { mutableStateOf("") }
    var estimatedCost by remember { mutableStateOf(selectedPreset.defaultCost) }
    var pickupAddress by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item {
            AnimatedVisibility(visible = latestBookedOrder != null) {
                latestBookedOrder?.let { booked ->
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("booking_confirmation_card"),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                                Text(
                                    text = "रिपेयरिंग बुकिंग सफल!",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            Text(
                                text = "आपकी Job Sheet ID: ${booked.jobSheetId}",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                            Text(
                                text = "${booked.deviceBrandModel} • ${booked.issueType}",
                                style = MaterialTheme.typography.bodyMedium,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { onTrackOrder(booked.jobSheetId) },
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Text("लाइव ट्रैक करें")
                                }
                                OutlinedButton(
                                    onClick = {
                                        IntentHelpers.openWhatsAppChat(
                                            context = context,
                                            whatsappNumber = shopSettings.whatsappNumber,
                                            message = "नमस्ते ${shopSettings.shopName}, मैंने रिपेयर बुक की है।\nJob Sheet ID: ${booked.jobSheetId}\nनाम: ${booked.customerName}\nमोबाइल मॉडल: ${booked.deviceBrandModel}\nसमस्या: ${booked.issueType}",
                                        )
                                    },
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Text("WhatsApp भेजें")
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = "समस्या का प्रकार चुनें",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
            )
            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                REPAIR_SERVICE_PRESETS.forEach { preset ->
                    FilterChip(
                        selected = selectedPreset == preset,
                        onClick = {
                            selectedPreset = preset
                            estimatedCost = preset.defaultCost
                        },
                        label = { Text(preset.title) },
                    )
                }
            }
        }

        item {
            OutlinedTextField(
                value = customerName,
                onValueChange = {
                    customerName = it
                    errorText = null
                },
                label = { Text("आपका नाम *") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("booking_name_input"),
            )
        }

        item {
            OutlinedTextField(
                value = customerPhone,
                onValueChange = {
                    customerPhone = it.filter { ch -> ch.isDigit() || ch == '+' }.take(13)
                    errorText = null
                },
                label = { Text("मोबाइल / WhatsApp नंबर *") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("booking_phone_input"),
            )
        }

        item {
            OutlinedTextField(
                value = deviceBrandModel,
                onValueChange = {
                    deviceBrandModel = it
                    errorText = null
                },
                label = { Text("मोबाइल ब्रांड और मॉडल *") },
                placeholder = { Text("जैसे: Samsung A54 / iPhone 13") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("booking_device_input"),
            )
        }

        item {
            OutlinedTextField(
                value = issueDescription,
                onValueChange = { issueDescription = it },
                label = { Text("समस्या का विवरण") },
                placeholder = { Text("जैसे: स्क्रीन टूट गई है या चार्जिंग पिन लूज़ है") },
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("booking_issue_input"),
            )
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = estimatedCost,
                    onValueChange = { estimatedCost = it.filter { ch -> ch.isDigit() } },
                    label = { Text("अनुमानित खर्च (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(0.45f),
                )
                OutlinedTextField(
                    value = pickupAddress,
                    onValueChange = { pickupAddress = it },
                    label = { Text("पिकअप पता (वैकल्पिक)") },
                    placeholder = { Text("शॉप विज़िट या घर का पता") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(0.55f),
                )
            }
        }

        if (errorText != null) {
            item {
                Text(
                    text = errorText!!,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }

        item {
            Button(
                onClick = {
                    if (customerName.isBlank() || customerPhone.length < 10 || deviceBrandModel.isBlank()) {
                        errorText = "कृपया नाम, 10 अंकों का मोबाइल नंबर और फोन मॉडल भरें।"
                        return@Button
                    }
                    onClearBookedBanner()
                    onBookRepair(
                        customerName,
                        customerPhone,
                        deviceBrandModel,
                        selectedPreset.title,
                        issueDescription,
                        estimatedCost.toDoubleOrNull() ?: 500.0,
                        pickupAddress.ifBlank { "शॉप विज़िट" },
                    )
                    customerName = ""
                    customerPhone = ""
                    deviceBrandModel = ""
                    issueDescription = ""
                    pickupAddress = ""
                    errorText = null
                },
                shape = RoundedCornerShape(16.dp),
                contentPadding = PaddingValues(vertical = 15.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("submit_repair_booking_button"),
            ) {
                Icon(Icons.Filled.Build, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "रिपेयरिंग बुक करें और Job Sheet ID पाएँ",
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
}

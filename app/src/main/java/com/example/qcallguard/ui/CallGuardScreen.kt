package com.example.qcallguard.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.qcallguard.data.AppState
import com.example.qcallguard.data.CallRecord
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CallGuardScreen(
    state: AppState,
    hasContactsPermission: Boolean,
    hasScreeningRole: Boolean,
    onRequestPermissions: () -> Unit,
    onToggleAi: (Boolean) -> Unit,
    onThresholdChange: (Double) -> Unit,
    onLabelRecord: (CallRecord, Boolean) -> Unit,
    onClearHistory: () -> Unit,
    onAddWhitelist: (String) -> Unit,
    onRemoveWhitelist: (String) -> Unit,
    onAddBlacklist: (String) -> Unit,
    onRemoveBlacklist: (String) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Tổng quan AI", "Trắng / Đen")

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Q Call Guard") },
                actions = {
                    if (selectedTab == 0 && state.records.isNotEmpty()) {
                        TextButton(onClick = onClearHistory) {
                            Text("Xóa log")
                        }
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            TabRow(selectedTabIndex = selectedTab) {
                tabs.forEachIndexed { index, title ->
                    Tab(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        text = { Text(title) }
                    )
                }
            }

            if (selectedTab == 0) {
                AiOverviewTab(
                    state = state,
                    hasContactsPermission = hasContactsPermission,
                    hasScreeningRole = hasScreeningRole,
                    onRequestPermissions = onRequestPermissions,
                    onToggleAi = onToggleAi,
                    onThresholdChange = onThresholdChange,
                    onLabelRecord = onLabelRecord
                )
            } else {
                ListsManagerTab(
                    whitelist = state.whitelist.sorted(),
                    blacklist = state.blacklist.sorted(),
                    onAddWhitelist = onAddWhitelist,
                    onRemoveWhitelist = onRemoveWhitelist,
                    onAddBlacklist = onAddBlacklist,
                    onRemoveBlacklist = onRemoveBlacklist
                )
            }
        }
    }
}

@Composable
private fun AiOverviewTab(
    state: AppState,
    hasContactsPermission: Boolean,
    hasScreeningRole: Boolean,
    onRequestPermissions: () -> Unit,
    onToggleAi: (Boolean) -> Unit,
    onThresholdChange: (Double) -> Unit,
    onLabelRecord: (CallRecord, Boolean) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (!hasContactsPermission || !hasScreeningRole) {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer
                )
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Cần cấp quyền để AI lọc cuộc gọi",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Danh bạ: ${if (hasContactsPermission) "Đã cấp" else "Chưa"} • Sàng lọc cuộc gọi: ${if (hasScreeningRole) "Đã cấp" else "Chưa"}",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Button(onClick = onRequestPermissions) {
                        Text("Cấp quyền ngay")
                    }
                }
            }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Chặn số rác bằng AI",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Số trong danh bạ & Whitelist luôn được cho qua",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    Switch(
                        checked = state.aiEnabled,
                        onCheckedChange = onToggleAi
                    )
                }

                HorizontalDivider()

                Text(
                    text = "Ngưỡng chặn: ${(state.blockThreshold * 100).toInt()}%",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium
                )
                Slider(
                    value = state.blockThreshold.toFloat(),
                    onValueChange = { onThresholdChange(it.toDouble()) },
                    valueRange = 0.4f..0.95f
                )
                Text(
                    text = "Thấp hơn = chặn gắt hơn • Cao hơn = tránh chặn nhầm shipper",
                    style = MaterialTheme.typography.labelSmall
                )
            }
        }

        Text(
            text = "Lịch sử cuộc gọi ngoài danh bạ (${state.records.size})",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold
        )

        if (state.records.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Chưa có cuộc gọi lạ nào được ghi nhận.",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                items(state.records, key = { it.id }) { record ->
                    CallRecordCard(record = record, onLabel = onLabelRecord)
                }
            }
        }
    }
}

@Composable
private fun ListsManagerTab(
    whitelist: List<String>,
    blacklist: List<String>,
    onAddWhitelist: (String) -> Unit,
    onRemoveWhitelist: (String) -> Unit,
    onAddBlacklist: (String) -> Unit,
    onRemoveBlacklist: (String) -> Unit
) {
    var phoneInput by remember { mutableStateOf("") }
    var activeFilter by remember { mutableIntStateOf(0) } // 0 = Whitelist, 1 = Blacklist

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        OutlinedTextField(
            value = phoneInput,
            onValueChange = { phoneInput = it },
            label = { Text("Nhập số điện thoại (vd: 0912345678)") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            modifier = Modifier.fillMaxWidth()
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = {
                    if (phoneInput.isNotBlank()) {
                        onAddWhitelist(phoneInput)
                        phoneInput = ""
                        activeFilter = 0
                    }
                },
                modifier = Modifier.weight(1f)
            ) {
                Text("+ Số trắng")
            }
            OutlinedButton(
                onClick = {
                    if (phoneInput.isNotBlank()) {
                        onAddBlacklist(phoneInput)
                        phoneInput = ""
                        activeFilter = 1
                    }
                },
                modifier = Modifier.weight(1f)
            ) {
                Text("+ Số đen")
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = activeFilter == 0,
                onClick = { activeFilter = 0 },
                label = { Text("Whitelist (${whitelist.size})") }
            )
            FilterChip(
                selected = activeFilter == 1,
                onClick = { activeFilter = 1 },
                label = { Text("Blacklist (${blacklist.size})") }
            )
        }

        val itemsToShow = if (activeFilter == 0) whitelist else blacklist
        if (itemsToShow.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (activeFilter == 0) {
                        "Chưa có số trắng nào."
                    } else {
                        "Chưa có số đen nào."
                    },
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                items(itemsToShow, key = { it }) { number ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = number,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = if (activeFilter == 0) "Luôn cho qua" else "Luôn chặn",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (activeFilter == 0) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.error
                                    }
                                )
                            }
                            TextButton(
                                onClick = {
                                    if (activeFilter == 0) onRemoveWhitelist(number)
                                    else onRemoveBlacklist(number)
                                }
                            ) {
                                Text("Xóa")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CallRecordCard(
    record: CallRecord,
    onLabel: (CallRecord, Boolean) -> Unit
) {
    val timeText = SimpleDateFormat("dd/MM HH:mm", Locale.getDefault())
        .format(Date(record.timestamp))

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = record.number,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (record.blocked) "Đã chặn" else "Cho qua",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (record.blocked) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.primary
                    }
                )
            }
            Text(
                text = "$timeText • ${record.reason}",
                style = MaterialTheme.typography.bodySmall
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = record.userLabel == "spam",
                    onClick = { onLabel(record, true) },
                    label = { Text("Báo Spam") }
                )
                FilterChip(
                    selected = record.userLabel == "safe",
                    onClick = { onLabel(record, false) },
                    label = { Text("Tin cậy / Shipper") }
                )
            }
        }
    }
}

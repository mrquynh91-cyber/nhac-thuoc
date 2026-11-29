package com.medlens.ai.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.medlens.ai.data.SavedHospital
import com.medlens.ai.ui.theme.AlertRed
import com.medlens.ai.ui.theme.InfoBlue
import com.medlens.ai.ui.theme.InfoBlueBg
import com.medlens.ai.ui.theme.MutedText
import com.medlens.ai.ui.theme.TealDark
import com.medlens.ai.ui.theme.TealLightContainer
import com.medlens.ai.ui.theme.TealPrimary

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun HospitalsScreen(
    hospitals: List<SavedHospital>,
    snackbarHostState: SnackbarHostState,
    onBack: () -> Unit,
    onSaveHospital: (SavedHospital) -> Unit,
    onDeleteHospital: (String) -> Unit
) {
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var showAddDialog by remember { mutableStateOf(false) }
    var editingHospital by remember { mutableStateOf<SavedHospital?>(null) }

    val filteredHospitals = remember(hospitals, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isBlank()) {
            hospitals
        } else {
            hospitals.filter { h ->
                h.name.lowercase().contains(q) ||
                    h.address.lowercase().contains(q) ||
                    h.departments.any { it.lowercase().contains(q) } ||
                    h.phone.lowercase().contains(q)
            }
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Danh bạ Bệnh viện đã khám",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Tự động tổng hợp từ các phiếu khám (${hospitals.size} cơ sở)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedText
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Quay lại")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = TealPrimary,
                contentColor = Color.White
            ) {
                Icon(Icons.Default.Add, contentDescription = "Thêm bệnh viện")
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (hospitals.size >= 2) {
                item {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Tìm tên bệnh viện, khoa, địa chỉ...") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = MutedText) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            if (filteredHospitals.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(
                            modifier = Modifier.padding(22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                Icons.Default.LocalHospital,
                                contentDescription = null,
                                tint = TealPrimary,
                                modifier = Modifier.size(44.dp)
                            )
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = if (hospitals.isEmpty()) {
                                    "Chưa có bệnh viện nào được lưu"
                                } else {
                                    "Không tìm thấy cơ sở y tế phù hợp"
                                },
                                style = MaterialTheme.typography.titleMedium
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "Mỗi khi bạn quét đơn thuốc hoặc phiếu xét nghiệm, app sẽ tự động trích xuất tên bệnh viện, địa chỉ, khoa khám, website và tổng hợp vào đây.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MutedText
                            )
                            Spacer(Modifier.height(14.dp))
                            Button(onClick = { showAddDialog = true }) {
                                Icon(Icons.Default.Add, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("Thêm bệnh viện thủ công")
                            }
                        }
                    }
                }
            } else {
                items(filteredHospitals, key = { it.id }) { hospital ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(
                                    Icons.Default.LocalHospital,
                                    contentDescription = null,
                                    tint = TealPrimary,
                                    modifier = Modifier.size(24.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = hospital.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    val visitLine = buildString {
                                        append("Đã khám ${hospital.visitCount} lần")
                                        if (hospital.lastVisitDate.isNotBlank()) {
                                            append(" • Gần nhất: ${hospital.lastVisitDate}")
                                        }
                                    }
                                    Text(
                                        text = visitLine,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TealPrimary,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }

                            if (hospital.address.isNotBlank()) {
                                Row(verticalAlignment = Alignment.Top) {
                                    Icon(
                                        Icons.Default.LocationOn,
                                        contentDescription = null,
                                        tint = MutedText,
                                        modifier = Modifier.size(17.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = hospital.address,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }

                            if (hospital.phone.isNotBlank()) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Default.Call,
                                        contentDescription = null,
                                        tint = MutedText,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "SĐT: ${hospital.phone}",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }

                            if (hospital.website.isNotBlank()) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Default.Language,
                                        contentDescription = null,
                                        tint = MutedText,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = hospital.website,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = InfoBlue
                                    )
                                }
                            }

                            if (hospital.departments.isNotEmpty()) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    hospital.departments.forEach { dept ->
                                        Surface(color = TealLightContainer, shape = RoundedCornerShape(8.dp)) {
                                            Text(
                                                text = dept,
                                                color = TealDark,
                                                style = MaterialTheme.typography.labelMedium,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            // Quick 1-tap actions: Maps, Call, Website
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                val mapQuery = listOf(hospital.name, hospital.address)
                                    .filter { it.isNotBlank() }
                                    .joinToString(", ")
                                FilledTonalButton(
                                    onClick = {
                                        runCatching {
                                            val uri = Uri.parse("geo:0,0?q=${Uri.encode(mapQuery)}")
                                            context.startActivity(Intent(Intent.ACTION_VIEW, uri))
                                        }
                                    },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Icon(Icons.Default.LocationOn, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Chỉ đường", style = MaterialTheme.typography.labelLarge)
                                }

                                if (hospital.phone.isNotBlank()) {
                                    FilledTonalButton(
                                        onClick = {
                                            runCatching {
                                                val digits = hospital.phone.filter { it.isDigit() || it == '+' }
                                                context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$digits")))
                                            }
                                        },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Gọi", style = MaterialTheme.typography.labelLarge)
                                    }
                                }

                                if (hospital.website.isNotBlank()) {
                                    OutlinedButton(
                                        onClick = {
                                            runCatching {
                                                val rawUrl = hospital.website.trim()
                                                val url = if (rawUrl.startsWith("http://") || rawUrl.startsWith("https://")) {
                                                    rawUrl
                                                } else {
                                                    "https://$rawUrl"
                                                }
                                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                            }
                                        },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        Icon(Icons.Default.Language, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Mở web", style = MaterialTheme.typography.labelLarge)
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                TextButton(onClick = { editingHospital = hospital }) {
                                    Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Sửa")
                                }
                                TextButton(onClick = { onDeleteHospital(hospital.id) }) {
                                    Icon(Icons.Default.Delete, contentDescription = null, tint = AlertRed, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Xóa", color = AlertRed)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog || editingHospital != null) {
        AddEditHospitalDialog(
            initial = editingHospital,
            onDismiss = {
                showAddDialog = false
                editingHospital = null
            },
            onSave = { saved ->
                onSaveHospital(saved)
                showAddDialog = false
                editingHospital = null
            }
        )
    }
}

@Composable
private fun AddEditHospitalDialog(
    initial: SavedHospital?,
    onDismiss: () -> Unit,
    onSave: (SavedHospital) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var address by remember { mutableStateOf(initial?.address ?: "") }
    var phone by remember { mutableStateOf(initial?.phone ?: "") }
    var website by remember { mutableStateOf(initial?.website ?: "") }
    var departments by remember { mutableStateOf(initial?.departments?.joinToString(", ") ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Thêm cơ sở y tế" else "Sửa thông tin bệnh viện") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Tên bệnh viện / phòng khám *") },
                    placeholder = { Text("Vd: Bệnh viện Nhi Đồng 1") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text("Địa chỉ") },
                    placeholder = { Text("Số 532 Lý Thái Tổ...") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Số điện thoại / Hotline") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = website,
                    onValueChange = { website = it },
                    label = { Text("Website") },
                    placeholder = { Text("www.nhidong.org.vn") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = departments,
                    onValueChange = { departments = it },
                    label = { Text("Các khoa / phòng khám (cách nhau dấu phẩy)") },
                    placeholder = { Text("Nội tổng quát, Khoa Gan mật...") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        val deptList = departments.split(",", ";")
                            .map { it.trim() }
                            .filter { it.isNotBlank() }
                            .distinct()
                        val saved = (initial ?: SavedHospital(name = name.trim())).copy(
                            name = name.trim(),
                            address = address.trim(),
                            phone = phone.trim(),
                            website = website.trim(),
                            departments = deptList
                        )
                        onSave(saved)
                    }
                }
            ) {
                Text("Lưu")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Hủy") }
        }
    )
}

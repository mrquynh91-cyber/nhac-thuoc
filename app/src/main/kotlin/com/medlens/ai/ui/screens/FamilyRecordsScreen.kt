package com.medlens.ai.ui.screens

import android.app.DatePickerDialog
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.MonitorHeart
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.medlens.ai.data.FamilyProfile
import com.medlens.ai.data.IndicatorTrendSeries
import com.medlens.ai.data.MedicalRecord
import com.medlens.ai.ui.components.TrendChartHub
import com.medlens.ai.ui.theme.AlertRed
import com.medlens.ai.ui.theme.AlertRedBg
import com.medlens.ai.ui.theme.InfoBlue
import com.medlens.ai.ui.theme.InfoBlueBg
import com.medlens.ai.ui.theme.MutedText
import com.medlens.ai.ui.theme.NormalGreen
import com.medlens.ai.ui.theme.NormalGreenBg
import com.medlens.ai.ui.theme.TealDark
import com.medlens.ai.ui.theme.TealLightContainer
import com.medlens.ai.ui.theme.TealPrimary
import com.medlens.ai.ui.theme.WarningAmber
import com.medlens.ai.ui.theme.WarningAmberBg
import java.io.File
import java.util.Calendar

@Composable
fun FamilyRecordsScreen(
    profiles: List<FamilyProfile>,
    activeProfile: FamilyProfile,
    records: List<MedicalRecord>,
    trends: List<IndicatorTrendSeries>,
    initialSubTab: Int = 0,
    onSelectProfile: (String) -> Unit,
    onSaveProfile: (FamilyProfile) -> Unit,
    onSaveBhytImage: (FamilyProfile, Uri) -> Unit,
    onSyncProfilesFromRecords: () -> Unit = {},
    onOpenRecord: (MedicalRecord) -> Unit,
    onNavigateToScan: () -> Unit,
    onOpenSettings: () -> Unit
) {
    var selectedSubTab by remember { mutableIntStateOf(initialSubTab) }
    var showMemberPickerDialog by remember { mutableStateOf(false) }
    var showAddMemberDialog by remember { mutableStateOf(false) }

    LaunchedEffect(initialSubTab) {
        if (initialSubTab in 0..2) {
            selectedSubTab = initialSubTab
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Compact Header + Single-Row Scalable Family Member Picker
        Column(modifier = Modifier.padding(fromHorizontal = 16.dp, top = 14.dp, bottom = 8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Sổ Khám Gia Đình",
                    style = MaterialTheme.typography.headlineSmall
                )
                FilledTonalIconButton(onClick = onOpenSettings) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = "Cài đặt",
                        tint = TealPrimary
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = TealLightContainer.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { showMemberPickerDialog = true }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = null,
                            tint = TealDark,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        val subtitle = activeProfile.fullName
                            .takeIf { it.isNotBlank() && !it.equals(activeProfile.name, ignoreCase = true) }
                            ?: activeProfile.relationship
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = activeProfile.name,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = TealDark,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (subtitle.isNotBlank()) {
                                Text(
                                    text = " • $subtitle",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MutedText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                            }
                        }
                        Spacer(Modifier.width(6.dp))
                        Surface(
                            color = Color.White,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = "${profiles.size}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = TealDark,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        Icon(
                            imageVector = Icons.Default.ArrowDropDown,
                            contentDescription = "Chọn thành viên",
                            tint = TealDark,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                OutlinedButton(
                    onClick = { showAddMemberDialog = true },
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(3.dp))
                    Text("Thêm", maxLines = 1)
                }
            }
        }

        // 3 Sub-tabs: Phiếu khám | Biểu đồ | Thông tin
        val subTabs = listOf("Phiếu khám", "Biểu đồ", "Thông tin")
        TabRow(selectedTabIndex = selectedSubTab) {
            subTabs.forEachIndexed { idx, title ->
                Tab(
                    selected = selectedSubTab == idx,
                    onClick = { selectedSubTab = idx },
                    text = {
                        Text(
                            text = title,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                )
            }
        }

        when (selectedSubTab) {
            0 -> AllRecordsSubTab(
                activeProfile = activeProfile,
                records = records,
                onOpenRecord = onOpenRecord,
                onNavigateToScan = onNavigateToScan
            )

            1 -> TrendChartHub(
                activeProfile = activeProfile,
                trends = trends,
                onNavigateToScan = onNavigateToScan
            )

            2 -> BasicProfileInfoSubTab(
                profile = activeProfile,
                ownRecordsCount = records.size,
                onSaveProfile = onSaveProfile,
                onSaveBhytImage = onSaveBhytImage,
                onSyncProfilesFromRecords = onSyncProfilesFromRecords
            )
        }
    }

    if (showMemberPickerDialog) {
        FamilyMemberPickerDialog(
            profiles = profiles,
            activeProfileId = activeProfile.id,
            onDismiss = { showMemberPickerDialog = false },
            onSelectProfile = { profileId ->
                onSelectProfile(profileId)
                showMemberPickerDialog = false
            },
            onAddNewMember = {
                showMemberPickerDialog = false
                showAddMemberDialog = true
            }
        )
    }

    if (showAddMemberDialog) {
        AddFamilyMemberDialog(
            onDismiss = { showAddMemberDialog = false },
            onSave = { newMember ->
                onSaveProfile(newMember)
                showAddMemberDialog = false
            }
        )
    }
}

private fun Modifier.padding(
    fromHorizontal: androidx.compose.ui.unit.Dp,
    top: androidx.compose.ui.unit.Dp,
    bottom: androidx.compose.ui.unit.Dp
): Modifier = this.padding(start = fromHorizontal, end = fromHorizontal, top = top, bottom = bottom)

@Composable
private fun AllRecordsSubTab(
    activeProfile: FamilyProfile,
    records: List<MedicalRecord>,
    onOpenRecord: (MedicalRecord) -> Unit,
    onNavigateToScan: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (records.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Hồ sơ '${activeProfile.name}' chưa có lịch sử khám",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Dữ liệu khám của từng thành viên được tách riêng hoàn toàn. Hãy quét phiếu khám của riêng ${activeProfile.name} để lưu tại đây.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MutedText
                        )
                        Spacer(Modifier.height(12.dp))
                        FilledTonalButton(onClick = onNavigateToScan) {
                            Text("Quét phiếu khám cho ${activeProfile.name}")
                        }
                    }
                }
            }
        } else {
            items(records, key = { it.id }) { record ->
                MedicalRecordSummaryRow(record = record, onClick = { onOpenRecord(record) })
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BasicProfileInfoSubTab(
    profile: FamilyProfile,
    ownRecordsCount: Int = 0,
    onSaveProfile: (FamilyProfile) -> Unit,
    onSaveBhytImage: (FamilyProfile, Uri) -> Unit,
    onSyncProfilesFromRecords: () -> Unit = {}
) {
    val context = LocalContext.current
    var name by remember(profile) { mutableStateOf(profile.name) }
    var fullName by remember(profile) { mutableStateOf(profile.fullName) }
    var dateOfBirth by remember(profile) { mutableStateOf(profile.dateOfBirth.ifBlank { profile.birthYear }) }
    var gender by remember(profile) { mutableStateOf(profile.gender) }
    var heightCm by remember(profile) { mutableStateOf(profile.heightCm) }
    var weightKg by remember(profile) { mutableStateOf(profile.weightKg) }
    var bloodType by remember(profile) { mutableStateOf(profile.bloodType) }
    var bloodPressure by remember(profile) { mutableStateOf(profile.bloodPressure) }
    var drugAllergies by remember(profile) { mutableStateOf(profile.drugAllergies) }
    var chronicConditions by remember(profile) { mutableStateOf(profile.chronicConditions) }
    var bhytNumber by remember(profile) { mutableStateOf(profile.bhytCardNumber) }
    var emergencyContact by remember(profile) { mutableStateOf(profile.emergencyContact) }

    val draftProfile = remember(name, dateOfBirth, gender, heightCm, weightKg) {
        profile.copy(
            name = name,
            dateOfBirth = dateOfBirth,
            birthYear = dateOfBirth,
            gender = gender,
            heightCm = heightCm,
            weightKg = weightKg
        )
    }
    val liveAge = draftProfile.calculatedAge()
    val liveBmi = draftProfile.calculatedBmi()
    val liveBmiCat = draftProfile.bmiCategoryVi()

    val bhytPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onSaveBhytImage(profile, uri)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Live Vitals & BMI Summary Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = TealLightContainer.copy(alpha = 0.55f)),
                border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.35f))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.MonitorHeart, contentDescription = null, tint = TealPrimary)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Chỉ số thể trạng • ${name.ifBlank { profile.name }}",
                            style = MaterialTheme.typography.titleMedium,
                            color = TealDark
                        )
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (liveAge != null) {
                            VitalsBadge(text = "$liveAge tuổi", bg = Color.White, fg = TealDark)
                        }
                        if (gender.isNotBlank()) {
                            VitalsBadge(text = gender, bg = Color.White, fg = TealDark)
                        }
                        if (heightCm.isNotBlank()) {
                            VitalsBadge(text = "Cao ${heightCm.trim()} cm", bg = Color.White, fg = TealDark)
                        }
                        if (weightKg.isNotBlank()) {
                            VitalsBadge(text = "Nặng ${weightKg.trim()} kg", bg = Color.White, fg = TealDark)
                        }
                        if (liveBmi != null && liveBmiCat != null) {
                            val (bmiBg, bmiFg) = when {
                                liveBmi < 18.5 -> InfoBlueBg to InfoBlue
                                liveBmi < 23.0 -> NormalGreenBg to NormalGreen
                                liveBmi < 25.0 -> WarningAmberBg to WarningAmber
                                else -> AlertRedBg to AlertRed
                            }
                            VitalsBadge(
                                text = "BMI %.1f • %s".format(liveBmi, liveBmiCat),
                                bg = bmiBg,
                                fg = bmiFg
                            )
                        }
                        if (liveAge == null && heightCm.isBlank() && weightKg.isBlank()) {
                            Text(
                                text = "Điền ngày sinh, chiều cao và cân nặng bên dưới để tự tính BMI & gợi ý thực đơn ăn kiêng chuẩn hơn.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MutedText
                            )
                        }
                    }
                    if (ownRecordsCount > 0 || profile.fullName.isNotBlank()) {
                        OutlinedButton(
                            onClick = onSyncProfilesFromRecords,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                        ) {
                            Text("Đồng bộ từ phiếu khám của ${profile.name}")
                        }
                    }
                }
            }
        }

        // Editable Profile Form
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Thông tin cá nhân & y tế (${profile.relationship})",
                        style = MaterialTheme.typography.titleMedium
                    )
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Tên gọi ngắn (hiện trên tab)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = fullName,
                        onValueChange = { fullName = it },
                        label = { Text("Họ và tên đầy đủ (tự điền khi quét phiếu)") },
                        placeholder = { Text("Vd: Nguyễn Văn A") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Date of birth with calendar picker
                    OutlinedTextField(
                        value = dateOfBirth,
                        onValueChange = { dateOfBirth = it },
                        label = { Text("Ngày tháng năm sinh (dd/MM/yyyy)") },
                        placeholder = { Text("Vd: 15/08/1965") },
                        singleLine = true,
                        trailingIcon = {
                            IconButton(
                                onClick = {
                                    val cal = Calendar.getInstance()
                                    val dmy = Regex("^(\\d{1,2})[/\\-.](\\d{1,2})[/\\-.](\\d{4})$")
                                        .find(dateOfBirth.trim())
                                    val initYear = dmy?.groupValues?.get(3)?.toIntOrNull()
                                        ?: dateOfBirth.trim().toIntOrNull()?.takeIf { it in 1900..cal.get(Calendar.YEAR) }
                                        ?: (cal.get(Calendar.YEAR) - 35)
                                    val initMonth = (dmy?.groupValues?.get(2)?.toIntOrNull() ?: 1) - 1
                                    val initDay = dmy?.groupValues?.get(1)?.toIntOrNull() ?: 1
                                    DatePickerDialog(
                                        context,
                                        { _, y, m, d ->
                                            dateOfBirth = "%02d/%02d/%04d".format(d, m + 1, y)
                                        },
                                        initYear,
                                        initMonth.coerceIn(0, 11),
                                        initDay.coerceIn(1, 31)
                                    ).show()
                                }
                            ) {
                                Icon(
                                    Icons.Default.CalendarMonth,
                                    contentDescription = "Chọn ngày sinh",
                                    tint = TealPrimary
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Gender chips
                    Text("Giới tính", style = MaterialTheme.typography.labelMedium, color = MutedText)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Nam", "Nữ", "Khác").forEach { option ->
                            FilterChip(
                                selected = gender == option,
                                onClick = { gender = if (gender == option) "" else option },
                                label = { Text(option) }
                            )
                        }
                    }

                    // Height & Weight side by side
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = heightCm,
                            onValueChange = { v -> heightCm = v.filter { it.isDigit() || it == '.' || it == ',' }.take(5) },
                            label = { Text("Chiều cao (cm)") },
                            placeholder = { Text("Vd: 168") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = weightKg,
                            onValueChange = { v -> weightKg = v.filter { it.isDigit() || it == '.' || it == ',' }.take(5) },
                            label = { Text("Cân nặng (kg)") },
                            placeholder = { Text("Vd: 65") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Blood type & Blood pressure side by side
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = bloodType,
                            onValueChange = { bloodType = it },
                            label = { Text("Nhóm máu") },
                            placeholder = { Text("O+, A+, B+...") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = bloodPressure,
                            onValueChange = { bloodPressure = it },
                            label = { Text("Huyết áp") },
                            placeholder = { Text("120/80") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    OutlinedTextField(
                        value = drugAllergies,
                        onValueChange = { drugAllergies = it },
                        label = { Text("Tiền sử dị ứng thuốc / thực phẩm") },
                        placeholder = { Text("Vd: Dị ứng Penicillin, hải sản...") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = chronicConditions,
                        onValueChange = { chronicConditions = it },
                        label = { Text("Bệnh nền đang theo dõi") },
                        placeholder = { Text("Vd: Viêm gan B, huyết áp cao, tiểu đường...") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = bhytNumber,
                        onValueChange = { bhytNumber = it },
                        label = { Text("Mã số thẻ BHYT") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = emergencyContact,
                        onValueChange = { emergencyContact = it },
                        label = { Text("SĐT người thân / liên hệ khẩn cấp") },
                        placeholder = { Text("Vd: 09xx xxx xxx (Con trai)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Button(
                        onClick = {
                            val extractedYear = Regex("(\\d{4})").find(dateOfBirth)?.groupValues?.get(1).orEmpty()
                            onSaveProfile(
                                profile.copy(
                                    name = name.ifBlank { profile.name },
                                    fullName = fullName.trim(),
                                    dateOfBirth = dateOfBirth.trim(),
                                    birthYear = extractedYear.ifBlank { profile.birthYear },
                                    gender = gender.trim(),
                                    heightCm = heightCm.trim(),
                                    weightKg = weightKg.trim(),
                                    bloodType = bloodType.trim(),
                                    bloodPressure = bloodPressure.trim(),
                                    drugAllergies = drugAllergies.trim(),
                                    chronicConditions = chronicConditions.trim(),
                                    bhytCardNumber = bhytNumber.trim(),
                                    emergencyContact = emergencyContact.trim()
                                )
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Lưu thông tin hồ sơ")
                    }
                }
            }
        }

        // BHYT Card Image Section
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.CreditCard, contentDescription = null, tint = TealPrimary)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Ảnh thẻ BHYT",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    val bhytPath = profile.bhytImagePath?.takeIf { File(it).exists() }
                    if (bhytPath != null) {
                        AsyncImage(
                            model = File(bhytPath),
                            contentDescription = "Ảnh thẻ BHYT",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(180.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                        Spacer(Modifier.height(10.dp))
                    } else {
                        Text(
                            text = "Lưu ảnh chụp thẻ BHYT để mở nhanh mỗi khi đi khám bệnh.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedText
                        )
                        Spacer(Modifier.height(10.dp))
                    }
                    FilledTonalButton(
                        onClick = {
                            bhytPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (bhytPath == null) "Chọn ảnh thẻ BHYT" else "Đổi ảnh thẻ BHYT")
                    }
                }
            }
        }
    }
}

@Composable
private fun VitalsBadge(text: String, bg: Color, fg: Color) {
    Surface(color = bg, shape = RoundedCornerShape(50)) {
        Text(
            text = text,
            color = fg,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}

@Composable
private fun AddFamilyMemberDialog(
    onDismiss: () -> Unit,
    onSave: (FamilyProfile) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var fullName by remember { mutableStateOf("") }
    var relationship by remember { mutableStateOf("Người thân") }
    var dateOfBirth by remember { mutableStateOf("") }
    var gender by remember { mutableStateOf("") }
    var allergies by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Thêm thành viên gia đình") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Tên gọi *") },
                    placeholder = { Text("Ví dụ: con Bông, Bà Nội...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it },
                    label = { Text("Họ và tên đầy đủ (để khớp khi quét)") },
                    placeholder = { Text("Ví dụ: Đinh Nhật An") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = relationship,
                    onValueChange = { relationship = it },
                    label = { Text("Mối quan hệ") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = dateOfBirth,
                    onValueChange = { dateOfBirth = it },
                    label = { Text("Ngày tháng năm sinh") },
                    placeholder = { Text("Vd: 20/05/1958") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Nam", "Nữ").forEach { g ->
                        FilterChip(
                            selected = gender == g,
                            onClick = { gender = if (gender == g) "" else g },
                            label = { Text(g) }
                        )
                    }
                }
                OutlinedTextField(
                    value = allergies,
                    onValueChange = { allergies = it },
                    label = { Text("Dị ứng thuốc (nếu có)") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        val extractedYear = Regex("(\\d{4})").find(dateOfBirth)?.groupValues?.get(1).orEmpty()
                        onSave(
                            FamilyProfile(
                                name = name.trim(),
                                fullName = fullName.trim(),
                                relationship = relationship.ifBlank { "Người thân" },
                                dateOfBirth = dateOfBirth.trim(),
                                birthYear = extractedYear,
                                gender = gender,
                                drugAllergies = allergies.trim()
                            )
                        )
                    }
                }
            ) {
                Text("Tạo hồ sơ")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Hủy")
            }
        }
    )
}

@Composable
private fun FamilyMemberPickerDialog(
    profiles: List<FamilyProfile>,
    activeProfileId: String,
    onDismiss: () -> Unit,
    onSelectProfile: (String) -> Unit,
    onAddNewMember: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    val filteredProfiles = remember(profiles, searchQuery) {
        val normQuery = FamilyProfile.stripVietnameseAccents(searchQuery)
        if (normQuery.isBlank()) {
            profiles
        } else {
            profiles.filter { prof ->
                FamilyProfile.stripVietnameseAccents(prof.name).contains(normQuery) ||
                    FamilyProfile.stripVietnameseAccents(prof.fullName).contains(normQuery) ||
                    FamilyProfile.stripVietnameseAccents(prof.relationship).contains(normQuery)
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Chọn thành viên (${profiles.size} người)",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (profiles.size >= 5) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Tìm tên, họ tên, quan hệ...") },
                        leadingIcon = {
                            Icon(
                                Icons.Default.Search,
                                contentDescription = null,
                                tint = MutedText,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        trailingIcon = {
                            if (searchQuery.isNotBlank()) {
                                IconButton(
                                    onClick = { searchQuery = "" },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Close,
                                        contentDescription = "Xóa tìm kiếm",
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (filteredProfiles.isEmpty()) {
                    Text(
                        text = "Không tìm thấy thành viên nào khớp \"$searchQuery\".",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MutedText,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 340.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(filteredProfiles, key = { it.id }) { prof ->
                            val isSelected = prof.id == activeProfileId
                            val metaParts = buildList {
                                if (prof.fullName.isNotBlank() && !prof.fullName.equals(prof.name, ignoreCase = true)) {
                                    add(prof.fullName)
                                }
                                if (prof.relationship.isNotBlank()) add(prof.relationship)
                                prof.calculatedAge()?.let { add("$it tuổi") }
                            }
                            Surface(
                                color = if (isSelected) TealLightContainer.copy(alpha = 0.7f) else MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) TealPrimary else MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onSelectProfile(prof.id) }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(if (isSelected) TealPrimary else TealLightContainer),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = prof.name.trim().firstOrNull()?.uppercase() ?: "?",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isSelected) Color.White else TealDark
                                        )
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = prof.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                            color = if (isSelected) TealDark else MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (metaParts.isNotEmpty()) {
                                            Text(
                                                text = metaParts.joinToString(" • "),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MutedText,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    if (isSelected) {
                                        Spacer(Modifier.width(8.dp))
                                        Icon(
                                            imageVector = Icons.Default.CheckCircle,
                                            contentDescription = "Đang chọn",
                                            tint = TealPrimary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            FilledTonalButton(onClick = onAddNewMember) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Thêm người mới")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Đóng")
            }
        }
    )
}

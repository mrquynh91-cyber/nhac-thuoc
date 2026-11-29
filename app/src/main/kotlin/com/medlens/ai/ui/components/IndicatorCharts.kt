package com.medlens.ai.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.medlens.ai.data.FamilyProfile
import com.medlens.ai.data.IndicatorCategory
import com.medlens.ai.data.IndicatorStatus
import com.medlens.ai.data.IndicatorTrendPoint
import com.medlens.ai.data.IndicatorTrendSeries
import com.medlens.ai.data.ParsedReferenceRange
import com.medlens.ai.ui.theme.AlertRed
import com.medlens.ai.ui.theme.AlertRedBg
import com.medlens.ai.ui.theme.DividerSubtle
import com.medlens.ai.ui.theme.InfoBlue
import com.medlens.ai.ui.theme.InfoBlueBg
import com.medlens.ai.ui.theme.MutedText
import com.medlens.ai.ui.theme.NormalGreen
import com.medlens.ai.ui.theme.NormalGreenBg
import com.medlens.ai.ui.theme.SlateText
import com.medlens.ai.ui.theme.TealDark
import com.medlens.ai.ui.theme.TealLightContainer
import com.medlens.ai.ui.theme.TealPrimary
import com.medlens.ai.ui.theme.WarningAmber
import com.medlens.ai.ui.theme.WarningAmberBg
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.round

private enum class ChartViewMode {
    COMPACT,
    DETAILED
}

private enum class IndicatorQuickFilter(val labelVi: String) {
    ALL("Tất cả"),
    ABNORMAL("Cần chú ý"),
    MULTI_VISIT("≥ 2 lần đo"),
    NORMAL("Bình thường")
}

@Composable
fun TrendChartHub(
    activeProfile: FamilyProfile,
    trends: List<IndicatorTrendSeries>,
    onNavigateToScan: () -> Unit
) {
    if (trends.isEmpty()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp)
        ) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.ShowChart,
                            contentDescription = null,
                            tint = TealPrimary,
                            modifier = Modifier.size(44.dp)
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Chưa có dữ liệu biểu đồ cho ${activeProfile.name}",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Biểu đồ chỉ tổng hợp từ các phiếu xét nghiệm của riêng ${activeProfile.name}. Khi quét phiếu xét nghiệm, app sẽ tự gom nhóm chỉ số (Gan, Mỡ máu, Đông máu, Huyết học...) và vẽ biểu đồ chi tiết.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MutedText
                        )
                        Spacer(Modifier.height(12.dp))
                        Button(onClick = onNavigateToScan) {
                            Text("Quét phiếu xét nghiệm cho ${activeProfile.name}")
                        }
                    }
                }
            }
        }
        return
    }

    var viewMode by remember(activeProfile.id) { mutableStateOf(ChartViewMode.COMPACT) }
    var selectedIndicatorName by remember(activeProfile.id, trends) {
        mutableStateOf(trends.first().indicatorName)
    }
    var quickFilter by remember(activeProfile.id) { mutableStateOf(IndicatorQuickFilter.ALL) }
    var selectedCategory by remember(activeProfile.id) { mutableStateOf<IndicatorCategory?>(null) }
    var searchQuery by remember(activeProfile.id) { mutableStateOf("") }
    var pickerDropdownExpanded by remember { mutableStateOf(false) }

    val abnormalCount = remember(trends) { trends.count { it.isAbnormal } }
    val multiVisitCount = remember(trends) { trends.count { it.hasTrend } }
    val normalCount = remember(trends) { trends.count { !it.isAbnormal } }

    val availableCategories = remember(trends) {
        trends.groupBy { it.category }
            .entries
            .sortedBy { it.key.sortOrder }
            .map { it.key to it.value.size }
    }

    val filteredTrends = remember(trends, quickFilter, selectedCategory, searchQuery) {
        val normQuery = FamilyProfile.stripVietnameseAccents(searchQuery).trim().lowercase()
        trends.filter { series ->
            val passQuick = when (quickFilter) {
                IndicatorQuickFilter.ALL -> true
                IndicatorQuickFilter.ABNORMAL -> series.isAbnormal
                IndicatorQuickFilter.MULTI_VISIT -> series.hasTrend
                IndicatorQuickFilter.NORMAL -> !series.isAbnormal
            }
            val passCat = selectedCategory == null || series.category == selectedCategory
            val passQuery = normQuery.isBlank() ||
                FamilyProfile.stripVietnameseAccents(series.indicatorName).lowercase().contains(normQuery) ||
                FamilyProfile.stripVietnameseAccents(series.category.labelVi).lowercase().contains(normQuery) ||
                series.unit.lowercase().contains(normQuery)
            passQuick && passCat && passQuery
        }
    }

    val activeSeries = remember(trends, filteredTrends, selectedIndicatorName) {
        filteredTrends.firstOrNull { it.indicatorName == selectedIndicatorName }
            ?: filteredTrends.firstOrNull()
            ?: trends.firstOrNull { it.indicatorName == selectedIndicatorName }
            ?: trends.first()
    }

    LaunchedEffect(activeSeries.indicatorName) {
        if (selectedIndicatorName != activeSeries.indicatorName) {
            selectedIndicatorName = activeSeries.indicatorName
        }
    }

    val groupedFiltered = remember(filteredTrends) {
        filteredTrends.groupBy { it.category }
            .entries
            .sortedBy { it.key.sortOrder }
    }

    var collapsedCategories by remember(activeProfile.id, trends.size) {
        val initialCollapsed = if (trends.size > 14) {
            availableCategories
                .map { it.first }
                .filter { cat ->
                    val groupItems = trends.filter { it.category == cat }
                    cat != activeSeries.category && groupItems.none { it.isAbnormal }
                }
                .toSet()
        } else {
            emptySet()
        }
        mutableStateOf(initialCollapsed)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 1. Segmented Mode Switcher: Tổng quan gọn | Biểu đồ chi tiết
        item {
            ChartModeSegmentedBar(
                mode = viewMode,
                totalIndicators = trends.size,
                onModeChange = { viewMode = it }
            )
        }

        if (viewMode == ChartViewMode.COMPACT) {
            // 2. Compact Status Filter Strip
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    item {
                        CompactFilterPill(
                            text = "Tất cả (${trends.size})",
                            selected = quickFilter == IndicatorQuickFilter.ALL,
                            accentColor = TealPrimary,
                            accentBg = TealLightContainer,
                            onClick = { quickFilter = IndicatorQuickFilter.ALL }
                        )
                    }
                    if (abnormalCount > 0) {
                        item {
                            CompactFilterPill(
                                text = "Cần chú ý ($abnormalCount)",
                                selected = quickFilter == IndicatorQuickFilter.ABNORMAL,
                                accentColor = AlertRed,
                                accentBg = AlertRedBg,
                                onClick = {
                                    val nextFilter = if (quickFilter == IndicatorQuickFilter.ABNORMAL) {
                                        IndicatorQuickFilter.ALL
                                    } else {
                                        IndicatorQuickFilter.ABNORMAL
                                    }
                                    quickFilter = nextFilter
                                    if (nextFilter == IndicatorQuickFilter.ABNORMAL &&
                                        selectedCategory != null &&
                                        trends.none { it.category == selectedCategory && it.isAbnormal }
                                    ) {
                                        selectedCategory = null
                                    }
                                }
                            )
                        }
                    }
                    if (multiVisitCount > 0) {
                        item {
                            CompactFilterPill(
                                text = "≥ 2 lần ($multiVisitCount)",
                                selected = quickFilter == IndicatorQuickFilter.MULTI_VISIT,
                                accentColor = InfoBlue,
                                accentBg = InfoBlueBg,
                                onClick = {
                                    val nextFilter = if (quickFilter == IndicatorQuickFilter.MULTI_VISIT) {
                                        IndicatorQuickFilter.ALL
                                    } else {
                                        IndicatorQuickFilter.MULTI_VISIT
                                    }
                                    quickFilter = nextFilter
                                    if (nextFilter == IndicatorQuickFilter.MULTI_VISIT &&
                                        selectedCategory != null &&
                                        trends.none { it.category == selectedCategory && it.hasTrend }
                                    ) {
                                        selectedCategory = null
                                    }
                                }
                            )
                        }
                    }
                    if (normalCount > 0) {
                        item {
                            CompactFilterPill(
                                text = "Bình thường ($normalCount)",
                                selected = quickFilter == IndicatorQuickFilter.NORMAL,
                                accentColor = NormalGreen,
                                accentBg = NormalGreenBg,
                                onClick = {
                                    val nextFilter = if (quickFilter == IndicatorQuickFilter.NORMAL) {
                                        IndicatorQuickFilter.ALL
                                    } else {
                                        IndicatorQuickFilter.NORMAL
                                    }
                                    quickFilter = nextFilter
                                    if (nextFilter == IndicatorQuickFilter.NORMAL &&
                                        selectedCategory != null &&
                                        trends.none { it.category == selectedCategory && !it.isAbnormal }
                                    ) {
                                        selectedCategory = null
                                    }
                                }
                            )
                        }
                    }
                }
            }

            // 3. Compact Search + Quick Dropdown Picker
            item {
                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = {
                            Text(
                                text = "Tìm nhanh hoặc chọn chỉ số (${trends.size})...",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        },
                        leadingIcon = {
                            Icon(
                                Icons.Default.Search,
                                contentDescription = null,
                                tint = MutedText,
                                modifier = Modifier.size(20.dp)
                            )
                        },
                        trailingIcon = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (searchQuery.isNotBlank()) {
                                    IconButton(
                                        onClick = { searchQuery = "" },
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.Close,
                                            contentDescription = "Xóa",
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { pickerDropdownExpanded = true },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(
                                        Icons.Default.ArrowDropDown,
                                        contentDescription = "Chọn chỉ số",
                                        tint = TealPrimary
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    DropdownMenu(
                        expanded = pickerDropdownExpanded,
                        onDismissRequest = { pickerDropdownExpanded = false },
                        modifier = Modifier.fillMaxWidth(0.88f)
                    ) {
                        val menuItems = filteredTrends.ifEmpty { trends }
                        menuItems.take(30).forEach { s ->
                            val dotColor = statusColor(s.latestPoint.status)
                            DropdownMenuItem(
                                text = {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(8.dp)
                                                    .clip(CircleShape)
                                                    .background(dotColor)
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Column {
                                                Text(
                                                    text = s.indicatorName,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    fontWeight = if (s.indicatorName == activeSeries.indicatorName) {
                                                        FontWeight.Bold
                                                    } else {
                                                        FontWeight.Medium
                                                    }
                                                )
                                                Text(
                                                    text = "${s.category.labelVi} • ${s.points.size} lần đo",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MutedText
                                                )
                                            }
                                        }
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = "${s.latestPoint.rawValue} ${s.unit}".trim(),
                                            style = MaterialTheme.typography.labelLarge,
                                            color = dotColor,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                },
                                onClick = {
                                    selectedIndicatorName = s.indicatorName
                                    pickerDropdownExpanded = false
                                }
                            )
                        }
                    }
                }
            }

            // 4. Compact Category Group Pills (only if 2+ categories exist)
            if (availableCategories.size >= 2) {
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        item {
                            FilterChip(
                                selected = selectedCategory == null,
                                onClick = { selectedCategory = null },
                                label = {
                                    Text(
                                        "Tất cả nhóm",
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                            )
                        }
                        items(availableCategories, key = { it.first.name }) { (cat, count) ->
                            FilterChip(
                                selected = selectedCategory == cat,
                                onClick = {
                                    val nextCat = if (selectedCategory == cat) null else cat
                                    selectedCategory = nextCat
                                    if (nextCat != null) {
                                        collapsedCategories = collapsedCategories - nextCat
                                        val matchingInCat = trends.filter { series ->
                                            series.category == nextCat && when (quickFilter) {
                                                IndicatorQuickFilter.ALL -> true
                                                IndicatorQuickFilter.ABNORMAL -> series.isAbnormal
                                                IndicatorQuickFilter.MULTI_VISIT -> series.hasTrend
                                                IndicatorQuickFilter.NORMAL -> !series.isAbnormal
                                            }
                                        }
                                        val effectiveFirst = if (matchingInCat.isNotEmpty()) {
                                            matchingInCat.first()
                                        } else {
                                            quickFilter = IndicatorQuickFilter.ALL
                                            trends.firstOrNull { it.category == nextCat }
                                        }
                                        if (effectiveFirst != null) {
                                            selectedIndicatorName = effectiveFirst.indicatorName
                                        }
                                    }
                                },
                                label = {
                                    Text(
                                        "${cat.labelVi} ($count)",
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                            )
                        }
                    }
                }
            }

            // 5. Compact Quick Chart Card
            item {
                CompactIndicatorPreviewCard(
                    series = activeSeries,
                    onOpenDetailed = { viewMode = ChartViewMode.DETAILED }
                )
            }

            // 6. Grouped Compact List Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Danh sách gọn (${filteredTrends.size}/${trends.size} chỉ số)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = SlateText
                    )
                    if (groupedFiltered.size > 1) {
                        val allCollapsed = groupedFiltered.all { it.key in collapsedCategories }
                        TextButton(
                            onClick = {
                                collapsedCategories = if (allCollapsed) {
                                    emptySet()
                                } else {
                                    groupedFiltered.map { it.key }.toSet()
                                }
                            },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                        ) {
                            Text(
                                text = if (allCollapsed) "Mở tất cả" else "Thu gọn nhóm",
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                }
            }

            if (filteredTrends.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, DividerSubtle)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "Không tìm thấy chỉ số phù hợp bộ lọc.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MutedText
                            )
                            Spacer(Modifier.height(6.dp))
                            TextButton(onClick = {
                                quickFilter = IndicatorQuickFilter.ALL
                                selectedCategory = null
                                searchQuery = ""
                            }) {
                                Text("Xóa bộ lọc")
                            }
                        }
                    }
                }
            } else {
                // 7. Compact Grouped Category Cards (1 compact row per indicator)
                items(groupedFiltered, key = { it.key.name }) { (category, groupItems) ->
                    val isCollapsed = category in collapsedCategories &&
                        searchQuery.isBlank() &&
                        selectedCategory == null
                    val groupAbnormal = groupItems.count { it.isAbnormal }

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, DividerSubtle)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            // Group Header (tap to fold/unfold)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        collapsedCategories = if (isCollapsed) {
                                            collapsedCategories - category
                                        } else {
                                            collapsedCategories + category
                                        }
                                    }
                                    .background(TealLightContainer.copy(alpha = 0.35f))
                                    .padding(horizontal = 12.dp, vertical = 9.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = category.labelVi,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = TealDark
                                    )
                                    Surface(
                                        color = Color.White,
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(
                                            text = "${groupItems.size}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TealDark,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                    if (groupAbnormal > 0) {
                                        Surface(
                                            color = AlertRedBg,
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Text(
                                                text = "$groupAbnormal chú ý",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = AlertRed,
                                                fontWeight = FontWeight.SemiBold,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                                Icon(
                                    imageVector = if (isCollapsed) Icons.Default.ExpandMore else Icons.Default.ExpandLess,
                                    contentDescription = if (isCollapsed) "Mở nhóm" else "Thu gọn",
                                    tint = TealDark,
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            if (!isCollapsed) {
                                groupItems.forEachIndexed { idx, series ->
                                    if (idx > 0) {
                                        HorizontalDivider(
                                            color = DividerSubtle,
                                            modifier = Modifier.padding(horizontal = 12.dp)
                                        )
                                    }
                                    CompactIndicatorRow(
                                        series = series,
                                        isSelected = series.indicatorName == activeSeries.indicatorName,
                                        onSelect = {
                                            if (series.indicatorName == activeSeries.indicatorName) {
                                                viewMode = ChartViewMode.DETAILED
                                            } else {
                                                selectedIndicatorName = series.indicatorName
                                            }
                                        },
                                        onOpenDetailed = {
                                            selectedIndicatorName = series.indicatorName
                                            viewMode = ChartViewMode.DETAILED
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // ======================== MODE 2: DETAILED CHART ========================
            val navList = filteredTrends.ifEmpty { trends }
            val currentIdx = navList.indexOfFirst { it.indicatorName == activeSeries.indicatorName }
                .coerceAtLeast(0)

            // 0. Quick Category Group Switcher in Detailed Mode too
            if (availableCategories.size >= 2) {
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        item {
                            FilterChip(
                                selected = selectedCategory == null,
                                onClick = { selectedCategory = null },
                                label = {
                                    Text(
                                        "Tất cả (${trends.size})",
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                            )
                        }
                        items(availableCategories, key = { "detail_${it.first.name}" }) { (cat, count) ->
                            FilterChip(
                                selected = selectedCategory == cat,
                                onClick = {
                                    val nextCat = if (selectedCategory == cat) null else cat
                                    selectedCategory = nextCat
                                    if (nextCat != null) {
                                        quickFilter = IndicatorQuickFilter.ALL
                                        trends.firstOrNull { it.category == nextCat }?.let { firstInCat ->
                                            selectedIndicatorName = firstInCat.indicatorName
                                        }
                                    }
                                },
                                label = {
                                    Text(
                                        "${cat.labelVi} ($count)",
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                            )
                        }
                    }
                }
            }

            // 1. Compact Indicator Switcher (< | Dropdown | >)
            item {
                DetailedIndicatorSwitcherBar(
                    series = activeSeries,
                    currentIndex = currentIdx,
                    allSeries = navList,
                    onSelect = { selectedIndicatorName = it.indicatorName }
                )
            }

            // 2. High-Precision Interactive Chart + Point Inspector + 4-Stat Grid + History Table
            item {
                DetailedIndicatorChartSection(series = activeSeries)
            }

            // 3. Same-Category Multi-Indicator Range Comparison Chart (when >= 2 indicators in same panel)
            val sameCategorySeries = trends.filter { it.category == activeSeries.category }
            if (sameCategorySeries.size >= 2) {
                item {
                    CategoryRangeComparisonCard(
                        category = activeSeries.category,
                        seriesList = sameCategorySeries,
                        selectedName = activeSeries.indicatorName,
                        onSelectSeries = { selectedIndicatorName = it.indicatorName }
                    )
                }
            }

            // 4. Plain-Vietnamese Explanation & Advice (if available)
            if (activeSeries.latestExplanation.isNotBlank() || activeSeries.latestAdvice.isNotBlank()) {
                item {
                    IndicatorInsightCard(series = activeSeries)
                }
            }
        }
    }
}

@Composable
private fun ChartModeSegmentedBar(
    mode: ChartViewMode,
    totalIndicators: Int,
    onModeChange: (ChartViewMode) -> Unit
) {
    Surface(
        color = TealLightContainer.copy(alpha = 0.5f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.2f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            SegmentedTabButton(
                title = "Tổng quan gọn ($totalIndicators)",
                icon = Icons.AutoMirrored.Filled.ViewList,
                selected = mode == ChartViewMode.COMPACT,
                onClick = { onModeChange(ChartViewMode.COMPACT) },
                modifier = Modifier.weight(1f)
            )
            SegmentedTabButton(
                title = "Biểu đồ chi tiết",
                icon = Icons.Default.Insights,
                selected = mode == ChartViewMode.DETAILED,
                onClick = { onModeChange(ChartViewMode.DETAILED) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun SegmentedTabButton(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = if (selected) TealPrimary else Color.Transparent,
        shape = RoundedCornerShape(10.dp),
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 9.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) Color.White else TealDark,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) Color.White else TealDark,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun CompactFilterPill(
    text: String,
    selected: Boolean,
    accentColor: Color,
    accentBg: Color,
    onClick: () -> Unit
) {
    Surface(
        color = if (selected) accentColor else accentBg.copy(alpha = 0.65f),
        shape = RoundedCornerShape(20.dp),
        border = if (selected) null else BorderStroke(1.dp, accentColor.copy(alpha = 0.25f)),
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) Color.White else accentColor,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun CompactIndicatorPreviewCard(
    series: IndicatorTrendSeries,
    onOpenDetailed: () -> Unit
) {
    val latestStatus = series.latestPoint.status
    val stColor = statusColor(latestStatus)
    val stBg = statusBg(latestStatus)
    val refRange = remember(series) { series.parsedRefRange() }
    val deltaBadge = remember(series) { series.compactDeltaBadge() }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.3f))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = series.indicatorName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.height(2.dp))
                    val refSuffix = series.referenceRange.takeIf { it.isNotBlank() }?.let { " • Chuẩn: $it" }.orEmpty()
                    Text(
                        text = "${series.category.labelVi} • ${series.points.size} lần đo$refSuffix",
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(8.dp))
                Column(horizontalAlignment = Alignment.End) {
                    Surface(color = stBg, shape = RoundedCornerShape(10.dp)) {
                        Text(
                            text = "${series.latestPoint.rawValue} ${series.unit}".trim(),
                            color = stColor,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                        )
                    }
                    if (deltaBadge != null) {
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = deltaBadge,
                            style = MaterialTheme.typography.labelSmall,
                            color = stColor,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            // Compact 1-line summary
            val summaryText = if (series.hasTrend) {
                series.deltaSummaryVi()
            } else {
                series.referenceComparisonVi() ?: "Mới có 1 lần đo ngày ${series.latestPoint.dateLabel} — mở chi tiết để xem ngưỡng chuẩn."
            }
            Surface(
                color = stBg.copy(alpha = 0.5f),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = summaryText,
                    style = MaterialTheme.typography.bodySmall,
                    color = stColor,
                    fontWeight = FontWeight.Medium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                )
            }

            Spacer(Modifier.height(10.dp))

            // Compact mini chart (100dp) with shaded reference zone
            CompactSparkChart(
                points = series.points,
                refRange = refRange,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(100.dp)
            )

            Spacer(Modifier.height(4.dp))

            // Compact X-axis labels (never overflows!)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                if (series.points.size == 1) {
                    Spacer(Modifier.width(1.dp))
                    Text(
                        text = "${series.points.first().rawValue} (${series.points.first().dateLabel})",
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedText
                    )
                    Spacer(Modifier.width(1.dp))
                } else {
                    Text(
                        text = series.points.first().dateLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedText
                    )
                    if (series.points.size >= 3) {
                        Text(
                            text = "${series.points.size} mốc đo",
                            style = MaterialTheme.typography.labelSmall,
                            color = TealPrimary,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    Text(
                        text = series.points.last().dateLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedText,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            FilledTonalButton(
                onClick = onOpenDetailed,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(vertical = 8.dp)
            ) {
                Icon(
                    Icons.Default.Insights,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "Xem biểu đồ chi tiết & so sánh nhóm",
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun CompactSparkChart(
    points: List<IndicatorTrendPoint>,
    refRange: ParsedReferenceRange?,
    modifier: Modifier = Modifier
) {
    val (yMin, yMax) = remember(points, refRange) { computeChartBounds(points, refRange) }
    val span = (yMax - yMin).takeIf { it > 1e-6 } ?: 1.0

    Canvas(modifier = modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
        val w = size.width
        val h = size.height

        fun yFor(v: Double): Float {
            val norm = ((v - yMin) / span).toFloat().coerceIn(0f, 1f)
            return h - (norm * h * 0.84f + h * 0.08f)
        }

        // Shaded green normal band
        if (refRange != null && refRange.hasBounds) {
            val bandTop = refRange.max?.let { yFor(it) } ?: 0f
            val bandBottom = refRange.min?.let { yFor(it) } ?: h
            val topClamped = min(bandTop, bandBottom).coerceIn(0f, h)
            val bottomClamped = max(bandTop, bandBottom).coerceIn(0f, h)
            if (bottomClamped - topClamped > 2f) {
                drawRect(
                    color = NormalGreen.copy(alpha = 0.11f),
                    topLeft = Offset(0f, topClamped),
                    size = Size(w, bottomClamped - topClamped)
                )
            }
            val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
            refRange.max?.let { maxRef ->
                val y = yFor(maxRef)
                drawLine(
                    color = NormalGreen.copy(alpha = 0.45f),
                    start = Offset(0f, y),
                    end = Offset(w, y),
                    strokeWidth = 2f,
                    pathEffect = dash
                )
            }
            refRange.min?.let { minRef ->
                if (minRef > 0.0) {
                    val y = yFor(minRef)
                    drawLine(
                        color = NormalGreen.copy(alpha = 0.45f),
                        start = Offset(0f, y),
                        end = Offset(w, y),
                        strokeWidth = 2f,
                        pathEffect = dash
                    )
                }
            }
        }

        // Subtle horizontal guides
        listOf(0.08f, 0.5f, 0.92f).forEach { frac ->
            val y = h * frac
            drawLine(
                color = DividerSubtle,
                start = Offset(0f, y),
                end = Offset(w, y),
                strokeWidth = 1.5f
            )
        }

        val coords = points.mapIndexed { idx, p ->
            val x = if (points.size == 1) w / 2f else (idx.toFloat() / (points.size - 1)) * w
            Offset(x, yFor(p.value))
        }

        if (coords.size >= 2) {
            val fillPath = Path().apply {
                moveTo(coords.first().x, h * 0.92f)
                coords.forEach { pt -> lineTo(pt.x, pt.y) }
                lineTo(coords.last().x, h * 0.92f)
                close()
            }
            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(TealPrimary.copy(alpha = 0.22f), Color.Transparent),
                    startY = 0f,
                    endY = h
                )
            )
            val linePath = Path().apply {
                moveTo(coords.first().x, coords.first().y)
                coords.drop(1).forEach { pt -> lineTo(pt.x, pt.y) }
            }
            drawPath(
                path = linePath,
                color = TealPrimary,
                style = Stroke(width = 5.5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }

        coords.forEachIndexed { idx, pt ->
            val dotColor = statusColor(points[idx].status)
            drawCircle(color = Color.White, radius = 11f, center = pt)
            drawCircle(color = dotColor, radius = 7.5f, center = pt)
        }
    }
}

@Composable
private fun CompactIndicatorRow(
    series: IndicatorTrendSeries,
    isSelected: Boolean,
    onSelect: () -> Unit,
    onOpenDetailed: () -> Unit
) {
    val stColor = statusColor(series.latestPoint.status)
    val deltaBadge = series.compactDeltaBadge()
    val rowBg = if (isSelected) TealLightContainer.copy(alpha = 0.42f) else Color.Transparent

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(rowBg)
            .clickable(onClick = onSelect)
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(9.dp)
                .clip(CircleShape)
                .background(stColor)
        )
        Spacer(Modifier.width(9.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = series.indicatorName,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                color = if (isSelected) TealDark else SlateText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            val subtitle = buildString {
                append("${series.points.size} lần")
                append(" • ${series.latestPoint.dateLabel}")
                if (series.referenceRange.isNotBlank()) {
                    append(" • Chuẩn: ${series.referenceRange}")
                }
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MutedText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.width(8.dp))
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = "${series.latestPoint.rawValue} ${series.unit}".trim(),
                style = MaterialTheme.typography.labelLarge,
                color = stColor,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
            if (deltaBadge != null) {
                Text(
                    text = deltaBadge,
                    style = MaterialTheme.typography.labelSmall,
                    color = MutedText,
                    fontWeight = FontWeight.Medium
                )
            }
        }
        Spacer(Modifier.width(4.dp))
        IconButton(
            onClick = onOpenDetailed,
            modifier = Modifier.size(30.dp)
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ShowChart,
                contentDescription = "Biểu đồ chi tiết",
                tint = TealPrimary,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun DetailedIndicatorSwitcherBar(
    series: IndicatorTrendSeries,
    currentIndex: Int,
    allSeries: List<IndicatorTrendSeries>,
    onSelect: (IndicatorTrendSeries) -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, DividerSubtle)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = {
                    val prevIdx = if (currentIndex > 0) currentIndex - 1 else allSeries.lastIndex
                    onSelect(allSeries[prevIdx])
                },
                enabled = allSeries.size > 1,
                modifier = Modifier.size(36.dp)
            ) {
                Icon(Icons.Default.ChevronLeft, contentDescription = "Chỉ số trước")
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { menuExpanded = true }
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(statusColor(series.latestPoint.status))
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "${series.indicatorName} (${currentIndex + 1}/${allSeries.size})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Icon(
                        Icons.Default.ArrowDropDown,
                        contentDescription = "Đổi chỉ số",
                        tint = TealPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }

                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                    modifier = Modifier.fillMaxWidth(0.86f)
                ) {
                    allSeries.forEach { item ->
                        val dotColor = statusColor(item.latestPoint.status)
                        DropdownMenuItem(
                            text = {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .clip(CircleShape)
                                                .background(dotColor)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = "${item.indicatorName} (${item.points.size})",
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            fontWeight = if (item.indicatorName == series.indicatorName) {
                                                FontWeight.Bold
                                            } else {
                                                FontWeight.Normal
                                            }
                                        )
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = "${item.latestPoint.rawValue} ${item.unit}".trim(),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = dotColor,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            },
                            onClick = {
                                onSelect(item)
                                menuExpanded = false
                            }
                        )
                    }
                }
            }

            IconButton(
                onClick = {
                    val nextIdx = if (currentIndex < allSeries.lastIndex) currentIndex + 1 else 0
                    onSelect(allSeries[nextIdx])
                },
                enabled = allSeries.size > 1,
                modifier = Modifier.size(36.dp)
            ) {
                Icon(Icons.Default.ChevronRight, contentDescription = "Chỉ số tiếp theo")
            }
        }
    }
}

@Composable
private fun DetailedIndicatorChartSection(series: IndicatorTrendSeries) {
    val points = series.points
    var selectedPointIndex by remember(series.indicatorName, points.size) {
        mutableIntStateOf(points.lastIndex.coerceAtLeast(0))
    }
    val inspectedPoint = points.getOrElse(selectedPointIndex) { points.last() }
    val prevOfInspected = if (selectedPointIndex > 0) points[selectedPointIndex - 1] else null
    val refRange = remember(series) { series.parsedRefRange() }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Main Interactive Detailed Chart Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.35f))
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = series.indicatorName,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(3.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                color = TealLightContainer,
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = series.category.labelVi,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TealDark,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                            Text(
                                text = "Đơn vị: ${series.unit.ifBlank { "—" }}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MutedText
                            )
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    val latestSt = series.latestPoint.status
                    Surface(
                        color = statusBg(latestSt),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Column(
                            horizontalAlignment = Alignment.End,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "${series.latestPoint.rawValue} ${series.unit}".trim(),
                                style = MaterialTheme.typography.titleMedium,
                                color = statusColor(latestSt),
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = latestSt.labelVi,
                                style = MaterialTheme.typography.labelSmall,
                                color = statusColor(latestSt)
                            )
                        }
                    }
                }

                if (series.referenceRange.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Surface(
                        color = NormalGreenBg.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = "Ngưỡng tham chiếu chuẩn: ${series.referenceRange}",
                            style = MaterialTheme.typography.labelMedium,
                            color = NormalGreen,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Interactive High-Precision Chart (with Y-axis, normal zone, gradient, tap-to-inspect)
                InteractiveDetailedLineCanvas(
                    points = points,
                    refRange = refRange,
                    selectedIndex = selectedPointIndex,
                    onSelectPoint = { selectedPointIndex = it }
                )

                Spacer(Modifier.height(6.dp))

                // Legend Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LegendDotItem("Bình thường", NormalGreen)
                    LegendDotItem("Cận ngưỡng", WarningAmber)
                    LegendDotItem("Bất thường", AlertRed)
                    if (refRange != null && refRange.hasBounds) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .width(12.dp)
                                    .height(7.dp)
                                    .background(NormalGreen.copy(alpha = 0.25f), RoundedCornerShape(2.dp))
                            )
                            Spacer(Modifier.width(4.dp))
                            Text("Vùng chuẩn", style = MaterialTheme.typography.labelSmall, color = MutedText)
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Selected Point Inspector Box
                PointInspectorBox(
                    series = series,
                    point = inspectedPoint,
                    previousPoint = prevOfInspected,
                    index = selectedPointIndex,
                    total = points.size
                )
            }
        }

        // 4-Box Statistical Summary Strip
        DetailedStatsStrip(series = series)

        // Chronological Measurement History Table
        MeasurementHistoryTableCard(
            series = series,
            selectedIndex = selectedPointIndex,
            onSelectIndex = { selectedPointIndex = it }
        )
    }
}

@Composable
private fun InteractiveDetailedLineCanvas(
    points: List<IndicatorTrendPoint>,
    refRange: ParsedReferenceRange?,
    selectedIndex: Int,
    onSelectPoint: (Int) -> Unit
) {
    val textMeasurer = rememberTextMeasurer()
    val (yMin, yMax) = remember(points, refRange) { computeChartBounds(points, refRange) }
    val span = (yMax - yMin).takeIf { it > 1e-6 } ?: 1.0
    val scrollState = rememberScrollState()

    val axisStyle = TextStyle(color = MutedText, fontSize = 10.sp)
    val valueStyle = TextStyle(color = SlateText, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
    val dateStyle = TextStyle(color = MutedText, fontSize = 9.5.sp)
    val refTagStyle = TextStyle(color = NormalGreen, fontSize = 9.sp, fontWeight = FontWeight.SemiBold)

    val needsHorizontalScroll = points.size >= 6
    val chartWidthModifier = if (needsHorizontalScroll) {
        Modifier.width((points.size * 72).dp)
    } else {
        Modifier.fillMaxWidth()
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .let { if (needsHorizontalScroll) it.horizontalScroll(scrollState) else it }
    ) {
        Canvas(
            modifier = chartWidthModifier
                .height(230.dp)
                .pointerInput(points) {
                    detectTapGestures { tapOffset ->
                        val leftPad = 46.dp.toPx()
                        val rightPad = 24.dp.toPx()
                        val plotW = (size.width - leftPad - rightPad).coerceAtLeast(1f)
                        val xs = points.indices.map { idx ->
                            if (points.size == 1) leftPad + plotW / 2f
                            else leftPad + (idx.toFloat() / (points.size - 1)) * plotW
                        }
                        var closestIdx = 0
                        var bestDist = Float.MAX_VALUE
                        xs.forEachIndexed { idx, px ->
                            val d = abs(tapOffset.x - px)
                            if (d < bestDist) {
                                bestDist = d
                                closestIdx = idx
                            }
                        }
                        if (bestDist < 90.dp.toPx()) {
                            onSelectPoint(closestIdx)
                        }
                    }
                }
        ) {
            val leftPad = 46.dp.toPx()
            val rightPad = 24.dp.toPx()
            val topPad = 24.dp.toPx()
            val bottomPad = 32.dp.toPx()
            val plotW = (size.width - leftPad - rightPad).coerceAtLeast(1f)
            val plotH = (size.height - topPad - bottomPad).coerceAtLeast(1f)

            fun yFor(v: Double): Float {
                val norm = ((v - yMin) / span).toFloat().coerceIn(0f, 1f)
                return topPad + plotH * (1f - norm)
            }

            // 1. Horizontal Y-axis grid lines & numeric labels (4 levels)
            val tickCount = 3
            for (i in 0..tickCount) {
                val frac = i.toFloat() / tickCount
                val valAtTick = yMin + span * (1f - frac)
                val y = topPad + plotH * frac
                drawLine(
                    color = DividerSubtle,
                    start = Offset(leftPad, y),
                    end = Offset(leftPad + plotW, y),
                    strokeWidth = 1.5f
                )
                val label = formatAxisNumber(valAtTick)
                val measured = textMeasurer.measure(label, axisStyle)
                drawText(
                    textLayoutResult = measured,
                    topLeft = Offset(
                        (leftPad - measured.size.width - 6.dp.toPx()).coerceAtLeast(0f),
                        y - measured.size.height / 2f
                    )
                )
            }

            // 2. Shaded Green Reference Range Band
            if (refRange != null && refRange.hasBounds) {
                val bandTop = refRange.max?.let { yFor(it) } ?: topPad
                val bandBottom = refRange.min?.let { yFor(it) } ?: (topPad + plotH)
                val topC = min(bandTop, bandBottom).coerceIn(topPad, topPad + plotH)
                val botC = max(bandTop, bandBottom).coerceIn(topPad, topPad + plotH)
                if (botC - topC > 2f) {
                    drawRect(
                        color = NormalGreen.copy(alpha = 0.12f),
                        topLeft = Offset(leftPad, topC),
                        size = Size(plotW, botC - topC)
                    )
                }
                val dashEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
                refRange.max?.let { maxRef ->
                    val y = yFor(maxRef)
                    drawLine(
                        color = NormalGreen.copy(alpha = 0.6f),
                        start = Offset(leftPad, y),
                        end = Offset(leftPad + plotW, y),
                        strokeWidth = 2.2f,
                        pathEffect = dashEffect
                    )
                    val tag = textMeasurer.measure("Max ${formatAxisNumber(maxRef)}", refTagStyle)
                    drawText(
                        textLayoutResult = tag,
                        topLeft = Offset(
                            (leftPad + plotW - tag.size.width - 2.dp.toPx()).coerceAtLeast(leftPad),
                            (y - tag.size.height - 2.dp.toPx()).coerceAtLeast(2f)
                        )
                    )
                }
                refRange.min?.let { minRef ->
                    if (minRef > 0.0) {
                        val y = yFor(minRef)
                        drawLine(
                            color = NormalGreen.copy(alpha = 0.6f),
                            start = Offset(leftPad, y),
                            end = Offset(leftPad + plotW, y),
                            strokeWidth = 2.2f,
                            pathEffect = dashEffect
                        )
                        val tag = textMeasurer.measure("Min ${formatAxisNumber(minRef)}", refTagStyle)
                        drawText(
                            textLayoutResult = tag,
                            topLeft = Offset(
                                (leftPad + plotW - tag.size.width - 2.dp.toPx()).coerceAtLeast(leftPad),
                                (y + 2.dp.toPx()).coerceAtMost(topPad + plotH - tag.size.height)
                            )
                        )
                    }
                }
            }

            // 3. Plot coordinates
            val coords = points.mapIndexed { idx, p ->
                val x = if (points.size == 1) {
                    leftPad + plotW / 2f
                } else {
                    leftPad + (idx.toFloat() / (points.size - 1)) * plotW
                }
                Offset(x, yFor(p.value))
            }

            // 4. Vertical guideline on selected point
            coords.getOrNull(selectedIndex)?.let { selPt ->
                drawLine(
                    color = TealPrimary.copy(alpha = 0.35f),
                    start = Offset(selPt.x, topPad),
                    end = Offset(selPt.x, topPad + plotH),
                    strokeWidth = 2f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                )
            }

            // 5. Gradient fill + crisp trend line
            if (coords.size >= 2) {
                val fillPath = Path().apply {
                    moveTo(coords.first().x, topPad + plotH)
                    coords.forEach { pt -> lineTo(pt.x, pt.y) }
                    lineTo(coords.last().x, topPad + plotH)
                    close()
                }
                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(TealPrimary.copy(alpha = 0.22f), Color.Transparent),
                        startY = topPad,
                        endY = topPad + plotH
                    )
                )

                val linePath = Path().apply {
                    moveTo(coords.first().x, coords.first().y)
                    coords.drop(1).forEach { pt -> lineTo(pt.x, pt.y) }
                }
                drawPath(
                    path = linePath,
                    color = TealPrimary,
                    style = Stroke(width = 6f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }

            // 6. Data points, value labels, and date labels
            coords.forEachIndexed { idx, pt ->
                val p = points[idx]
                val dotColor = statusColor(p.status)
                val isSel = idx == selectedIndex

                if (isSel) {
                    drawCircle(color = dotColor.copy(alpha = 0.22f), radius = 22f, center = pt)
                }
                drawCircle(color = Color.White, radius = if (isSel) 14f else 11f, center = pt)
                drawCircle(color = dotColor, radius = if (isSel) 10f else 7.5f, center = pt)

                // Value label above point
                val valLayout = textMeasurer.measure(p.rawValue, valueStyle)
                val vx = (pt.x - valLayout.size.width / 2f).coerceIn(leftPad, size.width - valLayout.size.width)
                val vy = (pt.y - valLayout.size.height - 9.dp.toPx()).coerceAtLeast(2f)
                if (isSel) {
                    drawRoundRect(
                        color = TealLightContainer,
                        topLeft = Offset(vx - 4.dp.toPx(), vy - 1.dp.toPx()),
                        size = Size(valLayout.size.width + 8.dp.toPx(), valLayout.size.height + 2.dp.toPx()),
                        cornerRadius = CornerRadius(6f, 6f)
                    )
                }
                drawText(textLayoutResult = valLayout, topLeft = Offset(vx, vy))

                // Compact date label below X-axis
                val shortDate = compactDateLabel(p.dateLabel)
                val dateLayout = textMeasurer.measure(shortDate, dateStyle)
                val dx = (pt.x - dateLayout.size.width / 2f).coerceIn(leftPad - 4.dp.toPx(), size.width - dateLayout.size.width)
                drawText(
                    textLayoutResult = dateLayout,
                    topLeft = Offset(dx, topPad + plotH + 8.dp.toPx())
                )
            }
        }
    }
}

@Composable
private fun PointInspectorBox(
    series: IndicatorTrendSeries,
    point: IndicatorTrendPoint,
    previousPoint: IndicatorTrendPoint?,
    index: Int,
    total: Int
) {
    val stColor = statusColor(point.status)
    val stBg = statusBg(point.status)
    val refCompare = series.referenceComparisonVi(point)

    Surface(
        color = stBg.copy(alpha = 0.45f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, stColor.copy(alpha = 0.28f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(11.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Mốc #${index + 1}/$total • Ngày ${point.dateLabel}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = SlateText
                )
                Text(
                    text = "${point.rawValue} ${point.unit.ifBlank { series.unit }}".trim(),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = stColor
                )
            }

            if (refCompare != null) {
                Text(
                    text = "• So với ngưỡng chuẩn: $refCompare",
                    style = MaterialTheme.typography.bodySmall,
                    color = stColor,
                    fontWeight = FontWeight.Medium
                )
            }

            if (previousPoint != null) {
                val diff = point.value - previousPoint.value
                val pct = if (abs(previousPoint.value) > 1e-9) (diff / previousPoint.value) * 100.0 else null
                val changeText = when {
                    abs(diff) <= 0.001 -> "Giữ nguyên so với ngày ${previousPoint.dateLabel}"
                    diff > 0 -> "Tăng +${formatAxisNumber(diff)} ${series.unit}" +
                        (pct?.let { " (+%.1f%%)".format(abs(it)) }.orEmpty()) +
                        " so với ngày ${previousPoint.dateLabel}"
                    else -> "Giảm -${formatAxisNumber(abs(diff))} ${series.unit}" +
                        (pct?.let { " (-%.1f%%)".format(abs(it)) }.orEmpty()) +
                        " so với ngày ${previousPoint.dateLabel}"
                }
                Text(
                    text = "• Biến động: $changeText",
                    style = MaterialTheme.typography.bodySmall,
                    color = SlateText
                )
            } else if (total == 1) {
                Text(
                    text = "• Quét thêm đợt xét nghiệm tiếp theo để tự động vẽ đường xu hướng tăng/giảm.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedText
                )
            }

            if (point.facilityName.isNotBlank()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.LocalHospital,
                        contentDescription = null,
                        tint = MutedText,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = point.facilityName,
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun DetailedStatsStrip(series: IndicatorTrendSeries) {
    val overallPct = series.overallDeltaPercent()
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        StatMiniTile(
            label = "Mới nhất",
            value = series.latestPoint.rawValue,
            sub = compactDateLabel(series.latestPoint.dateLabel),
            accent = statusColor(series.latestPoint.status),
            modifier = Modifier.weight(1f)
        )
        StatMiniTile(
            label = "Thấp nhất",
            value = series.minPoint.rawValue,
            sub = compactDateLabel(series.minPoint.dateLabel),
            accent = TealDark,
            modifier = Modifier.weight(1f)
        )
        StatMiniTile(
            label = "Cao nhất",
            value = series.maxPoint.rawValue,
            sub = compactDateLabel(series.maxPoint.dateLabel),
            accent = TealDark,
            modifier = Modifier.weight(1f)
        )
        StatMiniTile(
            label = "Trung bình",
            value = formatAxisNumber(series.averageValue),
            sub = overallPct?.let {
                val sign = if (it > 0) "+" else ""
                "$sign%.1f%%".format(it)
            } ?: "${series.points.size} lần",
            accent = InfoBlue,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun StatMiniTile(
    label: String,
    value: String,
    sub: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, DividerSubtle)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 9.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MutedText,
                maxLines = 1
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = sub,
                style = MaterialTheme.typography.labelSmall,
                color = MutedText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun CategoryRangeComparisonCard(
    category: IndicatorCategory,
    seriesList: List<IndicatorTrendSeries>,
    selectedName: String,
    onSelectSeries: (IndicatorTrendSeries) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, DividerSubtle)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Biểu đồ so sánh nhóm ${category.labelVi}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Vị trí từng chỉ số so với vùng chuẩn • Chạm để xem chi tiết",
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedText
                    )
                }
                Surface(color = TealLightContainer, shape = RoundedCornerShape(8.dp)) {
                    Text(
                        text = "${seriesList.size} chỉ số",
                        style = MaterialTheme.typography.labelSmall,
                        color = TealDark,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }
            }

            seriesList.forEach { item ->
                val isSelected = item.indicatorName == selectedName
                val stColor = statusColor(item.latestPoint.status)
                val ref = item.parsedRefRange()

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isSelected) TealLightContainer.copy(alpha = 0.45f) else Color.Transparent)
                        .clickable { onSelectSeries(item) }
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = item.indicatorName,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                            color = if (isSelected) TealDark else SlateText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "${item.latestPoint.rawValue} ${item.unit}".trim(),
                            style = MaterialTheme.typography.labelMedium,
                            color = stColor,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(Modifier.height(5.dp))

                    // Bullet / Range Bar
                    RangeBulletBar(
                        value = item.latestPoint.value,
                        status = item.latestPoint.status,
                        refRange = ref
                    )

                    if (item.referenceRange.isNotBlank()) {
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "Chuẩn: ${item.referenceRange}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MutedText
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RangeBulletBar(
    value: Double,
    status: IndicatorStatus,
    refRange: ParsedReferenceRange?
) {
    val dotColor = statusColor(status)

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(14.dp)
    ) {
        val w = size.width
        val cy = size.height / 2f
        val trackH = 6.dp.toPx()

        // Base track
        drawRoundRect(
            color = DividerSubtle,
            topLeft = Offset(0f, cy - trackH / 2f),
            size = Size(w, trackH),
            cornerRadius = CornerRadius(trackH / 2f, trackH / 2f)
        )

        // Compute normalized marker position + green normal segment
        val (greenStartFrac, greenEndFrac, markerFrac) = when {
            refRange?.min != null && refRange.max != null && refRange.max > refRange.min -> {
                val rMin = refRange.min
                val rMax = refRange.max
                val rSpan = rMax - rMin
                val axisMin = rMin - rSpan * 0.5
                val axisMax = rMax + rSpan * 0.5
                val total = (axisMax - axisMin).coerceAtLeast(1e-6)
                val gStart = ((rMin - axisMin) / total).toFloat().coerceIn(0f, 1f)
                val gEnd = ((rMax - axisMin) / total).toFloat().coerceIn(0f, 1f)
                val mPos = ((value - axisMin) / total).toFloat().coerceIn(0.03f, 0.97f)
                Triple(gStart, gEnd, mPos)
            }
            refRange?.max != null && refRange.max > 0.0 -> {
                val axisMax = refRange.max * 1.65
                val gEnd = (refRange.max / axisMax).toFloat().coerceIn(0.15f, 0.85f)
                val mPos = (value / axisMax).toFloat().coerceIn(0.03f, 0.97f)
                Triple(0f, gEnd, mPos)
            }
            refRange?.min != null && refRange.min > 0.0 -> {
                val axisMax = refRange.min * 2.0
                val gStart = (refRange.min / axisMax).toFloat().coerceIn(0.15f, 0.85f)
                val mPos = (value / axisMax).toFloat().coerceIn(0.03f, 0.97f)
                Triple(gStart, 1f, mPos)
            }
            else -> {
                val mPos = when (status) {
                    IndicatorStatus.LOW -> 0.16f
                    IndicatorStatus.NORMAL -> 0.50f
                    IndicatorStatus.BORDERLINE -> 0.76f
                    IndicatorStatus.HIGH -> 0.88f
                    IndicatorStatus.CRITICAL -> 0.94f
                }
                Triple(0.25f, 0.72f, mPos)
            }
        }

        // Green normal band on track
        drawRoundRect(
            color = NormalGreen.copy(alpha = 0.28f),
            topLeft = Offset(w * greenStartFrac, cy - trackH / 2f),
            size = Size((w * (greenEndFrac - greenStartFrac)).coerceAtLeast(4f), trackH),
            cornerRadius = CornerRadius(trackH / 2f, trackH / 2f)
        )

        // Marker dot
        val mx = (w * markerFrac).coerceIn(7.dp.toPx(), w - 7.dp.toPx())
        drawCircle(color = Color.White, radius = 6.5.dp.toPx(), center = Offset(mx, cy))
        drawCircle(color = dotColor, radius = 4.8.dp.toPx(), center = Offset(mx, cy))
    }
}

@Composable
private fun MeasurementHistoryTableCard(
    series: IndicatorTrendSeries,
    selectedIndex: Int,
    onSelectIndex: (Int) -> Unit
) {
    val points = series.points
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, DividerSubtle)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(TealLightContainer.copy(alpha = 0.35f))
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Lịch sử các lần đo (${points.size})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = TealDark
                )
                Text(
                    text = "Chạm dòng để soi trên biểu đồ",
                    style = MaterialTheme.typography.labelSmall,
                    color = MutedText
                )
            }

            // Show newest first in table while keeping original chronological index for chart highlight
            points.indices.reversed().forEachIndexed { displayPos, origIdx ->
                if (displayPos > 0) {
                    HorizontalDivider(
                        color = DividerSubtle,
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )
                }
                val p = points[origIdx]
                val prev = if (origIdx > 0) points[origIdx - 1] else null
                val isSel = origIdx == selectedIndex
                val stColor = statusColor(p.status)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(if (isSel) TealLightContainer.copy(alpha = 0.4f) else Color.Transparent)
                        .clickable { onSelectIndex(origIdx) }
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = p.dateLabel,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = if (isSel) FontWeight.Bold else FontWeight.SemiBold,
                            color = SlateText
                        )
                        if (p.facilityName.isNotBlank()) {
                            Text(
                                text = p.facilityName,
                                style = MaterialTheme.typography.labelSmall,
                                color = MutedText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (prev != null) {
                        val diff = p.value - prev.value
                        val deltaTxt = when {
                            abs(diff) <= 0.001 -> "= 0"
                            diff > 0 -> "↑ +${formatAxisNumber(diff)}"
                            else -> "↓ -${formatAxisNumber(abs(diff))}"
                        }
                        Text(
                            text = deltaTxt,
                            style = MaterialTheme.typography.labelSmall,
                            color = MutedText,
                            modifier = Modifier.padding(end = 10.dp)
                        )
                    }

                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "${p.rawValue} ${p.unit.ifBlank { series.unit }}".trim(),
                            style = MaterialTheme.typography.labelLarge,
                            color = stColor,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = p.status.labelVi,
                            style = MaterialTheme.typography.labelSmall,
                            color = stColor
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun IndicatorInsightCard(series: IndicatorTrendSeries) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, DividerSubtle)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Default.Info,
                    contentDescription = null,
                    tint = TealPrimary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "Giải thích dễ hiểu & Gợi ý",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = TealDark
                )
            }
            if (series.latestExplanation.isNotBlank()) {
                Text(
                    text = series.latestExplanation,
                    style = MaterialTheme.typography.bodySmall,
                    color = SlateText
                )
            }
            if (series.latestAdvice.isNotBlank()) {
                Surface(
                    color = NormalGreenBg.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "💡 ${series.latestAdvice}",
                        style = MaterialTheme.typography.bodySmall,
                        color = NormalGreen,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun LegendDotItem(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(Modifier.width(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MutedText
        )
    }
}

private fun statusColor(status: IndicatorStatus): Color = when (status) {
    IndicatorStatus.NORMAL -> NormalGreen
    IndicatorStatus.BORDERLINE -> WarningAmber
    IndicatorStatus.HIGH, IndicatorStatus.LOW, IndicatorStatus.CRITICAL -> AlertRed
}

private fun statusBg(status: IndicatorStatus): Color = when (status) {
    IndicatorStatus.NORMAL -> NormalGreenBg
    IndicatorStatus.BORDERLINE -> WarningAmberBg
    IndicatorStatus.HIGH, IndicatorStatus.LOW, IndicatorStatus.CRITICAL -> AlertRedBg
}

private fun computeChartBounds(
    points: List<IndicatorTrendPoint>,
    refRange: ParsedReferenceRange?
): Pair<Double, Double> {
    val allVals = mutableListOf<Double>()
    points.forEach { allVals.add(it.value) }
    refRange?.min?.let { allVals.add(it) }
    refRange?.max?.let { allVals.add(it) }

    val rawMin = allVals.minOrNull() ?: 0.0
    val rawMax = allVals.maxOrNull() ?: 1.0
    val rawSpan = rawMax - rawMin
    val pad = if (rawSpan > 1e-4) rawSpan * 0.16 else max(abs(rawMax) * 0.22, 1.0)
    val lo = if (rawMin >= 0.0) (rawMin - pad).coerceAtLeast(0.0) else rawMin - pad
    val hi = rawMax + pad
    return lo to hi
}

private fun formatAxisNumber(v: Double): String {
    return when {
        abs(v) >= 100.0 -> round(v).toLong().toString()
        abs(v - round(v)) < 0.05 -> round(v).toLong().toString()
        abs(v) >= 10.0 -> "%.1f".format(v)
        else -> "%.2f".format(v).trimEnd('0').trimEnd('.')
    }
}

private fun compactDateLabel(raw: String): String {
    val m = Regex("^(\\d{1,2})[/\\-.](\\d{1,2})[/\\-.](\\d{4})$").find(raw.trim())
    return if (m != null) {
        val dd = m.groupValues[1].padStart(2, '0')
        val mm = m.groupValues[2].padStart(2, '0')
        val yy = m.groupValues[3].takeLast(2)
        "$dd/$mm/$yy"
    } else {
        raw.take(10)
    }
}

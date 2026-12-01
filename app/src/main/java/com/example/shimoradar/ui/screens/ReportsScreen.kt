package com.example.shimoradar.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.shimoradar.data.MockData
import com.example.shimoradar.data.ReportStatus
import com.example.shimoradar.data.distanceMeters
import com.example.shimoradar.ui.components.ReportCard
import com.example.shimoradar.ui.components.SegmentedTabs
import com.example.shimoradar.ui.theme.CardWhite
import com.example.shimoradar.ui.theme.Coral
import com.example.shimoradar.ui.theme.Muted
import com.example.shimoradar.ui.theme.Navy

private val SortOptions = listOf("Newest first", "Nearest first", "Highest severity")

private fun severityOrder(severity: String): Int = when (severity) {
    "High" -> 0
    "Medium" -> 1
    else -> 2
}

@Composable
fun ReportsScreen(
    onReportClick: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val all = MockData.reports
    val tabs = listOf("All", "Active", "Fixed")
    var selected by rememberSaveable { mutableIntStateOf(0) }
    var sortIndex by rememberSaveable { mutableIntStateOf(0) }
    var menuOpen by remember { mutableStateOf(false) }

    val filtered = when (selected) {
        1 -> all.filter { it.status != ReportStatus.REPAIRED }
        2 -> all.filter { it.status == ReportStatus.REPAIRED }
        else -> all.toList()
    }
    val shown = when (sortIndex) {
        1 -> filtered.sortedBy { distanceMeters(it) ?: Float.MAX_VALUE }
        2 -> filtered.sortedBy { severityOrder(it.severity) }
        else -> filtered.sortedByDescending { it.createdAt }
    }
    val repaired = all.count { it.status == ReportStatus.REPAIRED }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp)
    ) {
        Spacer(Modifier.height(16.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("My reports", fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, color = Navy)
            Box {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(CardWhite)
                        .clickable { menuOpen = true }
                        .padding(start = 14.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(SortOptions[sortIndex], fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Navy)
                    Icon(
                        Icons.Filled.KeyboardArrowDown,
                        contentDescription = "Sort reports",
                        tint = Navy,
                        modifier = Modifier.size(20.dp)
                    )
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    SortOptions.forEachIndexed { index, label ->
                        DropdownMenuItem(
                            text = { Text(label) },
                            trailingIcon = {
                                if (index == sortIndex) Icon(Icons.Filled.Check, contentDescription = null)
                            },
                            onClick = {
                                sortIndex = index
                                menuOpen = false
                            }
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        SummaryCard(total = all.size, repaired = repaired)
        Spacer(Modifier.height(16.dp))
        SegmentedTabs(labels = tabs, selectedIndex = selected, onSelect = { selected = it })
        Spacer(Modifier.height(14.dp))

        if (shown.isEmpty()) {
            Text(
                "Nothing here yet",
                color = Muted,
                fontSize = 14.sp,
                modifier = Modifier.padding(top = 24.dp)
            )
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 120.dp)
            ) {
                items(shown, key = { it.id }) { report ->
                    ReportCard(
                        report = report,
                        trailingText = report.whenText,
                        onClick = { onReportClick(report.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun SummaryCard(total: Int, repaired: Int) {
    val fraction = if (total == 0) 0f else repaired.toFloat() / total
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = Navy
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "$total " + if (total == 1) "report sent" else "reports sent",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )
                    Text(
                        text = "$repaired already repaired by KURA",
                        fontSize = 13.sp,
                        color = Color(0xFFCBD5E1),
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .background(Coral, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.Check, contentDescription = null, tint = Navy)
                }
            }
            Spacer(Modifier.height(14.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .background(Color.White.copy(alpha = 0.18f), RoundedCornerShape(4.dp))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction)
                        .height(8.dp)
                        .background(Coral, RoundedCornerShape(4.dp))
                )
            }
        }
    }
}
@androidx.compose.ui.tooling.preview.Preview(showBackground = true)
@Composable
private fun ReportsScreenPreview() {
    com.example.shimoradar.ui.theme.ShimoradarTheme {
        ReportsScreen(onReportClick = {})
    }
}
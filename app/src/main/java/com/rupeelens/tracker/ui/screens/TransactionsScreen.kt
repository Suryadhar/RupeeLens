package com.rupeelens.tracker.ui.screens

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.rupeelens.tracker.data.db.ExpenseEntity
import com.rupeelens.tracker.data.model.ExpenseCategory
import com.rupeelens.tracker.data.model.ExpenseSource
import com.rupeelens.tracker.parser.CurrencyFormatter
import com.rupeelens.tracker.parser.DateUtils
import com.rupeelens.tracker.ui.components.ExpenseRowCard
import com.rupeelens.tracker.ui.viewmodel.DashboardUiState

@Composable
fun TransactionsScreen(
    state: DashboardUiState,
    onShiftMonth: (Long) -> Unit,
    onSearchChange: (String) -> Unit,
    onSourceSelect: (ExpenseSource?) -> Unit,
    onCategorySelect: (ExpenseCategory?) -> Unit,
    onSelectExpense: (ExpenseEntity) -> Unit
) {
    val query = state.searchQuery.trim().lowercase()
    val filtered = state.monthExpenses.filter { item ->
        val matchesSource = state.selectedSourceFilter == null || item.sourceEnum == state.selectedSourceFilter
        val matchesCategory = state.selectedCategoryFilter == null || item.categoryEnum == state.selectedCategoryFilter
        val matchesQuery = query.isBlank() ||
            item.merchant.lowercase().contains(query) ||
            item.categoryEnum.displayName.lowercase().contains(query) ||
            item.sourceEnum.displayName.lowercase().contains(query) ||
            item.referenceId.orEmpty().lowercase().contains(query) ||
            item.accountLast4.orEmpty().contains(query) ||
            item.notes.lowercase().contains(query)
        matchesSource && matchesCategory && matchesQuery
    }

    val grouped = filtered.groupBy { DateUtils.localDateFor(it.timestampMillis) }
        .toSortedMap(compareByDescending { it })

    val filteredTotal = filtered
        .filterNot { it.isRefundOrCredit }
        .sumOf { it.amountPaise }

    Column(modifier = Modifier.fillMaxSize()) {
        // Header + Month Picker
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Transactions",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "${filtered.size} items · ${CurrencyFormatter.formatExactPaise(filteredTotal)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { onShiftMonth(-1) }, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Rounded.ChevronLeft, contentDescription = "Previous month")
                    }
                    Text(
                        text = DateUtils.formatMonthShort(state.selectedMonthKey),
                        style = MaterialTheme.typography.labelLarge
                    )
                    IconButton(onClick = { onShiftMonth(1) }, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Rounded.ChevronRight, contentDescription = "Next month")
                    }
                }
            }
        }

        // Search box
        OutlinedTextField(
            value = state.searchQuery,
            onValueChange = onSearchChange,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            placeholder = { Text("Search merchant, ref ID, card last 4...") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            trailingIcon = {
                if (state.searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onSearchChange("") }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(16.dp)
        )

        Spacer(Modifier.height(10.dp))

        // Source Filter Chips
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                FilterChip(
                    selected = state.selectedSourceFilter == null,
                    onClick = { onSourceSelect(null) },
                    label = { Text("All Sources") }
                )
            }
            items(
                listOf(
                    ExpenseSource.ICICI_CARD,
                    ExpenseSource.AXIS_CARD,
                    ExpenseSource.PHONEPE_UPI,
                    ExpenseSource.OTHER_UPI,
                    ExpenseSource.MANUAL
                )
            ) { src ->
                FilterChip(
                    selected = state.selectedSourceFilter == src,
                    onClick = { onSourceSelect(src) },
                    label = { Text(src.shortName) }
                )
            }
        }

        // Category Filter Chips
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(ExpenseCategory.entries) { cat ->
                FilterChip(
                    selected = state.selectedCategoryFilter == cat,
                    onClick = { onCategorySelect(cat) },
                    label = { Text(cat.displayName.substringBefore(" ")) }
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (grouped.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "No matching expenses",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Try adjusting filters, switching months, or scanning SMS / Gmail.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                grouped.forEach { (_, itemsForDay) ->
                    val firstTs = itemsForDay.first().timestampMillis
                    val daySum = itemsForDay.filterNot { it.isRefundOrCredit }.sumOf { it.amountPaise }
                    item(key = "hdr_${DateUtils.localDateFor(firstTs)}") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp, bottom = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = DateUtils.formatDateGroupHeader(firstTs),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = CurrencyFormatter.formatExactPaise(daySum),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    items(itemsForDay, key = { it.id }) { expense ->
                        ExpenseRowCard(
                            expense = expense,
                            onClick = { onSelectExpense(expense) }
                        )
                    }
                }
            }
            item { Spacer(Modifier.height(72.dp)) }
        }
    }
}

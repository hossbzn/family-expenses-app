package com.familyexpenses.app.core.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.familyexpenses.app.data.local.entity.AccountEntity
import com.familyexpenses.app.domain.usecase.MovementAccountFilter
import com.familyexpenses.app.domain.usecase.MovementPeriodFilter
import com.familyexpenses.app.ui.theme.FintechTheme

@Composable
fun AccountFilterDropdown(
    accounts: List<AccountEntity>,
    selectedLabel: String,
    selectedFilter: MovementAccountFilter,
    onFilterSelected: (MovementAccountFilter) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = FintechTheme.colors
    var expanded by remember { mutableStateOf(false) }

    Box(modifier = modifier) {
        Surface(
            onClick = { expanded = true },
            shape = CircleShape,
            color = colors.surface,
            border = BorderStroke(1.dp, colors.outline),
            modifier = Modifier
                .padding(end = 4.dp)
                .heightIn(min = 48.dp),
        ) {
            Row(
                modifier = Modifier.padding(start = 12.dp, end = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = selectedLabel,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Icon(
                    imageVector = Icons.Default.KeyboardArrowDown,
                    contentDescription = "Cambiar cuenta",
                    tint = colors.textSecondary,
                    modifier = Modifier.size(18.dp),
                )
            }
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            containerColor = colors.surface,
        ) {
            DropdownMenuItem(
                text = {
                    Text(
                        text = "Todas las cuentas",
                        fontWeight = if (selectedFilter is MovementAccountFilter.All) FontWeight.Bold else FontWeight.Normal,
                        color = if (selectedFilter is MovementAccountFilter.All) colors.primary else colors.textPrimary,
                    )
                },
                onClick = {
                    expanded = false
                    onFilterSelected(MovementAccountFilter.All)
                },
            )
            accounts.forEach { account ->
                val isSelected = selectedFilter is MovementAccountFilter.Account &&
                    selectedFilter.accountId == account.id
                DropdownMenuItem(
                    text = {
                        Text(
                            text = account.name,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            color = if (isSelected) colors.primary else colors.textPrimary,
                        )
                    },
                    onClick = {
                        expanded = false
                        onFilterSelected(MovementAccountFilter.Account(account.id))
                    },
                )
            }
        }
    }
}

@Composable
fun CompactPeriodBar(
    periodFilter: MovementPeriodFilter,
    periodLabel: String,
    canGoNext: Boolean,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onSelectMonth: () -> Unit,
    onSelectLast12Months: () -> Unit,
    onSelectYear: () -> Unit,
    onOpenCustom: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = FintechTheme.colors
    val supportsStepping = periodFilter is MovementPeriodFilter.Month ||
        periodFilter is MovementPeriodFilter.Year
    var menuExpanded by remember { mutableStateOf(false) }

    val granularityLabel = when (periodFilter) {
        is MovementPeriodFilter.Month -> "Mes"
        is MovementPeriodFilter.Last12Months -> "12 m"
        is MovementPeriodFilter.Year -> "Año"
        is MovementPeriodFilter.Custom -> "Rango"
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Start,
        ) {
            if (supportsStepping) {
                IconButton(onClick = onPrevious) {
                    Icon(
                        imageVector = Icons.Default.ChevronLeft,
                        contentDescription = "Periodo anterior",
                        tint = colors.textPrimary,
                    )
                }
            }
            Text(
                text = periodLabel,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .weight(1f)
                    .then(
                        if (periodFilter is MovementPeriodFilter.Custom) {
                            Modifier
                                .heightIn(min = 48.dp)
                                .clickable(onClick = onOpenCustom)
                                .padding(horizontal = 8.dp)
                        } else {
                            Modifier.padding(horizontal = 4.dp)
                        },
                    ),
            )
            if (supportsStepping) {
                IconButton(
                    onClick = onNext,
                    enabled = canGoNext,
                ) {
                    Icon(
                        imageVector = Icons.Default.ChevronRight,
                        contentDescription = "Periodo siguiente",
                        tint = if (canGoNext) colors.textPrimary else colors.outline,
                    )
                }
            }
        }

        Box {
            Surface(
                onClick = { menuExpanded = true },
                shape = CircleShape,
                color = colors.surface,
                border = BorderStroke(1.dp, colors.outline),
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Row(
                    modifier = Modifier.padding(start = 14.dp, end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = granularityLabel,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.primary,
                        maxLines = 1,
                    )
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowDown,
                        contentDescription = "Cambiar periodo",
                        tint = colors.primary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            DropdownMenu(
                expanded = menuExpanded,
                onDismissRequest = { menuExpanded = false },
                containerColor = colors.surface,
            ) {
                DropdownMenuItem(
                    text = { Text("Mes") },
                    onClick = {
                        menuExpanded = false
                        onSelectMonth()
                    },
                )
                DropdownMenuItem(
                    text = { Text("Últimos 12 meses") },
                    onClick = {
                        menuExpanded = false
                        onSelectLast12Months()
                    },
                )
                DropdownMenuItem(
                    text = { Text("Año natural") },
                    onClick = {
                        menuExpanded = false
                        onSelectYear()
                    },
                )
                DropdownMenuItem(
                    text = { Text("Personalizado…") },
                    onClick = {
                        menuExpanded = false
                        onOpenCustom()
                    },
                )
            }
        }
    }
}

package com.example.budgetwidget.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.budgetwidget.data.Settings
import com.example.budgetwidget.data.TransactionEntity
import com.example.budgetwidget.ui.theme.GlassCard
import com.example.budgetwidget.ui.theme.GlassPrimaryButton
import com.example.budgetwidget.util.formatMoney
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val ProfileFieldShape = RoundedCornerShape(14.dp)

@Composable
fun ProfileScreen(
    modifier: Modifier = Modifier,
    viewModel: AppViewModel,
    settings: Settings,
    transactions: List<TransactionEntity>
) {
    var nameText by remember(settings.profileName) { mutableStateOf(settings.profileName) }
    var dateText by remember(settings.trackingStartMillis, settings.installedAt) {
        mutableStateOf(defaultTrackingDate(settings))
    }
    val scope = rememberCoroutineScope()

    val parsedDate = runCatching {
        LocalDate.parse(dateText.trim(), DateTimeFormatter.ISO_LOCAL_DATE)
    }.getOrNull()
    val totalTracked = transactions.sumOf { it.amount }

    val save: () -> Unit = {
        parsedDate?.let { date ->
            scope.launch {
                viewModel.saveProfileName(nameText)
                viewModel.saveTrackingStartDate(
                    date.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
                )
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        GlassCard {
            OutlinedTextField(
                value = nameText,
                onValueChange = { nameText = it },
                label = { Text("Name") },
                singleLine = true,
                shape = ProfileFieldShape,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = dateText,
                onValueChange = { dateText = it },
                label = { Text("Tracking started") },
                placeholder = { Text("yyyy-MM-dd") },
                isError = parsedDate == null,
                singleLine = true,
                shape = ProfileFieldShape,
                modifier = Modifier.fillMaxWidth()
            )
            if (parsedDate == null) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Enter the date as yyyy-MM-dd, for example 2024-01-31.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = "Total tracked so far",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "${settings.currencySymbol} ${formatMoney(totalTracked)}",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(20.dp))

            GlassPrimaryButton(
                text = "Save",
                onClick = save,
                enabled = parsedDate != null
            )
        }
    }
}

private fun defaultTrackingDate(settings: Settings): String {
    val millis = settings.trackingStartMillis.takeIf { it != 0L } ?: settings.installedAt
    return try {
        Instant.ofEpochMilli(millis)
            .atZone(ZoneId.systemDefault())
            .toLocalDate()
            .format(DateTimeFormatter.ISO_LOCAL_DATE)
    } catch (_: Exception) {
        LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)
    }
}

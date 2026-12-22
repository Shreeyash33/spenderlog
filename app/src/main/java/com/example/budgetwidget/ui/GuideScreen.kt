package com.example.budgetwidget.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.budgetwidget.data.BudgetMode
import com.example.budgetwidget.data.Settings
import com.example.budgetwidget.ui.theme.GlassCard
import com.example.budgetwidget.ui.theme.GlassChip
import com.example.budgetwidget.ui.theme.GlassDivider
import com.example.budgetwidget.ui.theme.GlassHeader
import com.example.budgetwidget.ui.theme.GlassPrimaryButton
import com.example.budgetwidget.ui.theme.HelperText
import com.example.budgetwidget.ui.theme.SectionHeader
import kotlinx.coroutines.launch

private val GuideFieldShape = RoundedCornerShape(14.dp)
private val GuideModes = listOf(BudgetMode.DAILY, BudgetMode.WEEKLY, BudgetMode.MONTHLY)

@Composable
fun GuideScreen(
    modifier: Modifier = Modifier,
    viewModel: AppViewModel,
    settings: Settings
) {
    var selectedMode by remember(settings.budgetMode) {
        mutableStateOf(BudgetMode.fromString(settings.budgetMode))
    }
    var budgetText by remember { mutableStateOf("") }
    var presetsText by remember { mutableStateOf("") }
    var budgetButtonsText by remember { mutableStateOf("") }
    var applied by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    val budgetAmount = budgetText.trim().toDoubleOrNull()
    val presetParts = presetsText.split(",").map { it.trim() }.filter { it.isNotEmpty() }
    val buttonParts = budgetButtonsText.split(",").map { it.trim() }.filter { it.isNotEmpty() }
    val hasInput = budgetText.isNotBlank() || presetsText.isNotBlank() || budgetButtonsText.isNotBlank()
    val valuesValid = (budgetText.isBlank() || (budgetAmount != null && budgetAmount > 0.0)) &&
        presetParts.size <= 10 && presetParts.all { it.toDoubleOrNull() != null } &&
        buttonParts.size <= 3 && buttonParts.all { (it.toDoubleOrNull() ?: -1.0) >= 0.0 }

    val apply: () -> Unit = {
        if (hasInput && valuesValid) {
            scope.launch {
                viewModel.saveBudgetMode(selectedMode.name)
                if (budgetAmount != null) viewModel.saveBudgetLimit(budgetAmount)
                if (presetsText.isNotBlank()) viewModel.savePresets(presetsText.trim())
                if (buttonParts.isNotEmpty()) {
                    viewModel.saveBudgetControl("OVERRIDE")
                    buttonParts.getOrNull(0)?.toDoubleOrNull()?.let { viewModel.saveBudgetA(it) }
                    buttonParts.getOrNull(1)?.toDoubleOrNull()?.let { viewModel.saveBudgetB(it) }
                    buttonParts.getOrNull(2)?.toDoubleOrNull()?.let { viewModel.saveBudgetC(it) }
                }
                applied = true
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        GlassHeader(
            title = "Guide",
            subtitle = "A short tour of SpenderLog"
        )

        GlassCard {
            SectionHeader("Getting started")
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "SpenderLog helps you write down what you spend and see how much of your budget is left.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(6.dp))
            HelperText(
                text = "Home shows today's spending and charts. History keeps everything you have logged."
            )
        }

        GuideStepCard(
            title = "Step 1: Set up your budget",
            body = "Open the menu (\u2630) \u2192 Settings. Pick a currency, choose how often your budget repeats (daily, weekly, monthly), enter the amount, then tap Apply.",
            number = "1"
        )

        GuideStepCard(
            title = "Step 2: Log your first spend",
            body = "Tap '\u2212 Add' on Home, enter an amount, and save. Or tap a SpenderLog widget on your home screen to log instantly without opening the app.",
            number = "2"
        )

        GuideStepCard(
            title = "Step 3: Review in History",
            body = "Open History to see everything you've logged, grouped by day and month. Swipe a day or month to delete it.",
            number = "3"
        )

        GlassCard {
            SectionHeader("Budget modes")
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Choose how your budget repeats. The amount you enter is for the whole period.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GuideModes.forEach { mode ->
                    GlassChip(
                        text = mode.name,
                        selected = selectedMode == mode,
                        onClick = {
                            selectedMode = mode
                            applied = false
                        }
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = when (selectedMode) {
                    BudgetMode.DAILY -> "Your budget resets every day. Good if you want a fresh allowance each day."
                    BudgetMode.WEEKLY -> "Your budget resets every Monday. Good if you spend more on weekends."
                    BudgetMode.MONTHLY -> "Your budget resets on the 1st of every month. Good for salary-based budgeting."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        GlassCard {
            SectionHeader("Widgets")
            Spacer(modifier = Modifier.height(6.dp))
            HelperText(
                text = "Long-press an empty spot on your home screen \u2192 Widgets \u2192 SpenderLog \u2192 pick a widget."
            )
            Spacer(modifier = Modifier.height(10.dp))
            WidgetHelp(
                title = "Custom add",
                body = "Tap to open a small screen where you type any amount and save it as a spend. Fastest way to log from the home screen."
            )
            GlassDivider(modifier = Modifier.padding(vertical = 10.dp))
            WidgetHelp(
                title = "Expense buttons",
                body = "One-tap amounts for spends you make often. Comes from Settings \u2192 Quick-add presets. Inactive until you set those amounts."
            )
            GlassDivider(modifier = Modifier.padding(vertical = 10.dp))
            WidgetHelp(
                title = "Budget setter",
                body = "Three buttons (A, B, C). Works only when Budget control is OVERRIDE. Tapping one uses that amount for your whole budget period."
            )
            GlassDivider(modifier = Modifier.padding(vertical = 10.dp))
            WidgetHelp(
                title = "Analytics",
                body = "Shows your budget, spent, and remaining for today / this week / this month."
            )
            GlassDivider(modifier = Modifier.padding(vertical = 10.dp))
            WidgetHelp(
                title = "Custom add",
                body = "Opens a small screen where you type any amount and save it as a spend."
            )
            GlassDivider(modifier = Modifier.padding(vertical = 10.dp))
            WidgetHelp(
                title = "Widget colour",
                body = "Opens the colour picker. Choose one colour for light mode and another for dark mode. Reset puts the default colours back."
            )
            GlassDivider(modifier = Modifier.padding(vertical = 10.dp))
            WidgetHelp(
                title = "Button size",
                body = "Opens the button-size editor. Drag the corner or type width \u00d7 height in dp to control the Expense buttons and Budget setter chips. Save is explicit, so dragging never changes anything until you tap Save."
            )
        }

        GlassCard {
            SectionHeader("Tracking reminder")
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Turn this on in Settings if you want a nudge when you forget to log spending.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(6.dp))
            HelperText(
                text = "It fires at 11 PM on the last day of your budget period, and only when your budget was above zero and nothing was logged. The message asks whether you forgot to track, or meant to set the budget to zero. A zero budget never triggers it. Android notification permission is needed."
            )
        }

        GlassCard {
            SectionHeader("Your data")
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Your spending stays on this phone. By default nothing is deleted.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(6.dp))
            HelperText(
                text = "Use Export CSV in Settings to back up your transactions. Old data is only removed if you set a retention window and confirm it."
            )
        }

        GlassCard {
            SectionHeader("Quick setup")
            Spacer(modifier = Modifier.height(6.dp))
            HelperText(
                text = "Set the basics here. Leave a field empty to keep what you already have."
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "Budget mode",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GuideModes.forEach { mode ->
                    GlassChip(
                        text = mode.name,
                        selected = selectedMode == mode,
                        onClick = {
                            selectedMode = mode
                            applied = false
                        }
                    )
                }
            }
            GuideField(
                value = budgetText,
                onValueChange = {
                    budgetText = it
                    applied = false
                },
                label = "Budget amount",
                placeholder = "Example: 5000 for the chosen period",
                keyboardType = KeyboardType.Decimal
            )
            GuideField(
                value = presetsText,
                onValueChange = {
                    presetsText = it
                    applied = false
                },
                label = "Quick-add amounts",
                placeholder = "Example: 50, 100, 200",
                keyboardType = KeyboardType.Text
            )
            GuideField(
                value = budgetButtonsText,
                onValueChange = {
                    budgetButtonsText = it
                    applied = false
                },
                label = "Budget buttons A, B, C",
                placeholder = "Example: 100, 200, 300",
                keyboardType = KeyboardType.Text
            )

            if (hasInput && !valuesValid) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Use plain amounts separated by commas. Up to 10 presets, up to 3 budget buttons.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
            if (applied) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Saved. Your charts and widgets will use these values.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Spacer(modifier = Modifier.height(14.dp))
            GlassPrimaryButton(
                text = "Apply",
                onClick = apply,
                enabled = hasInput && valuesValid,
                height = 50.dp
            )
        }
    }
}

@Composable
private fun GuideStepCard(
    title: String,
    body: String,
    number: String
) {
    GlassCard {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = number,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(end = 12.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = body,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun WidgetHelp(title: String, body: String) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(2.dp))
        HelperText(text = body)
    }
}

@Composable
private fun GuideField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    keyboardType: KeyboardType
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        placeholder = { Text(placeholder) },
        singleLine = true,
        shape = GuideFieldShape,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 10.dp)
    )
}
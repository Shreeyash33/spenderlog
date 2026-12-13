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
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        GlassHeader(
            title = "Guide",
            subtitle = "A short tour of SpenderLog"
        )

        GlassCard {
            SectionHeader("What this app is for")
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "SpenderLog helps you write down what you spend and see how much of your budget is left.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(6.dp))
            HelperText(
                text = "Home shows today's spending and simple charts. History keeps everything you have logged, so you can see where your money went."
            )
        }

        GlassCard {
            SectionHeader("First steps")
            Spacer(modifier = Modifier.height(6.dp))
            GuideStep(
                number = "1",
                text = "Open the menu from the top right and choose Settings. Pick a currency, choose how often your budget repeats, enter the amount, then press Save changes."
            )
            GuideStep(
                number = "2",
                text = "Add a spend with the Add expense button on Home, or tap a SpenderLog widget on your phone's home screen."
            )
            GuideStep(
                number = "3",
                text = "Open History to check what you logged. Come back to Home whenever you want to see the charts."
            )
        }

        GlassCard {
            SectionHeader("Daily, weekly or monthly")
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "The mode you choose in Settings decides how your budget is shared across days. A weekly amount is divided into a daily allowance, and a monthly amount is divided across the days of that month.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(6.dp))
            HelperText(
                text = "The Budget Setter widget uses the same mode. With WEEKLY or MONTHLY, its A, B and C buttons set the allowance for that whole period, not just one day."
            )
        }

        GlassCard {
            SectionHeader("Widgets")
            Spacer(modifier = Modifier.height(6.dp))
            HelperText(
                text = "To add one, long-press an empty spot on your phone's home screen, choose Widgets, then choose SpenderLog."
            )
            Spacer(modifier = Modifier.height(14.dp))
            WidgetHelp(
                title = "Refresh",
                body = "Tap this if a widget looks out of date. It re-reads your latest spending and budget."
            )
            GlassDivider(modifier = Modifier.padding(vertical = 10.dp))
            WidgetHelp(
                title = "Expense buttons",
                body = "One-tap amounts for spends you make often. The amounts come from Settings → Quick-add presets. The buttons stay inactive until you set those amounts."
            )
            GlassDivider(modifier = Modifier.padding(vertical = 10.dp))
            WidgetHelp(
                title = "Budget setter",
                body = "Three buttons, A, B and C. They work only when Settings → Budget control is set to OVERRIDE and the three amounts are filled in there. Tapping one uses that amount for your chosen budget period."
            )
            GlassDivider(modifier = Modifier.padding(vertical = 10.dp))
            WidgetHelp(
                title = "Analytics",
                body = "Shows your budget, what you have spent and what is left for today, this week or this month, depending on the mode you picked."
            )
            GlassDivider(modifier = Modifier.padding(vertical = 10.dp))
            WidgetHelp(
                title = "Custom add",
                body = "Opens a small screen where you can type any amount and save it as a spend."
            )
            GlassDivider(modifier = Modifier.padding(vertical = 10.dp))
            WidgetHelp(
                title = "Widget colour",
                body = "Opens the colour picker. You can choose one colour for light mode and another for dark mode. A small 1×1 version is available too. Reset puts the default colours back."
            )
            GlassDivider(modifier = Modifier.padding(vertical = 10.dp))
            WidgetHelp(
                title = "Button size",
                body = "Opens the button-size editor. Drag the corner of the preview or type a width × height in dp to control the Expense buttons and Budget setter chips. Save is explicit, so dragging never changes anything until you tap Save. You can also change it from the Widgets tab."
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
                text = "It fires at 11 PM on the last day of your budget period, and only when " +
                    "your budget was above zero and nothing was logged. The message asks whether " +
                    "you forgot to track, or meant to set the budget to zero. A zero budget never " +
                    "triggers it. Android notification permission is needed."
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
                text = "In Settings you can choose a time window instead. Old transactions are only removed after you confirm, and the message tells you how many will go."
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
                    text = "Check the numbers. Use plain amounts separated by commas, with up to three budget buttons.",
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

        GlassCard {
            SectionHeader("Widget layout examples")
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "SpenderLog widgets work on any home screen grid. Here are a few arrangements that fit common launcher grids.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(6.dp))
            WidgetLayoutExample(
                title = "4×6 grid (compact phone)",
                body = "Top row: Custom add (1×1) | Refresh (1×1) | Analytics (2×1)\n" +
                    "Second row: Expense buttons (4×2)\n" +
                    "Third row: Budget setter (4×1) | Widget colour (1×1)"
            )
            WidgetLayoutExample(
                title = "5×8 grid (large phone)",
                body = "Top row: App icon (1×1) | Refresh (1×1) | Analytics (2×1)\n" +
                    "Second row: Expense buttons (5×2)\n" +
                    "Third row: Budget setter (4×1) | Widget colour (1×1)\n" +
                    "Fourth row: Custom add (1×1) | Button size editor (1×1)"
            )
            WidgetLayoutExample(
                title = "Tablet / wide grid",
                body = "Top row: Custom add (1×1) | Refresh (1×1) | Analytics (4×2)\n" +
                    "Second row: Expense buttons (6×3) taking half the screen width\n" +
                    "Third row: Budget setter (4×1) | Widget colour (1×1) | Button size (1×1)"
            )
            HelperText(
                text = "To add a widget: long-press an empty spot on your home screen → Widgets → SpenderLog. " +
                    "Resize by dragging the widget's edges. Not all launchers support resizing."
            )
        }

        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun GuideStep(number: String, text: String) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
        Text(
            text = number,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(end = 10.dp)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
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

@Composable
private fun WidgetLayoutExample(title: String, body: String) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = body,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(8.dp))
        GlassDivider(modifier = Modifier.padding(vertical = 6.dp))
    }
}

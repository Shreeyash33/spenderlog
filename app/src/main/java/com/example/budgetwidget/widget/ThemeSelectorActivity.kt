package com.example.budgetwidget.widget

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.draw.clip
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.budgetwidget.AppContainer
import com.example.budgetwidget.R
import com.example.budgetwidget.ui.theme.SpenderLogTheme
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class ThemeSelectorActivity : ComponentActivity() {

    private val THEME_DEFAULT = "default"
    private val THEME_WIREFRAME = "monochrome wireframe"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = AppContainer.getInstance(this)
        val isDark = isNightMode(this)

        setContent {
            SpenderLogTheme(darkTheme = isDark) {
                var loaded by remember { mutableStateOf(false) }
                var currentTheme by remember { mutableStateOf("") }
                LaunchedEffect(Unit) {
                    currentTheme = container.settingsRepository.widgetTheme.first()
                    loaded = true
                }
                if (loaded) {
                    ThemeSelectorContent(
                        currentTheme = currentTheme,
                        onSave = { theme ->
                            lifecycleScope.launch {
                                container.settingsRepository.setWidgetTheme(theme)
                                updateWidget(applicationContext)
                                finish()
                            }
                        },
                        onCancel = { finish() }
                    )
                }
            }
        }
    }

    @Composable
    private fun ThemeSelectorContent(
        currentTheme: String,
        onSave: (String) -> Unit,
        onCancel: () -> Unit
    ) {
        val themes = listOf(
            "Default" to THEME_DEFAULT,
            "Monochrome Wireframe" to THEME_WIREFRAME
        )
        var selected by remember { mutableStateOf(currentTheme) }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .width(320.dp)
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Widget Theme",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold
            )
            Spacer(Modifier.height(16.dp))
            themes.forEach { (label, value) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { selected = value }
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .border(
                                if (selected == value) 2.dp else 1.dp,
                                MaterialTheme.colorScheme.primary,
                                RoundedCornerShape(50)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (selected == value) {
                            Box(
                                Modifier.size(10.dp)
                                    .background(MaterialTheme.colorScheme.primary)
                                    .clip(CircleShape)
                            )
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = label,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (selected == value) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                    )
                }
            }
            Spacer(Modifier.height(24.dp))
            Button(
                onClick = { onSave(selected) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(text = "Save")
            }
            TextButton(
                onClick = onCancel,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(text = "Cancel")
            }
        }
    }
}

package com.example.budgetwidget.widget

import android.content.Context
import android.os.Bundle
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.view.ViewGroup
import android.widget.EditText
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.budgetwidget.AppContainer
import com.example.budgetwidget.data.TransactionEntity
import com.example.budgetwidget.ui.theme.SpenderLogTheme
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch

class QuickInputActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            SpenderLogTheme {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.45f)),
                    contentAlignment = Alignment.Center
                ) {
                    Card(
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        ),
                        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp)
                    ) {
                        QuickInputContent()
                    }
                }
            }
        }
    }

    @Composable
    private fun QuickInputContent() {
        val context = LocalContext.current
        var amount by remember { mutableStateOf("") }
        val textColor = MaterialTheme.colorScheme.onSurface.toArgb()

        Column(modifier = Modifier.padding(24.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Add Expense",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = { finish() }) {
                    Text("Cancel")
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Quick amount from the widget",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(16.dp))

            AndroidView(
                factory = { viewContext ->
                    EditText(viewContext).apply {
                        inputType =
                            InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
                        hint = "0.00"
                        textSize = 36f
                        background = null
                        setTextColor(textColor)
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT
                        )
                        addTextChangedListener(object : TextWatcher {
                            override fun beforeTextChanged(
                                s: CharSequence?,
                                start: Int,
                                count: Int,
                                after: Int
                            ) {
                            }

                            override fun onTextChanged(
                                s: CharSequence?,
                                start: Int,
                                before: Int,
                                count: Int
                            ) {
                            }

                            override fun afterTextChanged(s: Editable?) {
                                amount = s?.toString() ?: ""
                            }
                        })
                        requestFocus()
                    }
                },
                update = { view ->
                    if (view.text.toString() != amount) {
                        view.setText(amount)
                        view.setSelection(view.text.length)
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        MaterialTheme.colorScheme.surfaceVariant,
                        RoundedCornerShape(14.dp)
                    )
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            )

            Spacer(modifier = Modifier.height(20.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = {
                        if (!amount.contains(".")) {
                            amount = amount + "."
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(56.dp)
                ) {
                    Text(text = ".", style = MaterialTheme.typography.headlineLarge)
                }
                Spacer(modifier = Modifier.width(12.dp))
                Button(
                    onClick = {
                        onSubmit(context, amount)
                    },
                    enabled = amount.toDoubleOrNull()?.let { it > 0 } == true,
                    modifier = Modifier
                        .weight(2f)
                        .height(56.dp)
                ) {
                    Text(text = "Submit", fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    private var isSubmitting = false

    private fun onSubmit(context: Context, amountText: String) {
        if (isSubmitting) return
        val parsed = amountText.toDoubleOrNull()
        if (parsed != null && parsed > 0.0) {
            isSubmitting = true
            lifecycleScope.launch {
                try {
                    AppContainer(context).transactionDao.insert(
                        TransactionEntity(
                            amount = parsed,
                            timestamp = System.currentTimeMillis()
                        )
                    )
                    updateWidget(context)
                } catch (e: Exception) {
                    // Transaction failure is reported rather than silently ignored.
                    android.util.Log.e("QuickInputActivity", "Failed to insert transaction", e)
                } finally {
                    isSubmitting = false
                    finish()
                }
            }
        }
    }
}
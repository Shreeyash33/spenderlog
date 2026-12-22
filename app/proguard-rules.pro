# SpenderLog release rules (R8)

# Keep annotations reachable for androidx keep-rules + Room/Compose metadata
-keepattributes *Annotation*, InnerClasses, EnclosingMethod, Signature
-keep class androidx.compose.** { *; }
-keep interface androidx.compose.** { *; }
-keep class com.example.budgetwidget.data.* { *; }
-keep class * extends androidx.room.RoomDatabase
-keep class * extends androidx.room.RoomDatabase$Callback
-keep class androidx.datastore.preferences.** { *; }
-keep class androidx.navigation.compose.** { *; }
-keep class com.example.budgetwidget.widget.* { *; }
-keep class com.example.budgetwidget.MainActivity
-keep class com.example.budgetwidget.widget.QuickInputActivity
-keep class com.example.budgetwidget.widget.ColorPickerActivity
-keep class com.example.budgetwidget.widget.ButtonSizeActivity
-keep class com.example.budgetwidget.AppViewModel
-keep class com.example.budgetwidget.BudgetViewModel
-keepnames class com.example.budgetwidget.data.Settings
-keepnames class com.example.budgetwidget.data.TransactionEntity
-keepnames class com.example.budgetwidget.data.SavingsEntity
-keepnames class com.example.budgetwidget.data.BudgetPeriodEntity
-keepnames class com.example.budgetwidget.data.DayBudgetOverride

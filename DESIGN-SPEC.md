# SpenderLog 2.0 — Design Spec (Phase 2 output)

Status: APPROVED-FOR-IMPLEMENTATION (user pre-authorized Phase 3; final review on return)
Style: **minimal / text-first**. Flat surfaces, dense readable text, zero decoration.

## 0. Global rules (all agents)
- No gradients, no neomorphism/shadow stacks, no decorative icons-in-circles, no Canvas charts.
- Numbers: right-aligned where tabular; use `FontWeight.Bold` for money, muted color for labels.
- Pressed/focus states: rely on M3 defaults (ripple). No custom state layer code.
- No new dependencies. No comments in code. Match existing Kotlin style.
- Motion: only `Crossfade` (200ms) for tab switch; nothing else animated.
- Stable APIs that MUST NOT change signatures: `AppViewModel` public methods; `AddMissedTransactionDialog(onDismiss, onSave: (Double, Long) -> Unit)`; `EditTransactionDialog(transaction, onDismiss, onSave: (Long, Double, Long) -> Unit, onDelete)`; package-level `com.example.budgetwidget.widget.updateWidget(context: Context)`.

## 1. Theme (file owner: A — ui/theme/Theme.kt only)
- `dynamicColor = false` (delete the Build.VERSION/dynamic scheme branch + now-unused imports). Fixed palette only.
- Keep existing Light/Dark color schemes unchanged (they are already the spec palette).
- Typography: keep `AppTypography`; add `fontFeatureSettings = "tnum"` to `headlineMedium`, `headlineSmall`, `titleLarge`, `titleMedium` copies.
- Public signature of `SpenderLogTheme` unchanged.

## 2. Home + shell (file owner: B — ui/HomeScreen.kt, ui/SpenderLogApp.kt)
SpenderLogApp.kt:
- Keep `AppViewModel` exactly as-is.
- Tab body: use `SaveableStateHolder` (`rememberSaveableStateHolder()` + `SaveableStateProvider(tabKey)`) so each tab's scroll/state survives switches. Wrap in `Crossfade(targetState = selectedTab, animationSpec = tween(200))`.
- TopAppBar + NavigationBar: unchanged.

HomeScreen.kt — new structure (top→bottom inside existing Scaffold+FAB):
1. **Today block** (unframed Column, 16dp horizontal padding, spacedBy 4):
   - "TODAY" labelLarge muted
   - Amount `₹ X` headlineMedium bold, `tnum` (via typography); color = `error` if over budget else `onSurface`; if no-budget day: onSurface
   - Sub-line bodyMedium muted: `of ₹Y budget · ₹Z left` (or `· ₹Z over` in error) / `No budget day` when applicable
   - `LinearProgressIndicator` height 4.dp, corner 2.dp, track surfaceVariant; only when budget active
2. **Week line** bodyMedium muted: `This week · ₹X spent · ₹Y/day avg` (computed over min(7, since-install) days; day count excludes no-budget days for the avg if all days are no-budget → show `—`).
3. **Daily History** (keep the existing table semantics, but unframed — no Card, no title-row icon): header row Date/Budget/Spent/Net labels bodySmall muted + 7 rows (newest first) bodySmall, dividers `outlineVariant`; net color primary/error. Section spacing 16dp.
4. **Transactions** header titleMedium; rows: plain `Column` blocks separated by `HorizontalDivider`, NOT Cards, no icon circle, no inner Edit TextButton:
   - Line 1: amount titleMedium bold left + amount-time right? No — keep simple: amount left (titleMedium bold, tnum), time right (bodySmall muted, formatDateTime)
   - Entire row `clickable` → edit dialog; pressed = ripple (clickable default)
   - LazyColumn `key = { it.id }` retained; `items` unchanged.
5. Empty state: text-only — "No expenses yet" titleMedium + "Log your first transaction to get started" bodySmall muted + existing Button (no icon).
6. DELETE: gradient hero card, StatTilesRow/StatTile, TrendCard/TrendChart/LegendDot, all chart brushes/colors/Canvas imports, `TextMeasurer` usage.
7. Perf (hard): all derivations from `transactions` stay `remember(transactions, …)`; no `LocalDate.now()` calls inside hot loops (hoist); no allocations in composition beyond remembered results; keep `dayStartMillis` usage. Money formatting via existing `formatMoney`.

## 3. Settings + dialogs (file owner: C — ui/SettingsScreen.kt, ui/EditTransactionDialog.kt)
SettingsScreen:
- Replace Card-per-section chrome with flat sections: `SectionHeader(titleMedium, bold)` + content, spacedBy 16, no Card containers, no card elevation. Keep ALL functionality (currency chips, budget mode segmented, limit field, presets field, no-budget DateRangePicker flow, weekend chips + switch).
- Snackbar instead of Toast: wrap content in `Box(fillMaxSize)`; `val snackbarHostState = remember { SnackbarHostState() }`; `SnackbarHost(hostState, Modifier.align(Alignment.BottomCenter))` with 16dp padding; on save success show `snackbarHostState.showSnackbar("Saved")` (suspend in existing scope). Delete Toast usage/imports.
- Save button: keep existing canSave logic; button uses `Button` full width, shape RoundedCornerShape(12.dp).
- Input fields: keep OutlinedTextField; ensure `enabled` states unchanged.
EditTransactionDialog:
- Visual pass only: dialog Card corner 16.dp (was 24), keep fields/buttons/save/delete logic identical; no other behavior change.
- Keep signatures used by HomeScreen exactly.

## 4. Widget — RemoteViews rewrite (file owner: D — widget/*.kt, res/layout/*, res/xml/spenderlog_widget_info.xml, res/drawable widget assets, res/values/colors.xml + values-night, AndroidManifest.xml widget bits only)
Replace Glance entirely with RemoteViews:
- **Files to delete**: LogExpenseCallback.kt (Glance ActionCallback). Rewrite SpenderLogWidget.kt, WidgetUpdateAction.kt, SpenderLogWidgetReceiver.kt, QuickInputActivity call-site.
- **Public contract kept**: `updateWidget(context: Context)` (package `com.example.budgetwidget.widget`) — signature stable; QuickInputActivity continues to call it after insert.
- **Receiver**: `SpenderLogWidgetReceiver : AppWidgetProvider`; `onUpdate` → `goAsync()` + coroutine (Dispatchers.IO) → gather data via existing `AppContainer(context)` (same fields as current Glance model: spentToday, symbol, budgetLimit, presets (parsePresets, fallback 50/100/200/500, take 8), noBudgetDays/weekendNoBudget/weekendDays) → `isNoBudgetDay` → build RemoteViews → `AppWidgetManager.updateAppWidget`.
- **Preset tap**: broadcast action `com.example.budgetwidget.PRESET_ADD` with extra `amount` (double) on the same receiver; `onReceive` handles it via goAsync insert (TransactionEntity amount+now) → `updateWidget` → finish. Plus-button: PendingIntent to `QuickInputActivity` (immutable, updateCurrent).
- **Layout `res/layout/spenderlog_widget.xml`** (flat, single background):
  - Root: FrameLayout, background `@drawable/widget_card_bg`, padding 14dp
  - Header: horizontal LinearLayout — vertical LinearLayout (weight 1): "SPENT TODAY" 10sp bold `@color/widget_muted`; amount 22sp bold `@color/widget_amount` (set in code); "of ₹Y budget" 11sp `@color/widget_muted`; right side: TextView left/over 12sp bold end-aligned (id `widget_left_over`, gone when no-budget/zero budget); plus: TextView "+" 18sp bold centered in 34dp FrameLayout `@drawable/widget_plus_bg`, id `widget_plus`, clickable PendingIntent.
  - Progress: `ProgressBar` style `?android:attr/progressBarStyleHorizontal`, height 8dp, progressDrawable `@drawable/widget_progress` (rounded 4dp track surfaceVariant + fill primary/error set in code), id `widget_progress`; GONE + "No budget day" TextView 12sp `@color/widget_muted` centered when no-budget (id `widget_no_budget`).
  - "QUICK ADD" 10sp bold muted; two horizontal LinearLayouts (id rows) each up to 4 children inflated from `res/layout/widget_preset_item.xml` (TextView, minElevation/pressed state via `widget_preset_bg` selector drawable, weight 1, margin 4dp between) — inflate programmatically per preset; each preset TextView text `₹ 50` style 12sp bold, click → PRESET_ADD broadcast. Up to 8 presets; hide unused row.
- **Drawables** (res/drawable): `widget_card_bg.xml` solid `@color/widget_surface`, corners 20dp; `widget_plus_bg.xml` solid primary, corners 17dp; `widget_progress.xml` layer-list track (surfaceVariant, corners 4dp) + scale/clip fill (primary, corners 4dp); `widget_preset_bg.xml` selector: pressed → surfaceVariant, default transparent, corners 12dp, 1dp stroke outlineVariant.
- **Colors** res/values/colors.xml + values-night: widget_surface, widget_muted, widget_amount (onSurface; night variants), widget_primary, widget_over (error tones). Follow existing teal palette values from Theme.kt.
- **Widget info** `res/xml/spenderlog_widget_info.xml`: keep resizeMode/preview if present; ensure `initialLayout=@layout/spenderlog_widget`, updatePeriodMillis 0 (manual updates only), widgetCategory home_screen. Read existing file first; only change what's needed for the new layout.
- **Manifest**: receiver entry unchanged except it no longer needs anything glance-specific (keep label + intent-filter + meta-data). QuickInputActivity entry unchanged.
- Palette: code-side resolves theme attrs like current `themePalette` light path (resolveAttribute colorBackground/textColorPrimary/colorPrimary) — keep a slimmed version of that helper (no Color class; return ARGB ints directly). Night: detect via configuration uiMode as today.

## 5. Integration (orchestrator only)
- Remove `androidx.glance:glance-appwidget:1.0.0` from build.gradle.kts; remove Glance keep-rule from proguard-rules.pro.
- Full release build, fix compile errors, install on lowend-29, run Phase 4 test loop, refresh backups, update PHASES.md/DEVLOG.md.

## 6. Data retention (default chosen, flag for user review)
- Keep ALL transactions indefinitely (no auto-delete). The 7-day window is UI-only (history + week line). CSV export deferred (not in 2.0). If user objects on review, removal is a UI-only change.

## 7. Acceptance (Phase 4)
- lowend-29 (warmed): cold start ≤ 1.5s, janky % strictly below baseline 34%, p95 ≤ baseline 24ms; no crashes/ANRs in logcat; feature script: add/edit/delete transaction, settings save + snackbar, tab switch keeps scroll, widget updates on add (home screen + preset taps + quick-input), widget renders on dark+light launcher.

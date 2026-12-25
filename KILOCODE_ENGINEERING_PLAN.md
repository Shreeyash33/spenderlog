# SpenderLog engineering implementation handoff

## Instructions for KiloCode

Read this document and implement the focused changes below in order. The developer has not applied the earlier audit fixes. First inspect the current implementation and existing tests. Verify each finding against the code before changing it. Report any finding that no longer applies or whose intended behavior needs a decision.

Keep Android 10 / API 29 support. Preserve all existing user data and customization. Do not introduce destructive migration fallbacks, casually upgrade dependencies, or undertake broad rewrites. Do not run tests against the developer's live phone data that delete or modify existing records. Use isolated test databases or an emulator for destructive scenarios. Add regression tests for each behavior change. Keep unrelated changes out of the diff.

Paths below are relative to app/src/main/java/com/example/budgetwidget/ unless stated otherwise.

## Stage 1 — Data integrity

### DI-01 — Combined deletion
Severity High. Confidence Confirmed from source.
Files: ui/SpenderLogApp.kt, AppViewModel.deleteAllData() and deleteDataInRange(); data/TransactionDao.kt; data/SavingsDao.kt.

Expense and savings deletions execute separately. Failure between calls can leave only one category deleted. Wrap the paired database operations in Room withTransaction and update status and widgets after success. Test rollback when the second operation fails.

### DI-02 — Retention cleanup
Severity Medium. Confidence Confirmed from source.
File: data/Retention.kt, RetentionPolicy.pruneExpired().

The two deleteOlderThan calls are separate operations. Move them into one database transaction with a single cutoff. Preserve current retention semantics. Test boundary timestamps and rollback. Cover startup, daily refresh, settings save and import callers.

### DI-03 — Automatic savings race
Severity Medium. Confidence Potential.
Files: widget/DailyRefreshReceiver.kt, generatePeriodSavings(); data/SavingsEntity.kt; data/BudgetPeriodEntity.kt.

The receiver checks for an existing record before inserting. Concurrent runs could both insert. Introduce a durable identity for generated savings and make generation atomic and idempotent. Do not conflate manually entered savings with generated records. Test concurrent and repeated execution. If a schema change is needed, write a data-preserving migration and handle existing duplicates explicitly.

### DI-04 — Budget period identity
Severity Medium. Confidence Confirmed structural weakness.
Files: data/BudgetPeriodEntity.kt; data/BudgetPeriodDao.kt; ui/SpenderLogApp.kt, saveBudgetPeriod() and updateBudgetPeriod().

Separate indexes do not enforce uniqueness of periodStart and periodType. Define the period identity and examine existing duplicates before adding a composite unique index. Preserve existing records and document any reconciliation. Test insert and update collisions.

### DI-05 — Settings save
Severity Medium. Confidence Confirmed from source.
Files: ui/SettingsScreen.kt, persist(); data/SettingsRepository.kt.

One logical save performs many individual DataStore writes and triggers repeated widget refreshes. Interruption can leave a mixed configuration. Add a repository operation that commits the staged settings together in one edit. Refresh widgets once after success. Handle retention confirmation and cleanup explicitly. Test interrupted or failed saves.

### DI-06 — CSV import correctness
Severity Medium. Confidence Confirmed implementation characteristics.
Files: ui/SpenderLogApp.kt, importCsvFrom(); data/TransactionCsv.kt, decodeCsv().

The size check uses InputStream.available(), which does not establish total stream size. readText() then reads the entire input. Parsing accepts values without a finite-number check. Repeated imports insert new rows with generated IDs. Decide and document duplicate-import semantics, validate amounts and timestamps for the app's supported range, and enforce a bounded read for normal import reliability. Test malformed rows, large input, duplicate import and cancellation. Preserve existing records.

## Stage 2 — Reliability and financial calculations

### RL-01 — Missed automatic savings periods
Severity High. Confidence Confirmed from source.
Files: widget/DailyRefreshReceiver.kt, generatePeriodSavings(); widget/DailyRefreshScheduler.kt; widget/SystemEventReceiver.kt.

Only yesterday is checked. A phone off across a period boundary can miss generation permanently. Design a persisted checkpoint and reconcile completed periods on appropriate startup or scheduled execution. Make retries idempotent. Define historical budget behavior before backfilling. Test downtime spanning multiple daily, weekly and monthly periods.

### RL-02 — Historical budgets use current settings
Severity Medium. Confidence Confirmed behavior, intended semantics require review.
Files: widget/DailyRefreshReceiver.kt, generatePeriodSavings(); util/TrackingReminder.kt, periodBudget().

A delayed execution reads current settings for the previous period. If settings changed, the calculated historical savings can differ. Define when a budget becomes effective and persist the necessary historical snapshot if required. Test changes near period boundaries.

### RL-03 — Calendar boundaries
Severity Medium. Confidence Confirmed arithmetic behavior.
Files: util/TimeUtils.kt, dayEndMillis(); widget/WidgetData.kt; ui/SpenderLogApp.kt, getSpentForDay().

The non-DST path adds exactly 24 hours to local midnight. On a daylight-saving transition, local calendar days can be 23 or 25 hours. Clarify the intended DST setting, then use calendar boundaries consistently for calendar-day queries. Test both transitions and time zone changes.

### RL-04 — Widget budget overrides
Severity Medium. Confidence Confirmed from source.
Files: widget/AnalyticsWidgetReceiver.kt, widget construction; util/TrackingReminder.kt, periodBudget().

Weekly and monthly widget branches read budgetLimit directly while periodBudget() accounts for active overrides. Reuse the shared calculation. Test all modes with and without overrides.

### RL-05 — Concurrent widget refresh
Severity Medium. Confidence Potential.
Files: widget/WidgetUpdateAction.kt; widget/InternalTransactionReceiver.kt; widget/DailyRefreshReceiver.kt; widget/SystemEventReceiver.kt.

updateWidget() holds a mutex while other paths call refreshAllWidgets() directly. Older snapshots could finish after newer ones. Coordinate refreshes without nested-lock deadlocks and coalesce redundant requests. Test overlapping requests and final widget state.

### RL-06 — Startup cleanup
Severity Medium. Confidence Confirmed implementation characteristic.
File: SpenderLogApplication.kt, onCreate().

Startup launches cleanup in an independent coroutine. It cannot survive process death and has no explicit failure handling. Provide failure handling and a recoverable retry opportunity. Keep expensive work off the main thread. Test interruption on an isolated database.

### RL-07 — Reminder scheduling
Severity Medium. Confidence Potential.
Files: widget/TrackingReminderReceiver.kt, onReceive(); widget/TrackingReminderScheduler.kt; ui/SpenderLogApp.kt, saveReminderEnabled().

The receiver returns before rearming when reminders are disabled. The settings setter only persists the flag. Verify enabling after the disabled alarm has fired, and rearm when appropriate. Test disable, re-enable, reboot and delayed alarms.

## Stage 3 — Rendering and performance

### Device measurements recorded before changes

Device Infinix X669C, Android API 31, wireless ADB. Installed package com.example.budgetwidget. Source-to-installed-build correspondence was not verified. Measurements are single short interactive samples except the three hot launches. They are indicative, not controlled benchmark results.

| Measurement | Observed |
| --- | --- |
| Warm launch | 955 ms |
| Hot launch, three runs | 116, 122, 175 ms |
| Background PSS | 22.3 MiB |
| Foreground PSS | 67.1–98.0 MiB |
| Home scrolling | 87/87 janky frames, median 69 ms, p95 97 ms |
| History navigation/scroll | 26/28 janky frames, median 53 ms, p95 250 ms |
| Widgets screen scroll | 45/45 janky frames, median 69 ms, p95 81 ms |
| Settings navigation/scroll | 41/41 janky frames, median 69 ms, p95 150 ms |
| Five Home/History navigation cycles | 323/348 janky frames, median 48 ms, p95 113 ms |
| History PSS after navigation | About 82.8 MiB |
| Widgets screen PSS | About 90.9 MiB |
| Settings screen PSS | About 98.0 MiB |

Statistics came from dumpsys gfxinfo and meminfo. The frame counters were reset before each interaction sample. A single NPR 98765.43 test expense was added and removed, and history returned to 46 entries and the original total. Existing records and settings were left unchanged.

### PF-01 — Rendering jank
Severity High. Confidence Confirmed on the tested installed build.
Files to investigate: ui/theme/Glass.kt, ui/theme/Theme.kt, ui/HomeScreen.kt, ui/HistoryScreen.kt, ui/WidgetsScreen.kt, ui/SettingsScreen.kt, ui/SpenderLogApp.kt.

Short interaction samples showed high frame delay rates across screens. Causes have not been established. Profile a matching build with frame tracing and Compose tooling. Investigate drawing, gradients, animation, layout and main-thread calculations. Change only measured hotspots and preserve the visual design. Repeat identical scenarios after each change.

### PF-02 — Full histories in root state
Severity Medium. Confidence Confirmed access pattern.
Files: data/TransactionDao.kt, data/SavingsDao.kt, data/BudgetPeriodDao.kt, observeAll(); ui/SpenderLogApp.kt, SpenderLogApp().

Root collection loads all records. Measure with 1,000, 10,000 and 100,000 synthetic records in an isolated database. Consider screen-scoped queries, bounded summaries and paginated history when justified. Preserve editing and history behavior.

### PF-03 — History and home aggregation
Severity Medium. Confidence Confirmed access pattern.
Files: ui/HistoryScreen.kt, monthEntries; ui/HomeScreen.kt, spentByStart.

History groups and sorts supplied lists. Home groups all transactions for a 30-day display. remember avoids unchanged-input work, but a new list can trigger full recomputation. Measure and bound queries or move aggregation to an appropriate state layer. Test date and time zone correctness.

### PF-04 — Widget refresh volume
Severity Medium. Confidence Confirmed call pattern, cost unmeasured.
Files: widget/WidgetUpdateAction.kt, refreshAllWidgets(); widget/AnalyticsWidgetReceiver.kt; ui/SettingsScreen.kt, persist().

Many changes request a refresh of every widget category. Analytics can repeat equivalent aggregate queries per instance. Coalesce updates, share snapshot calculations and refresh only affected widgets if measurements justify it. Measure actual installed widget updates separately from the in-app Widgets screen.

### PF-05 — Preference flow fan-out
Severity Low. Confidence Confirmed structure, impact unmeasured.
File: data/SettingsRepository.kt, observeSettings().

Many individual preference flows are combined into Settings. Measure emission count and recompositions. Consider mapping a single preferences snapshot to Settings. Avoid changing behavior solely on assumption.

### PF-06 — Repeated reads for reminder count
Severity Low. Confidence Confirmed access pattern.
File: widget/TrackingReminderReceiver.kt, onReceive().

The receiver loads matching transactions to count them. Use a count query if only the count is needed. Verify identical inclusive boundaries.

## Stage 4 — Maintainability and migrations

### AM-01 — Shared business invariants
Severity Medium. Confidence Confirmed.
Files: AppContainer.kt, BudgetViewModel; ui/SpenderLogApp.kt, AppViewModel; widget/DailyRefreshReceiver.kt; widget/InternalTransactionReceiver.kt.

Writes and business logic occur through several entry points. Centralize operations that need shared atomicity, validation and refresh behavior in small repository or use-case functions. Avoid a broad architecture rewrite.

### AM-02 — UI persistence orchestration
Severity Medium. Confidence Confirmed.
File: ui/SettingsScreen.kt, persist().

The screen coordinates persistence and pruning. Move the logical save into a repository operation while retaining staged UI state and confirmation behavior. Covered together with DI-05.

### AM-03 — Migration verification
Severity Medium. Confidence Confirmed coverage limitation.
File: data/AppDatabase.kt.

Database version 4 defines migrations from versions 1–3 and exportSchema is false. The inspected unit-test inventory did not include migration tests. Verify historical schema compatibility using representative old databases and Room migration tests. Preserve all user data and avoid destructive fallback.

## Verification and handoff

1. Run available unit tests and Android instrumentation tests in an isolated environment. Record commands and outcomes. Historical December 22 reports contained 81 passing tests. The fresh offline Gradle attempt failed before tests ran because the shared Gradle cache lock could not be written.
2. Add regression tests for atomicity, duplicate prevention, missed periods, settings consistency, date boundaries and migrations.
3. Repeat the device interaction scenarios using the same build type and device, record frame counts, percentiles, PSS and launch times. Capture multiple runs and profile before attributing causes.
4. Verify cold start, real widget refresh, process death, reboot and large datasets on a disposable test installation. Do not clear, reinstall over, force-stop for destructive testing, or change retention settings on the user's live installation without separate authorization.
5. Return a summary of changes, test results, remaining risks and any decisions requiring the developer. Do not claim a fix passed without verification.

## Scope

This handoff covers engineering findings and performance observations. The earlier review was partial. Security and privacy auditing, dependency security, IPC and backup-security assessments were not completed. Device measurements do not establish security or production readiness.

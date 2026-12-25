# SpenderLog project memory

## Background
SpenderLog is a personal Android expense tracker intended to help people log spending immediately, manage budgets and savings, and build spending habits. It should support different users and customizable preferences.

Repository: https://github.com/Shreeyash33/spenderlog

## Project constraints
- Minimum Android version is Android 10 / API 29.
- Avoid casual dependency upgrades or upgrades solely because newer versions exist.
- Preserve user data during migrations. Never introduce destructive database migration fallbacks.
- Preserve customization capabilities.
- Prefer focused, supported improvements over broad architectural rewrites.

## Engineering priorities
Prioritize production readiness, privacy, data integrity, reliability, performance and maintainability. Consider different devices, Android versions, configuration combinations, interrupted operations and unusual usage patterns.
- Consider transaction consistency, migrations, recovery, backups and data loss.
- Consider process recreation, reboot, scheduled work and storage failures.
- Consider numerical extremes, invalid dates and configuration combinations.
- Consider query efficiency, recompositions, background work and widget refreshes.
- Look for duplicated business logic, tight coupling and unclear responsibilities.

## Review workflow
For review-only tasks, do not modify source files. Focus on meaningful engineering risks and real-world impact. Review changed files and relevant dependencies where possible. Discuss proposed changes before implementing them. The developer makes final implementation decisions.

For each substantive finding, include severity (Critical, High, Medium, Low or Informational), exact file and class/function, underlying weakness, realistic impact, source evidence, recommended remediation, and confidence (Confirmed or Potential). Distinguish confirmed issues, architectural weaknesses, potential risks and general improvements. Never claim checks passed unless actually run.

## Collaboration
Codex handles local source inspection and targeted checks as appropriate. ChatGPT provides independent analysis and implementation plans. OpenCode/KiloCode handles approved, scoped implementation. Review resulting diffs and verify the original issue and relevant regressions.

## Existing project documentation
Consult README.md, DESIGN-SPEC.md, DESIGN-SPEC-v2.md, DEVLOG.md and PHASES.md as relevant. Keep this memory concise and update it when durable project decisions change.

## Engineering plan execution (KILOCODE_ENGINEERING_PLAN.md)
Executed the remaining plan findings (DI-01/DI-02 were already committed). Decisions made and implemented:
- DI-03: `SavingsEntity` gained `origin`/`generatedPeriodStart`/`generatedPeriodType` with a unique index; auto-generated savings are keyed by period and inserted idempotently (unique-violation safe). Legacy rows (null identity) are not re-keyed; generation skips a period when a row already exists at the period end with the same amount. Migration v4→v5 is data-preserving (ADD COLUMN with NULL default, budget-period duplicates reconciled by keeping max id).
- DI-04: `budget_periods` gained a composite unique index (periodStart, periodType); `saveBudgetPeriod`/`updateBudgetPeriod` upsert by key inside one transaction. Duplicate budget periods are reconciled by keeping the row with the greatest id (documented; report if this needs to change).
- DI-05: `SettingsRepository.saveSettings(settings)` commits all staged keys in one DataStore edit; `SettingsScreen` now calls `saveSettingsAndPrune` once, then refreshes widgets once.
- DI-06: import uses one bounded stream read (no `available()`), rejects NaN/Infinity amounts and out-of-range timestamps, skips duplicates by (timestamp, amount), reports skipped count.
- RL-01: persisted `last_savings_period_end` checkpoint; missed periods reconciled on daily refresh and app startup (checkpoint not advanced on failure → retries next start). First run initializes the checkpoint to yesterday's period end (no mass backfill of history).
- RL-02: historical periods use the stored `budget_periods` amount when present; missed periods with no stored row fall back to current settings.
- RL-03: calendar-day boundaries used for all day sums/period ends; the DST toggle was removed from Settings (stored `use_dst` kept, ignored for boundaries). Confirm before shipping.
- RL-04: widget analytics use `periodBudget(settings, override, now)` so daily overrides apply to weekly/monthly budgets.
- RL-05: widget refreshes serialized through `widgetRefreshMutex` with a coalescing gate; writes use `widgetOpMutex` and are released before refresh; all receivers route through `refreshAllWidgetsSafely`.
- RL-06: startup prune+savings generation wrapped in try/catch; errors logged and retried on next start.
- RL-07: reminder enable schedules the alarm; disable cancels it; receiver cancels when disabled.
- PF-06: reminder logged-count uses `TransactionDao.countBetween` instead of materializing the list.
Tests: 94 unit tests green; `assembleDebug` succeeds. Device verification skipped (no emulator; live phone not modified). PF-01/PF-03/PF-05 not measured without a controlled device; AM-03 migration test not added (no androidx.test/room-testing cached offline).

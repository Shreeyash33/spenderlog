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

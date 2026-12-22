# GitHub Releases — SpenderLog

This document explains how GitHub Releases work for SpenderLog, so you can create and publish releases when you're ready to share the app with others.

## What is a GitHub Release?

A GitHub Release is a bundle of:
- A **Git tag** (e.g., `v1.0`) pointing to a specific commit
- **Release notes** describing what's new
- **Assets** (files) attached to the release, such as APKs for users to install

It's the standard way to distribute software on GitHub.

---

## Prerequisites

You need:
- Write access to the repository (`https://github.com/Shreeyash33/spenderlog.git`)
- A built release APK (`app/build/outputs/apk/release/app-release.apk`)
- The `gh` CLI tool installed (optional but recommended), or you can use the GitHub website

---

## Option A: Create a release via GitHub website (easiest)

1. Go to `https://github.com/Shreeyash33/spenderlog/releases`
2. Click **"Draft a new release"**
3. **Choose a tag**: Type a new tag name, e.g. `v1.0`. Select "Create new tag: `v1.0` on publish" and pick `main` as the target.
4. **Release title**: Enter something like `SpenderLog v1.0`
5. **Describe this release**: Write release notes (see template below)
6. **Attach binaries**: Drag and drop `app-release.apk` from `app/build/outputs/apk/release/`
7. Click **"Publish release"**

---

## Option B: Create a release via `gh` CLI (command line)

First install `gh` from https://cli.github.com/, then authenticate:

```bash
gh auth login
```

Create a release:

```bash
gh release create v1.0 \
  --title "SpenderLog v1.0" \
  --notes "Initial release. Expense tracker with widgets, budgets, and savings." \
  app/build/outputs/apk/release/app-release.apk
```

This creates the tag `v1.0` on `main`, uploads the APK, and publishes the release.

---

## Release notes template

Use this format for each release:

```
## What's new

- Feature or fix #1
- Feature or fix #2
- Bug fix #3

## Download

Download the APK from the Assets section and install it on your Android device. You may need to enable "Install from unknown sources" in your device settings.

## Full changelog

See all commits since the last release: [compare v0.x...v1.0](https://github.com/Shreeyash33/spenderlog/compare/v0.x...v1.0)
```

---

## Version numbering

Use [Semantic Versioning](https://semver.org/):

- `MAJOR.MINOR.PATCH` (e.g., `v1.0.0`)
- **MAJOR**: Breaking changes or major new features
- **MINOR**: New features, backwards compatible
- **PATCH**: Bug fixes, backwards compatible

For a personal project, you can keep it simple: `v1.0`, `v1.1`, `v2.0`, etc.

---

## Tagging a specific commit

If you want to tag an existing commit (not the latest `main`):

```bash
git tag v1.0 <commit-sha>
git push origin v1.0
```

Then create the release on the website pointing to that tag.

---

## Installing a release on your phone

1. Download the `.apk` from the GitHub Releases page
2. On your Android device, open the downloaded file
3. If prompted, enable "Install from unknown sources" for your browser/file manager
4. Tap "Install"

Updates: Download the new APK and install over the existing version. Your data is preserved.

---

## Example release workflow

```bash
# 1. Make your changes and commit them
git add -A
git commit -m "Add new feature"

# 2. Push to GitHub
git push origin main

# 3. Create a release
gh release create v1.1 \
  --title "SpenderLog v1.1" \
  --notes "Added widget layout examples and fixed budget editor." \
  app/build/outputs/apk/release/app-release.apk
```

---

## Troubleshooting

- **"Package appears to be corrupt"**: Make sure you downloaded the full APK. Try re-downloading.
- **"App not installed"**: You may have a different signature version installed. Uninstall the old version first (this will delete local data unless you back it up via Export CSV).
- **Release page is empty**: Make sure you published the release, not just saved it as a draft.

---

## Links

- Repository: https://github.com/Shreeyash33/spenderlog
- Releases page: https://github.com/Shreeyash33/spenderlog/releases
- `gh` CLI: https://cli.github.com/
# MyAi 2.0 — Codebase Architecture

## Purpose

This document describes the verified codebase structure and the intended direction for gradual modularisation. Planned components are not claims that those components already exist.

## Current verified baseline

- Android application module: `:app`.
- Kotlin, Jetpack Compose and Material 3.
- Minimum Android API 26; compile/target SDK 35.
- `MainActivity.kt` remains the application composition root and still contains app wiring and screen/UI responsibilities.
- Local orientation data uses SharedPreferences and JSON.
- Memory records use a SharedPreferences repository and JSON adapter.
- No network permission or AI backend is currently declared.
- Memory validation/search rules have JVM unit tests.
- Diagnostics reporting and bounded event logging are implemented under `core/diagnostics`.
- Android TextToSpeech lifecycle is implemented in `core/speech/SpeechController.kt`; the activity delegates speech operations and observes controller state.
- Latest verified code commit: `3e1cd026874d288bd67dfa1b16884c47c3e07c54` (`refactor: delegate speech lifecycle from activity`).
- GitHub Actions run [#49374440075](https://github.com/PeareMichael/myai-growing-mind/actions/runs/49374440075) passed the unit-test task, debug APK build and artifact upload for that exact commit. Artifact: `myai-2.0-debug`.
- Physical-device installation and behaviour on the Samsung Galaxy A14 5G remain unverified.

## Current package layout

```text
com.myai.app/
  MainActivity.kt
  core/
    data/
      MemoryRecord.kt
      MemoryRepository.kt
    diagnostics/
      AppEventLogger.kt
      DiagnosticsReportBuilder.kt
    speech/
      SpeechController.kt
  feature/
    memory/
      MemoryPage.kt
      MemoryRules.kt
```

Do not create empty modules merely to match a future design. Introduce a package when a real responsibility is extracted and can be built.

## Dependency direction

- Compose screens depend on small feature-facing interfaces/use cases, not Android storage details.
- Feature logic depends on core data interfaces.
- Storage implementations own SharedPreferences/JSON details.
- Diagnostics must not read or export memory text or conversation content.
- Speech code owns TextToSpeech lifecycle; UI receives state and callbacks.
- Future Brain and Personality components must not bypass memory privacy or user approval boundaries.

## Data and privacy rules

- Keep factual, experiential and imaginative records explicitly distinguished.
- Do not silently convert imaginative content into factual memory.
- Keep current data local unless a separately approved feature requires otherwise.
- Never log memory contents, conversation text, credentials, contacts, location or device identifiers.
- Validate and bound imported or user-entered data.
- Destructive operations require clear user confirmation.
- Export is an explicit user action; explain that exported copies leave the app's local controls.

## Completed modularisation

- Memory validation, category and search rules live in `feature/memory/MemoryRules.kt`, with JVM tests.
- Memory record model and SharedPreferences/JSON repository live in `core/data`; the UI no longer reads or writes JSON directly.
- Diagnostics report construction and bounded event logging live in `core/diagnostics`.
- Android TextToSpeech lifecycle, readiness, speaking/status state, language selection, utterance callbacks, speak requests, stop and shutdown live in `core/speech/SpeechController.kt`. `MainActivity` delegates speech operations and shuts the controller down with the activity lifecycle.

### Storage compatibility

- SharedPreferences file remains `myai` (provided by the existing composition root).
- Preference key remains `memories`.
- Existing JSON fields remain `type`, `text`, and `created`.
- Unknown record fields are retained when records are rewritten.
- No migration or storage-format change was performed.

## Remaining work — proposed order

1. Inspect the current diagnostics and speech integration for lifecycle/privacy regressions before further extraction; keep this review focused and evidence-based.
2. Add focused tests for repository/model mapping where the test environment supports the Android JSON and SharedPreferences APIs without unnecessary dependencies.
3. Split Orientation, Home and Diagnostics Compose UI out of `MainActivity` into feature files, one focused change at a time.
4. Reduce `MainActivity` to a small composition root after the screen extractions.
5. Define and implement future Brain and Personality boundaries only when their milestone work begins.

Each code change should be a separate focused commit, followed by the automated workflow. Avoid changing storage format and UI architecture in the same step. If a workflow fails, inspect logs and repair before continuing.

## Definition of done for a code change

- Change is committed to `myai-2.0-v0.2-foundation`.
- Automated unit-test task and debug APK build pass.
- APK artifact exists for the exact code commit.
- Existing stored data remains readable, or a documented migration is included.
- No unsupported claim is made about real-device behaviour; device testing is recorded separately.

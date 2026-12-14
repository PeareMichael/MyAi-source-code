# MyAi 2.0

MyAi 2.0 is being developed as one continuously maintained Android application. The active development line is `myai-2.0-v0.2-foundation`; the earlier clean-start line and `main` are kept separate.

## Current foundation (v0.2.0)

- Jetpack Compose dark interface.
- Five-question first-launch orientation flow; original answers are saved locally and locked in this prototype.
- Local memory records separated into Fact, Experience and Imagination.
- Memory search, JSON export and confirmed individual deletion.
- Android text-to-speech test and a visual speaking waveform.
- Shareable diagnostics with bounded event history and last-crash summary.

The current voice feature is a text-to-speech test, not an AI conversation engine. The waveform is a UI animation, not microphone/audio analysis. There is no integrated offline model or secure patch installer yet.

## Development rules

1. Make changes on `myai-2.0-v0.2-foundation`, not on `main` or the clean-start branch.
2. Keep changes small and focused. Preserve the last known-good commit.
3. Run the automated workflow for every pushed change. A build is only considered verified when the workflow succeeds and the APK artifact is present.
4. Do not claim phone installation or device testing unless it has actually been confirmed.
5. Keep private data, credentials, signing keys and local machine configuration out of Git.
6. Prefer data-only, validated update packages. Never execute downloaded scripts or load arbitrary code as an update.

## Build and verification

GitHub Actions uses JDK 17 and Gradle 8.9. The workflow runs the Android unit-test task and assembles the debug APK, then uploads the APK as a workflow artifact.

For a local build with Android SDK installed:

```bash
gradle testDebugUnitTest
gradle assembleDebug
```

The installable debug APK is produced at `app/build/outputs/apk/debug/app-debug.apk`.

## Planned architecture

The present app is intentionally small. Its current implementation is concentrated in `MainActivity.kt`; do not split it in one risky rewrite. Extract and verify one responsibility at a time, following [the codebase architecture](docs/CODEBASE_ARCHITECTURE.md).

## Roadmap

- Establish a reliable and documented source-code foundation.
- Extract UI, diagnostics, speech, orientation and memory responsibilities into focused files; Memory screen extraction is the first active code step.
- Add automated tests around memory rules and data handling.
- Develop the Brain, structured Memory, Orientation and Personality as separate components.
- Implement the signed, data-only patch update design described in [the secure patch update plan](docs/SECURE_PATCH_UPDATE_PLAN.md).

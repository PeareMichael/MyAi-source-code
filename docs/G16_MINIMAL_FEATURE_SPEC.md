# G-16 — Integrated Minimal-Feature Test App

Status: preparation / T-029 specification
Target: Samsung Galaxy A14 5G (4 GB RAM baseline)
Architecture constraint: existing single Android app and central Core; no new Gradle modules, storage migrations, new technologies, or material architecture changes without explicit approval.

## Purpose and boundary

G-16 is a small, demonstrable prototype of the major MyAi feature areas working together. It is not the finished MyAi operating system. Reuse the existing Orientation, Memory, Diagnostics, Speech and Compose foundations. A screen or status label alone is not a working feature.

G-03 Foundation Test Beta remains independently open until its physical-device acceptance evidence is supplied. T-029 preparation can proceed now; T-030 implementation remains sequenced after G-03 under the authoritative goal/task records. Do not represent G-03 as passed.

## Minimal-feature inventory and acceptance checks

| Feature area | Current evidence / gap | Minimum G-16 behaviour | Acceptance evidence |
|---|---|---|---|
| Body / UI | Existing Compose app, Home and four tabs in MainActivity. | One coherent Home/navigation flow exposes the integrated feature areas and their real states; navigation remains usable on the target screen size. | UI/navigation tests where feasible; manual target-phone navigation checklist. |
| Orientation / protected Identity input | Five-question Orientation flow saves original answers locally and locks them. | User can complete/read the original orientation answers; downstream features may read the approved profile but cannot silently rewrite it. | Existing OrientationStore tests plus persistence and read-only boundary checks. |
| Memory | Local Memory feature, repository, record rules and diagnostics count. | Create, view, search/filter and distinguish factual, experience and imagination records; edits/deletes follow existing confirmation/privacy rules. No content enters diagnostics. | Existing repository/rule tests plus create/read/search/category/persistence checks. |
| Speech | Android TextToSpeech controller with readiness/status/lifecycle. | User-entered text can be spoken; readiness, failure and speaking state are visible; stop/lifecycle behaviour remains safe. | Speech policy/lifecycle unit tests and actual audible phone test (manual; not claimed from CI). |
| Diagnostics / recovery | Event logger, crash diagnostics, report builder/formatter and share action. | Two separate actions: **TEST** runs privacy-safe automated local checks and appends structured results to app-private history (latest 20 runs); each check is persisted as it completes, and abandoned runs are marked INTERRUPTED on next launch. **DATA REPORT** creates/shares one consolidated device diagnostics report plus all retained test runs; it must not rerun tests or clear history. Unsupported modules are explicitly NOT_INTEGRATED. | Store tests cover multiple runs, bounded retention, partial/interrupted recovery, corrupted-history preservation and safe fields; formatter tests cover history inclusion and privacy. CI unit tests/source compilation; manual target-phone test of both actions and share flow. TTS engine readiness is not evidence of audible playback. |
| Brain | No AI backend, model/runtime, network permission or genuine response pipeline is present. | Minimum honest baseline is an explicit unavailable/not-connected state and a clearly described future connection point. No canned reply may be presented as understanding or intelligence. Genuine conversation is outside G-16 unless a feasible runtime is separately selected and approved. | Tests that unavailable state is accurate and no placeholder response is emitted as AI. |
| Personality | No Personality implementation currently exists. The approved long-term direction is human-like and evolving; its implementation is recorded as deferred/not yet authorised. | Do not fabricate personality behaviour or silently implement learning/adaptation. Keep the current UI/architecture honest about its absence. A concrete minimal Personality behaviour requires an explicit scoped decision before implementation. | No Personality completion claim until behaviour and boundaries are approved, implemented and testable. |

## Integration flow to exercise

1. Launch into Home and inspect truthful module readiness.
2. Complete or view Orientation; confirm the original profile persists.
3. Create and retrieve Memory records in their correct categories.
4. Return Home and speak user-entered text through Android TextToSpeech.
5. Press TEST and confirm a structured run is saved locally; repeat it and confirm history appends. Confirm Brain, speech recognition, multi-turn context, evolving Personality and secure updates are honestly marked NOT_INTEGRATED. Restart after an interrupted run and confirm it is labelled INTERRUPTED.\n6. Press DATA REPORT and confirm it includes device diagnostics plus retained test-run history, without rerunning tests or deleting history; verify private Memory text, Orientation answers and conversation content are absent.
6. Confirm Brain and Personality are represented as unavailable/future capabilities, not simulated as working modules.

## Build and verification rules

- Reuse the current app module and established storage formats.
- Add focused tests for newly introduced logic; retain all existing tests.
- Run the repository's automated unit-test and debug-APK CI workflow.
- Do not run emulator startup or instrumentation tests (user instruction).
- Physical Samsung Galaxy A14 5G verification is a separate manual step. Record PASS / FAIL / WARN / SKIP, build and commit identifiers, and observations. Never infer physical-device success from CI.
- No network/AI integration, model download, personality adaptation, learning, encryption migration, update manager, or cloud communication is included without separate scope and approval.

## Dependencies and decision gates

- T-029 (this inventory and acceptance definition) is the preparation task.
- G-03 remains open; T-030 is sequenced after G-03 in the authoritative Task Line.
- T-031 requires automated evidence and user-performed physical-device evidence. The assistant cannot claim the latter without the user's observations.
- Personality's minimum demonstrable behaviour is a decision gate because the existing record explicitly defers its implementation. Brain genuine conversation is likewise outside this minimal integration baseline; no model/runtime has been selected.

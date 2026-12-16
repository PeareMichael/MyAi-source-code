# MYAI 2.0 — Visual and Functional Acceptance Checks

## Scope

This checklist verifies the transfer of the protected MYAI chat-first appearance into the current Android test app. It is a visual layer over the existing Beta 2.0 implementation, not a redesign.

Reference source: read-only legacy commit `9bd28676dd02f900049c1e5bb67e533e2bfaab7d` in `PeareMichael/myai-growing-mind`. The current approved direction is grey/dark slate with blue accents and an animated blue speech wave. The historical teal accent is superseded by the user's later blue-accent correction.

## 1. Visual identity

- [ ] Main background uses slate `#101923`.
- [ ] Standard panels use `#1B2936`; raised panels use `#243443`.
- [ ] Blue accent `#2589D8` is used consistently for headings, active states, controls and the speech wave.
- [ ] No yellow/gold or teal accent remains in the active UI.
- [ ] Secondary text uses `#B0BEC8`; primary text uses `#F1F5F9`.
- [ ] Dividers use the slate divider tone `#344653`.
- [ ] Message bubbles, corner radii, spacing and typography remain coherent with the old chat-first reference.

## 2. Screen-by-screen visual checks

- [ ] Home retains the animated blue speech wave, chat-first layout, right-aligned user messages, left-aligned system/status messages, composer and send control.
- [ ] Home retains Orientation and Memory status indicators and the Voice Test/TTS control.
- [ ] Orientation retains its five-question flow, saved-answer display and existing controls.
- [ ] Memory retains its three distinct categories, search, JSON export and confirmed deletion flow, using the shared slate/blue skin.
- [ ] Diagnostics retains TEST and DATA REPORT as distinct actions, their explanations and status information.
- [ ] Settings retains speech-rate controls and existing explanatory text.
- [ ] Navigation, page hierarchy, button labels and existing interactions are not regressed.

## 3. Functional regression checks

- [ ] App launch and page navigation still work.
- [ ] Orientation save and reload behaviour is unchanged.
- [ ] Memory create, view, search, export and confirmed delete behaviour is unchanged.
- [ ] TEST continues to save privacy-safe run history; DATA REPORT continues to include history without rerunning or clearing it.
- [ ] TTS readiness, spoken output, completion/failure and shutdown behaviour are not represented inaccurately.
- [ ] Home chat preview is explicitly local-only: messages are not sent to an AI model or saved as Memory; the system notice is not an AI response.
- [ ] No unimplemented Brain, speech recognition, multi-turn context, evolving Personality or secure update capability is presented as working.

## 4. Screenshot comparison

- [ ] Capture the reference and candidate at the same device resolution, orientation, display size/font scale and theme.
- [ ] Compare Home/chat, Orientation, Memory, Diagnostics and Settings.
- [ ] Record any deliberate differences caused by newer functional features separately from unintended visual drift.
- [ ] Attach or link the screenshots and record the source commit/build identity.
- [ ] Do not claim pixel-equivalence from source inspection alone.

## 5. Build and device evidence

- [ ] Android unit tests pass for the exact source commit.
- [ ] Android application sources compile for the exact source commit.
- [ ] A debug APK is built only after the user explicitly requests it.
- [ ] Physical installation and visual/functional checks are performed on the Samsung Galaxy A14 5G (4 GB RAM baseline).
- [ ] CI, source inspection, screenshot comparison and physical-device results are recorded separately.

## Current status

The current source implementation has the slate/blue palette on Home and Memory and a chat-first Home layout based on the reference structure. CI and screenshot/device verification remain separate evidence gates. This checklist does not mark visual acceptance complete.

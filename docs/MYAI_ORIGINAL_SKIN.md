# MYAI 2.0 — Approved Visual Reference and Skin

## Authority and reference

The visual reference is the earlier MYAI chat-first interface at commit `9bd28676dd02f900049c1e5bb67e533e2bfaab7d` in the preserved legacy repository `PeareMichael/myai-growing-mind`. That repository is read-only for this work; this document records the reference and does not authorise changes to it.

The user-approved current direction for MyAi 2.0 is **grey/dark slate with blue accents and an animated blue speech wave**. A later user correction supersedes the reference's historical teal accent. Do not restore teal or yellow/gold accents. Do not redesign the layout.

## Current palette

| Token | Value | Use |
|---|---|---|
| Background | `#101923` | Main application surface |
| Panel | `#1B2936` | Input and standard panels |
| Raised panel | `#243443` | Cards and message surfaces |
| Blue accent | `#2589D8` | Headings, active navigation, controls and animated speech wave |
| Muted text | `#B0BEC8` | Secondary labels and status |
| Primary text | `#F1F5F9` | Main content |
| Divider | `#344653` | Section separation |

The original reference used `#71C7B2` as its teal accent and `#2589D8` for the speech wave. The current approved blue-only accent direction uses the existing wave blue as the shared accent instead.

## Layout and interaction to preserve

- Chat-first Home screen with the animated speech waveform.
- Right-aligned user message bubbles and left-aligned system/assistant-side bubbles.
- Message composer and send control.
- Orientation and local Memory status indicators.
- Existing Voice Test / text-to-speech control.
- Existing page navigation, Orientation, Memory, Diagnostics, TEST and DATA REPORT functions.
- Existing control behaviour, persistence formats, data and privacy boundaries.

## Current honest capability boundary

The current Home composer is a local preview only. It displays the user's message and a clearly labelled system-status notice; it does not call an AI model, generate a conversational reply, or save chat text as Memory. Do not present the system notice as an AI response. The waveform reflects the existing speech-output state, not AI thinking.

## Implementation status

- MainActivity uses the slate background/panel tokens, blue accents, blue waveform, reference-style chat-first layout, muted text and primary text colours.
- MemoryPage uses matching slate panels, blue accents and text colours.
- Existing layout and navigation were retained while updating the palette.
- Automated CI and visual-device acceptance must be recorded separately.
- Exact rendered/pixel equivalence is **not yet verified**. T-026 remains open until matched screenshots or a target-device visual comparison are available.

## Change control

Treat this as a protected visual identity. Do not introduce new accent colours, redesign screens, change layout/animations, or replace the reference without explicit user approval. Fixes must preserve the current functional behaviour and data formats.

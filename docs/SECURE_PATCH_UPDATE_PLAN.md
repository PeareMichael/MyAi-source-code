# MyAi 2.0 — Secure Patch Update System (Future Plan)

## Purpose
Allow MyAi to receive compatible updates from signed files without reinstalling the Android application for every change.

## Update classes
1. **Data/content patches (no APK reinstall):** orientation prompts, configurable interface content, personality settings, safe workflow definitions, and compatible model metadata/assets.
2. **Native application updates (APK required):** Kotlin/Compose code, Android permissions, manifest changes, native libraries, and platform integration.

## Proposed package
A patch package should contain:
- A versioned manifest with patch ID, release version, minimum/maximum supported app version, schema version, file list, byte sizes, and SHA-256 hashes.
- The patch payload.
- A digital signature over the manifest (and therefore the payload hashes).
- Optional migration instructions with explicit, bounded operations.

## Safe application sequence
1. Download or import into a staging directory.
2. Enforce package and per-file size limits; reject path traversal and unexpected files.
3. Verify trusted signature before trusting metadata.
4. Verify every payload hash and compatibility requirement.
5. Validate schema and migration preconditions.
6. Back up affected active files and current patch manifest.
7. Apply atomically by switching an active-version pointer, not overwriting files piecemeal.
8. Run post-apply health checks; roll back automatically on failure.
9. Record version, timestamp, result, and failure reason in update history.

## Security and user control
- No unsigned or untrusted patch execution.
- No downloaded executable code or dynamic DEX loading.
- Patches are data-only; no arbitrary scripts.
- User approval before applying an update, with an offline import option.
- Keep a known-good version and provide manual rollback.
- Do not include private memories or personal data in update packages.

## Delivery strategy
Use a hybrid system: signed data/content patches for supported resources; signed APK releases for native code changes. Keep the app usable offline and never make update availability a startup dependency.

## Implementation phases
1. Define manifest schema and trusted signing-key strategy.
2. Build local import, signature/hash verification, compatibility checks, and staging.
3. Add atomic activation, backup, rollback, and update history.
4. Add optional update discovery/download; retain manual file import.
5. Test tampered, malformed, incompatible, interrupted, and rollback cases.

Status: roadmap only — not implemented in v0.2.0.

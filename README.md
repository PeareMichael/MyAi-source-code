# MyAi 2.0 — Source Code

This repository is the designated home for the MyAi 2.0 Android application source code, architecture documentation and tests.

## Imported baseline

The current `main` branch contains a snapshot of the verified legacy Android source at commit `7f6fdd90682a407c6e685e9c2b74bb1b871a817b` from `PeareMichael/myai-growing-mind`. The original repository and its history remain untouched. See [SOURCE_IMPORT.md](docs/SOURCE_IMPORT.md) for provenance and [LEGACY_README.md](docs/LEGACY_README.md) for the preserved original README.

## Scope
- Application source and build configuration.
- Architecture and module documentation.
- Automated and repeatable tests.
- Source-level development history.

## Working rules
- Inspect the existing legacy source before any migration or replacement.
- Do not add unverified code or generated build artifacts.
- Preserve known-working versions and use meaningful commits.
- Verify builds and tests with recorded evidence.
- Physical-device testing must be reported separately from automated checks.
- Keep this repository public as directed; never commit secrets or credentials.

The authoritative project decisions and workflow are maintained in [Myai-records](https://github.com/PeareMichael/Myai-records).

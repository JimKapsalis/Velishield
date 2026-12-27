# Contributing to VeilShield

Thank you for helping make VeilShield faster, cleaner, and more private!

## Core Engineering Rules

All pull requests must uphold VeilShield's non-negotiable privacy principles:

1. **Zero Disk Logging**: Never write DNS queries, IP addresses, or per-app traffic records to files, SharedPreferences, DataStore, or Room.
2. **Valid DNS Hostnames Only**: Entries added to `AdBlockEngine` must be pure lowercase DNS hostnames (no URL schemes or `/` paths) and must not break core app functionality.
3. **Zero Tracking & Minimal Permissions**: Do not introduce analytics SDKs, crash reporters, or unnecessary Android permissions (such as `QUERY_ALL_PACKAGES` or broad storage access).
4. **Battery Discipline**: Avoid polling loops or wake locks; prefer event-driven coroutines and bounded caches.

## Local Development Workflow

```bash
# Run unit tests
./gradlew testDebugUnitTest

# Verify clean debug APK build
./gradlew assembleDebug
```

Include unit tests in `app/src/test/java/com/example/VeilEngineTest.kt` for any DNS parser, filter engine, or cryptography changes.

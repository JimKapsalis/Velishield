## Summary
Briefly describe what this pull request changes and why.

## Privacy & Engineering Checklist
- [ ] **Zero Disk Logging**: No DNS queries, IPs, or per-app counters are written to disk or backups.
- [ ] **Minimal Permissions**: No broad or invasive Android permissions added (`QUERY_ALL_PACKAGES`, storage, location, etc.).
- [ ] **Valid DNS Rules**: Any new entries in `AdBlockEngine` are lowercase DNS hostnames without URL schemes or paths.
- [ ] **Zero-Wakeup Battery**: No background polling loops or wake locks introduced.
- [ ] **Lean Binary**: No heavy third-party libraries or bloated assets added.
- [ ] **Verified Locally**: `./gradlew testDebugUnitTest` and `./gradlew assembleDebug` pass cleanly.

## Testing Performed
Describe the unit tests added/updated or manual verification performed.

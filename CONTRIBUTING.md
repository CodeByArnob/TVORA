# Contributing to TVORA

Thank you for helping improve **TVORA**!

## Ways to Contribute

1. **Report Bugs:** Use the Bug Report issue template and include a redacted diagnostic report from **Diagnostics -> Copy**.
2. **Submit TV Compatibility Reports:** Help validate real Android TV / Google TV hardware behaviors using the TV Compatibility Report template. Never attach unredacted IP addresses, serial numbers, or keys.
3. **Code & Tests:**
   - Follow Kotlin official code style and Keep UI decoupled from ADB transport.
   - Any package added to `BuiltInCompatibilityProfiles` or `TvPackageKnowledgeBase` must document exact reasoning, potential side effects, and hardware verification source (`Verified` vs `Community-Reported`).
   - Never introduce root exploits, auth bypasses, analytics SDKs, or arbitrary shell command execution.
   - Ensure `./gradlew testDebugUnitTest lintDebug assembleDebug` passes locally before opening a PR.

## Pull Request Checklist

- Clear description of changes and affected modules.
- Unit tests covering protocol/business/security logic.
- Honest testing scope (unit tests vs emulator vs real TV model tested).

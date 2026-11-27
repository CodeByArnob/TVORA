# Security Policy

TVORA communicates over local network Android Debug Bridge (ADB) connections to inspect and configure Android TV and Google TV devices. Security and safety are foundational to its design.

## Security Principles

1. **Authorized Access Only:** TVORA never bypasses TV-side ADB authorization, never exploits vulnerabilities, and never uses root elevation. Users must explicitly authorize the phone via the TV's RSA fingerprint dialog or 6-digit Wireless Debugging pairing code.
2. **Allowlisted Device Commands:** All device mutations are generated from validated package identifiers and an explicit operation allowlist (`CommandAllowlistValidator`). TVORA never downloads or executes remote shell scripts.
3. **Critical Package Protection:** Essential Android framework, Settings, SystemUI, Wi-Fi/NetworkStack, input/HDMI switchers, and core Google Play infrastructure are protected against automated disabling.
4. **Protected Local Key Storage:** Pairing credentials remain confined to private device-protected storage on your phone (`android:allowBackup="false"`).
5. **Sensitive Data Redaction:** Diagnostic reports and copied logs automatically redact IP addresses, serial numbers, MAC addresses, pairing codes, and cryptographic keys by default.

## Supported Versions

Security fixes are shipped on the latest release tag on `CodeByArnob/TVORA`.

## Reporting a Vulnerability

Please do **not** open a public GitHub issue for security vulnerabilities. Report suspected vulnerabilities privately via GitHub Security Advisories (`CodeByArnob/TVORA` -> Security -> Advisories -> New draft security advisory).

Include:
- TVORA app version
- Phone Android version and TV brand/model/Android version
- Steps to reproduce and security impact
- Redacted logs only (never share private keys, pairing codes, or unredacted network addresses)

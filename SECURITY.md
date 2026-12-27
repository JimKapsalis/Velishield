# Security Policy

## Supported Versions

| Version | Supported |
| :--- | :---: |
| `1.1.x` | Yes |
| `< 1.1` | Upgrade to `1.1` |

## Cryptographic & Privacy Guarantees

- **Local Passkey Storage**: Passkeys are never saved in plaintext. VeilShield derives a 256-bit key using `PBKDF2WithHmacSHA256` (32,768 iterations, 16-byte `SecureRandom` salt) and compares digests in constant time via `MessageDigest.isEqual`.
- **Encrypted DNS Transport**: Permitted DNS queries are forwarded over HTTPS (RFC 8484 `application/dns-message`) using TLS 1.3 with hardcoded bootstrap IPs to prevent initial plaintext DNS leaks.
- **k-Anonymity Password Checks**: Only the first 5 hex characters of the SHA-1 hash are sent to the Have I Been Pwned range API. The full hash and plaintext password never leave device memory.
- **Zero Disk Logging**: DNS queries, blocked hostnames, and per-app counters reside exclusively in volatile RAM and are never persisted to SQLite, files, or cloud backups (`android:allowBackup="false"`).

## Reporting a Vulnerability

If you discover a security or privacy vulnerability (such as a DNS leak, packet parser edge case, or vault bypass):

1. **Do not** open a public issue with exploit details.
2. Open a private GitHub Security Advisory on this repository with reproduction steps, affected Android API level, and proposed mitigation.
3. Expect an initial acknowledgment within 72 hours and a coordinated patch release once verified.

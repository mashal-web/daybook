# Daybook Security Notes

## Data storage and network access

- Daybook stores its current records in app-private Android SharedPreferences files. Android's application sandbox and device encryption protect app-private files at the operating-system level; Daybook does not currently encrypt each local preference value independently.
- The native manifest declares notification, approximate-location and boot-completed permissions. It does not declare INTERNET, contacts, camera, microphone, SMS or background-location permissions.
- Internal alarm and time-change receivers are not exported. The launcher activity is the only exported component.
- Android automatic backup is disabled, and explicit extraction rules exclude the app-private root from both cloud backup and device-to-device transfer. User exports are explicit and user-selected.
- Cleartext network traffic is explicitly disabled. The current native build does not connect to an AI provider or upload personal records.

## Encrypted backup format

New manual backups use a password-protected envelope:

- AES-256-GCM authenticated encryption with a 128-bit authentication tag.
- PBKDF2-HMAC-SHA256 with 310,000 iterations and a fresh 128-bit random salt.
- A fresh 96-bit random GCM nonce for every export.
- Minimum passphrase length: 12 characters.
- The passphrase is not stored or transmitted by Daybook.

A forgotten backup passphrase cannot be recovered. Keep it separately from the encrypted backup. Changing the passphrase requires decrypting and exporting a new backup.

The encrypted envelope has its own format version; the decrypted Daybook payload remains backup version 4. Existing unencrypted Daybook backup versions 1–4 remain importable for backward compatibility. The restore screen explicitly warns when an imported backup is not encrypted.

## CSV exports

Budget CSV is intentionally unencrypted for spreadsheet compatibility. It can contain dates, amounts, account/category labels, transfer details, refund references and notes. Daybook displays a warning before export. Store CSV files in a protected location and delete copies you no longer need.

## Restore safety

- Encrypted files must authenticate and decrypt before the existing Daybook backup validator is called.
- Wrong passwords or modified ciphertext are rejected before local preferences are changed.
- The existing restore preflight validates all included stores before writing; it keeps a snapshot and attempts rollback if a commit fails.
- Older unencrypted backups remain supported, but should be treated as sensitive readable documents.

## Build and supply-chain checks

- Android Lint runs in CI for debug and release variants.
- CodeQL scans Kotlin/Java on Phase 8 changes and weekly.
- Dependabot proposes Gradle and GitHub Actions dependency updates.
- Release signing uses private GitHub Actions secrets; signing material must never be committed.

## Security limitations

- Local preference values are not independently encrypted by the app.
- Rooted or compromised devices, malware, keyloggers, weak/reused passwords, screenshots, and unlocked-device access are outside the protection provided by encrypted backup files.
- CSV exports and legacy plaintext backups are not encrypted.
- Security scanning does not prove the absence of vulnerabilities. Review dependency alerts and test real release artifacts before distribution.

## Reporting a vulnerability

Do not publish exploit details or personal data in a public issue. Use the repository's GitHub **Security → Report a vulnerability** private reporting flow when it is enabled. If private reporting is unavailable, contact the repository maintainers privately through GitHub to coordinate a responsible disclosure.

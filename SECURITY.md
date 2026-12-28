# Security Policy

## Reporting a Vulnerability

Please **do not** open a public GitHub issue for security vulnerabilities (such as Firestore rules bypasses, auth flaws, or data exposure).

Instead, report them privately by emailing **`mdyafes09@gmail.com`** with:

- A clear description of the vulnerability and potential impact
- Steps or a minimal example to reproduce the issue
- Suggested fix (if you have one)

We aim to acknowledge reports within **48 hours** and release fixes as quickly as possible.

## Security Commitments

- Default-deny Cloud Firestore rules verified with automated emulator tests (`firestore.test.js`).
- No sensitive credentials, private API keys, or keystores committed to version control.
- Zero GPS location tracking, zero NID collection, and least-privilege Android permissions only.

# Security Policy

## Reporting a vulnerability

Please **do not** open a public issue for a security problem.

Report it through GitHub's private vulnerability reporting: go to the
[Security tab](https://github.com/ArisMGGR/andapp-PomodoroFocus/security/advisories/new)
and open a draft advisory. That keeps the report private until a fix is out.

This is a hobby project maintained by one person; expect a reply within a week.

A useful report says what an attacker can do, not just what looks wrong: the
affected version or commit, the steps to reproduce, and the impact you think it
has. Proof-of-concept code is welcome.

## Supported versions

Only the latest commit on `main` is supported.

## Out of scope

- Focus sessions, categories and targets are stored unencrypted in the app's
  private storage on the phone. The app has no account, no server and no
  network access, so nothing leaves the device except through Android's own
  backup.
- Android's auto-backup (`allowBackup`) may copy that data to your Google
  account backup. Turn off backup for the app in Android settings if you don't
  want that.
- Findings that require an attacker to already have physical access to your
  unlocked phone, root access, or ADB access.
- See the Limitations section of the [README](../README.md).

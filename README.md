# Forensic Toolkit

A Java desktop application for file integrity monitoring and basic digital
forensics. It creates a cryptographic baseline of a folder, later rescans it
to detect tampering, and flags forensic anomalies such as extension
mismatches, duplicate files, and suspicious timestamps - with multi-user
accounts so multiple people can use the same installation without seeing
each other's cases.

Built for the Full Stack Java Programming Lab course.

## Features

- **User accounts**: salted, hashed login per user (PBKDF2, no external
  library). Each user's cases, baselines, and history are private to them,
  even on a shared machine.
- **Baseline & rescan**: SHA-256-hashes every file in a folder and stores a
  baseline. A later rescan is compared against it to classify every file as
  MODIFIED, NEW, DELETED, or UNCHANGED.
- **Accept new baseline**: after reviewing a rescan's changes, promote it to
  be the new reference point for future scans. Requires re-entering your
  password. The old baseline isn't destroyed - it remains browsable as a
  past scan in History.
- **Multithreaded hashing**: a fixed-size `ExecutorService` thread pool
  (`ScanEngine` + `HashWorker`) hashes files in parallel. Measured ~5-6x
  speedup over sequential hashing on a 60-file / 600 MB test folder on an
  8-core machine.
- **Anomaly detection**, independent of the baseline diff, re-evaluated on
  every scan:
  - Signature/extension mismatch (e.g. a `.jpg` that is actually an `.exe`
    by file header)
  - Duplicate content detection (same SHA-256 in more than one file)
  - Suspicious timestamps (modified time earlier than created time, or a
    modified time far from the rest of the batch)
- **Case management**: every scanned folder is tracked as a named Case,
  switchable at any time, with a confirmation-gated delete option.
- **Swing GUI**: tabbed interface for case setup, live scan results
  (color-coded table), browsable scan history with per-scan detail view,
  a Help tab, and a dark/light theme toggle.
- **HTML report export**: generates a standalone, styled HTML report per
  scan with client-side search, filter, and column sorting (no server
  needed - just open the file in a browser).
- **Audit log**: case creation, baseline acceptance, and case deletion are
  logged with the acting user and timestamp for accountability.

## Tech stack

- Java 17 (language level; developed with JDK 21)
- Maven
- Swing + FlatLaf (modern look and feel, light/dark themes)
- Plain JDBC + SQLite (`sqlite-jdbc`) - no ORM
- `java.security.MessageDigest` (SHA-256) for file hashing - no external
  hashing library
- `javax.crypto` (PBKDF2WithHmacSHA256) for password hashing - built into
  the JDK, no external library
- `ExecutorService` for multithreaded hashing
- Vanilla HTML/CSS/JS for the report export (no framework)

See `docs/ARCHITECTURE.md` in this repo for the full design rationale,
module breakdown, and database schema.

## Requirements

- JDK 17 or later
- Maven 3.6+

## Setup

```bash
git clone https://github.com/RajBharwada/Personal_Forensic_Toolkit_Java.git
cd Personal_Forensic_Toolkit_Java
mvn clean package
```

## Running

```bash
java -cp target/classes com.forensics.tool.App
```

This launches the Swing GUI.

1. **Sign in or create an account** on the first screen.
2. Go to **Case Setup**, click **Browse...**, select a folder to monitor,
   give it a case name, and click **Create / Load Case**. This scans the
   folder and saves it as the baseline.
3. Go to **Scan & Results** and click **Run Scan** at any later point to
   compare the folder's current state against the baseline.
4. If the changes shown are expected, click **Accept as New Baseline** to
   make this scan the new reference point (password re-entry required).
5. Click **Export Report** to save the current scan as a standalone HTML
   file.
6. The **History** tab lists every past scan for the active case;
   double-click a row to see that scan's full file list.
7. Use **Switch / New Case** (top-right) to move between cases or delete
   one you no longer need.

Re-running the app and pointing the same account at the same folder reuses
the existing case rather than creating a duplicate. A different user
account pointed at the same folder gets its own separate case.

## Database

A SQLite file, `forensic_toolkit.db`, is created automatically in the
working directory on first run. It is intentionally excluded from version
control (see `.gitignore`) since it is runtime data, not source.

## Security notes

Login controls what's reachable through the app's own UI and provides
accountability (who did what, and when) via the audit log - it does not
encrypt the database file itself. Someone with direct file-system access to
`forensic_toolkit.db` could still read or edit it with an external SQLite
tool, bypassing the app entirely. Treat this as an access-control and
audit-trail layer, not as protection equivalent to disk encryption or
cryptographically signed baselines (the latter is how tools like Tripwire
make baseline tampering detectable rather than silent).

## Known limitations

- File-accessed-time (`atime`) is not reliable across all operating systems
  and filesystems; it is recorded but should not be treated as forensically
  precise.
- The timestamp-anomaly check uses a simple fixed threshold (more than 5
  years from the batch median), not a statistical outlier model - a
  reasonable heuristic for this project's scope, not a claim of forensic
  rigor.
- Anomaly flags (signature mismatch, duplicates, timestamps) are
  per-file property checks re-run on every scan; they are not cleared by
  accepting a new baseline and will keep appearing until the underlying
  file issue is resolved. There is currently no per-file "dismiss" option.
- No folder/file exclusion rules yet (e.g. "ignore this subfolder") - every
  file under the scanned root is checked every time.
- Designed and tested for folders in the range of tens to low hundreds of
  thousands of files; very large drives may be slow even with threading.

## Project structure
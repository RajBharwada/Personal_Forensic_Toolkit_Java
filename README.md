# Forensic Toolkit

A Java desktop application for file integrity monitoring and basic digital
forensics. It creates a cryptographic baseline of a folder, later rescans it
to detect tampering, and flags forensic anomalies such as extension
mismatches, duplicate files, and suspicious timestamps. Multiple people can
use the same installation with separate accounts, each with their own
private cases and scan history.

Built for the Full Stack Java Programming Lab course.

## Features

- **User accounts** - salted, hashed login per user. Each user's cases and
  history are private, even on a shared machine.
- **Baseline & rescan** - SHA-256-hashes every file in a folder, stores a
  baseline, and classifies every file on a later scan as MODIFIED, NEW,
  DELETED, UNCHANGED, or SKIPPED.
- **Honest handling of unreadable files** - a file that cannot be read
  (locked, permission denied, vanished mid-scan) is shown as SKIPPED with
  the reason. It is never silently dropped and never reported as DELETED.
- **Accept new baseline** - promote a reviewed scan to be the new reference
  point. Requires re-entering your password. The old baseline stays
  viewable in History.
- **Multithreaded hashing** - a fixed-size thread pool hashes files in
  parallel (~5-6x faster than sequential on an 8-core machine, measured).
- **Anomaly detection**, re-checked on every scan, independent of the
  baseline: signature/extension mismatch, duplicate content, suspicious
  timestamps.
- **Full scan history** - every scan stores the status of every file, so
  opening an old scan shows exactly what that scan found, regardless of
  later baseline changes.
- **Case management** - switch between cases, or delete one you no longer
  need (password re-auth required).
- **Swing GUI** - tabbed interface, color-coded results table, history with
  per-scan detail view, a Help tab, dark/light theme toggle.
- **HTML report export** - a standalone, styled report per scan with
  built-in search, filter, and sorting - open it in any browser, no server
  needed.
- **Audit log** - case creation, baseline acceptance, and case deletion are
  logged with the acting user and timestamp.
- **Automated tests** - JUnit 5 tests for hashing, diffing, anomaly
  detection, persistence, report export, and password hashing.

## Tech stack

Java 17, Maven, Swing + FlatLaf, plain JDBC + SQLite (no ORM),
`java.security.MessageDigest` for SHA-256, `javax.crypto` (PBKDF2) for
password hashing, `ExecutorService` for multithreaded hashing, JUnit 5 for
tests, vanilla HTML/CSS/JS for the report export.

## Requirements

- JDK 17 or later
- Maven 3.6+

## Setup

```bash
git clone https://github.com/RajBharwada/Personal_Forensic_Toolkit_Java.git
cd Personal_Forensic_Toolkit_Java
mvn clean package
```

`mvn clean package` also runs the test suite. To build without tests:
`mvn clean package -DskipTests`.

## Running

```bash
java -jar target/forensic-toolkit-1.0-SNAPSHOT.jar
```

See [`docs/USER_GUIDE.md`](docs/USER_GUIDE.md) for a full walkthrough of
using the app once it's running.

## Running the tests

```bash
mvn test
```

Tests use temporary databases, so they never touch your real
`forensic_toolkit.db`.

## Documentation

- [`docs/USER_GUIDE.md`](docs/USER_GUIDE.md) - how to use the app
  (for anyone on the team, no coding background needed)
- [`docs/ARCHITECTURE.md`](docs/ARCHITECTURE.md) - technical design,
  module breakdown, database schema, testing, and security notes
  (for contributors/graders)

## Database

A SQLite file, `forensic_toolkit.db`, is created automatically in the
working directory on first run. It's excluded from version control (see
`.gitignore`) since it's runtime data, not source - each teammate gets
their own local database and their own accounts/cases.

Schema upgrades are additive (new tables are created if missing), so
updating the code does not require deleting your existing database.

## Known limitations

- `atime` (file access time) isn't reliable across OSes/filesystems.
- The timestamp-anomaly check uses a fixed 5-year threshold from the
  batch's median modified time, not a statistical model.
- Anomaly flags persist across baseline changes until the underlying file
  issue is actually resolved - there's no per-file "dismiss" yet.
- No folder/file exclusion rules yet.
- Accepting a scan as the new baseline saves only the files that were
  successfully read. If that scan had SKIPPED files, they are left out of
  the new baseline. Resolve skipped files and rescan before accepting.
- Login protects access through the app's own UI and provides an audit
  trail; it does not encrypt the database file itself. See
  `docs/ARCHITECTURE.md` section 6 for the full security model.

## Project structure

```
src/main/java/com/forensics/tool/
├── ui/         Swing UI (MainFrame, panels, dialogs, table models)
├── engine/     ScanEngine, HashWorker, AnomalyDetector, BaselineComparator
├── dao/        JDBC data access (CaseDAO, FileRecordDAO, ScanHistoryDAO,
│               UserDAO, AuditLogDAO)
├── model/      Plain data classes (FileRecord, Case, User, DiffEntry, ...)
├── exception/  Custom checked exceptions
├── report/     HTML report export
└── util/       HashUtil, SignatureUtil, PasswordUtil

src/test/java/com/forensics/tool/
├── dao/ engine/ report/ ui/ util/   JUnit 5 tests mirroring the main layout
└── AppTest.java                      Hashing tests
```
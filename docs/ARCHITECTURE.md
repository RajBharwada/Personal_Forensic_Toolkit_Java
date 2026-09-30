# Architecture & Design Documentation

## 1. Purpose and scope

Forensic Toolkit monitors a folder for unauthorized or unexpected changes.
It works in two independent modes that run on every scan:

1. **Baseline comparison** - detects whether files changed, were added, or
   were removed relative to a previously saved snapshot.
2. **Anomaly detection** - flags suspicious properties of files regardless
   of whether they changed (disguised file types, duplicate content,
   suspicious timestamps).

These are deliberately separate systems. Baseline comparison answers "did
this change since I last checked?" Anomaly detection answers "is something
wrong with this file right now?" A file can be UNCHANGED and still be
flagged (e.g. a duplicate that has always existed), and accepting a new
baseline resets the former but has no effect on the latter.

## 2. High-level flow
Login/Register (UserDAO)
|
v
Startup case chooser (per-user case list)
|
v
+----------------------------+
| MainFrame |
| (tabs + top bar controls) |
+----------------------------+
| | | |
Case Scan & History Help
Setup Results
| |
| +--> ScanEngine (threaded hashing)
| +--> AnomalyDetector
| +--> BaselineComparator
| +--> ScanHistoryDAO / FileRecordDAO (persist)
| +--> ReportExporter (HTML export)
|
+--> CaseDAO (create/load, scoped to current user)

All destructive actions (accept new baseline, delete case) require
re-entering the current user's password (AuthPrompt) and are recorded
via AuditLogDAO.


## 3. Module breakdown

### 3.1 `ui/` - Swing presentation layer
- `LoginDialog` - sign in or register; blocks app startup until resolved.
- `StartupChooserDialog` - shown once at launch if the logged-in user has
  existing cases; lets them reopen one or start fresh.
- `MainFrame` - top-level window, tab container, theme toggle, case
  switcher entry point, status bar.
- `CaseSetupPanel` - folder picker, case creation, case-name/investigator
  fields; runs the initial baseline scan off the EDT via `SwingWorker`.
- `ScanResultsPanel` - "Run Scan," color-coded results table, "Accept as
  New Baseline," "Export Report."
- `HistoryPanel` - lists all past scans for the active case; double-click
  opens a read-only detail view of that scan's full file list.
- `CaseSwitcherDialog` - switch case, start new, or delete (password
  re-auth required for delete).
- `HelpPanel` - static in-app FAQ and usage guide.
- `ThemeManager` - applies FlatLaf light/dark theme and a portable default
  font (`Font.SANS_SERIF` rather than a Windows-only font name) across the
  whole app at runtime.
- `AuthPrompt` - reusable password re-confirmation dialog used before
  destructive actions.
- `ResultsTableModel` / `HistorySummaryTableModel` - `AbstractTableModel`
  implementations backing the two main tables.
- `StatusRowRenderer` - colors table rows by change type, with anomaly
  flags taking visual priority over change status.

All long-running work (hashing, DB reads/writes) runs inside
`SwingWorker.doInBackground()`; only `done()` touches Swing components,
which is required because Swing is not thread-safe and all UI updates must
happen on the Event Dispatch Thread.

### 3.2 `engine/` - scanning and analysis
- `ScanEngine` - walks a folder (`Files.walk`), submits each file as a
  `HashWorker` task to a fixed-size `ExecutorService`
  (`Runtime.getRuntime().availableProcessors()` threads by default), and
  collects results into thread-safe maps as workers complete.
- `HashWorker` - one unit of work: reads `BasicFileAttributes` and computes
  a file's SHA-256 hash; throws `FileAccessException` on unreadable files
  rather than crashing the scan.
- `BaselineComparator` - classifies every path present in either the
  baseline or the current scan into MODIFIED, NEW, DELETED, or UNCHANGED.
- `AnomalyDetector` - three independent checks run on every scan:
  - Signature mismatch (`SignatureUtil`, magic-number header comparison
    against the file's extension)
  - Duplicate content (grouping by SHA-256)
  - Timestamp anomaly (modified-before-created, or more than 5 years from
    the batch's median modified time)

### 3.3 `dao/` - persistence (plain JDBC, no ORM)
- `DatabaseManager` - opens SQLite connections, creates schema on first
  run (`CREATE TABLE IF NOT EXISTS`, so schema changes during development
  require deleting the `.db` file and letting it regenerate).
- `CaseDAO` - create/load/list cases, scoped per user via
  `created_by_user_id`; cascading delete via `deleteCase()`.
- `FileRecordDAO` - save/load baselines (`scan_id IS NULL`), save a
  rescan's records tagged with a real `scan_id`, load one archived scan's
  records and flag reasons.
- `ScanHistoryDAO` - log a scan's summary counts, list a case's full
  history (no artificial limit - every scan ever run is retained and
  returned).
- `UserDAO` - register, login (verifies password against stored hash),
  `verifyPassword` (used by re-auth prompts), `usernameExists`.
- `AuditLogDAO` - append-only log of case creation, baseline acceptance,
  and case deletion, each tagged with the acting user.

### 3.4 `model/` - plain data classes
`FileRecord`, `Case`, `User`, `ChangeType`, `DiffEntry`, `Anomaly`,
`ScanResult`. All immutable where practical.

### 3.5 `exception/` - custom checked exceptions
- `FileAccessException` - unreadable file during hashing; caught in
  `ScanEngine`, surfaced as a "skipped" entry rather than aborting the scan.
- `HashMismatchException` - internal signal used by `BaselineComparator`
  to flag a MODIFIED file; caught internally, never propagates.
- `InvalidCaseException` - thrown by `CaseDAO.getCase()` for a
  nonexistent/corrupted case ID.

### 3.6 `report/` - HTML export
`ReportExporter` fills a self-contained HTML template (inlined CSS/JS, no
external dependencies) with a scan's diff and anomaly data. The generated
page supports client-side search, column sorting, and filtering
("Changed only" / "Flagged only") entirely in the browser, no server
required.

### 3.7 `util/`
- `HashUtil` - streamed SHA-256 hashing (constant memory regardless of
  file size).
- `SignatureUtil` - magic-number file-type detection and extension
  validation.
- `PasswordUtil` - PBKDF2WithHmacSHA256 password hashing with a random
  salt per user (65,536 iterations, 256-bit key) - deliberately slow,
  which is the correct property for password hashing (resists brute-force
  guessing), unlike the fast SHA-256 used for file integrity.

## 4. Database schema

```sql
CREATE TABLE users (
    user_id INTEGER PRIMARY KEY AUTOINCREMENT,
    username TEXT NOT NULL UNIQUE,
    password_hash TEXT NOT NULL,
    salt TEXT NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE cases (
    case_id INTEGER PRIMARY KEY AUTOINCREMENT,
    case_name TEXT NOT NULL,
    folder_path TEXT NOT NULL,
    investigator TEXT,
    created_by_user_id INTEGER REFERENCES users(user_id),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE scan_history (
    scan_id INTEGER PRIMARY KEY AUTOINCREMENT,
    case_id INTEGER NOT NULL REFERENCES cases(case_id),
    scan_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    files_scanned INTEGER,
    files_modified INTEGER,
    files_new INTEGER,
    files_deleted INTEGER,
    files_flagged INTEGER
);

CREATE TABLE file_records (
    record_id INTEGER PRIMARY KEY AUTOINCREMENT,
    case_id INTEGER NOT NULL REFERENCES cases(case_id),
    scan_id INTEGER REFERENCES scan_history(scan_id),  -- NULL = baseline
    file_path TEXT NOT NULL,
    size_bytes INTEGER,
    sha256 TEXT,
    md5 TEXT,
    created_at TIMESTAMP,
    modified_at TIMESTAMP,
    accessed_at TIMESTAMP,
    flagged BOOLEAN DEFAULT 0,
    flag_reason TEXT
);

CREATE TABLE audit_log (
    log_id INTEGER PRIMARY KEY AUTOINCREMENT,
    user_id INTEGER NOT NULL REFERENCES users(user_id),
    case_id INTEGER REFERENCES cases(case_id) ON DELETE SET NULL,
    action TEXT NOT NULL,
    details TEXT,
    logged_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_records_case_scan ON file_records(case_id, scan_id);
```

Design notes:
- A baseline is a `file_records` row set where `scan_id IS NULL`.
  "Accepting a new baseline" replaces this row set with the most recent
  scan's records - it does not delete that scan's own historized copy
  (already saved under its own `scan_id` by the normal Run Scan flow), so
  no data is lost when a baseline is replaced.
- `audit_log.case_id` uses `ON DELETE SET NULL` specifically so deleting a
  case doesn't erase the record that it was ever created or deleted -
  the `details` text retains the case name and folder path for the audit
  trail to remain meaningful after the case itself is gone.
- Timestamps are stored as ISO-8601 strings (`Instant.toString()`), which
  SQLite handles natively and which round-trip exactly via
  `Instant.parse()`.

## 5. Concurrency model

- File hashing: `ExecutorService` with a fixed thread pool sized to
  available CPU cores. Results are collected via
  `ExecutorCompletionService` (finish-order, not submission-order) into
  `ConcurrentHashMap`s, since the Swing layer may read from these while a
  scan is in flight.
- UI responsiveness: every DB call and every scan runs inside a
  `SwingWorker`. `doInBackground()` never touches Swing components;
  `done()` runs automatically on the EDT and is the only place UI state is
  updated after background work completes.
- Measured result: on an 8-core machine, a 60-file / ~600 MB folder hashed
  sequentially in ~511 ms versus ~90 ms threaded - roughly a 5.7x speedup.

## 6. Security model and its limits

Password hashing (PBKDF2, salted, high iteration count) protects against
someone reading a raw password out of the database. It does **not**:
- Encrypt the database file itself - `forensic_toolkit.db` is a normal
  SQLite file readable by any external tool with file-system access.
- Prevent tampering with the baseline by someone with direct DB access,
  bypassing the app's UI and its re-auth prompts entirely.

This mirrors a known real-world distinction between file integrity tools:
AIDE stores an unsigned baseline database (anyone with sufficient file
access can rewrite it as easily as the files it monitors), while Tripwire
cryptographically signs its baseline and policy files so tampering becomes
detectable rather than silent. This project takes the AIDE-like approach
for simplicity; cryptographically signing the baseline (or encrypting the
database file, e.g. via SQLCipher) would be the natural next step toward
real tamper-evidence, and is noted here as a deliberate scope boundary,
not an oversight.

What the login/audit-log system **does** provide, and is the actual design
goal: per-user case isolation on a shared machine, and an accountability
trail (who created a case, who accepted a baseline, who deleted a case,
and when) sufficient to trace back casual or opportunistic misuse in an
organizational setting.

## 7. Known limitations and future work

- No per-file "dismiss this anomaly" - a flagged file stays flagged on
  every scan until the underlying issue is actually resolved.
- No folder/file exclusion rules - the entire scanned tree is checked
  every time, with no way to whitelist a noisy subfolder.
- No audit log viewer UI yet - entries are recorded but not currently
  browsable from within the app.
- `atime` (accessed time) is filesystem/OS-dependent and not treated as
  forensically precise.
- The timestamp-anomaly threshold (5 years from batch median) is a fixed
  heuristic, not a statistical outlier model.
- No database connection pooling - each DAO call opens a fresh SQLite
  connection. Not a bottleneck at this project's scale, but worth noting
  as a scaling limit if usage grew dramatically.
EOF
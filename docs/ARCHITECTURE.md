# Architecture & Design Documentation

## 1. Purpose and scope

Forensic Toolkit monitors a folder for unauthorized or unexpected changes.
It works in two independent modes that run on every scan:

1. **Baseline comparison** - detects whether files changed, were added, or
   were removed relative to a previously saved snapshot, and explicitly
   reports files it could not verify.
2. **Anomaly detection** - flags suspicious properties of files regardless
   of whether they changed (disguised file types, duplicate content,
   suspicious timestamps).

These are deliberately separate systems. Baseline comparison answers "did
this change since I last checked?" Anomaly detection answers "is something
wrong with this file right now?" A file can be UNCHANGED and still be
flagged (e.g. a duplicate that has always existed), and accepting a new
baseline resets the former but has no effect on the latter.

A guiding principle: **never silently lose information.** A file the scan
could not read is reported as SKIPPED with a reason; it is never dropped
from the results and never mislabeled DELETED.

## 2. High-level flow

```
Login/Register (UserDAO)
        |
        v
Startup case chooser (per-user case list)
        |
        v
+----------------------------+
|         MainFrame          |
|  (tabs + top bar controls) |
+----------------------------+
   |        |         |        |
Case     Scan &     History   Help
Setup    Results
   |        |
   |        +--> ScanEngine (threaded hashing; records + skipped files)
   |        +--> AnomalyDetector (readable files only)
   |        +--> BaselineComparator (records + skipped -> DiffEntry list)
   |        +--> ScanHistoryDAO / FileRecordDAO (persist scan + outcomes)
   |        +--> ReportExporter (HTML export)
   |
   +--> CaseDAO (create/load, scoped to current user)

All destructive actions (accept new baseline, delete case) require
re-entering the current user's password (AuthPrompt) and are recorded
via AuditLogDAO.
```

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
  New Baseline," "Export Report." Summary line shows counts per status,
  flagged files, anomalies, and skipped files, with an "incomplete"
  warning when anything was skipped.
- `HistoryPanel` - lists all past scans for the active case; double-click
  opens a read-only detail view with each file's saved status. Scans that
  predate per-file outcomes fall back to a plain file list with a note.
- `CaseSwitcherDialog` - switch case, start new, or delete (password
  re-auth required for delete).
- `HelpPanel` - static in-app FAQ and usage guide.
- `ThemeManager` - applies FlatLaf light/dark theme and a portable default
  font (`Font.SANS_SERIF` rather than a Windows-only font name) across the
  whole app at runtime.
- `AuthPrompt` - reusable password re-confirmation dialog used before
  destructive actions.
- `ResultsTableModel` / `HistorySummaryTableModel` - `AbstractTableModel`
  implementations backing the two main tables. SKIPPED rows display
  "Could not verify" instead of size/hash.
- `StatusRowRenderer` - colors rows: red = modified or flagged, green =
  new, grey = deleted, amber = skipped, white = unchanged. SKIPPED takes
  priority over anomaly flags, which take priority over change status.

All long-running work (hashing, DB reads/writes) runs inside
`SwingWorker.doInBackground()`; only `done()` touches Swing components,
which is required because Swing is not thread-safe and all UI updates must
happen on the Event Dispatch Thread.

### 3.2 `engine/` - scanning and analysis
- `ScanEngine` - walks a folder (`Files.walk`), submits each file as a
  `HashWorker` task to a fixed-size `ExecutorService`
  (`Runtime.getRuntime().availableProcessors()` threads by default), and
  collects results into thread-safe maps as workers complete. Returns a
  `ScanResult` holding both successfully hashed records and a map of
  skipped paths to failure reasons.
- `HashWorker` - one unit of work: reads `BasicFileAttributes` and computes
  a file's SHA-256 hash; throws `FileAccessException` on unreadable files
  rather than crashing the scan.
- `BaselineComparator` - classifies every path present in the baseline,
  the current records, or the skipped set into MODIFIED, NEW, DELETED,
  UNCHANGED, or SKIPPED. Two overloads: one taking a plain records map
  (no skipped files), one taking a full `ScanResult`. A skipped path always
  wins: a baseline file that could not be read is SKIPPED, not DELETED.
- `AnomalyDetector` - three independent checks run on every scan, over
  successfully read files only:
  - Signature mismatch (`SignatureUtil`, magic-number header comparison
    against the file's extension)
  - Duplicate content (grouping by SHA-256)
  - Timestamp anomaly (modified-before-created, or more than 5 years from
    the batch's median modified time)

### 3.3 `dao/` - persistence (plain JDBC, no ORM)
- `DatabaseManager` - opens SQLite connections (foreign keys enabled per
  connection) and creates the schema on startup using
  `CREATE TABLE IF NOT EXISTS`, so upgrades are additive and never require
  deleting the database. `getConnection(String)` and
  `initSchema(Connection)` are package-private so tests can target a
  temporary database.
- `CaseDAO` - create/load/list cases, scoped per user via
  `created_by_user_id`; cascading delete via `deleteCase()`.
- `FileRecordDAO` - save/load baselines (`scan_id IS NULL`), save one
  scan's records tagged with a real `scan_id`, load an archived scan's
  records and flag reasons. `saveScanResult(..., diff)` writes the file
  records **and** the per-file outcomes in one transaction - if the
  outcome insert fails, the records are rolled back too.
- `ScanHistoryDAO` - log a scan's summary counts, list a case's full
  history (no artificial limit), and read/write per-file outcomes
  (`scan_entries`) via `ScanEntry`.
- `UserDAO` - register, login (verifies password against stored hash),
  `verifyPassword` (used by re-auth prompts), `usernameExists`.
- `AuditLogDAO` - append-only log of case creation, baseline acceptance,
  and case deletion, each tagged with the acting user.

Each DAO has a public no-argument constructor (real database) and a
package-private constructor taking a database URL (used by tests).

### 3.4 `model/` - plain data classes
`FileRecord`, `Case`, `User`, `ChangeType`
(MODIFIED, NEW, DELETED, SKIPPED, UNCHANGED), `DiffEntry` (path, change
type, baseline record, current record, optional skip reason), `Anomaly`,
`ScanResult` (records map + skipped map). Immutable where practical.

### 3.5 `exception/` - custom checked exceptions
- `FileAccessException` - unreadable file during hashing; caught in
  `ScanEngine` and surfaced as a skipped entry rather than aborting the
  scan.
- `HashMismatchException` - internal signal used by `BaselineComparator`
  to flag a MODIFIED file; caught internally, never propagates.
- `InvalidCaseException` - thrown by `CaseDAO.getCase()` for a
  nonexistent/corrupted case ID.

### 3.6 `report/` - HTML export
`ReportExporter` fills a self-contained HTML template (inlined CSS/JS, no
external dependencies) with a scan's diff and anomaly data, including a
Skipped summary card and "Could not verify: <reason>" detail for skipped
rows. All dynamic text is HTML-escaped. The generated page supports
client-side search, column sorting, and filtering ("Changed only" /
"Flagged only") entirely in the browser.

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
    files_flagged INTEGER          -- distinct flagged files, not anomaly count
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

CREATE TABLE scan_entries (
    scan_id INTEGER NOT NULL REFERENCES scan_history(scan_id) ON DELETE CASCADE,
    file_path TEXT NOT NULL,
    change_type TEXT NOT NULL CHECK (change_type IN
        ('MODIFIED', 'NEW', 'DELETED', 'UNCHANGED', 'SKIPPED')),
    skip_reason TEXT,
    size_bytes INTEGER,
    sha256 TEXT,
    PRIMARY KEY (scan_id, file_path),
    CHECK (change_type != 'SKIPPED' OR skip_reason IS NOT NULL)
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
  scan's records. That scan's own copy (saved under its `scan_id` by the
  normal Run Scan flow) is untouched, so no data is lost.
- `scan_entries` stores each scan's per-file outcome (what the comparison
  concluded *at the time*). This keeps history accurate after the baseline
  changes: statuses are never re-derived from today's baseline. For
  DELETED rows, size/hash come from the baseline record; for SKIPPED rows
  they are NULL, and a `CHECK` constraint guarantees every skipped row
  carries a reason.
- `scan_entries` is created with `IF NOT EXISTS`, so existing databases
  upgrade in place. Scans recorded before the table existed simply have no
  rows there, and the History detail view falls back to a plain file list.
- `ON DELETE CASCADE` on `scan_entries` means deleting a case (which
  deletes its scan history) cleans up its outcomes automatically.
- `audit_log.case_id` uses `ON DELETE SET NULL` so deleting a case doesn't
  erase the record that it was ever created or deleted - the `details`
  text retains the case name and folder path.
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

## 7. Testing

JUnit 5 (`junit-jupiter`), run with `mvn test` (also runs during
`mvn package`). Persistence tests use `@TempDir` with a throwaway SQLite
file via the package-private DAO constructors, so they never touch the
real `forensic_toolkit.db`.

| Test class | What it covers |
|---|---|
| `AppTest` | SHA-256 correctness (known vector, empty file, multi-buffer content, missing file) |
| `BaselineComparatorTest` | All five classifications; skipped baseline file is not DELETED; skipped file without baseline; empty scans |
| `AnomalyDetectorTest` | Duplicates, extension/signature mismatch (including valid and unknown), modified-before-created, 5-year threshold boundary, empty input |
| `ScanPersistenceTest` | Skipped entries and reasons persisted; scans stay separate; mixed-status scan survives a later baseline change; rollback when outcome insert fails; additive migration preserves legacy scans; cascade delete |
| `ReportExporterTest` | Skipped row rendering, HTML escaping, Skipped card |
| `ResultsTableModelTest` | Table model row/column behavior |
| `PasswordUtilTest` | Salt length, verify correct/wrong password, different salts give different hashes |

Not covered by automated tests: the Swing panels themselves (verified
manually) and multithreaded timing.

## 8. Known limitations and future work

- **Accepting a baseline after a scan with skipped files drops those files
  from the new baseline**, because only successfully read files are saved.
  Planned fix: carry forward the old baseline entries for skipped paths,
  or require a clean (no-skip) scan before accepting.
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
- The History summary table shows per-status counts but not a skipped
  count; skipped files are visible in each scan's detail view.
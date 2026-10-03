# User Guide - Forensic Toolkit

This guide walks through using the app day-to-day. No programming
knowledge needed - if you can run a Java program and click buttons, you're
set.

## 1. Running the app

From the project folder, in a terminal:

```bash
mvn clean package
java -cp target/classes com.forensics.tool.App
```

A window titled "Forensic Toolkit" will open.

## 2. Signing in

The first screen you'll see is **Sign In**.

- **First time using the app?** Enter a username and password of your
  choice and click **Create Account**.
- **Already have an account?** Enter your username and password and click
  **Log In**.

Your account is local to the computer you're using - it is not shared
across different machines. If a teammate runs this app on their own
laptop, they'll create their own separate account there.

Every account's cases and history are completely private - even if two
people use the app on the *same* computer with different accounts, neither
can see the other's work.

## 3. Setting up a case (tracking a folder for the first time)

1. Go to the **Case Setup** tab.
2. Click **Browse...** and pick the folder you want to monitor.
3. Give it a **case name** (a short label like "Client Reports Folder").
   Optionally enter an investigator name.
4. Click **Create / Load Case**.

This scans every file in the folder right now and saves it as the
**baseline** - the "known good" snapshot everything is compared against
later.

> If you select a folder you've already set up before (under the same
> account), the app loads your existing case instead of creating a
> duplicate.

## 4. Running a scan (checking for changes)

1. Go to the **Scan & Results** tab.
2. Click **Run Scan**.

Every file in the folder is checked again, and the app shows you a table
with one row per file:

| Color  | Meaning |
|--------|---------|
| Red    | Modified since the baseline, **or** flagged as suspicious (see below) |
| Green  | New file - wasn't there when the baseline was created |
| Grey   | Deleted - was there before, missing now |
| White  | Unchanged, nothing unusual |

The bottom of the screen shows a quick summary count of each category.

## 5. Understanding the "Flagged" column

Separately from whether a file *changed*, every scan also checks each file
for a few suspicious patterns:

- **Signature mismatch** - the file's real content doesn't match its name.
  For example, a file called `photo.jpg` that is actually a program file
  in disguise.
- **Duplicate content** - two or more files are byte-for-byte identical.
- **Timestamp anomaly** - a file's "last modified" date looks wrong (for
  example, it's older than when the file was created, or very different
  from every other file in the folder).

**Important:** these checks run fresh every single scan, regardless of the
baseline. A flagged file will keep showing up as flagged on every future
scan until the actual problem is fixed (renamed correctly, duplicate
removed, etc.) - accepting a new baseline does **not** clear these flags.

## 6. Accepting changes as the new baseline

If you've reviewed a scan's changes and they're expected (for example, you
intentionally edited some files), you can make this scan the new reference
point:

1. Click **Accept as New Baseline**.
2. Confirm the dialog.
3. **Re-enter your password** when prompted - this is a safety check so
   nobody can casually click this on an unlocked, unattended session.

Nothing is lost when you do this - the old baseline is still viewable as a
regular entry in the History tab, it's just no longer the thing future
scans compare against.

## 7. Exporting a report

Click **Export Report** after running a scan to save a standalone HTML
file. Open it in any web browser - it has its own search box, sortable
columns, and "Changed only" / "Flagged only" filter buttons, so you can
share it with someone who doesn't have the app installed at all.

## 8. Viewing scan history

The **History** tab lists every scan ever run for the current case,
newest first, with summary counts. **Double-click any row** to open a
detail window showing that scan's complete file list.

## 9. Switching or deleting cases

Click **Switch / New Case** (top-right corner, visible from any tab) to:

- Switch to a different case you've already set up
- Start tracking a brand-new folder
- **Delete** a case you no longer need - this removes it and all of its
  history permanently, so it asks you to confirm and re-enter your
  password first.

## 10. Dark mode

Click the **Dark Mode / Light Mode** button (top-right) to switch the
whole app's appearance instantly.

## 11. Need more help?

Check the **Help** tab inside the app itself - it has a full FAQ covering
things like "why does this file keep getting flagged" and "is my data safe
if I close the app."

## Quick troubleshooting

| Problem | Likely cause |
|---|---|
| "Invalid username or password" | Double check caps lock; usernames are case-sensitive |
| Scan says a folder "no longer exists" | The folder was moved, renamed, or deleted since the case was created |
| A file is still flagged after accepting a baseline | Expected - see section 5. The underlying issue needs to be fixed, not just acknowledged |
| Can't see a teammate's case | Expected and intentional - cases are private per account |
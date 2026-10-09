package com.forensics.tool.ui;

import java.awt.BorderLayout;

import javax.swing.JEditorPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;

public class HelpPanel extends JPanel {

    public HelpPanel() {
        setLayout(new BorderLayout());

        JEditorPane editorPane = new JEditorPane();
        editorPane.setContentType("text/html");
        editorPane.setEditable(false);
        editorPane.putClientProperty(JEditorPane.HONOR_DISPLAY_PROPERTIES, Boolean.TRUE);
        editorPane.setFont(editorPane.getFont().deriveFont(15f));
        editorPane.setText(HELP_HTML);
        editorPane.setCaretPosition(0);

        add(new JScrollPane(editorPane), BorderLayout.CENTER);
    }

    private static final String HELP_HTML = """
            <html>
            <body style="padding: 12px;">

            <h2>What is Forensic Toolkit?</h2>
            <p>It creates a cryptographic <b>baseline</b> of a folder (a SHA-256 hash of every
            file), then lets you <b>rescan</b> the same folder later to detect tampering,
            deletions, or new files. It also flags forensic red flags on every scan,
            independent of the baseline comparison. Every user has their own private
            accounts, cases, and history.</p>

            <h2>Accounts</h2>
            <p>The app opens with a <b>Sign In</b> screen. Create an account with a
            username and password, or log in if you already have one. Passwords are
            never stored in plain text - they're salted and hashed before being saved.</p>
            <p><b>Each user's cases are private.</b> If two people point the tool at the
            same folder under different accounts, they get two separate cases with
            separate baselines - one user's scan history never affects another's, even
            on a shared computer.</p>

            <h2>How it works</h2>
            <ol>
                <li><b>Create / Load Case</b> (Case Setup tab) - pick a folder and name it.
                    The first time, every file is hashed and saved as the baseline.</li>
                <li><b>Run Scan</b> (Scan &amp; Results tab) - re-hashes the folder now and
                    compares it against the saved baseline.</li>
                <li>Each file is classified as MODIFIED, NEW, DELETED, UNCHANGED, or
                    SKIPPED.</li>
                <li>Every scan is saved to the <b>History</b> tab permanently, including
                    the status of every file at that moment, even after closing and
                    reopening the app.</li>
                <li><b>Accept as New Baseline</b> - if the current changes are expected and
                    you want future scans to compare against this new state instead of the
                    old one, accept it as the baseline. Requires re-entering your password.
                    The old baseline isn't lost - it's still viewable as a past scan in
                    History.</li>
                <li><b>Export Report</b> saves the current scan as a standalone HTML file
                    you can open in any browser, with built-in search, filter, and sorting.</li>
            </ol>

            <h2>Switching and deleting cases</h2>
            <p>Use <b>Switch / New Case</b> (top-right, visible from any tab) to jump
            between your existing cases or start tracking a new folder. You can also
            permanently <b>delete</b> a case you no longer need from that same dialog -
            this removes its baseline and all scan history and cannot be undone, so it
            asks for your password before proceeding.</p>

            <h2>What do the colors mean?</h2>
            <table border="0" cellpadding="4">
                <tr><td style="background:#ffcdd2;">&nbsp;&nbsp;&nbsp;&nbsp;</td>
                    <td>Red - modified, or flagged by an anomaly check</td></tr>
                <tr><td style="background:#c8e6c9;">&nbsp;&nbsp;&nbsp;&nbsp;</td>
                    <td>Green - new file, not in the baseline</td></tr>
                <tr><td style="background:#e0e0e0;">&nbsp;&nbsp;&nbsp;&nbsp;</td>
                    <td>Grey - deleted since the baseline</td></tr>
                <tr><td style="background:#fff3cd;">&nbsp;&nbsp;&nbsp;&nbsp;</td>
                    <td>Amber - skipped: the file could not be read, so it could not be verified</td></tr>
                <tr><td style="background:#ffffff; border: 1px solid #ccc;">&nbsp;&nbsp;&nbsp;&nbsp;</td>
                    <td>White - unchanged, no issues</td></tr>
            </table>

            <h2>Skipped files</h2>
            <p>If a file can't be read during a scan (locked by another program,
            permission denied, or removed mid-scan), it is shown as <b>SKIPPED</b> with
            the reason, rather than being hidden or wrongly reported as deleted. A
            skipped file means "couldn't verify", not "gone". When anything is skipped,
            the summary warns that the scan results are incomplete - fix the cause and
            scan again.</p>

            <h2>What are "anomalies"?</h2>
            <p>Unlike MODIFIED/NEW/DELETED, anomaly checks don't compare against the
            baseline - they check each file's own properties every single scan,
            regardless of whether anything changed. A flagged file will keep being
            flagged on every future scan until the underlying issue is actually fixed
            (e.g. the file is renamed correctly, or the duplicate is removed) -
            accepting a new baseline does not clear these flags. Skipped files can't be
            read, so they aren't checked.</p>
            <ul>
                <li><b>Signature mismatch</b> - the file's real content doesn't match its
                    extension, e.g. <code>photo.jpg</code> that's actually an executable.</li>
                <li><b>Duplicate content</b> - two or more files share the same SHA-256 hash.</li>
                <li><b>Timestamp anomaly</b> - modified time earlier than created time, or far
                    from the rest of the batch - a sign of possible metadata tampering.</li>
            </ul>
            <p>The summary shows <b>Flagged files</b> (each file counted once) and
            <b>Anomalies</b> (every individual problem found). One file can trigger more
            than one anomaly, so the second number can be larger.</p>

            <h2>Appearance</h2>
            <p>Use the <b>Dark Mode / Light Mode</b> toggle (top-right) to switch themes
            instantly across the whole app, including open dialogs.</p>

            <h2>Frequently asked questions</h2>

            <p><b>Q: Does closing the app lose my data?</b><br>
            No. Every user, case, baseline, and scan is saved immediately to a local
            SQLite file (<code>forensic_toolkit.db</code>). Reopening the app, logging in,
            and loading the same case picks up right where you left off.</p>

            <p><b>Q: I rescanned right after accepting a baseline and I still see the
            same anomaly flags - is that a bug?</b><br>
            No - see "What are anomalies?" above. Anomaly flags are a per-file property
            check, not a change-since-baseline check, so they persist until the file
            itself is actually fixed.</p>

            <p><b>Q: Does rescanning update the baseline automatically?</b><br>
            No - rescans always compare against the last <i>accepted</i> baseline. You
            choose when to accept a new one via "Accept as New Baseline."</p>

            <p><b>Q: What happens if I accept a baseline while some files are
            skipped?</b><br>
            Skipped files could not be read, so they are not saved into the new
            baseline. Resolve the skipped files and run a clean scan before accepting.</p>

            <p><b>Q: Can someone else see my cases if they use this app on my computer?</b><br>
            Not unless they know your password - cases are tied to your account and
            only show up in your case list. Note this protects against casual access
            through the app's own UI; it isn't a substitute for full-disk encryption or
            OS-level user accounts if you need protection against someone with direct
            file-system access to the database file.</p>

            <p><b>Q: Why does deleting a case or accepting a baseline ask for my
            password again?</b><br>
            Both are hard to undo. Re-confirming your password is a safeguard against
            someone using an already-unlocked session to make a destructive or
            trust-altering change without you noticing.</p>

            <p><b>Q: Why do some files show as SKIPPED?</b><br>
            The app couldn't read them - they were locked, permission was denied, or
            they were deleted mid-scan. They never crash the scan, and they are always
            shown so nothing is hidden from you.</p>

            <p><b>Q: Why does an old scan in History show "-" for status?</b><br>
            Scans recorded by an earlier version of the app only saved the file list,
            not each file's status. Newer scans keep the full per-file status.</p>

            <p><b>Q: What hashing algorithm is used?</b><br>
            SHA-256, via Java's built-in <code>MessageDigest</code> - no external library.
            Passwords use a different algorithm (PBKDF2 with a random salt per user),
            which is intentional - it's designed to be slow, on purpose, to resist
            password-guessing attacks, which would be the wrong property for file hashing.</p>

            <p><b>Q: Is "accessed time" reliable?</b><br>
            Not fully - it behaves differently across OSes and filesystems, so it's
            recorded but shouldn't be treated as forensically precise.</p>

            </body>
            </html>
            """;
}
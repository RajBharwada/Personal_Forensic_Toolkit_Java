package com.forensics.tool.report;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.forensics.tool.model.Anomaly;
import com.forensics.tool.model.Case;
import com.forensics.tool.model.ChangeType;
import com.forensics.tool.model.DiffEntry;
import com.forensics.tool.model.FileRecord;

/**
 * Generates a static, self-contained HTML forensic report from one scan's
 * diff results and anomalies. No external dependencies - CSS and JS are
 * inlined so the file works standalone in any browser.
 */
public class ReportExporter {

    public void export(Case forCase, List<DiffEntry> diff, List<Anomaly> anomalies, Path outputFile)
            throws IOException {

        Map<String, String> flagReasons = new HashMap<>();
        for (Anomaly a : anomalies) {
            flagReasons.merge(a.getFilePath(), a.getReason(), (oldR, newR) -> oldR + "; " + newR);
        }

        long modified = diff.stream().filter(d -> d.getChangeType() == ChangeType.MODIFIED).count();
        long added = diff.stream().filter(d -> d.getChangeType() == ChangeType.NEW).count();
        long deleted = diff.stream().filter(d -> d.getChangeType() == ChangeType.DELETED).count();
        long unchanged = diff.stream().filter(d -> d.getChangeType() == ChangeType.UNCHANGED).count();

        long skipped = diff.stream().filter(d -> d.getChangeType() == ChangeType.SKIPPED).count();

        String generatedAt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")
                .format(Instant.now().atZone(java.time.ZoneId.systemDefault()));

        StringBuilder rows = new StringBuilder();
        for (DiffEntry d : diff) {
            FileRecord rec = d.getCurrentRecord() != null ? d.getCurrentRecord() : d.getBaselineRecord();
            String flag = flagReasons.get(d.getFilePath());
            boolean isFlagged = flag != null;
            boolean isSkipped = d.getChangeType() == ChangeType.SKIPPED;
            String detail = isSkipped ? "Could not verify: " + d.getSkipReason() : flag;

            rows.append("<tr class=\"")
                    .append(d.getChangeType().name().toLowerCase())
                    .append(isFlagged ? " flagged" : "")
                    .append("\" data-flagged=\"").append(isFlagged).append("\">")
                    .append("<td>").append(escape(d.getFilePath())).append("</td>")
                    .append("<td>").append(d.getChangeType()).append("</td>")
                    .append("<td>").append(isSkipped ? "Could not verify" : rec.getSizeBytes() + " bytes").append("</td>")
                    .append("<td class=\"hash\">").append(isSkipped ? "Could not verify" : rec.getSha256()).append("</td>")
                    .append("<td>").append(detail != null ? escape(detail) : "").append("</td>")
                    .append("</tr>\n");
        }

        String html = TEMPLATE
                .replace("{{CASE_NAME}}", escape(forCase.getCaseName()))
                .replace("{{FOLDER_PATH}}", escape(forCase.getFolderPath()))
                .replace("{{INVESTIGATOR}}", escape(forCase.getInvestigator() == null ? "-" : forCase.getInvestigator()))
                .replace("{{GENERATED_AT}}", generatedAt)
                .replace("{{TOTAL}}", String.valueOf(diff.size()))
                .replace("{{MODIFIED}}", String.valueOf(modified))
                .replace("{{NEW}}", String.valueOf(added))
                .replace("{{DELETED}}", String.valueOf(deleted))
                .replace("{{UNCHANGED}}", String.valueOf(unchanged))
                .replace("{{SKIPPED}}", String.valueOf(skipped))
                .replace("{{ANOMALY_COUNT}}", String.valueOf(anomalies.size()))
                .replace("{{ROWS}}", rows.toString());

        Files.writeString(outputFile, html, StandardCharsets.UTF_8);
    }

    private String escape(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }

    private static final String TEMPLATE = """
            <!DOCTYPE html>
            <html lang="en">
            <head>
            <meta charset="UTF-8">
            <title>Forensic Report - {{CASE_NAME}}</title>
            <style>
                body { font-family: 'Segoe UI', Arial, sans-serif; margin: 2rem; background: #f5f5f5; color: #222; }
                h1 { margin-bottom: 0.2rem; }
                .meta { color: #555; margin-bottom: 1.5rem; }
                .summary { display: flex; gap: 1rem; margin-bottom: 1.5rem; flex-wrap: wrap; }
                .card { background: white; border-radius: 8px; padding: 0.8rem 1.2rem; box-shadow: 0 1px 3px rgba(0,0,0,0.15); }
                .card .num { font-size: 1.6rem; font-weight: bold; display: block; }
                table { width: 100%; border-collapse: collapse; background: white; box-shadow: 0 1px 3px rgba(0,0,0,0.15); }
                th, td { text-align: left; padding: 0.5rem 0.8rem; border-bottom: 1px solid #eee; font-size: 0.9rem; }
                th { background: #333; color: white; position: sticky; top: 0; cursor: pointer; user-select: none; }
                th:hover { background: #444; }
                .hash { font-family: monospace; font-size: 0.8rem; color: #666; }
                tr.modified, tr.flagged { background: #ffe0e0; }
                tr.new { background: #e0f5e0; }
                tr.skipped { background: #fff3cd; }
                tr.deleted { background: #e8e8e8; }
                tr.unchanged { background: white; }
                .controls { margin-bottom: 1rem; }
                .controls button { padding: 0.4rem 0.9rem; margin-right: 0.5rem; border: 1px solid #ccc;
                                    border-radius: 4px; background: white; cursor: pointer; }
                .controls button.active { background: #333; color: white; }
                input#search { padding: 0.4rem; width: 250px; margin-right: 0.5rem; }
            </style>
            </head>
            <body>
                <h1>Forensic Scan Report</h1>
                <div class="meta">
                    Case: <strong>{{CASE_NAME}}</strong> &middot;
                    Folder: <strong>{{FOLDER_PATH}}</strong> &middot;
                    Investigator: <strong>{{INVESTIGATOR}}</strong> &middot;
                    Generated: {{GENERATED_AT}}
                </div>

                <div class="summary">
                    <div class="card"><span class="num">{{TOTAL}}</span>Total files</div>
                    <div class="card"><span class="num">{{MODIFIED}}</span>Modified</div>
                    <div class="card"><span class="num">{{NEW}}</span>New</div>
                    <div class="card"><span class="num">{{DELETED}}</span>Deleted</div>
                    <div class="card"><span class="num">{{UNCHANGED}}</span>Unchanged</div>
                    <div class="card"><span class="num">{{SKIPPED}}</span>Skipped (could not verify)</div>
                    <div class="card"><span class="num">{{ANOMALY_COUNT}}</span>Anomalies flagged</div>
                </div>

                <div class="controls">
                    <button onclick="filterRows('all', this)" class="active">All</button>
                    <button onclick="filterRows('changed', this)">Changed only</button>
                    <button onclick="filterRows('flagged', this)">Flagged only</button>
                    <input id="search" type="text" placeholder="Search by file path..." onkeyup="searchRows()">
                </div>

                <table id="resultsTable">
                    <thead>
                        <tr>
                            <th onclick="sortByColumn(0)">File</th>
                            <th onclick="sortByColumn(1)">Status</th>
                            <th onclick="sortByColumn(2)">Size</th>
                            <th onclick="sortByColumn(3)">SHA-256</th>
                            <th onclick="sortByColumn(4)">Flag Reason</th>
                        </tr>
                    </thead>
                    <tbody>
            {{ROWS}}
                    </tbody>
                </table>

            <script>
                function filterRows(mode, btn) {
                    document.querySelectorAll('.controls button').forEach(b => b.classList.remove('active'));
                    btn.classList.add('active');
                    document.querySelectorAll('#resultsTable tbody tr').forEach(row => {
                        const isUnchanged = row.classList.contains('unchanged') && !row.classList.contains('flagged');
                        const isFlagged = row.dataset.flagged === 'true';
                        let show = true;
                        if (mode === 'changed') show = !isUnchanged;
                        if (mode === 'flagged') show = isFlagged;
                        row.style.display = show ? '' : 'none';
                    });
                }

                function searchRows() {
                    const term = document.getElementById('search').value.toLowerCase();
                    document.querySelectorAll('#resultsTable tbody tr').forEach(row => {
                        const path = row.cells[0].textContent.toLowerCase();
                        row.style.display = path.includes(term) ? '' : 'none';
                    });
                }

                let sortDirections = {};
                function sortByColumn(colIndex) {
                    const table = document.getElementById('resultsTable');
                    const tbody = table.querySelector('tbody');
                    const rows = Array.from(tbody.querySelectorAll('tr'));
                    const dir = sortDirections[colIndex] = !sortDirections[colIndex];

                    rows.sort((a, b) => {
                        const aText = a.cells[colIndex].textContent.trim();
                        const bText = b.cells[colIndex].textContent.trim();
                        return dir ? aText.localeCompare(bText) : bText.localeCompare(aText);
                    });
                    rows.forEach(row => tbody.appendChild(row));
                }
            </script>
            </body>
            </html>
            """;
}
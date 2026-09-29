package com.forensics.tool;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.forensics.tool.dao.CaseDAO;
import com.forensics.tool.dao.DatabaseManager;
import com.forensics.tool.dao.FileRecordDAO;
import com.forensics.tool.dao.ScanHistoryDAO;
import com.forensics.tool.engine.AnomalyDetector;
import com.forensics.tool.engine.BaselineComparator;
import com.forensics.tool.engine.ScanEngine;
import com.forensics.tool.model.Anomaly;
import com.forensics.tool.model.Case;
import com.forensics.tool.model.ChangeType;
import com.forensics.tool.model.DiffEntry;
import com.forensics.tool.model.FileRecord;
import com.forensics.tool.model.ScanResult;

public class App {

    public static void main(String[] args) throws Exception {
        if (args.length < 1) {
            System.out.println("Usage: java com.forensics.tool.App <folder-to-scan>");
            return;
        }

        Path root = Paths.get(args[0]);
        if (!Files.isDirectory(root)) {
            System.out.println("Not a valid directory: " + root);
            return;
        }

        DatabaseManager.initSchema();
        CaseDAO caseDAO = new CaseDAO();
        FileRecordDAO recordDAO = new FileRecordDAO();
        ScanHistoryDAO historyDAO = new ScanHistoryDAO();

        Case existing = findCaseForFolder(caseDAO, root.toString());

        ScanResult result = new ScanEngine().scan(root, null);
        System.out.println("Scanned " + result.getRecords().size() + " files"
                + " (skipped " + result.getSkipped().size() + ")");

        List<Anomaly> anomalies = new AnomalyDetector().detectAll(result.getRecords().values());
        Map<String, String> flagReasons = new HashMap<>();
        for (Anomaly a : anomalies) {
            // A file can have multiple anomalies; keep them all in one readable string
            flagReasons.merge(a.getFilePath(), a.getReason(), (existingReason, newReason) -> existingReason + "; " + newReason);
        }
        System.out.println("Anomalies found: " + anomalies.size());
        anomalies.forEach(System.out::println);

        if (existing == null) {
            int caseId = caseDAO.createCase("Case for " + root.getFileName(), root.toString(), "Raj");
            recordDAO.saveBaseline(caseId, result.getRecords().values());
            System.out.println("No prior baseline found - created case " + caseId + " and saved this scan as the baseline.");
            System.out.println("Run again after changing files to see a diff.");
            return;
        }

        System.out.println("Found existing case " + existing.getCaseId() + " - comparing against its baseline.");

        Map<String, FileRecord> baseline = recordDAO.getBaseline(existing.getCaseId());
        List<DiffEntry> diff = new BaselineComparator().compare(baseline, result.getRecords());

        long modified = diff.stream().filter(d -> d.getChangeType() == ChangeType.MODIFIED).count();
        long added = diff.stream().filter(d -> d.getChangeType() == ChangeType.NEW).count();
        long deleted = diff.stream().filter(d -> d.getChangeType() == ChangeType.DELETED).count();
        long unchanged = diff.stream().filter(d -> d.getChangeType() == ChangeType.UNCHANGED).count();

        System.out.println("MODIFIED: " + modified + ", NEW: " + added
                + ", DELETED: " + deleted + ", UNCHANGED: " + unchanged);

        System.out.println("Changes:");
        diff.stream()
                .filter(d -> d.getChangeType() != ChangeType.UNCHANGED)
                .forEach(System.out::println);

        int scanId = historyDAO.logScan(existing.getCaseId(), result.getRecords().size(),
                (int) modified, (int) added, (int) deleted, anomalies.size());
        recordDAO.saveScanResult(existing.getCaseId(), scanId, result.getRecords().values(), flagReasons);
        System.out.println("Scan #" + scanId + " logged to history.");

        System.out.println("Full history for this case:");
        historyDAO.getHistory(existing.getCaseId()).forEach(System.out::println);
    }

    private static Case findCaseForFolder(CaseDAO caseDAO, String folderPath) throws Exception {
        return caseDAO.listCases().stream()
                .filter(c -> c.getFolderPath().equals(folderPath))
                .findFirst()
                .orElse(null);
    }
}
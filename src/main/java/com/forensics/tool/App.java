package com.forensics.tool;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Map;

import com.forensics.tool.dao.CaseDAO;
import com.forensics.tool.dao.DatabaseManager;
import com.forensics.tool.dao.FileRecordDAO;
import com.forensics.tool.engine.BaselineComparator;
import com.forensics.tool.engine.ScanEngine;
import com.forensics.tool.model.Case;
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

        Case existing = findCaseForFolder(caseDAO, root.toString());

        ScanResult result = new ScanEngine().scan(root, null);
        System.out.println("Scanned " + result.getRecords().size() + " files"
                + " (skipped " + result.getSkipped().size() + ")");

        if (existing == null) {
            int caseId = caseDAO.createCase("Case for " + root.getFileName(), root.toString(), "Raj");
            recordDAO.saveBaseline(caseId, result.getRecords().values());
            System.out.println("No prior baseline found - created case " + caseId + " and saved this scan as the baseline.");
            System.out.println("Run again after changing files to see a diff.");
            return;
        }

        System.out.println("Found existing case " + existing.getCaseId() + " for this folder - comparing against its baseline.");

        Map<String, FileRecord> baseline = recordDAO.getBaseline(existing.getCaseId());
        List<DiffEntry> diff = new BaselineComparator().compare(baseline, result.getRecords());

        long modified = diff.stream().filter(d -> d.getChangeType().name().equals("MODIFIED")).count();
        long added = diff.stream().filter(d -> d.getChangeType().name().equals("NEW")).count();
        long deleted = diff.stream().filter(d -> d.getChangeType().name().equals("DELETED")).count();
        long unchanged = diff.stream().filter(d -> d.getChangeType().name().equals("UNCHANGED")).count();

        System.out.println("MODIFIED: " + modified + ", NEW: " + added
                + ", DELETED: " + deleted + ", UNCHANGED: " + unchanged);

        System.out.println("Changes:");
        diff.stream()
                .filter(d -> !d.getChangeType().name().equals("UNCHANGED"))
                .forEach(System.out::println);
    }

    private static Case findCaseForFolder(CaseDAO caseDAO, String folderPath) throws Exception {
        return caseDAO.listCases().stream()
                .filter(c -> c.getFolderPath().equals(folderPath))
                .findFirst()
                .orElse(null);
    }
}
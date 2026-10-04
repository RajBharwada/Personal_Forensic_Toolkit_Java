package com.forensics.tool.report;

import com.forensics.tool.model.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class ReportExporterTest {
    @TempDir
    Path tempDir;

    @Test
    void exportsSkippedFileWithoutCurrentOrBaselineRecord() throws Exception {
        Path report = tempDir.resolve("report.html");
        new ReportExporter().export(new Case(1, "Test", "/test", "Tester", "", 1),
                List.of(new DiffEntry("unreadable", ChangeType.SKIPPED, null, null,
                        "Access denied <file>")), List.of(), report);
        String html = Files.readString(report);
        assertTrue(html.contains("<td>SKIPPED</td>"));
        assertTrue(html.contains("Could not verify: Access denied &lt;file&gt;"));
        assertTrue(html.contains("<span class=\"num\">1</span>Skipped (could not verify)"));
        assertTrue(html.contains("<span class=\"num\">0</span>Deleted"));
    }
}

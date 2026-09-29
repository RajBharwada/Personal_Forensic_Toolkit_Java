package com.forensics.tool.model;

/**
 * An investigation case: a named folder whose baseline and scans are tracked.
 */
public class Case {

    private final int caseId;
    private final String caseName;
    private final String folderPath;
    private final String investigator;
    private final String createdAt;

    public Case(int caseId, String caseName, String folderPath,
                String investigator, String createdAt) {
        this.caseId = caseId;
        this.caseName = caseName;
        this.folderPath = folderPath;
        this.investigator = investigator;
        this.createdAt = createdAt;
    }

    public int getCaseId() { return caseId; }
    public String getCaseName() { return caseName; }
    public String getFolderPath() { return folderPath; }
    public String getInvestigator() { return investigator; }
    public String getCreatedAt() { return createdAt; }

    @Override
    public String toString() {
        return "Case{id=" + caseId + ", name='" + caseName + "', folder='" + folderPath + "'}";
    }
}
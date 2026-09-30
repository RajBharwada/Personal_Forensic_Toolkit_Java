package com.forensics.tool.model;

public class Case {

    private final int caseId;
    private final String caseName;
    private final String folderPath;
    private final String investigator;
    private final String createdAt;
    private final Integer createdByUserId;

    public Case(int caseId, String caseName, String folderPath,
                String investigator, String createdAt, Integer createdByUserId) {
        this.caseId = caseId;
        this.caseName = caseName;
        this.folderPath = folderPath;
        this.investigator = investigator;
        this.createdAt = createdAt;
        this.createdByUserId = createdByUserId;
    }

    public int getCaseId() { return caseId; }
    public String getCaseName() { return caseName; }
    public String getFolderPath() { return folderPath; }
    public String getInvestigator() { return investigator; }
    public String getCreatedAt() { return createdAt; }
    public Integer getCreatedByUserId() { return createdByUserId; }

    @Override
    public String toString() {
        return "Case{id=" + caseId + ", name='" + caseName + "', folder='" + folderPath + "'}";
    }
}
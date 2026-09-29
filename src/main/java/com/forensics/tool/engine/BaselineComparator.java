package com.forensics.tool.engine;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.forensics.tool.exception.HashMismatchException;
import com.forensics.tool.model.ChangeType;
import com.forensics.tool.model.DiffEntry;
import com.forensics.tool.model.FileRecord;

/**
 * Classifies every path from a baseline and a current scan into
 * MODIFIED / NEW / DELETED / UNCHANGED.
 */
public class BaselineComparator {

    public List<DiffEntry> compare(Map<String, FileRecord> baseline,
                                    Map<String, FileRecord> current) {

        List<DiffEntry> diff = new ArrayList<>();

        Set<String> allPaths = new HashSet<>();
        allPaths.addAll(baseline.keySet());
        allPaths.addAll(current.keySet());

        for (String path : allPaths) {
            FileRecord baseRec = baseline.get(path);
            FileRecord curRec = current.get(path);

            if (baseRec == null) {
                diff.add(new DiffEntry(path, ChangeType.NEW, null, curRec));
            } else if (curRec == null) {
                diff.add(new DiffEntry(path, ChangeType.DELETED, baseRec, null));
            } else {
                diff.add(classifyExisting(path, baseRec, curRec));
            }
        }

        return diff;
    }

    private DiffEntry classifyExisting(String path, FileRecord baseRec, FileRecord curRec) {
        try {
            checkHash(path, baseRec, curRec);
            return new DiffEntry(path, ChangeType.UNCHANGED, baseRec, curRec);
        } catch (HashMismatchException e) {
            return new DiffEntry(path, ChangeType.MODIFIED, baseRec, curRec);
        }
    }

    private void checkHash(String path, FileRecord baseRec, FileRecord curRec)
            throws HashMismatchException {
        if (!baseRec.getSha256().equals(curRec.getSha256())) {
            throw new HashMismatchException(path, baseRec.getSha256(), curRec.getSha256());
        }
    }
}
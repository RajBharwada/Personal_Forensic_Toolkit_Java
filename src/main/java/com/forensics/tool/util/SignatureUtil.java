package com.forensics.tool.util;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

/**
 * Detects a file's real type from its first few bytes ("magic numbers"),
 * independent of its extension. Covers common formats; unknown headers
 * are simply not flagged, since we'd rather miss an exotic format than
 * false-positive on it.
 */
public class SignatureUtil {

    // hex signature -> real file type
    private static final Map<String, String> SIGNATURES = new HashMap<>();
    static {
        SIGNATURES.put("89504e47", "png");
        SIGNATURES.put("ffd8ffe0", "jpg");
        SIGNATURES.put("ffd8ffe1", "jpg");
        SIGNATURES.put("47494638", "gif");
        SIGNATURES.put("25504446", "pdf");
        SIGNATURES.put("504b0304", "zip"); // also docx/xlsx/pptx/jar, all zip-based
        SIGNATURES.put("4d5a9000", "exe");
        SIGNATURES.put("7f454c46", "elf"); // Linux executable
    }

    // real type -> extensions considered valid for it
    private static final Map<String, String[]> VALID_EXTENSIONS = new HashMap<>();
    static {
        VALID_EXTENSIONS.put("png", new String[]{"png"});
        VALID_EXTENSIONS.put("jpg", new String[]{"jpg", "jpeg"});
        VALID_EXTENSIONS.put("gif", new String[]{"gif"});
        VALID_EXTENSIONS.put("pdf", new String[]{"pdf"});
        VALID_EXTENSIONS.put("zip", new String[]{"zip", "docx", "xlsx", "pptx", "jar"});
        VALID_EXTENSIONS.put("exe", new String[]{"exe", "dll"});
        VALID_EXTENSIONS.put("elf", new String[]{"", "so", "bin"});
    }

    /**
     * @return the detected real type (e.g. "png", "exe"), or null if the header
     *         doesn't match any known signature
     */
    public static String detectRealType(Path path) throws IOException {
        byte[] header = new byte[4];
        try (InputStream in = Files.newInputStream(path)) {
            int read = in.read(header);
            if (read < 4) {
                return null; // file too small to have a 4-byte signature
            }
        }

        StringBuilder hex = new StringBuilder();
        for (byte b : header) {
            hex.append(String.format("%02x", b));
        }
        return SIGNATURES.get(hex.toString());
    }

    /**
     * @return true if the file's extension is consistent with its detected real type,
     *         or if the real type is unknown (nothing to compare against)
     */
    public static boolean isExtensionValid(Path path, String realType) {
        if (realType == null) {
            return true;
        }
        String fileName = path.getFileName().toString().toLowerCase();
        String ext = fileName.contains(".") ? fileName.substring(fileName.lastIndexOf('.') + 1) : "";

        String[] validExts = VALID_EXTENSIONS.get(realType);
        if (validExts == null) {
            return true;
        }
        for (String valid : validExts) {
            if (valid.equals(ext)) {
                return true;
            }
        }
        return false;
    }
}
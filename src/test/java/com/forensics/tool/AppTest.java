package com.forensics.tool;

import com.forensics.tool.util.HashUtil;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class AppTest {
    @TempDir
    Path tempDir;

    @Test
    void hashesKnownContent() throws Exception {
        Path file = Files.writeString(tempDir.resolve("sample.txt"), "abc");
        assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
                HashUtil.sha256(file));
    }

    @Test
    void hashesEmptyFile() throws Exception {
        Path file = Files.createFile(tempDir.resolve("empty.txt"));
        assertEquals("e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855",
                HashUtil.sha256(file));
    }

    @Test
    void hashesContentAcrossMultipleBuffers() throws Exception {
        Path file = Files.writeString(tempDir.resolve("large.txt"), "a".repeat(1_000_000));
        assertEquals("cdc76e5c9914fb9281a1c7e284d73e67f1809a48a497200e046d39ccc7112cd0",
                HashUtil.sha256(file));
    }

    @Test
    void missingFileRaisesIOException() {
        assertThrows(IOException.class, () -> HashUtil.sha256(tempDir.resolve("missing")));
    }
}

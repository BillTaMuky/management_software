package com.example.management_software.domain.file;

import com.example.management_software.service.RuleViolationException;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class FileLimitsTest {

    private final FileLimits limits = new FileLimits(1024, 4096, Set.of("exe", "zip", "tar.gz"));

    private static FileUpload upload(FileKind kind, String name, long size) {
        return new FileUpload(1L, kind, name, "application/octet-stream", size, null);
    }

    @Test
    void checksSizeAndBuildType() {
        limits.check(upload(FileKind.BUILD, "app-1.0.tar.gz", 4000));
        limits.check(upload(FileKind.ATTACHMENT, "notes.docx", 1000));
        assertThrows(RuleViolationException.class, () -> limits.check(upload(FileKind.BUILD, "app.sh", 10)));
        assertThrows(RuleViolationException.class, () -> limits.check(upload(FileKind.ATTACHMENT, "big.png", 2000)));
        assertThrows(RuleViolationException.class, () -> limits.check(upload(FileKind.BUILD, "app.exe", 0)));
    }

    @Test
    void extensionHandlesDoubleSuffix() {
        assertEquals("tar.gz", FileLimits.extension("Build.TAR.GZ"));
        assertEquals("", FileLimits.extension("README"));
    }
}

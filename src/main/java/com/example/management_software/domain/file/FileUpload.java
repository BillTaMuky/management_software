package com.example.management_software.domain.file;

import java.io.InputStream;

public record FileUpload(Long projectId, FileKind kind, String originalName, String contentType,
                         long size, InputStream content) {
}

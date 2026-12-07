package com.example.management_software.domain.file;

public record StoredFile(Long projectId, String path, long size, String checksumSha256) {
}

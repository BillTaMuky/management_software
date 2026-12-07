package com.example.management_software.infrastructure;

import com.example.management_software.domain.file.FileStorage;
import com.example.management_software.domain.file.FileUpload;
import com.example.management_software.domain.file.StoredFile;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.DigestInputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.UUID;

public class LocalFileStorage implements FileStorage {

    private final Path root;

    public LocalFileStorage(Path root) {
        this.root = root.toAbsolutePath().normalize();
    }

    @Override
    public StoredFile save(FileUpload u) {
        String relative = u.kind().folder() + "/" + u.projectId() + "/" + UUID.randomUUID() + "_" + safeName(u.originalName());
        Path file = resolve(relative);
        try {
            Files.createDirectories(file.getParent());
            MessageDigest sha = MessageDigest.getInstance("SHA-256");
            long size;
            try (InputStream in = new DigestInputStream(u.content(), sha)) {
                size = Files.copy(in, file);
            }
            return new StoredFile(u.projectId(), relative, size, HexFormat.of().formatHex(sha.digest()));
        } catch (IOException e) {
            throw new UncheckedIOException("Не вдалося зберегти файл", e);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    @Override
    public InputStream open(StoredFile f) {
        try {
            return Files.newInputStream(resolve(f.path()));
        } catch (IOException e) {
            throw new UncheckedIOException("Файл не знайдено у сховищі", e);
        }
    }

    @Override
    public void delete(StoredFile f) {
        try {
            Files.deleteIfExists(resolve(f.path()));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private Path resolve(String relative) {
        Path p = root.resolve(relative).normalize();
        if (!p.startsWith(root)) throw new IllegalArgumentException("Шлях поза сховищем: " + relative);
        return p;
    }

    private static String safeName(String name) {
        String n = name == null || name.isBlank() ? "file" : Path.of(name).getFileName().toString();
        n = n.replaceAll("[^\\p{L}\\p{N}._-]", "_");
        return n.length() > 120 ? n.substring(n.length() - 120) : n;
    }
}

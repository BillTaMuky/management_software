package com.example.management_software.domain.file;

import com.example.management_software.service.RuleViolationException;

import java.util.Locale;
import java.util.Set;

public class FileLimits {

    private final long maxAttachmentBytes;
    private final long maxBuildBytes;
    private final Set<String> buildExtensions;

    public FileLimits(long maxAttachmentBytes, long maxBuildBytes, Set<String> buildExtensions) {
        this.maxAttachmentBytes = maxAttachmentBytes;
        this.maxBuildBytes = maxBuildBytes;
        this.buildExtensions = buildExtensions;
    }

    public void check(FileUpload u) {
        if (u.size() <= 0) throw new RuleViolationException("Файл порожній");
        long max = u.kind() == FileKind.BUILD ? maxBuildBytes : maxAttachmentBytes;
        if (u.size() > max) {
            throw new RuleViolationException("Файл завеликий: максимум " + (max / (1024 * 1024)) + " МБ");
        }
        if (u.kind() == FileKind.BUILD && !buildExtensions.contains(extension(u.originalName()))) {
            throw new RuleViolationException("Недопустимий тип білда. Дозволено: " + String.join(", ", buildExtensions));
        }
    }

    static String extension(String name) {
        if (name == null) return "";
        String lower = name.toLowerCase(Locale.ROOT);
        if (lower.endsWith(".tar.gz")) return "tar.gz";
        int dot = lower.lastIndexOf('.');
        return dot < 0 ? "" : lower.substring(dot + 1);
    }
}

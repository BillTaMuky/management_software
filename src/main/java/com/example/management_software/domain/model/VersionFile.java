package com.example.management_software.domain.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;

/**
 * Виконуваний файл (білд) версії, наприклад окремо для Windows і Linux. Як і у вкладень, у базі
 * лише метадані, а файл - у сховищі. Контрольну суму SHA-256 рахує сервіс під час завантаження,
 * щоб користувач міг перевірити цілісність скачаного білда.
 */
@Entity
@Table(name = "version_files")
public class VersionFile extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "version_id", nullable = false)
    private Version version;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "uploaded_by", nullable = false)
    private User uploadedBy;

    @Column(name = "file_name", nullable = false)
    private String fileName;

    @Column(length = 50)
    private String platform;

    @Column(name = "storage_path", nullable = false, unique = true, length = 500)
    private String storagePath;

    @Column(name = "size_bytes", nullable = false)
    private long sizeBytes;

    // У базі CHAR(64), без цього validate чекає varchar і не запускається
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "checksum_sha256", nullable = false, length = 64)
    private String checksumSha256;

    @Column(name = "uploaded_at", nullable = false, updatable = false)
    private LocalDateTime uploadedAt;

    protected VersionFile() {
    }

    public VersionFile(Version version, User uploadedBy, String fileName, String platform,
                       String storagePath, long sizeBytes, String checksumSha256) {
        this.version = version;
        this.uploadedBy = uploadedBy;
        this.fileName = fileName;
        this.platform = platform;
        this.storagePath = storagePath;
        this.sizeBytes = sizeBytes;
        this.checksumSha256 = checksumSha256;
    }

    @PrePersist
    void onCreate() {
        uploadedAt = LocalDateTime.now();
    }

    public Version getVersion() {
        return version;
    }

    public User getUploadedBy() {
        return uploadedBy;
    }

    public String getFileName() {
        return fileName;
    }

    public String getPlatform() {
        return platform;
    }

    public String getStoragePath() {
        return storagePath;
    }

    public long getSizeBytes() {
        return sizeBytes;
    }

    public String getChecksumSha256() {
        return checksumSha256;
    }

    public LocalDateTime getUploadedAt() {
        return uploadedAt;
    }
}

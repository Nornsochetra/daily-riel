package com.dailyriel.common.domain;

import jakarta.persistence.*;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Entity
@Table(name = "backup_imports")
@NoArgsConstructor(access = lombok.AccessLevel.PROTECTED)
public class BackupImport {
    @Id private Long userId;
    private UUID previewId;
    @Column(length = 64) private String previewHash;
    private Long previewRevision;
    private UUID confirmedId;
    @Column(length = 64) private String sourceHash;
    @Column(columnDefinition = "bytea") private byte[] sourceFile;

    public BackupImport(long userId) { this.userId = userId; }
    public void preview(String hash, long revision) {
        previewId = UUID.randomUUID();
        previewHash = hash;
        previewRevision = revision;
    }
    public void confirm(byte[] file) {
        confirmedId = previewId;
        sourceHash = previewHash;
        sourceFile = file;
        previewId = null;
        previewRevision = null;
        previewHash = null;
    }
}

package com.dailyriel.api.backup.service;

import com.dailyriel.api.backup.payload.BackupPreview;
import com.dailyriel.common.api.StatusCode;
import com.dailyriel.common.domain.*;
import com.dailyriel.common.exception.BusinessException;
import com.dailyriel.common.repository.*;
import java.security.*;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class BackupService {
    private final UserRepository users;
    private final BackupImportRepository imports;
    private final PrototypeBackupReader reader;
    private final BackupRestore restore;

    @Transactional
    public BackupPreview preview(String email, byte[] file) {
        var backup = reader.read(file);
        var owner = lock(email);
        var record = imports.findById(owner.getId()).orElseGet(() -> new BackupImport(owner.getId()));
        record.preview(hash(file), owner.getFinanceRevision());
        imports.save(record);
        return new BackupPreview(record.getPreviewId(),backup.exportedAt(),backup.schema(),
                List.of(backup.firstPayday(),backup.secondPayday()),backup.salary(),backup.rate(),
                PrototypeBackup.total(backup.incomes()),PrototypeBackup.total(backup.expenses()),backup.counts(),
                restore.currentCounts(owner.getId()),backup.deferred(),backup.legacy(),record.getConfirmedId()!=null);
    }

    @Transactional
    public void confirm(String email, UUID previewId, byte[] file) {
        String digest = hash(file);
        var owner = lock(email);
        var record = imports.findById(owner.getId()).orElseThrow(BackupService::stale);
        if (previewId.equals(record.getConfirmedId()) && digest.equals(record.getSourceHash())) return;
        if (!previewId.equals(record.getPreviewId()) || !digest.equals(record.getPreviewHash())
                || !Objects.equals(record.getPreviewRevision(),owner.getFinanceRevision())) throw stale();
        var backup = reader.read(file);
        restore.replace(owner.getId(),backup);
        owner.markFinanceChanged();
        record.confirm(file);
    }

    @Transactional(readOnly = true)
    public boolean hasSource(String email) { return imports.existsByUserIdAndConfirmedIdIsNotNull(owner(email).getId()); }

    @Transactional(readOnly = true)
    public byte[] source(String email) {
        return imports.findById(owner(email).getId()).map(BackupImport::getSourceFile)
                .orElseThrow(() -> new BusinessException(StatusCode.NOT_FOUND));
    }
    private User owner(String email) { return users.findByEmail(email).orElseThrow(() -> new BusinessException(StatusCode.UNAUTHORIZED)); }
    private User lock(String email) { return users.lockByEmail(email).orElseThrow(() -> new BusinessException(StatusCode.UNAUTHORIZED)); }
    private static BusinessException stale() { return new BusinessException(StatusCode.BACKUP_PREVIEW_CHANGED); }
    private static String hash(byte[] bytes) {
        try { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes)); }
        catch (NoSuchAlgorithmException impossible) { throw new IllegalStateException(impossible); }
    }
}

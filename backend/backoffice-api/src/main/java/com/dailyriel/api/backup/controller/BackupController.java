package com.dailyriel.api.backup.controller;

import com.dailyriel.api.backup.payload.BackupPreview;
import com.dailyriel.api.backup.service.BackupService;
import com.dailyriel.common.annotation.ApiId;
import com.dailyriel.common.api.*;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.io.IOException;
import java.security.Principal;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1/backup")
@Tag(name = "Prototype backup import")
@SecurityRequirement(name = "bearer")
@RequiredArgsConstructor
public class BackupController extends BaseController {
    public record BackupStatus(boolean hasSource) {}
    private final BackupService backups;

    @ApiId("BACKUP-0100") @PostMapping(path="/preview", consumes=MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<BackupPreview>> preview(Principal user, @RequestParam MultipartFile file) throws IOException {
        return ok(backups.preview(user.getName(),file.getBytes()));
    }
    @ApiId("BACKUP-0200") @PostMapping(consumes=MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<EmptyJsonResponse>> confirm(Principal user, @RequestParam UUID previewId,
            @RequestParam MultipartFile file) throws IOException {
        backups.confirm(user.getName(),previewId,file.getBytes());
        return noContent();
    }
    @ApiId("BACKUP-0300") @GetMapping
    public ResponseEntity<ApiResponse<BackupStatus>> status(Principal user) { return ok(new BackupStatus(backups.hasSource(user.getName()))); }

    @ApiId("BACKUP-0400") @GetMapping("/source")
    public ResponseEntity<byte[]> source(Principal user) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .header(HttpHeaders.CONTENT_DISPOSITION,"attachment; filename=\"moto-money-backup.json\"")
                .contentType(MediaType.APPLICATION_OCTET_STREAM).body(backups.source(user.getName()));
    }
}

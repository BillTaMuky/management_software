package com.example.management_software.web;

import com.example.management_software.service.TaskService;
import com.example.management_software.service.VersionService;
import com.example.management_software.service.Views.FileDownload;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.nio.charset.StandardCharsets;

/** Файли віддаються лише тут, після перевірки прав у SecuredFileStorage. */
@Controller
public class FileController {

    private final VersionService versions;
    private final TaskService tasks;

    public FileController(VersionService versions, TaskService tasks) {
        this.versions = versions;
        this.tasks = tasks;
    }

    @GetMapping("/files/builds/{id}")
    public ResponseEntity<InputStreamResource> build(@PathVariable Long id) {
        return send(versions.openBuild(id));
    }

    @GetMapping("/files/attachments/{id}")
    public ResponseEntity<InputStreamResource> attachment(@PathVariable Long id) {
        return send(tasks.openAttachment(id));
    }

    private static ResponseEntity<InputStreamResource> send(FileDownload f) {
        MediaType type;
        try {
            type = MediaType.parseMediaType(f.contentType());
        } catch (IllegalArgumentException e) {
            type = MediaType.APPLICATION_OCTET_STREAM;
        }
        return ResponseEntity.ok()
                .contentType(type)
                .contentLength(f.size())
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(f.fileName(), StandardCharsets.UTF_8).build().toString())
                .body(new InputStreamResource(f.content()));
    }
}

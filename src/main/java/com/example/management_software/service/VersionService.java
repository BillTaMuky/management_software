package com.example.management_software.service;

import com.example.management_software.domain.CurrentUser;
import com.example.management_software.domain.file.FileKind;
import com.example.management_software.domain.file.FileStorage;
import com.example.management_software.domain.file.FileUpload;
import com.example.management_software.domain.file.StoredFile;
import com.example.management_software.domain.model.Project;
import com.example.management_software.domain.model.ProjectMember;
import com.example.management_software.domain.model.Task;
import com.example.management_software.domain.model.TaskVersion;
import com.example.management_software.domain.model.User;
import com.example.management_software.domain.model.Version;
import com.example.management_software.domain.model.VersionFile;
import com.example.management_software.domain.model.VersionRelation;
import com.example.management_software.domain.repository.TaskRepository;
import com.example.management_software.domain.repository.TaskVersionRepository;
import com.example.management_software.domain.repository.VersionFileRepository;
import com.example.management_software.domain.repository.VersionRepository;
import com.example.management_software.service.Views.FileDownload;
import com.example.management_software.service.Views.Option;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.InputStream;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class VersionService {

    public record BuildView(Long id, String fileName, String platform, long size, String checksum) {
    }

    public record LinkedTask(Long id, String title, VersionRelation relation) {
    }

    public record VersionView(Long id, String number, String description, LocalDateTime releasedAt,
                              String createdBy, List<BuildView> builds, List<LinkedTask> tasks) {
    }

    public record VersionsPage(ProjectHeader project, List<VersionView> versions, List<Option> selectableTasks) {
    }

    public record NewVersion(String number, String description, LocalDate releaseDate, String platform, List<Long> taskIds) {
    }

    private final VersionRepository versions;
    private final VersionFileRepository files;
    private final TaskVersionRepository taskVersions;
    private final TaskRepository tasks;
    private final FileStorage storage;
    private final ProjectAccessChecker access;
    private final CurrentUser currentUser;

    public VersionService(VersionRepository versions, VersionFileRepository files, TaskVersionRepository taskVersions,
                          TaskRepository tasks, FileStorage storage, ProjectAccessChecker access, CurrentUser currentUser) {
        this.versions = versions;
        this.files = files;
        this.taskVersions = taskVersions;
        this.tasks = tasks;
        this.storage = storage;
        this.access = access;
        this.currentUser = currentUser;
    }

    @Transactional(readOnly = true)
    public VersionsPage page(Long projectId) {
        ProjectMember m = access.requireMember(projectId, currentUser.get());
        Project p = m.getProject();
        Map<Long, List<BuildView>> builds = files.findByProject(p).stream().collect(Collectors.groupingBy(
                f -> f.getVersion().getId(),
                Collectors.mapping(f -> new BuildView(f.getId(), f.getFileName(), f.getPlatform(),
                        f.getSizeBytes(), f.getChecksumSha256()), Collectors.toList())));
        Map<Long, List<LinkedTask>> linked = taskVersions.findByProject(p).stream().collect(Collectors.groupingBy(
                tv -> tv.getVersion().getId(),
                Collectors.mapping(tv -> new LinkedTask(tv.getTask().getId(), tv.getTask().getTitle(), tv.getRelation()),
                        Collectors.toList())));
        List<VersionView> views = versions.findHistory(p).stream()
                .map(v -> new VersionView(v.getId(), v.getVersionNumber(), v.getDescription(), v.getReleasedAt(),
                        v.getCreatedBy().getFullName(), builds.getOrDefault(v.getId(), List.of()),
                        linked.getOrDefault(v.getId(), List.of())))
                .toList();
        List<Option> selectable = tasks.findActiveByProject(p).stream()
                .map(t -> new Option(t.getId(), "#" + t.getId() + " " + t.getTitle()
                        + (t.getStatus().isDone() ? " ✓" : "")))
                .toList();
        return new VersionsPage(ProjectHeader.of(m), views, selectable);
    }

    /** UC15 разом з UC16: файл спершу пишеться у сховище, потім у базі створюється версія. */
    @Transactional
    public Long register(Long projectId, NewVersion v, String fileName, long size, InputStream content) {
        User me = currentUser.get();
        Project p = access.requireManager(projectId, me).getProject();
        String number = v.number().trim();
        if (versions.existsByProjectAndVersionNumberIgnoreCase(p, number)) {
            throw new RuleViolationException("Версія " + number + " уже існує, вкажіть інший номер");
        }
        if (content == null || size <= 0) throw new RuleViolationException("Додайте файл білда");

        StoredFile stored = storage.save(new FileUpload(projectId, FileKind.BUILD, fileName,
                "application/octet-stream", size, content));
        try {
            Version version = new Version(p, number, v.description(), me);
            LocalDate date = v.releaseDate() == null ? LocalDate.now() : v.releaseDate();
            version.release(date.atStartOfDay());
            versions.save(version);
            files.save(new VersionFile(version, me, fileName, blankToNull(v.platform()), stored.path(),
                    stored.size(), stored.checksumSha256()));
            if (v.taskIds() != null) {
                for (Long id : v.taskIds()) {
                    Task t = tasks.findWithProject(id).filter(x -> x.getProject().equals(p))
                            .orElseThrow(() -> new RuleViolationException("Задачу #" + id + " не знайдено в проєкті"));
                    taskVersions.save(new TaskVersion(t, version, VersionRelation.INCLUDED_IN));
                }
            }
            return version.getId();
        } catch (RuntimeException e) {
            storage.delete(stored);
            throw e;
        }
    }

    @Transactional(readOnly = true)
    public FileDownload openBuild(Long fileId) {
        VersionFile f = files.findWithProject(fileId).orElseThrow(() -> new NotFoundException("Білд не знайдено"));
        Long projectId = f.getVersion().getProject().getId();
        InputStream in = storage.open(new StoredFile(projectId, f.getStoragePath(), f.getSizeBytes(), f.getChecksumSha256()));
        return new FileDownload(f.getFileName(), "application/octet-stream", f.getSizeBytes(), in);
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}

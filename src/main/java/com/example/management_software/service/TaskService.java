package com.example.management_software.service;

import com.example.management_software.domain.CurrentUser;
import com.example.management_software.domain.board.CardStyle;
import com.example.management_software.domain.board.CardStyleFactory;
import com.example.management_software.domain.board.StyleKind;
import com.example.management_software.domain.file.FileKind;
import com.example.management_software.domain.file.FileStorage;
import com.example.management_software.domain.file.FileUpload;
import com.example.management_software.domain.file.StoredFile;
import com.example.management_software.domain.model.Attachment;
import com.example.management_software.domain.model.Comment;
import com.example.management_software.domain.model.Iteration;
import com.example.management_software.domain.model.MemberRole;
import com.example.management_software.domain.model.Priority;
import com.example.management_software.domain.model.Project;
import com.example.management_software.domain.model.ProjectMember;
import com.example.management_software.domain.model.ProjectMemberId;
import com.example.management_software.domain.model.StatusCategory;
import com.example.management_software.domain.model.Task;
import com.example.management_software.domain.model.TaskStatus;
import com.example.management_software.domain.model.TaskType;
import com.example.management_software.domain.model.TaskVersion;
import com.example.management_software.domain.model.TaskVersionId;
import com.example.management_software.domain.model.User;
import com.example.management_software.domain.model.Version;
import com.example.management_software.domain.model.VersionRelation;
import com.example.management_software.domain.notification.Events.CommentAddedEvent;
import com.example.management_software.domain.notification.Events.TaskAssignedEvent;
import com.example.management_software.domain.repository.AttachmentRepository;
import com.example.management_software.domain.repository.CommentRepository;
import com.example.management_software.domain.repository.IterationRepository;
import com.example.management_software.domain.repository.ProjectMemberRepository;
import com.example.management_software.domain.repository.TaskRepository;
import com.example.management_software.domain.repository.TaskStatusHistoryRepository;
import com.example.management_software.domain.repository.TaskStatusRepository;
import com.example.management_software.domain.repository.TaskVersionRepository;
import com.example.management_software.domain.repository.UserRepository;
import com.example.management_software.domain.repository.VersionRepository;
import com.example.management_software.service.Views.FileDownload;
import com.example.management_software.service.Views.Option;
import com.example.management_software.service.Views.UserView;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.InputStream;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

@Service
public class TaskService {

    public record TaskData(String title, String description, TaskType type, Priority priority,
                           BigDecimal estimateHours, LocalDate dueDate, Long parentId, Long iterationId, Long assigneeId) {
    }

    public record TaskView(Long id, String title, String description, TaskType type, Priority priority,
                           BigDecimal estimateHours, LocalDate dueDate, String statusName, StatusCategory category,
                           Long iterationId, String iterationName, Long parentId, String parentTitle,
                           String reporter, LocalDateTime createdAt, LocalDateTime updatedAt,
                           CardStyle typeStyle, CardStyle priorityStyle) {
    }

    public record CommentView(String author, String body, LocalDateTime createdAt, boolean edited) {
    }

    public record AttachmentView(Long id, String fileName, long size, String uploadedBy, LocalDateTime uploadedAt) {
    }

    public record HistoryView(String status, String changedBy, LocalDateTime changedAt) {
    }

    public record VersionLink(Long versionId, String number, VersionRelation relation) {
    }

    public record TaskPage(ProjectHeader project, TaskView task, List<UserView> assignees,
                           List<CommentView> comments, List<AttachmentView> attachments,
                           List<HistoryView> history, List<Option> children, List<VersionLink> versions,
                           List<Option> assignable, List<Option> iterationOptions,
                           List<Option> storyOptions, List<Option> versionOptions) {
    }

    private final TaskRepository tasks;
    private final TaskStatusRepository statuses;
    private final TaskStatusHistoryRepository history;
    private final IterationRepository iterations;
    private final CommentRepository comments;
    private final AttachmentRepository attachments;
    private final VersionRepository versions;
    private final TaskVersionRepository taskVersions;
    private final ProjectMemberRepository members;
    private final UserRepository users;
    private final FileStorage storage;
    private final CardStyleFactory styles;
    private final ProjectAccessChecker access;
    private final CurrentUser currentUser;
    private final ApplicationEventPublisher events;

    public TaskService(TaskRepository tasks, TaskStatusRepository statuses, TaskStatusHistoryRepository history,
                       IterationRepository iterations, CommentRepository comments, AttachmentRepository attachments,
                       VersionRepository versions, TaskVersionRepository taskVersions,
                       ProjectMemberRepository members, UserRepository users, FileStorage storage,
                       CardStyleFactory styles, ProjectAccessChecker access, CurrentUser currentUser,
                       ApplicationEventPublisher events) {
        this.tasks = tasks;
        this.statuses = statuses;
        this.history = history;
        this.iterations = iterations;
        this.comments = comments;
        this.attachments = attachments;
        this.versions = versions;
        this.taskVersions = taskVersions;
        this.members = members;
        this.users = users;
        this.storage = storage;
        this.styles = styles;
        this.access = access;
        this.currentUser = currentUser;
        this.events = events;
    }

    @Transactional
    public Long create(Long projectId, TaskData d) {
        User me = currentUser.get();
        ProjectMember member = access.requireEditor(projectId, me);
        Project project = member.getProject();
        if (project.isDraft()) throw new RuleViolationException("Спершу оберіть методологію проєкту");
        if (d.assigneeId() != null && !member.isManager()) {
            throw new ForbiddenException("Призначати виконавців може лише менеджер");
        }
        TaskStatus first = statuses.findByProjectAndArchivedFalseOrderByPositionAsc(project).getFirst();
        Task task = new Task(first, me, d.title().trim(), Objects.requireNonNullElse(d.description(), ""),
                d.type(), tasks.maxPosition(first) + 1);
        apply(task, project, d);
        tasks.save(task);
        if (d.assigneeId() != null) assign(task, project, d.assigneeId(), me);
        return task.getId();
    }

    @Transactional
    public void update(Long taskId, TaskData d) {
        User me = currentUser.get();
        Task task = load(taskId);
        access.requireEditor(task.getProject().getId(), me);
        task.setTitle(d.title().trim());
        task.setDescription(Objects.requireNonNullElse(d.description(), ""));
        task.setType(d.type());
        apply(task, task.getProject(), d);
    }

    private void apply(Task task, Project project, TaskData d) {
        task.setPriority(d.priority() == null ? Priority.MEDIUM : d.priority());
        task.setEstimateHours(d.estimateHours());
        task.setDueDate(d.dueDate());
        if (d.parentId() == null) {
            task.setParent(null);
        } else {
            Task parent = load(d.parentId());
            if (!parent.getProject().equals(project) || !parent.isRequirement() || parent.equals(task)) {
                throw new RuleViolationException("Батьківською може бути лише вимога (STORY) цього проєкту");
            }
            task.setParent(parent);
        }
        if (d.iterationId() == null) {
            task.setIteration(null);
        } else {
            Iteration it = iterations.findById(d.iterationId())
                    .filter(i -> i.getProject().equals(project) && !i.isArchived())
                    .orElseThrow(() -> new RuleViolationException("Ітерацію не знайдено"));
            task.setIteration(it);
        }
    }

    @Transactional
    public void assign(Long taskId, Long userId) {
        User me = currentUser.get();
        Task task = load(taskId);
        access.requireManager(task.getProject().getId(), me);
        assign(task, task.getProject(), userId, me);
    }

    private void assign(Task task, Project project, Long userId, User actor) {
        ProjectMember m = members.findById(new ProjectMemberId(project.getId(), userId))
                .orElseThrow(() -> new RuleViolationException("Виконавець має входити до команди проєкту"));
        if (m.getRole() == MemberRole.OBSERVER) throw new RuleViolationException("Спостерігачу не можна призначати задачі");
        if (task.assign(m.getUser())) {
            events.publishEvent(new TaskAssignedEvent(task.getId(), userId, actor.getId()));
        }
    }

    @Transactional
    public void unassign(Long taskId, Long userId) {
        Task task = load(taskId);
        access.requireManager(task.getProject().getId(), currentUser.get());
        users.findById(userId).ifPresent(task::unassign);
    }

    @Transactional
    public void comment(Long taskId, String body) {
        User me = currentUser.get();
        Task task = load(taskId);
        access.requireMember(task.getProject().getId(), me);
        if (task.getProject().isArchived()) throw new RuleViolationException("Проєкт заархівовано");
        Comment c = comments.save(new Comment(task, me, body.trim()));
        events.publishEvent(new CommentAddedEvent(c.getId()));
    }

    @Transactional
    public void attach(Long taskId, String fileName, String contentType, long size, InputStream content) {
        User me = currentUser.get();
        Task task = load(taskId);
        Long projectId = task.getProject().getId();
        String type = contentType == null || contentType.isBlank() ? "application/octet-stream" : contentType;
        StoredFile stored = storage.save(new FileUpload(projectId, FileKind.ATTACHMENT, fileName, type, size, content));
        try {
            attachments.save(new Attachment(task, me, fileName, stored.path(), type, stored.size()));
        } catch (RuntimeException e) {
            storage.delete(stored);
            throw e;
        }
    }

    @Transactional(readOnly = true)
    public FileDownload openAttachment(Long attachmentId) {
        Attachment a = attachments.findWithProject(attachmentId)
                .orElseThrow(() -> new NotFoundException("Файл не знайдено"));
        Long projectId = a.getTask().getProject().getId();
        InputStream in = storage.open(new StoredFile(projectId, a.getStoragePath(), a.getSizeBytes(), null));
        return new FileDownload(a.getFileName(), a.getContentType(), a.getSizeBytes(), in);
    }

    @Transactional
    public void linkVersion(Long taskId, Long versionId, VersionRelation relation) {
        Task task = load(taskId);
        access.requireEditor(task.getProject().getId(), currentUser.get());
        Version v = versions.findById(versionId)
                .filter(x -> x.getProject().equals(task.getProject()))
                .orElseThrow(() -> new NotFoundException("Версію не знайдено"));
        TaskVersionId id = new TaskVersionId(task.getId(), v.getId(), relation);
        if (!taskVersions.existsById(id)) taskVersions.save(new TaskVersion(task, v, relation));
    }

    @Transactional(readOnly = true)
    public TaskPage page(Long taskId) {
        User me = currentUser.get();
        Task t = load(taskId);
        Project p = t.getProject();
        ProjectMember member = access.requireMember(p.getId(), me);

        TaskView view = new TaskView(t.getId(), t.getTitle(), t.getDescription(), t.getType(), t.getPriority(),
                t.getEstimateHours(), t.getDueDate(), t.getStatus().getName(), t.getStatus().getCategory(),
                t.getIteration() == null ? null : t.getIteration().getId(),
                t.getIteration() == null ? null : t.getIteration().getName(),
                t.getParent() == null ? null : t.getParent().getId(),
                t.getParent() == null ? null : t.getParent().getTitle(),
                t.getReporter().getFullName(), t.getCreatedAt(), t.getUpdatedAt(),
                styles.get(StyleKind.TYPE, t.getType()), styles.get(StyleKind.PRIORITY, t.getPriority()));

        List<UserView> assignees = t.getAssigneeUsers().stream().map(UserView::of).toList();
        List<CommentView> commentViews = comments.findForTask(t).stream()
                .map(c -> new CommentView(c.getAuthor().getFullName(), c.getBody(), c.getCreatedAt(), c.isEdited()))
                .toList();
        List<AttachmentView> files = attachments.findForTask(t).stream()
                .map(a -> new AttachmentView(a.getId(), a.getFileName(), a.getSizeBytes(),
                        a.getUploadedBy().getFullName(), a.getUploadedAt()))
                .toList();
        List<HistoryView> hist = history.findForTask(t).stream()
                .map(h -> new HistoryView(h.getToStatus().getName(), h.getChangedBy().getFullName(), h.getChangedAt()))
                .toList();
        List<Option> children = tasks.findByParent(t).stream().map(c -> new Option(c.getId(), c.getTitle())).toList();
        List<VersionLink> links = taskVersions.findForTask(t).stream()
                .map(tv -> new VersionLink(tv.getVersion().getId(), tv.getVersion().getVersionNumber(), tv.getRelation()))
                .toList();
        List<Option> assignable = members.findByProjectWithUsers(p).stream()
                .filter(ProjectMember::canEditTasks)
                .map(m -> new Option(m.getUser().getId(), m.getUser().getFullName() + " (" + m.getRole() + ")"))
                .toList();
        return new TaskPage(ProjectHeader.of(member), view, assignees, commentViews, files, hist, children, links,
                assignable, iterationOptions(p), storyOptions(p, t.getId()), versionOptions(p));
    }

    @Transactional(readOnly = true)
    public List<Option> iterationOptions(Project p) {
        return iterations.findCurrent(p).stream()
                .filter(i -> i.getState() != com.example.management_software.domain.model.IterationState.CLOSED)
                .map(i -> new Option(i.getId(), (i.isSprint() ? "Спринт: " : "Фаза: ") + i.getName()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<Option> storyOptions(Project p, Long exceptId) {
        return tasks.findByProjectAndType(p, TaskType.STORY).stream()
                .filter(s -> !s.getId().equals(exceptId))
                .map(s -> new Option(s.getId(), "#" + s.getId() + " " + s.getTitle()))
                .toList();
    }

    private List<Option> versionOptions(Project p) {
        return versions.findHistory(p).stream().map(v -> new Option(v.getId(), v.getVersionNumber())).toList();
    }

    @Transactional(readOnly = true)
    public List<Option> assignableMembers(Long projectId) {
        Project p = access.requireMember(projectId, currentUser.get()).getProject();
        return members.findByProjectWithUsers(p).stream()
                .filter(ProjectMember::canEditTasks)
                .map(m -> new Option(m.getUser().getId(), m.getUser().getFullName()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<Option> formIterations(Long projectId) {
        return iterationOptions(access.requireMember(projectId, currentUser.get()).getProject());
    }

    @Transactional(readOnly = true)
    public List<Option> formStories(Long projectId) {
        return storyOptions(access.requireMember(projectId, currentUser.get()).getProject(), null);
    }

    private Task load(Long id) {
        return tasks.findWithProject(id).orElseThrow(() -> new NotFoundException("Задачу не знайдено"));
    }
}

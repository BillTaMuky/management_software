package com.example.management_software.web.form;

import com.example.management_software.domain.model.MemberRole;
import com.example.management_software.domain.model.Methodology;
import com.example.management_software.domain.model.Priority;
import com.example.management_software.domain.model.TaskType;
import com.example.management_software.domain.model.VersionRelation;
import com.example.management_software.service.TaskService.TaskData;
import com.example.management_software.service.VersionService.NewVersion;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** DTO форм і правила валідації (web/form). */
public final class Forms {

    private Forms() {
    }

    public record RegisterForm(
            @NotBlank(message = "Вкажіть пошту") @Email(message = "Некоректна пошта") String email,
            @NotBlank(message = "Вкажіть ім'я") @Size(max = 150) String fullName,
            @NotBlank @Size(min = 6, max = 100, message = "Пароль: від 6 до 100 символів") String password) {
    }

    public record ProjectForm(
            @NotBlank(message = "Вкажіть назву проєкту") @Size(max = 150) String name,
            String description,
            LocalDate startDate,
            LocalDate endDate,
            Methodology methodology,
            @Positive(message = "WIP-ліміт має бути додатним") Integer wipInProgress,
            @Positive(message = "WIP-ліміт має бути додатним") Integer wipTesting) {
    }

    public record MethodologyForm(
            @NotNull(message = "Оберіть методологію") Methodology methodology,
            @Positive(message = "WIP-ліміт має бути додатним") Integer wipInProgress,
            @Positive(message = "WIP-ліміт має бути додатним") Integer wipTesting) {
    }

    public record MemberForm(
            @NotBlank(message = "Вкажіть пошту") @Email(message = "Некоректна пошта") String email,
            @NotNull(message = "Оберіть роль") MemberRole role) {
    }

    public record TaskForm(
            @NotBlank(message = "Вкажіть назву задачі") @Size(max = 200) String title,
            String description,
            @NotNull(message = "Оберіть тип") TaskType type,
            Priority priority,
            @DecimalMin(value = "0", message = "Оцінка не може бути від'ємною")
            @DecimalMax(value = "9999.9", message = "Завелика оцінка") BigDecimal estimateHours,
            LocalDate dueDate,
            Long parentId,
            Long iterationId,
            Long assigneeId) {

        public TaskData toData() {
            return new TaskData(title, description, type, priority, estimateHours, dueDate, parentId, iterationId, assigneeId);
        }
    }

    public record SprintForm(
            @NotBlank(message = "Вкажіть назву спринту") @Size(max = 100) String name,
            String goal,
            @NotNull(message = "Вкажіть дату початку") LocalDate startDate,
            @NotNull(message = "Вкажіть дату завершення") LocalDate endDate) {
    }

    public record VersionForm(
            @NotBlank(message = "Вкажіть номер версії") @Size(max = 30) String versionNumber,
            String description,
            LocalDate releaseDate,
            @Size(max = 50) String platform,
            List<Long> taskIds) {

        public NewVersion toNewVersion() {
            return new NewVersion(versionNumber, description, releaseDate, platform, taskIds);
        }
    }

    public record VersionLinkForm(@NotNull Long versionId, @NotNull VersionRelation relation) {
    }

    public record StatusMoveRequest(@NotNull Long statusId, Integer position, Long beforeTaskId) {
    }
}

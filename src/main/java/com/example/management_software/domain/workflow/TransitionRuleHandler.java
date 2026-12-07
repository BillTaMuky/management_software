package com.example.management_software.domain.workflow;

import com.example.management_software.domain.model.StatusCategory;
import com.example.management_software.domain.model.TaskStatus;

import java.util.Optional;

/** Вперед - лише на одну категорію, назад - будь-куди. */
public class TransitionRuleHandler extends StatusChangeHandler {

    @Override
    protected Optional<StatusChangeResult> check(StatusChangeRequest r) {
        TaskStatus from = r.task().getStatus();
        TaskStatus to = r.target();
        if (to.isArchived() || !to.getProject().equals(from.getProject())) {
            return reject(409, "Колонка не належить поточній дошці проєкту");
        }
        StatusCategory a = from.getCategory();
        StatusCategory b = to.getCategory();
        if (b.ordinal() > a.ordinal() + 1) {
            return reject(409, "Перехід «" + from.getName() + "» → «" + to.getName()
                    + "» недопустимий: задача має пройти проміжні етапи");
        }
        return Optional.empty();
    }
}

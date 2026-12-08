package com.example.management_software.domain;

import com.example.management_software.domain.model.BaseEntity;
import com.example.management_software.domain.model.MemberRole;
import com.example.management_software.domain.model.Project;
import com.example.management_software.domain.model.ProjectMember;
import com.example.management_software.domain.model.ProjectMemberId;
import com.example.management_software.domain.model.StatusCategory;
import com.example.management_software.domain.model.Task;
import com.example.management_software.domain.model.TaskStatus;
import com.example.management_software.domain.model.TaskType;
import com.example.management_software.domain.model.User;
import com.example.management_software.domain.repository.ProjectMemberRepository;
import com.example.management_software.service.ProjectAccessChecker;

import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Function;

/** Тестові об'єкти без бази даних і без Mockito. */
public final class Fixtures {

    private static final AtomicLong IDS = new AtomicLong(1000);

    private Fixtures() {
    }

    public static <T extends BaseEntity> T withId(T entity) {
        try {
            Field f = BaseEntity.class.getDeclaredField("id");
            f.setAccessible(true);
            f.set(entity, IDS.incrementAndGet());
            return entity;
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    public static User user(String name) {
        return withId(new User(name.toLowerCase() + "@test", "hash", name));
    }

    public static Project project() {
        return withId(new Project("Test", "demo"));
    }

    public static TaskStatus status(Project p, String name, int pos, StatusCategory c, Integer wip) {
        return withId(new TaskStatus(p, name, pos, c, wip));
    }

    public static Task task(TaskStatus s, User reporter, int pos) {
        return withId(new Task(s, reporter, "Task " + pos, "", TaskType.TASK, pos));
    }

    /** Фейкова реалізація інтерфейсу: методи шукаються за назвою, решта повертає значення за замовчуванням. */
    @SuppressWarnings("unchecked")
    public static <T> T fake(Class<T> type, Map<String, Function<Object[], Object>> answers) {
        return (T) Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type}, (proxy, method, args) -> {
            Function<Object[], Object> answer = answers.get(method.getName());
            if (answer != null) return answer.apply(args == null ? new Object[0] : args);
            if (method.getName().equals("toString")) return "fake " + type.getSimpleName();
            Class<?> r = method.getReturnType();
            if (r == boolean.class) return false;
            if (r == long.class || r == int.class) return 0;
            if (r == Optional.class) return Optional.empty();
            return null;
        });
    }

    public static ProjectAccessChecker access(Map<User, MemberRole> roles, Project project) {
        Map<Long, ProjectMember> byUser = new HashMap<>();
        roles.forEach((u, r) -> byUser.put(u.getId(), new ProjectMember(project, u, r)));
        ProjectMemberRepository repo = fake(ProjectMemberRepository.class, Map.of(
                "findById", a -> Optional.ofNullable(byUser.get(((ProjectMemberId) a[0]).getUserId()))));
        return new ProjectAccessChecker(repo);
    }
}

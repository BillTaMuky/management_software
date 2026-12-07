package com.example.management_software.config;

import com.example.management_software.domain.CurrentUser;
import com.example.management_software.domain.board.CardStyleFactory;
import com.example.management_software.domain.board.StyleCatalog;
import com.example.management_software.domain.file.FileLimits;
import com.example.management_software.domain.file.FileStorage;
import com.example.management_software.domain.file.SecuredFileStorage;
import com.example.management_software.domain.methodology.AgileFactory;
import com.example.management_software.domain.methodology.KanbanFactory;
import com.example.management_software.domain.methodology.MethodologyFactory;
import com.example.management_software.domain.methodology.MethodologyFactoryProvider;
import com.example.management_software.domain.methodology.RupFactory;
import com.example.management_software.domain.methodology.TaskMigrator;
import com.example.management_software.domain.notification.NotificationChannel;
import com.example.management_software.domain.repository.IterationRepository;
import com.example.management_software.domain.repository.NotificationRepository;
import com.example.management_software.domain.repository.TaskRepository;
import com.example.management_software.domain.repository.TaskStatusRepository;
import com.example.management_software.infrastructure.EmailChannel;
import com.example.management_software.infrastructure.InAppChannel;
import com.example.management_software.infrastructure.LocalFileStorage;
import com.example.management_software.service.ProjectAccessChecker;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.mail.javamail.JavaMailSender;

import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;

/** Усі об'єкти з кількома реалізаціями збираються тут; заміна реалізації - зміна одного методу. */
@Configuration
@EnableConfigurationProperties(AppProperties.class)
public class AppConfig {

    // ---- методології (Abstract Factory) ----

    @Bean
    public MethodologyFactory agileFactory(ProjectAccessChecker access) {
        return new AgileFactory(access);
    }

    @Bean
    public MethodologyFactory kanbanFactory(TaskRepository tasks, ProjectAccessChecker access) {
        return new KanbanFactory(tasks, access);
    }

    @Bean
    public MethodologyFactory rupFactory(ProjectAccessChecker access) {
        return new RupFactory(access);
    }

    @Bean
    public MethodologyFactoryProvider methodologyFactoryProvider(List<MethodologyFactory> factories) {
        return new MethodologyFactoryProvider(factories);
    }

    @Bean
    public TaskMigrator taskMigrator(TaskStatusRepository statuses, TaskRepository tasks, IterationRepository iterations) {
        return new TaskMigrator(statuses, tasks, iterations);
    }

    // ---- дошка (Flyweight) ----

    @Bean
    public CardStyleFactory cardStyleFactory() {
        return new CardStyleFactory(new StyleCatalog());
    }

    // ---- сповіщення (Bridge) ----

    @Bean
    @Order(1)
    public NotificationChannel inAppChannel(NotificationRepository notifications) {
        return new InAppChannel(notifications);
    }

    @Bean
    @Order(2)
    @ConditionalOnProperty(name = "app.mail.enabled", havingValue = "true")
    public NotificationChannel emailChannel(JavaMailSender mailSender, AppProperties props) {
        return new EmailChannel(mailSender, props.mail().from());
    }

    // ---- файли (Proxy) ----

    @Bean
    public FileStorage fileStorage(AppProperties props, ProjectAccessChecker access, CurrentUser currentUser) {
        AppProperties.Files f = props.files();
        FileLimits limits = new FileLimits(f.maxAttachmentSize().toBytes(), f.maxBuildSize().toBytes(),
                new HashSet<>(f.buildExtensions()));
        // LocalFileStorage навмисно не є бином: обійти перевірки заступника неможливо
        return new SecuredFileStorage(new LocalFileStorage(Path.of(props.storage().root())), access, currentUser, limits);
    }
}

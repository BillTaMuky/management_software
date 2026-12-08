package com.example.management_software.desktop;

import com.zaxxer.hikari.HikariDataSource;
import io.zonky.test.db.postgres.embedded.EmbeddedPostgres;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import javax.sql.DataSource;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;

/**
    Вбудований PostgreSQL для запуску з PMSystem.exe (профіль desktop).
    Це той самий PostgreSQL, лише запущений застосунком як окремий процес; дані лежать у папці data поруч з .exe.
    Під час звичайного bootRun (app.embedded-db.enabled не задано) використовується зовнішній сервер.
 */
@Configuration(proxyBeanMethods = false)
@ConditionalOnProperty(name = "app.embedded-db.enabled", havingValue = "true")
public class EmbeddedDatabaseConfig {

    @Bean(destroyMethod = "close")
    public EmbeddedPostgres embeddedPostgres(@Value("${app.embedded-db.dir}") String dir,
                                             @Value("${app.embedded-db.port}") int port) throws IOException {
        Path data = Path.of(dir).toAbsolutePath();
        Files.createDirectories(data);
        // initdb виконується лише при першому запуску (поки в папці немає postgresql.conf)
        return EmbeddedPostgres.builder()
                .setDataDirectory(data)
                .setCleanDataDirectory(false)
                .setPort(port)
                .setPGStartupWait(Duration.ofSeconds(60))
                .start();
    }

    @Bean
    public DataSource dataSource(EmbeddedPostgres postgres) {
        HikariDataSource ds = new HikariDataSource();
        ds.setJdbcUrl(postgres.getJdbcUrl("postgres", "postgres"));
        ds.setUsername("postgres");
        return ds;
    }
}

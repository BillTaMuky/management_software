# PM System — система управління програмними проєктами

Веб-застосунок до курсового проєкту з ТРПЗ. У ньому є проєкти й команди, задачі та вимоги, дошка з drag-and-drop, планування за Agile, Kanban або RUP зі зміною методології без втрати даних, версії з білдами, сповіщення та звіти. Стек: Java 25, Spring Boot 4 (MVC, Data JPA, Security, Session JDBC, Mail), Thymeleaf, PostgreSQL, Flyway, Gradle.

## Запуск

Потрібні JDK 25 і PostgreSQL 14 або новіший. Базу та користувача треба створити один раз:

```sql
CREATE USER pm_user WITH PASSWORD 'pm_pass';
CREATE DATABASE pm_system OWNER pm_user;
-- розширення btree_gist (для EXCLUDE у V1) створює суперкористувач, якщо pm_user не має прав:
\c pm_system
CREATE EXTENSION IF NOT EXISTS btree_gist;
```

Далі виконайте `./gradlew bootRun` і відкрийте `http://localhost:8081`. Під час запуску Flyway створює таблиці (`db/migration/V1`, `V2`), а Spring Session створює таблиці сесій. Зареєструйте кілька користувачів, створіть проєкт і додайте їх до команди з різними ролями. Листи надсилаються на SMTP `localhost:1025`; для перегляду зручно запустити Mailpit або MailHog. Якщо поштового сервера немає, система лише запише попередження в лог. Щоб вимкнути пошту, задайте `app.mail.enabled=false`. Адреса БД, каталог сховища (`app.storage.root`), ліміти файлів і дозволені розширення білдів налаштовуються в `application.properties`.

Модульні тести запускаються командою `./gradlew test`. Вони перевіряють ланцюжок зміни статусу, перенесення задач при зміні методології, пул стилів, сповіщення та ліміти файлів. Базі даних вони не потрібні. `ManagementSoftwareApplicationTests` піднімає весь контекст, тому для нього потрібна запущена PostgreSQL.

## Запуск як PMSystem.exe (Windows)

`build-exe.bat` збирає в корені проєкту папку `PMSystem` з `PMSystem.exe`. Java і PostgreSQL у ній уже вбудовано, тож на комп'ютері, де її запускають, нічого встановлювати не треба.

1. Зберіть: двічі клацніть `build-exe.bat` або виконайте його в терміналі IntelliJ. Потрібен JDK 25 (`JAVA_HOME` або `jpackage` у `PATH`) та інтернет при першому збиранні.
2. Запустіть `PMSystem\PMSystem.exe`. Відкриється консольне вікно сервера, а потім браузер з `http://localhost:8081`. Щоб зупинити сервер, закрийте це вікно.

Під час запуску з .exe вмикається профіль `desktop` (`application-desktop.properties`). `EmbeddedDatabaseConfig` запускає вбудований PostgreSQL (бібліотека zonky embedded-postgres) окремим процесом, а Flyway створює в ньому таблиці. Усі дані лежать у `PMSystem\data`: база (`db`), вкладення й білди (`storage`) і журнал (`pm-system.log`). Під час перезбирання ця папка зберігається. Порт, пошту чи зовнішній PostgreSQL замість вбудованого можна задати в `PMSystem\app\application.properties`. Якщо старт не вдався, програма покаже вікно з причиною (`StartupFailure`). Під час звичайного `bootRun` класи пакета `desktop` нічого не змінюють. Папка `PMSystem` не потрапляє в git.


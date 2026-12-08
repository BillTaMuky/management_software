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

## Структура

```
com.example.management_software
├── domain/model          JPA-сутності; стан змінюється методами (Task.moveTo/assign, Iteration.start/close)
├── domain/repository     інтерфейси Spring Data JPA
├── domain/methodology    Abstract Factory: AgileFactory, KanbanFactory, RupFactory, TaskMigrator
├── domain/workflow       Chain of Responsibility: StatusChangeHandler і перевірки
├── domain/board          Flyweight: CardStyleFactory, подання дошки
├── domain/notification   Bridge: Notification × NotificationChannel, події
├── domain/file           Proxy: FileStorage, SecuredFileStorage, FileLimits
├── service               сценарії використання, транзакції, ProjectAccessChecker
├── infrastructure        LocalFileStorage, InAppChannel, EmailChannel, SecurityCurrentUser
├── config                AppConfig (збирання реалізацій), SecurityConfig, AppProperties
├── desktop               запуск з PMSystem.exe: вбудований PostgreSQL, браузер, вікно помилки
└── web                   контролери сторінок, web/api (JSON для дошки), web/form (DTO + валідація)
```

Шари мають такі залежності: контролери викликають сервіси, сервіси працюють із доменом, а інфраструктура реалізує доменні інтерфейси. У `spring.jpa.open-in-view=false` сервіси не повертають сутності в шаблони. Замість них вони віддають готові record-подання (`ProjectHeader`, `TaskPage`, `BoardPage` тощо), тому `LazyInitializationException` у шаблонах не виникає.

## Ключові рішення

**Методології.** `MethodologyFactory` створює узгоджений набір об'єктів методології: колонки, початкову структуру планування та ланцюжок перевірок. `MethodologyService.change()` виконує зміну в одній транзакції. `TaskMigrator` переносить задачі за категорією статусу, архівує зайві колонки й ітерації, а колонки з тією самою назвою та категорією використовує повторно (зокрема раніше заархівовані). Тому повернення до попередньої методології відновлює її дошку та спринти. Той самий метод із `dryRun=true` формує попередній перегляд наслідків. Перед зміною активні колонки спершу архівуються з `flush`, бо інакше спрацюють часткові унікальні індекси на назву й позицію.

**Зміна статусу.** `BoardService.changeStatus()` блокує цільову колонку (`SELECT … FOR UPDATE`), щоб два одночасні перетягування не перевищили WIP-ліміт. Далі він передає запит ланцюжку від фабрики. Якщо перехід дозволено, сервіс переставляє задачу, пише запис в історію й публікує `StatusChangedEvent`. Скрипт `board.js` не містить жодних правил: на 403 чи 409 він повертає картку на місце й показує причину відмови.

**Сповіщення** створюються в `@TransactionalEventListener(AFTER_COMMIT)`, тобто лише після успішного коміту. Кожен вид сповіщення надсилається всіма каналами зі списку бінів `NotificationChannel`.

**Файли.** Єдиний бін `FileStorage` — це `SecuredFileStorage`, а `LocalFileStorage` створюється всередині нього й окремим біном не реєструється. Тому обійти перевірку прав неможливо. Для білдів обчислюється SHA-256, а самі файли віддає лише `FileController`.

| Що додати | Де |
|---|---|
| Нову методологію | реалізація `MethodologyFactory`, значення в `Methodology`, `@Bean` в `AppConfig` |
| Нове правило статусу | нащадок `StatusChangeHandler`, `setNext()` у потрібних фабриках |
| Новий канал сповіщень | реалізація `NotificationChannel` + `@Bean` в `AppConfig` |
| Інше сховище файлів | нова реалізація `FileStorage` у методі `AppConfig.fileStorage()` |
| Нову мітку картки | запис у `StyleCatalog` + CSS-клас у `main.css` |

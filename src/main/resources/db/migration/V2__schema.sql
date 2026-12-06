CREATE TABLE users (
                       id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                       email         VARCHAR(255) NOT NULL,
                       password_hash VARCHAR(255) NOT NULL,
                       full_name     VARCHAR(150) NOT NULL,
                       created_at    TIMESTAMP    NOT NULL DEFAULT now(),
                       CONSTRAINT uq_users_email UNIQUE (email)
);

CREATE TABLE projects (
                          id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                          name        VARCHAR(150) NOT NULL,
                          description TEXT,
                          methodology VARCHAR(10),
                          status      VARCHAR(10)  NOT NULL DEFAULT 'DRAFT',
                          start_date  DATE,
                          end_date    DATE,
                          created_at  TIMESTAMP    NOT NULL DEFAULT now(),
                          CONSTRAINT ck_projects_methodology CHECK (methodology IN ('AGILE', 'KANBAN', 'RUP')),
                          CONSTRAINT ck_projects_status      CHECK (status IN ('DRAFT', 'ACTIVE', 'ARCHIVED')),
                          CONSTRAINT ck_projects_dates       CHECK (end_date >= start_date)
);

CREATE TABLE project_members (
                                 project_id BIGINT      NOT NULL REFERENCES projects (id) ON DELETE CASCADE,
                                 user_id    BIGINT      NOT NULL REFERENCES users (id),
                                 role       VARCHAR(10) NOT NULL,
                                 joined_at  TIMESTAMP   NOT NULL DEFAULT now(),
                                 PRIMARY KEY (project_id, user_id),
                                 CONSTRAINT ck_members_role CHECK (role IN ('MANAGER', 'DEVELOPER', 'TESTER', 'OBSERVER'))
);

CREATE INDEX ix_members_user ON project_members (user_id);

CREATE TABLE iterations (
                            id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                            project_id  BIGINT       NOT NULL REFERENCES projects (id) ON DELETE CASCADE,
                            name        VARCHAR(100) NOT NULL,
                            phase       VARCHAR(15),
                            goal        TEXT,
                            start_date  DATE         NOT NULL,
                            end_date    DATE         NOT NULL,
                            state       VARCHAR(10)  NOT NULL DEFAULT 'PLANNED',
                            is_archived BOOLEAN      NOT NULL DEFAULT false,
                            CONSTRAINT uq_iterations_project_name UNIQUE (project_id, name),
                            CONSTRAINT ck_iterations_phase CHECK (phase IN ('INCEPTION', 'ELABORATION', 'CONSTRUCTION', 'TRANSITION')),
                            CONSTRAINT ck_iterations_state CHECK (state IN ('PLANNED', 'ACTIVE', 'CLOSED')),
                            CONSTRAINT ck_iterations_dates CHECK (end_date >= start_date),
    -- Заборона перетину періодів неархівних спринтів одного проєкту
    -- Потребує розширення btree_gist (міграція V1).
                            CONSTRAINT ex_iterations_sprint_overlap EXCLUDE USING gist (
        project_id WITH =,
        daterange(start_date, end_date, '[]') WITH &&
    ) WHERE (phase IS NULL AND NOT is_archived)
);

CREATE TABLE task_statuses (
                               id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                               project_id  BIGINT      NOT NULL REFERENCES projects (id) ON DELETE CASCADE,
                               name        VARCHAR(50) NOT NULL,
                               position    INT         NOT NULL,
                               wip_limit   INT,
                               category    VARCHAR(12) NOT NULL,
                               is_archived BOOLEAN     NOT NULL DEFAULT false,
                               CONSTRAINT ck_statuses_wip      CHECK (wip_limit > 0),
                               CONSTRAINT ck_statuses_category CHECK (category IN ('TODO', 'IN_PROGRESS', 'IN_REVIEW', 'DONE'))
);

-- Унікальність назви та порядку лише серед неархівних колонок (часткові індекси)
CREATE UNIQUE INDEX uq_statuses_project_name
    ON task_statuses (project_id, name) WHERE NOT is_archived;
CREATE UNIQUE INDEX uq_statuses_project_position
    ON task_statuses (project_id, position) WHERE NOT is_archived;

CREATE TABLE tasks (
                       id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                       status_id      BIGINT       NOT NULL REFERENCES task_statuses (id),
                       iteration_id   BIGINT       REFERENCES iterations (id) ON DELETE SET NULL,
                       parent_id      BIGINT       REFERENCES tasks (id) ON DELETE SET NULL,
                       reporter_id    BIGINT       NOT NULL REFERENCES users (id),
                       title          VARCHAR(200) NOT NULL,
                       description    TEXT         NOT NULL,
                       task_type      VARCHAR(10)  NOT NULL,
                       priority       VARCHAR(10)  NOT NULL DEFAULT 'MEDIUM',
                       estimate_hours NUMERIC(5, 1),
                       due_date       DATE,
                       position       INT          NOT NULL,
                       created_at     TIMESTAMP    NOT NULL DEFAULT now(),
                       updated_at     TIMESTAMP    NOT NULL DEFAULT now(),
                       CONSTRAINT ck_tasks_type     CHECK (task_type IN ('STORY', 'TASK', 'BUG')),
                       CONSTRAINT ck_tasks_priority CHECK (priority IN ('LOW', 'MEDIUM', 'HIGH')),
                       CONSTRAINT ck_tasks_estimate CHECK (estimate_hours >= 0)
);

-- Дошка: задачі колонки в порядку position
CREATE INDEX ix_tasks_status_position ON tasks (status_id, position);
CREATE INDEX ix_tasks_iteration       ON tasks (iteration_id);
CREATE INDEX ix_tasks_parent          ON tasks (parent_id);
CREATE INDEX ix_tasks_reporter        ON tasks (reporter_id);

CREATE TABLE task_assignees (
                                task_id     BIGINT    NOT NULL REFERENCES tasks (id) ON DELETE CASCADE,
                                user_id     BIGINT    NOT NULL REFERENCES users (id),
                                assigned_at TIMESTAMP NOT NULL DEFAULT now(),
                                PRIMARY KEY (task_id, user_id)
);

CREATE INDEX ix_assignees_user ON task_assignees (user_id);

CREATE TABLE task_status_history (
                                     id           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                                     task_id      BIGINT    NOT NULL REFERENCES tasks (id) ON DELETE CASCADE,
                                     to_status_id BIGINT    NOT NULL REFERENCES task_statuses (id),
                                     changed_by   BIGINT    NOT NULL REFERENCES users (id),
                                     changed_at   TIMESTAMP NOT NULL DEFAULT now()
);

CREATE INDEX ix_history_task ON task_status_history (task_id, changed_at);

CREATE TABLE comments (
                          id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                          task_id    BIGINT    NOT NULL REFERENCES tasks (id) ON DELETE CASCADE,
                          author_id  BIGINT    NOT NULL REFERENCES users (id),
                          body       TEXT      NOT NULL,
                          created_at TIMESTAMP NOT NULL DEFAULT now(),
                          edited_at  TIMESTAMP
);

CREATE INDEX ix_comments_task ON comments (task_id, created_at);

CREATE TABLE attachments (
                             id           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                             task_id      BIGINT       NOT NULL REFERENCES tasks (id) ON DELETE CASCADE,
                             uploaded_by  BIGINT       NOT NULL REFERENCES users (id),
                             file_name    VARCHAR(255) NOT NULL,
                             storage_path VARCHAR(500) NOT NULL,
                             content_type VARCHAR(100) NOT NULL,
                             size_bytes   BIGINT       NOT NULL,
                             uploaded_at  TIMESTAMP    NOT NULL DEFAULT now(),
                             CONSTRAINT uq_attachments_path UNIQUE (storage_path),
                             CONSTRAINT ck_attachments_size CHECK (size_bytes >= 0)
);

CREATE INDEX ix_attachments_task ON attachments (task_id);

CREATE TABLE versions (
                          id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                          project_id     BIGINT      NOT NULL REFERENCES projects (id) ON DELETE CASCADE,
                          version_number VARCHAR(30) NOT NULL,
                          description    TEXT,
                          released_at    TIMESTAMP,
                          created_by     BIGINT      NOT NULL REFERENCES users (id),
    -- Унікальність номера версії в межах проєкту
                          CONSTRAINT uq_versions_project_number UNIQUE (project_id, version_number)
);

CREATE TABLE version_files (
                               id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                               version_id      BIGINT       NOT NULL REFERENCES versions (id) ON DELETE CASCADE,
                               uploaded_by     BIGINT       NOT NULL REFERENCES users (id),
                               file_name       VARCHAR(255) NOT NULL,
                               platform        VARCHAR(50),
                               storage_path    VARCHAR(500) NOT NULL,
                               size_bytes      BIGINT       NOT NULL,
                               checksum_sha256 CHAR(64)     NOT NULL,
                               uploaded_at     TIMESTAMP    NOT NULL DEFAULT now(),
                               CONSTRAINT uq_version_files_path UNIQUE (storage_path),
                               CONSTRAINT ck_version_files_size CHECK (size_bytes >= 0)
);

CREATE INDEX ix_version_files_version ON version_files (version_id);

CREATE TABLE task_versions (
                               task_id    BIGINT      NOT NULL REFERENCES tasks (id) ON DELETE CASCADE,
                               version_id BIGINT      NOT NULL REFERENCES versions (id) ON DELETE CASCADE,
                               relation   VARCHAR(12) NOT NULL,
                               PRIMARY KEY (task_id, version_id, relation),
                               CONSTRAINT ck_task_versions_relation CHECK (relation IN ('FOUND_IN', 'FIXED_IN', 'INCLUDED_IN'))
);

CREATE INDEX ix_task_versions_version ON task_versions (version_id);

CREATE TABLE notifications (
                               id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                               user_id    BIGINT      NOT NULL REFERENCES users (id) ON DELETE CASCADE,
                               task_id    BIGINT      REFERENCES tasks (id) ON DELETE CASCADE,
                               event_type VARCHAR(20) NOT NULL,
                               message    TEXT        NOT NULL,
                               is_read    BOOLEAN     NOT NULL DEFAULT false,
                               created_at TIMESTAMP   NOT NULL DEFAULT now(),
                               CONSTRAINT ck_notifications_event CHECK (event_type IN ('TASK_ASSIGNED', 'STATUS_CHANGED', 'COMMENT_ADDED'))
);

CREATE INDEX ix_notifications_user ON notifications (user_id, is_read, created_at DESC);

CREATE TABLE methodology_changes (
                                     id               BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                                     project_id       BIGINT      NOT NULL REFERENCES projects (id) ON DELETE CASCADE,
                                     from_methodology VARCHAR(10),
                                     to_methodology   VARCHAR(10) NOT NULL,
                                     changed_by       BIGINT      NOT NULL REFERENCES users (id),
                                     moved_tasks      INT         NOT NULL,
                                     changed_at       TIMESTAMP   NOT NULL DEFAULT now(),
                                     CONSTRAINT ck_mc_from  CHECK (from_methodology IN ('AGILE', 'KANBAN', 'RUP')),
                                     CONSTRAINT ck_mc_to    CHECK (to_methodology IN ('AGILE', 'KANBAN', 'RUP')),
                                     CONSTRAINT ck_mc_moved CHECK (moved_tasks >= 0)
);

CREATE INDEX ix_mc_project ON methodology_changes (project_id, changed_at);

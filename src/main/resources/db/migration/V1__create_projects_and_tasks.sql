CREATE TABLE projects (
    id          UUID          PRIMARY KEY,
    name        VARCHAR(80)   NOT NULL,
    description VARCHAR(500),
    created_at  TIMESTAMP     NOT NULL,
    updated_at  TIMESTAMP     NOT NULL
);

CREATE TABLE tasks (
    id          UUID          PRIMARY KEY,
    project_id  UUID          NOT NULL REFERENCES projects (id) ON DELETE CASCADE,
    title       VARCHAR(120)  NOT NULL,
    description VARCHAR(2000),
    status      VARCHAR(20)   NOT NULL CHECK (status IN ('TODO', 'IN_PROGRESS', 'DONE')),
    priority    VARCHAR(10)   NOT NULL CHECK (priority IN ('LOW', 'MEDIUM', 'HIGH')),
    due_date    DATE,
    created_at  TIMESTAMP     NOT NULL,
    updated_at  TIMESTAMP     NOT NULL
);

-- Task lists are always read per project, optionally filtered by status or priority.
-- Each index also serves project-only lookups through its leading column.
CREATE INDEX idx_tasks_project_status ON tasks (project_id, status);
CREATE INDEX idx_tasks_project_priority ON tasks (project_id, priority);

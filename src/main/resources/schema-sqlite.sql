CREATE TABLE IF NOT EXISTS clients (
                                       id INTEGER PRIMARY KEY AUTOINCREMENT,
                                       full_name TEXT NOT NULL,
                                       phone TEXT,
                                       email TEXT,
                                       address TEXT
);

CREATE TABLE IF NOT EXISTS projects (
                                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                                        name TEXT NOT NULL,
                                        description TEXT,
                                        status TEXT NOT NULL DEFAULT 'PLANNED'
);

CREATE TABLE IF NOT EXISTS tasks (
                                     id INTEGER PRIMARY KEY AUTOINCREMENT,
                                     project_id INTEGER NOT NULL REFERENCES projects(id),
    title TEXT NOT NULL,
    status TEXT NOT NULL DEFAULT 'TODO',
    assignee TEXT,
    due_date TEXT
    );

CREATE TABLE IF NOT EXISTS project_clients (
                                               project_id INTEGER REFERENCES projects(id) ON DELETE CASCADE,
    client_id INTEGER REFERENCES clients(id),
    PRIMARY KEY (project_id, client_id)
    );
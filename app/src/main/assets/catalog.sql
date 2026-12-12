CREATE TABLE lessons(
    id TEXT PRIMARY KEY NOT NULL, document TEXT, subject TEXT NOT NULL, topic TEXT NOT NULL,
    step TEXT, updated INTEGER, note TEXT DEFAULT '', run TEXT DEFAULT ''
);
CREATE TABLE cards(
    id TEXT PRIMARY KEY NOT NULL, job TEXT NOT NULL REFERENCES lessons(id),
    kind TEXT NOT NULL CHECK(kind IN ('term','quiz')),
    question TEXT NOT NULL, answer TEXT NOT NULL, source TEXT,
    version INTEGER NOT NULL CHECK(version>0), state TEXT NOT NULL, changed INTEGER
);
CREATE INDEX by_lesson ON cards(job, state);
CREATE TABLE assessment(
    card TEXT PRIMARY KEY NOT NULL REFERENCES cards(id),
    format TEXT NOT NULL CHECK(format IN ('term','single','multi','text','number','review')),
    difficulty INTEGER NOT NULL CHECK(difficulty BETWEEN 1 AND 5),
    explanation TEXT NOT NULL, unit TEXT NOT NULL, tolerance REAL NOT NULL CHECK(tolerance>=0)
);
CREATE TABLE choices(
    card TEXT NOT NULL REFERENCES cards(id), position INTEGER NOT NULL, label TEXT NOT NULL,
    correct INTEGER NOT NULL CHECK(correct IN (0,1)), PRIMARY KEY(card,position), UNIQUE(card,label)
);
CREATE TABLE accepted_answers(
    card TEXT NOT NULL REFERENCES cards(id), value TEXT NOT NULL, PRIMARY KEY(card,value)
);
CREATE TABLE key_points(
    card TEXT NOT NULL REFERENCES cards(id), position INTEGER NOT NULL, label TEXT NOT NULL,
    PRIMARY KEY(card,position)
);
CREATE TABLE point_terms(
    card TEXT NOT NULL, position INTEGER NOT NULL, value TEXT NOT NULL,
    PRIMARY KEY(card,position,value), FOREIGN KEY(card,position) REFERENCES key_points(card,position)
);
PRAGMA user_version=1;

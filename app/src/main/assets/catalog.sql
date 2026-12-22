CREATE TABLE exercise (
 id TEXT PRIMARY KEY, area TEXT NOT NULL, topic TEXT NOT NULL, module TEXT NOT NULL, field INTEGER,
 exam TEXT NOT NULL, skill TEXT NOT NULL, family TEXT NOT NULL, activity TEXT NOT NULL,
 level INTEGER NOT NULL CHECK(level BETWEEN 1 AND 5), kind TEXT NOT NULL, prompt TEXT UNIQUE NOT NULL,
 solution TEXT NOT NULL, why TEXT NOT NULL, details TEXT NOT NULL, origin TEXT NOT NULL
);
CREATE INDEX course ON exercise(area,topic,level);
CREATE INDEX transfer ON exercise(skill,family);
CREATE TABLE rush (
 subject TEXT NOT NULL, prompt TEXT NOT NULL, right TEXT NOT NULL, wrong TEXT NOT NULL,
 PRIMARY KEY(subject,prompt,right,wrong)
);
CREATE TABLE code (
 subject TEXT NOT NULL, word TEXT NOT NULL, meaning TEXT NOT NULL, PRIMARY KEY(subject,word)
);
CREATE TABLE term (word TEXT PRIMARY KEY, meaning TEXT NOT NULL);
PRAGMA user_version=1;

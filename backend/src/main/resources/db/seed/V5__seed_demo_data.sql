-- =====================================================================
-- V5 - DEMO SEED DATA
-- Lives in db/seed, NOT db/migration: the H2 test suite only loads
-- db/migration and its integration tests expect an empty database.
--
-- Users are NOT created here. They come from Keycloak (created on first
-- login) and must already exist in app_user with these ids:
--   1 = Coach One   (coach1@example.com)
--   2 = Coach Two   (coach2@example.com)
--   3 = Student One (student1@example.com)
--   4 = Student Two (student2@example.com)
-- If they don't, this migration fails on the foreign keys.
--
-- Seed ids start at 1 so they never clash with rows created by the app.
--   PAST    Java Bootcamp Spring 2026          4 courses  Coach One
--   ACTIVE  Java Bootcamp Fall 2026            4 courses  Coach One
--   ACTIVE  Git & Agile Crash Course Fall 2026 1 course   Coach Two
--   ACTIVE  QA & DevOps Track Fall 2026        2 courses  Coach Two
--   ACTIVE  Java Bootcamp Winter 2026          nothing    Coach One
--   FUTURE  Java Bootcamp Spring 2027          nothing    Coach Two
-- Student One and Two are enrolled in the 4 classes that have courses.
-- =====================================================================

-- ---------------------------------------------------------------- courses
INSERT INTO course (id, name)
VALUES (1, 'Java Fundamentals');
INSERT INTO course (id, name)
VALUES (2, 'Databases & SQL');
INSERT INTO course (id, name)
VALUES (3, 'Spring Boot');
INSERT INTO course (id, name)
VALUES (4, 'Angular Frontend');
INSERT INTO course (id, name)
VALUES (5, 'Git & Agile Workflow');
INSERT INTO course (id, name)
VALUES (6, 'Testing & TDD');
INSERT INTO course (id, name)
VALUES (7, 'DevOps & Deployment');

-- ---------------------------------------------------------------- modules
INSERT INTO module (id, name)
VALUES (1, 'Java Basics'),
       (2, 'Object-Oriented Programming'),
       (3, 'Relational Modeling'),
       (4, 'SQL Queries'),
       (5, 'Spring Core'),
       (6, 'Spring Data & Security'),
       (7, 'TypeScript & Angular Basics'),
       (8, 'Angular in Practice'),
       (9, 'Version Control with Git'),
       (10, 'Agile Practices'),
       (11, 'Unit Testing'),
       (12, 'Mocking'),
       (13, 'Test-Driven Development'),
       (14, 'Docker'),
       (15, 'CI/CD'),
       (16, 'Cloud Deployment');

-- ---------------------------------------------------------------- course -> module
INSERT INTO course_module (id, course_id, module_id, position)
VALUES (1, 1, 1, 1),
       (2, 1, 2, 2),
       (3, 2, 3, 1),
       (4, 2, 4, 2),
       (5, 3, 5, 1),
       (6, 3, 6, 2),
       (7, 4, 7, 1),
       (8, 4, 8, 2),
       (9, 5, 9, 1),
       (10, 5, 10, 2),
       (11, 6, 11, 1),
       (12, 6, 12, 2),
       (13, 6, 13, 3),
       (14, 7, 14, 1),
       (15, 7, 15, 2),
       (16, 7, 16, 3);

-- ---------------------------------------------------------------- sub-modules
INSERT INTO sub_module (id, name, module_id, position)
VALUES (1, 'Variables & Types', 1, 1),
       (2, 'Control Flow', 1, 2),
       (3, 'Classes & Objects', 2, 1),
       (4, 'Inheritance & Polymorphism', 2, 2),
       (5, 'ER Diagrams', 3, 1),
       (6, 'Normalization', 3, 2),
       (7, 'Basic Queries', 4, 1),
       (8, 'Joins & Subqueries', 4, 2),
       (9, 'Dependency Injection', 5, 1),
       (10, 'REST Controllers', 5, 2),
       (11, 'JPA & Repositories', 6, 1),
       (12, 'Security with Keycloak', 6, 2),
       (13, 'TypeScript Essentials', 7, 1),
       (14, 'Components', 7, 2),
       (15, 'Routing & Forms', 8, 1),
       (16, 'HTTP & State', 8, 2),
       (17, 'Git Basics', 9, 1),
       (18, 'Collaboration', 9, 2),
       (19, 'Scrum Fundamentals', 10, 1),
       (20, 'Kanban & Retrospectives', 10, 2),
       (21, 'JUnit 5', 11, 1),
       (22, 'Mockito', 12, 1),
       (23, 'Red-Green-Refactor', 13, 1),
       (24, 'Containers', 14, 1),
       (25, 'GitHub Actions', 15, 1),
       (26, 'AWS Basics', 16, 1);

-- ---------------------------------------------------------------- codelabs
INSERT INTO codelab (id, name, sub_module_id, position)
VALUES (1, 'Hello World', 1, 1),
       (2, 'Primitive Types', 1, 2),
       (3, 'String Manipulation', 1, 3),
       (4, 'FizzBuzz', 2, 1),
       (5, 'Loops Exercise', 2, 2),
       (6, 'Switch Expressions', 2, 3),
       (7, 'Guessing Game', 2, 4),
       (8, 'Bank Account', 3, 1),
       (9, 'Encapsulation Drill', 3, 2),
       (10, 'Shapes Hierarchy', 4, 1),
       (11, 'Interfaces in Practice', 4, 2),
       (12, 'Zoo Simulator', 4, 3),
       (13, 'Library ERD', 5, 1),
       (14, 'Normalize the Invoice', 6, 1),
       (15, 'Normal Forms Quiz', 6, 2),
       (16, 'SELECT Basics', 7, 1),
       (17, 'Filtering & Sorting', 7, 2),
       (18, 'Aggregations', 7, 3),
       (19, 'Inner vs Outer Joins', 8, 1),
       (20, 'Subquery Challenge', 8, 2),
       (21, 'Wire the Beans', 9, 1),
       (22, 'Profiles & Config', 9, 2),
       (23, 'First Endpoint', 10, 1),
       (24, 'Validation & Errors', 10, 2),
       (25, 'OpenAPI Docs', 10, 3),
       (26, 'Pagination', 10, 4),
       (27, 'Entity Mapping', 11, 1),
       (28, 'Custom Queries', 11, 2),
       (29, 'Flyway Migrations', 11, 3),
       (30, 'Secure an Endpoint', 12, 1),
       (31, 'Types & Interfaces', 13, 1),
       (32, 'Generics Drill', 13, 2),
       (33, 'Component Tree', 14, 1),
       (34, 'Inputs & Outputs', 14, 2),
       (35, 'Pipes', 14, 3),
       (36, 'Router Setup', 15, 1),
       (37, 'Reactive Forms', 15, 2),
       (38, 'HttpClient Service', 16, 1),
       (39, 'Signals Store', 16, 2),
       (40, 'Interceptors', 16, 3),
       (41, 'Error Handling', 16, 4),
       (42, 'Init & Commit', 17, 1),
       (43, 'Branching', 17, 2),
       (44, 'Undoing Changes', 17, 3),
       (45, 'Pull Requests', 18, 1),
       (46, 'Merge Conflicts', 18, 2),
       (47, 'Rebasing', 18, 3),
       (48, 'Write User Stories', 19, 1),
       (49, 'Sprint Planning', 19, 2),
       (50, 'Estimation Poker', 19, 3),
       (51, 'Kanban Board', 20, 1),
       (52, 'Run a Retro', 20, 2),
       (53, 'Definition of Done', 20, 3),
       (54, 'Calculator Tests', 21, 1),
       (55, 'Mock a Repository', 22, 1),
       (56, 'String Calculator Kata', 23, 1),
       (57, 'Dockerize the API', 24, 1),
       (58, 'Build Pipeline', 25, 1),
       (59, 'Deploy to EC2', 26, 1);

-- ---------------------------------------------------------------- classes
INSERT INTO school_class (id, name, start_date, end_date)
VALUES (1, 'Java Bootcamp Spring 2026', DATE '2026-01-12', DATE '2026-06-26'),
       (2, 'Java Bootcamp Fall 2026', DATE '2026-09-07', DATE '2027-02-26'),
       (3, 'Git & Agile Crash Course Fall 2026', DATE '2026-10-05', DATE '2027-01-29'),
       (4, 'QA & DevOps Track Fall 2026', DATE '2026-09-21', DATE '2027-03-19'),
       (5, 'Java Bootcamp Winter 2026', DATE '2026-12-01', DATE '2027-05-28'),
       (6, 'Java Bootcamp Spring 2027', DATE '2027-02-01', DATE '2027-07-02');

-- ---------------------------------------------------------------- coaches (app_user 1 = Coach One, 2 = Coach Two)
INSERT INTO class_coach (class_id, coach_id)
VALUES (1, 1),
       (2, 1),
       (3, 2),
       (4, 2),
       (5, 1),
       (6, 2);

-- ---------------------------------------------------------------- class -> course
INSERT INTO class_course (id, class_id, course_id, position)
VALUES (1, 1, 1, 1),
       (2, 1, 2, 2),
       (3, 1, 3, 3),
       (4, 1, 4, 4),
       (5, 2, 1, 1),
       (6, 2, 2, 2),
       (7, 2, 3, 3),
       (8, 2, 4, 4),
       (9, 3, 5, 1),
       (10, 4, 6, 1),
       (11, 4, 7, 2);

-- ---------------------------------------------------------------- enrollments (app_user 3 = Student One, 4 = Student Two; left_at NULL so they count)
INSERT INTO class_enrollment (id, student_id, class_id, joined_at, left_at)
VALUES (1, 3, 1, DATE '2026-01-12', NULL),
       (2, 4, 1, DATE '2026-01-12', NULL),
       (3, 3, 2, DATE '2026-09-07', NULL),
       (4, 4, 2, DATE '2026-09-07', NULL),
       (5, 3, 3, DATE '2026-10-05', NULL),
       (6, 4, 3, DATE '2026-10-05', NULL),
       (7, 3, 4, DATE '2026-09-21', NULL),
       (8, 4, 4, DATE '2026-09-21', NULL);
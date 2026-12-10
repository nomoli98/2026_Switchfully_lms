-- =====================================================================
-- V6 - RESET ID SEQUENCES AFTER THE DEMO SEED
-- V5 inserts rows with explicit ids, which does not move the identity
-- sequences. Without this, the next row the app creates gets id 1, 2, 3...
-- and fails with "duplicate key value violates unique constraint".
-- Each sequence is moved to max(id) + 1 of its table.
-- =====================================================================

SELECT setval(pg_get_serial_sequence('course', 'id'),           COALESCE((SELECT MAX(id) FROM course), 0) + 1,           false);
SELECT setval(pg_get_serial_sequence('module', 'id'),           COALESCE((SELECT MAX(id) FROM module), 0) + 1,           false);
SELECT setval(pg_get_serial_sequence('course_module', 'id'),    COALESCE((SELECT MAX(id) FROM course_module), 0) + 1,    false);
SELECT setval(pg_get_serial_sequence('sub_module', 'id'),       COALESCE((SELECT MAX(id) FROM sub_module), 0) + 1,       false);
SELECT setval(pg_get_serial_sequence('codelab', 'id'),          COALESCE((SELECT MAX(id) FROM codelab), 0) + 1,          false);
SELECT setval(pg_get_serial_sequence('school_class', 'id'),     COALESCE((SELECT MAX(id) FROM school_class), 0) + 1,     false);
SELECT setval(pg_get_serial_sequence('class_course', 'id'),     COALESCE((SELECT MAX(id) FROM class_course), 0) + 1,     false);
SELECT setval(pg_get_serial_sequence('class_enrollment', 'id'), COALESCE((SELECT MAX(id) FROM class_enrollment), 0) + 1, false);
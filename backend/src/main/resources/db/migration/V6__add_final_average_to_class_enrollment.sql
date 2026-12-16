-- The student's average when the class ended. NULL while the class is not finished.
ALTER TABLE class_enrollment
    ADD COLUMN final_average INTEGER;

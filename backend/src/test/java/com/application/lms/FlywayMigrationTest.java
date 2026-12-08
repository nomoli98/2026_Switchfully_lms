package com.application.lms;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.junit.jupiter.params.provider.CsvSource;


import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class FlywayMigrationTest {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @ParameterizedTest
    @ValueSource(strings = {
            "app_user", "school_class", "class_coach", "class_enrollment",
            "course", "class_course", "module", "course_module",
            "sub_module", "codelab", "codelab_progress", "codelab_comment"
    })
    void migrationCreatesTable(String tableName) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM information_schema.tables WHERE table_schema = 'lms' AND table_name = ?",
                Integer.class, tableName);

        assertThat(count).isEqualTo(1);
    }


    @ParameterizedTest
    @CsvSource({
            "course_module, course_module_unique",
            "class_course, class_course_unique",
            "codelab_progress, codelab_progress_unique"
    })
    void migrationCreatesUniqueConstraint(String tableName, String constraintName) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM information_schema.table_constraints "
                        + "WHERE table_schema = 'lms' AND table_name = ? "
                        + "AND constraint_name = ? AND constraint_type = 'UNIQUE'",
                Integer.class, tableName, constraintName);

        assertThat(count).isEqualTo(1);
    }
}

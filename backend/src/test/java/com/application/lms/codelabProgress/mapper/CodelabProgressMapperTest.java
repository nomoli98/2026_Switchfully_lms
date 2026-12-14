package com.application.lms.codelabProgress.mapper;

import com.application.lms.classEnrollment.domain.ClassEnrollment;
import com.application.lms.codelab.domain.Codelab;
import com.application.lms.codelabProgress.domain.CodelabProgress;
import com.application.lms.codelabProgress.domain.CodelabProgressStatusEnum;
import com.application.lms.codelabProgress.dtos.CodelabProgressResponseDto;
import com.application.lms.schoolClass.domain.SchoolClass;
import com.application.lms.user.domain.User;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashSet;

import static org.assertj.core.api.Assertions.assertThat;

class CodelabProgressMapperTest {

    private final CodelabProgressMapper mapper = new CodelabProgressMapper();

    @Test
    void toDto_takesTheProgressStudentClassAndCodelabIds() {
        CodelabProgress progress = progress(5L, 1L, 10L, 100L, CodelabProgressStatusEnum.BUSY);

        CodelabProgressResponseDto dto = mapper.toDto(progress);

        assertThat(dto).isEqualTo(new CodelabProgressResponseDto(5L, 1L, 10L, 100L, "BUSY"));
    }

    @Test
    void toDto_progressNotSavedYet_hasNoProgressId() {
        CodelabProgress progress = progress(null, 1L, 10L, 100L, CodelabProgressStatusEnum.BUSY);

        assertThat(mapper.toDto(progress).progressId()).isNull();
    }

    @ParameterizedTest
    @EnumSource(CodelabProgressStatusEnum.class)
    void toDto_usesTheNameOfTheStatus_soTheFrontendCanSendItBack(CodelabProgressStatusEnum status) {
        CodelabProgressResponseDto dto = mapper.toDto(progress(5L, 1L, 10L, 100L, status));

        assertThat(dto.status()).isEqualTo(status.name());
        assertThat(CodelabProgressStatusEnum.valueOf(dto.status())).isEqualTo(status);
    }

    private CodelabProgress progress(Long progressId, Long studentId, Long classId, Long codelabId,
                                     CodelabProgressStatusEnum status) {
        User student = new User(studentId, "kc-student", "anna@example.com", "Anna");
        SchoolClass schoolClass = new SchoolClass("Java", LocalDate.of(2027, 1, 1), LocalDate.of(2027, 6, 1), new HashSet<>());
        ReflectionTestUtils.setField(schoolClass, "id", classId);
        ClassEnrollment enrollment = new ClassEnrollment(student, schoolClass, LocalDate.of(2026, 12, 9), null);
        Codelab codelab = new Codelab("Hello world", null, 1L);
        ReflectionTestUtils.setField(codelab, "id", codelabId);
        CodelabProgress progress = new CodelabProgress(enrollment, codelab, status, LocalDateTime.of(2026, 12, 9, 10, 0));
        ReflectionTestUtils.setField(progress, "id", progressId);
        return progress;
    }
}

package com.application.lms.courseModule.mcp;

import com.application.lms.courseModule.service.CourseModuleService;
import com.application.lms.learningModule.dtos.LearningModuleSummaryResponseDto;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CourseModuleToolsTest {

    @Mock
    private CourseModuleService courseModuleService;

    @InjectMocks
    private CourseModuleTools tools;

    @Test
    void assignModulesToCourse_delegatesWithIdsInOrder() {
        List<LearningModuleSummaryResponseDto> modules = List.of(
                new LearningModuleSummaryResponseDto(5L, "Streams", 2L, 1L),
                new LearningModuleSummaryResponseDto(4L, "OOP", 3L, 2L));
        when(courseModuleService.assignModules(1L, List.of(5L, 4L))).thenReturn(modules);

        assertThat(tools.assignModulesToCourse(1L, List.of(5L, 4L))).isEqualTo(modules);
    }

    @Test
    void removeModuleFromCourse_delegatesAndConfirms() {
        String result = tools.removeModuleFromCourse(1L, 5L);

        verify(courseModuleService).removeModule(1L, 5L);
        assertThat(result).contains("Module 5").contains("course 1");
    }
}
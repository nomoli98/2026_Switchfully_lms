package com.application.lms.learningModule.mapper;

import com.application.lms.course.domain.Course;
import com.application.lms.course.dtos.CourseRequestDto;
import com.application.lms.course.dtos.CourseResponseDto;
import com.application.lms.course.dtos.CourseSummaryResponseDto;
import com.application.lms.learningModule.domain.LearningModule;
import com.application.lms.learningModule.dtos.LearningModuleRequestDto;
import com.application.lms.learningModule.dtos.LearningModuleResponseDto;
import com.application.lms.learningModule.dtos.LearningModuleSummaryResponseDto;
import org.springframework.stereotype.Component;

@Component
public class LearningModuleMapper {

    public LearningModuleResponseDto toDto(LearningModule learningModule) {
        return new LearningModuleResponseDto(
                learningModule.getId(),
                learningModule.getName()
        );
    }

    public LearningModuleSummaryResponseDto toSummaryDto(LearningModule learningModule,
                                                         Long subModuleCount,
                                                         Integer position) {

        return new LearningModuleSummaryResponseDto(
                learningModule.getId(),
                learningModule.getName(),
                subModuleCount,
                position
        );
    }

    public LearningModule toDomain(LearningModuleRequestDto learningModuleRequestDto) {
        return new LearningModule(
                learningModuleRequestDto.name()
        );
    }
}

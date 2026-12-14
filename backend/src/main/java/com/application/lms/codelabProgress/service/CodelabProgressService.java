package com.application.lms.codelabProgress.service;

import com.application.lms.classEnrollment.domain.ClassEnrollment;
import com.application.lms.codelab.domain.Codelab;
import com.application.lms.codelabProgress.domain.CodelabProgress;
import com.application.lms.codelabProgress.domain.CodelabProgressStatusEnum;
import com.application.lms.codelabProgress.dtos.CodelabProgressResponseDto;
import com.application.lms.codelabProgress.dtos.CodelabProgressUpdateRequestDto;
import com.application.lms.codelabProgress.mapper.CodelabProgressMapper;
import com.application.lms.codelabProgress.repository.CodelabProgressRepository;
import com.application.lms.exception.notFound.CodelabProgressNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

@Transactional
@Service
@Validated
public class CodelabProgressService {
    private final CodelabProgressRepository codelabProgressRepository;
    private final CodelabProgressMapper codelabProgressMapper;
    private final Clock clock;

    public CodelabProgressService(CodelabProgressRepository codelabProgressRepository,
                                  CodelabProgressMapper codelabProgressMapper, Clock clock) {
        this.codelabProgressRepository = codelabProgressRepository;
        this.codelabProgressMapper = codelabProgressMapper;
        this.clock = clock;
    }

    public void createCodelabsProgress(ClassEnrollment enrollment, Codelab codelab) {
        CodelabProgress progress = new CodelabProgress(
                enrollment, codelab, CodelabProgressStatusEnum.NOT_STARTED, LocalDateTime.now(clock)
        );
        codelabProgressRepository.save(progress);
    }

    public CodelabProgressResponseDto updateCodelabProgress(Long codelabProgressId,
                                                            CodelabProgressUpdateRequestDto requestDto) {
        CodelabProgress existingCodelabProgress = codelabProgressRepository.findById(
                                                                                   codelabProgressId)
                                                                           .orElseThrow(() -> new CodelabProgressNotFoundException(
                                                                                   codelabProgressId));
        existingCodelabProgress.changeStatus(requestDto.statusEnum(), LocalDateTime.now(clock));
        return codelabProgressMapper.toDto(existingCodelabProgress);
    }

    public List<CodelabProgressResponseDto> getAllProgressesByStudent(Long studentId) {
        List<CodelabProgress> progresses
                = codelabProgressRepository.getAllByClassEnrollment_Student_Id(studentId);
        return progresses.stream().map(codelabProgressMapper::toDto).toList();
    }

    public List<CodelabProgressResponseDto> getAllProgressesByStudentKeycloakId(String studentId) {
        List<CodelabProgress> progresses
                = codelabProgressRepository.getAllByClassEnrollment_Student_KeycloakId(studentId);
        return progresses.stream().map(codelabProgressMapper::toDto).toList();
    }

    public List<CodelabProgressResponseDto> getAllProgressesByCoach(Long coachId) {
        List<CodelabProgress> progresses
                = codelabProgressRepository.getAllByClassEnrollment_SchoolClass_Coaches_IdAndClassEnrollment_LeftAtIsNull(
                coachId);
        return progresses.stream().map(codelabProgressMapper::toDto).toList();
    }

    public List<CodelabProgressResponseDto> getAllProgressesByCoachKeycloakId(String coachId) {
        List<CodelabProgress> progresses
                = codelabProgressRepository.findDistinctByClassEnrollment_SchoolClass_Coaches_KeycloakIdAndClassEnrollment_LeftAtIsNull(
                coachId);
        return progresses.stream().map(codelabProgressMapper::toDto).toList();
    }

    public List<CodelabProgressResponseDto> getAllProgressesByCodelabs(Long codelabId) {
        List<CodelabProgress> progresses
                = codelabProgressRepository.getAllByCodelab_IdAndClassEnrollment_LeftAtIsNullOrderByClassEnrollment_SchoolClass_NameAsc(
                codelabId);
        return progresses.stream().map(codelabProgressMapper::toDto).toList();
    }

    public List<CodelabProgressResponseDto> getAllProgressesBySchoolClass(Long schoolClassId) {
        List<CodelabProgress> progresses
                = codelabProgressRepository.getAllByClassEnrollment_SchoolClass_IdAndClassEnrollment_LeftAtIsNull(
                schoolClassId);
        return progresses.stream().map(codelabProgressMapper::toDto).toList();
    }
}

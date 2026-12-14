package com.application.lms.classEnrollment.service;

import com.application.lms.classEnrollment.domain.ClassEnrollment;
import com.application.lms.classEnrollment.dtos.ClassEnrollmentResponseDto;
import com.application.lms.classEnrollment.mapper.ClassEnrollmentMapper;
import com.application.lms.classEnrollment.repository.ClassEnrollmentRepository;
import com.application.lms.codelab.domain.Codelab;
import com.application.lms.codelab.service.CodelabService;
import com.application.lms.codelabProgress.service.CodelabProgressService;
import com.application.lms.exception.ConflictException;
import com.application.lms.exception.notFound.ClassNotFoundException;
import com.application.lms.exception.notFound.StudentNotFoundException;
import com.application.lms.schoolClass.domain.SchoolClass;
import com.application.lms.schoolClass.repository.SchoolClassRepository;
import com.application.lms.user.domain.User;
import com.application.lms.user.repository.UserRepository;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Service
@Transactional
public class ClassEnrollmentService {

    private final UserRepository userRepository;
    private final SchoolClassRepository schoolClassRepository;
    private final ClassEnrollmentRepository classEnrollmentRepository;
    private final CodelabProgressService codelabProgressService;
    private final CodelabService codelabService;
    private final ClassEnrollmentMapper classEnrollmentMapper;
    private final Clock clock;

    public ClassEnrollmentService(UserRepository userRepository,
                                  SchoolClassRepository schoolClassRepository,
                                  ClassEnrollmentRepository classEnrollmentRepository,
                                  CodelabProgressService codelabProgressService,
                                  CodelabService codelabService,
                                  ClassEnrollmentMapper classEnrollmentMapper,
                                  Clock clock) {
        this.userRepository = userRepository;
        this.schoolClassRepository = schoolClassRepository;
        this.classEnrollmentRepository = classEnrollmentRepository;
        this.codelabProgressService = codelabProgressService;
        this.codelabService = codelabService;
        this.classEnrollmentMapper = classEnrollmentMapper;
        this.clock = clock;
    }

    public Optional<ClassEnrollmentResponseDto> getCurrentEnrollment(String studentKeycloakId) {
        return classEnrollmentRepository.findByStudent_KeycloakIdAndLeftAtIsNull(studentKeycloakId)
                                        .map(classEnrollmentMapper::toDto);
    }

    /**
     * Puts the student in the given class. If the student is already in another class,
     * the old enrollment is closed (leftAt = today) so the history is kept.
     */
    public ClassEnrollmentResponseDto enrollStudent(String studentKeycloakId, Long classId) {
        User student = userRepository.findByKeycloakId(studentKeycloakId)
                                     .orElseThrow(() -> new StudentNotFoundException(
                                             studentKeycloakId));
        SchoolClass schoolClass = schoolClassRepository.findById(classId)
                                                       .orElseThrow(() -> new ClassNotFoundException(
                                                               classId));
        LocalDate today = LocalDate.now(clock);

        if (!schoolClass.getStartDate().isAfter(today)) {
            throw new ConflictException("Class " + classId + " has already started");
        }

        Optional<ClassEnrollment> current
                = classEnrollmentRepository.findByStudent_KeycloakIdAndLeftAtIsNull(
                studentKeycloakId);
        if (current.isPresent() && current.get().getSchoolClass().getId().equals(classId)) {
            return classEnrollmentMapper.toDto(current.get());
        }
        current.ifPresent(enrollment -> enrollment.leave(today));

        ClassEnrollment classEnrollment = new ClassEnrollment(student, schoolClass, today, null);

        classEnrollmentRepository.save(
                new ClassEnrollment(student, schoolClass, today, null));

        List<Codelab> codelabs = codelabService.getAllCodelabBySchoolClass(schoolClass.getId());
        for (Codelab codelab : codelabs) {
            codelabProgressService.createCodelabsProgress(classEnrollment, codelab);
        }

        return classEnrollmentMapper.toDto(classEnrollment);
    }
}

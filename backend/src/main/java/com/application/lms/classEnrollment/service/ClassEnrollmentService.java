package com.application.lms.classEnrollment.service;

import com.application.lms.classEnrollment.domain.ClassEnrollment;
import com.application.lms.classEnrollment.dtos.ClassEnrollmentResponseDto;
import com.application.lms.classEnrollment.mapper.ClassEnrollmentMapper;
import com.application.lms.classEnrollment.repository.ClassEnrollmentRepository;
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

@Service
@Transactional
public class ClassEnrollmentService {

    private final UserRepository userRepository;
    private final SchoolClassRepository schoolClassRepository;
    private final ClassEnrollmentRepository classEnrollmentRepository;
    private final ClassEnrollmentMapper classEnrollmentMapper;
    private final Clock clock;

    public ClassEnrollmentService(UserRepository userRepository,
                                  SchoolClassRepository schoolClassRepository,
                                  ClassEnrollmentRepository classEnrollmentRepository,
                                  ClassEnrollmentMapper classEnrollmentMapper, Clock clock) {
        this.userRepository = userRepository;
        this.schoolClassRepository = schoolClassRepository;
        this.classEnrollmentRepository = classEnrollmentRepository;
        this.classEnrollmentMapper = classEnrollmentMapper;
        this.clock = clock;
    }

    public ClassEnrollmentResponseDto enrollStudent(String studentKeycloakId, Long classId) {

        User student = userRepository.findByKeycloakId(studentKeycloakId).orElseThrow(() -> new StudentNotFoundException(studentKeycloakId));
        SchoolClass schoolClass = schoolClassRepository.findById(classId).orElseThrow(() -> new ClassNotFoundException(classId));

        ClassEnrollment classEnrollment = new ClassEnrollment(student, schoolClass, LocalDate.now(clock), null);
        return classEnrollmentMapper.toDto(classEnrollmentRepository.save(classEnrollment));
    }
}

package com.application.lms.schoolClass.service;

import com.application.lms.classEnrollment.repository.ClassEnrollmentRepository;
import com.application.lms.exception.CoachNotFoundException;
import com.application.lms.schoolClass.domain.SchoolClass;
import com.application.lms.schoolClass.dtos.SchoolClassSummaryResponseDto;
import com.application.lms.schoolClass.mappers.SchoolClassMapper;
import com.application.lms.schoolClass.repository.SchoolClassRepository;
import com.application.lms.user.domain.User;
import com.application.lms.user.repository.UserRepository;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Transactional
@Service
public class SchoolClassService {

    private final SchoolClassRepository schoolClassRepository;
    private final UserRepository userRepository;
    private final ClassEnrollmentRepository classEnrollmentRepository;
    private final SchoolClassMapper schoolClassMapper;
    private final Clock clock;

    public SchoolClassService(SchoolClassRepository schoolClassRepository,
                              UserRepository userRepository,
                              ClassEnrollmentRepository classEnrollmentRepository,
                              SchoolClassMapper schoolClassMapper,
                              Clock clock) {
        this.schoolClassRepository = schoolClassRepository;
        this.userRepository = userRepository;
        this.classEnrollmentRepository = classEnrollmentRepository;
        this.schoolClassMapper = schoolClassMapper;
        this.clock = clock;
    }

    public List<SchoolClassSummaryResponseDto> getAllClassesByCoach(String keycloakId) {
        List<SchoolClassSummaryResponseDto> responseClasses = new ArrayList<>();
        User coach = userRepository.findByKeycloakId(keycloakId)
                                   .orElseThrow(() -> new CoachNotFoundException(keycloakId));
        List<SchoolClass> classes = schoolClassRepository.findAllByCoachesKeycloakId(keycloakId);

        for (SchoolClass schoolClass : classes) {
            Long studentCount = classEnrollmentRepository.countBySchoolClass_IdAndLeftAtIsNull(schoolClass.getId());
            int courseCount = schoolClass.getClassCourses().size();
            int coachCount = schoolClass.getCoaches().size();
            boolean active = !schoolClass.getEndDate().isBefore(LocalDate.now(clock));
            SchoolClassSummaryResponseDto responseClass = schoolClassMapper.toDto(schoolClass,
                                                                                  studentCount,
                                                                                  courseCount,
                                                                                  coachCount,
                                                                                  active);
            responseClasses.add(responseClass);
        }
        return responseClasses;
    }


}

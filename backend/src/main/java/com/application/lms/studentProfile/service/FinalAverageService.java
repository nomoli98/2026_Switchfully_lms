package com.application.lms.studentProfile.service;

import com.application.lms.classEnrollment.domain.ClassEnrollment;
import com.application.lms.classEnrollment.repository.ClassEnrollmentRepository;
import com.application.lms.codelab.repository.CodelabRepository;
import com.application.lms.codelabProgress.domain.CodelabProgressStatusEnum;
import com.application.lms.codelabProgress.dtos.SubModuleCodelabCount;
import com.application.lms.codelabProgress.repository.CodelabProgressRepository;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;

import static com.application.lms.codelabProgress.utils.AveragesCodelabsProgress.toPercentage;

@Service
@Transactional
public class FinalAverageService {

    private final ClassEnrollmentRepository classEnrollmentRepository;
    private final CodelabProgressRepository codelabProgressRepository;
    private final CodelabRepository codelabRepository;
    private final Clock clock;

    public FinalAverageService(ClassEnrollmentRepository classEnrollmentRepository,
                               CodelabProgressRepository codelabProgressRepository,
                               CodelabRepository codelabRepository,
                               Clock clock) {
        this.classEnrollmentRepository = classEnrollmentRepository;
        this.codelabProgressRepository = codelabProgressRepository;
        this.codelabRepository = codelabRepository;
        this.clock = clock;
    }

    /**
     * Runs every night, just after midnight, so a class is saved the night after its last day.
     * A night that was missed (server down) is caught up by the next run.
     */
    @Scheduled(cron = "0 5 0 * * *")
    public void saveFinalAveragesOfEndedClasses() {
        classEnrollmentRepository.findAllBySchoolClass_EndDateBeforeAndFinalAverageIsNull(LocalDate.now(clock))
                                 .forEach(enrollment -> enrollment.saveFinalAverage(calculateAverage(enrollment)));
    }

    /** The saved average, or the live one as long as the nightly job has not run. */
    @Transactional(readOnly = true)
    public int getFinalAverage(ClassEnrollment enrollment) {
        Integer saved = enrollment.getFinalAverage();
        return saved != null ? saved : calculateAverage(enrollment);
    }

    private int calculateAverage(ClassEnrollment enrollment) {
        Long classId = enrollment.getSchoolClass().getId();
        long done = codelabProgressRepository.countInClassForEnrollment(
                enrollment.getId(), classId, CodelabProgressStatusEnum.DONE);
        long total = codelabRepository.countPerSubModuleInClass(classId)
                                      .stream()
                                      .mapToLong(SubModuleCodelabCount::count)
                                      .sum();
        return toPercentage(done, total);
    }
}

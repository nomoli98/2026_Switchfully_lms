package com.application.lms.codelabProgress.mcp;

import com.application.lms.codelabProgress.domain.CodelabProgressStatusEnum;
import com.application.lms.codelabProgress.dtos.ClassProgressDto;
import com.application.lms.codelabProgress.dtos.CodelabProgressResponseDto;
import com.application.lms.codelabProgress.dtos.CodelabProgressUpdateRequestDto;
import com.application.lms.codelabProgress.dtos.StudentProgressOverviewDto;
import com.application.lms.codelabProgress.service.CodelabProgressService;
import com.application.lms.config.CurrentUser;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class CodelabProgressTools {

    private final CodelabProgressService codelabProgressService;
    private final CurrentUser currentUser;

    public CodelabProgressTools(CodelabProgressService codelabProgressService, CurrentUser currentUser) {
        this.codelabProgressService = codelabProgressService;
        this.currentUser = currentUser;
    }

    // ---------- student ----------

    @McpTool(name = "update_my_codelab_progress",
            description = "Student only. Sets the logged-in student's status for one codelab of their current class. "
                    + "Get the codelab id from find_codelabs_by_name. The browser shows the new status after a refresh. "
                    + "Confirm codelab and status with the user before calling.",
            annotations = @McpTool.McpAnnotations(readOnlyHint = false, destructiveHint = false, idempotentHint = true))
    public CodelabProgressResponseDto updateMyCodelabProgress(
            @McpToolParam(description = "Id of the codelab, from find_codelabs_by_name", required = true) Long codelabId,
            @McpToolParam(description = "New status", required = true) CodelabProgressStatusEnum status) {
        return codelabProgressService.updateMyCodelabProgress(codelabId, currentUser.keycloakId(),
                new CodelabProgressUpdateRequestDto(status));
    }

    @McpTool(name = "list_my_codelab_progress",
            description = "Student only. Lists the logged-in student's status per codelab (codelabId and status). "
                    + "Also contains rows of classes the student left: only use rows whose classId is the current "
                    + "class (from get_my_class_enrollment). Use it to answer 'which codelabs haven't I started yet?'.",
            annotations = @McpTool.McpAnnotations(readOnlyHint = true, destructiveHint = false))
    public List<CodelabProgressResponseDto> listMyCodelabProgress() {
        return codelabProgressService.getAllProgressesByStudentKeycloakId(currentUser.keycloakId());
    }

    @McpTool(name = "get_my_progress_overview",
            description = "Student only. Returns the logged-in student's progress in their current class: codelabs "
                    + "done, total and percentage, for the whole class and per course, module and sub-module.",
            annotations = @McpTool.McpAnnotations(readOnlyHint = true, destructiveHint = false))
    public StudentProgressOverviewDto getMyProgressOverview() {
        return codelabProgressService.getMyProgress(currentUser.keycloakId());
    }

    // ---------- coach ----------

    @McpTool(name = "get_my_classes_progress",
            description = "Coach only. For every class the logged-in coach teaches: the average percentage of codelabs "
                    + "done, and the percentage per active student.",
            annotations = @McpTool.McpAnnotations(readOnlyHint = true, destructiveHint = false))
    public List<ClassProgressDto> getMyClassesProgress() {
        return codelabProgressService.getProgressOfCoachClasses(currentUser.keycloakId());
    }

    @McpTool(name = "get_class_progress",
            description = "Coach only. For one class: the average percentage of codelabs done, and per active student "
                    + "(studentId, name) the percentage done. Percentages are rounded, so 0 can also mean a few codelabs "
                    + "out of many: to know who finished no codelab at all, check list_class_codelab_progress for "
                    + "students without any DONE status.",
            annotations = @McpTool.McpAnnotations(readOnlyHint = true, destructiveHint = false))
    public ClassProgressDto getClassProgress(
            @McpToolParam(description = "Id of the class, from list_my_classes", required = true) Long classId) {
        return codelabProgressService.getClassProgress(classId);
    }

    @McpTool(name = "get_student_progress",
            description = "Coach only. Returns one student's progress in one class: codelabs done, total and "
                    + "percentage, for the whole class and per course, module and sub-module.",
            annotations = @McpTool.McpAnnotations(readOnlyHint = true, destructiveHint = false))
    public StudentProgressOverviewDto getStudentProgress(
            @McpToolParam(description = "Id of the class, from list_my_classes", required = true) Long classId,
            @McpToolParam(description = "Id of the student, from get_class_progress", required = true) Long studentId) {
        return codelabProgressService.getStudentProgress(classId, studentId);
    }

    @McpTool(name = "list_class_codelab_progress",
            description = "Coach only. Lists every status of every active student of one class: studentId, codelabId "
                    + "and status. Use it for 'who is STUCK' or 'who needs feedback'; get student names from "
                    + "get_class_progress.",
            annotations = @McpTool.McpAnnotations(readOnlyHint = true, destructiveHint = false))
    public List<CodelabProgressResponseDto> listClassCodelabProgress(
            @McpToolParam(description = "Id of the class, from list_my_classes", required = true) Long classId) {
        return codelabProgressService.getAllProgressesBySchoolClass(classId);
    }

    @McpTool(name = "list_codelab_progress",
            description = "Coach only. Lists the status of every active student for one codelab, across all classes "
                    + "(classId, studentId, status). Use it for 'who is stuck on Streams?'.",
            annotations = @McpTool.McpAnnotations(readOnlyHint = true, destructiveHint = false))
    public List<CodelabProgressResponseDto> listCodelabProgress(
            @McpToolParam(description = "Id of the codelab, from find_codelabs_by_name", required = true) Long codelabId) {
        return codelabProgressService.getAllProgressesByCodelabs(codelabId);
    }

    @McpTool(name = "list_student_codelab_progress",
            description = "Coach only. Lists all statuses of one student (codelabId, classId, status), including "
                    + "classes they left.",
            annotations = @McpTool.McpAnnotations(readOnlyHint = true, destructiveHint = false))
    public List<CodelabProgressResponseDto> listStudentCodelabProgress(
            @McpToolParam(description = "Id of the student, from get_class_progress", required = true) Long studentId) {
        return codelabProgressService.getAllProgressesByStudent(studentId);
    }
}
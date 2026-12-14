package com.application.lms.schoolClass.mcp;

import com.application.lms.config.CurrentUser;
import com.application.lms.schoolClass.dtos.SchoolClassOverviewResponseDto;
import com.application.lms.schoolClass.dtos.SchoolClassRequestDto;
import com.application.lms.schoolClass.dtos.SchoolClassResponseDto;
import com.application.lms.schoolClass.dtos.SchoolClassSummaryResponseDto;
import com.application.lms.schoolClass.dtos.UpdateClassNameRequestDto;
import com.application.lms.schoolClass.service.SchoolClassService;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.List;

@Component
public class SchoolClassTools {

    private final SchoolClassService schoolClassService;
    private final CurrentUser currentUser;

    public SchoolClassTools(SchoolClassService schoolClassService, CurrentUser currentUser) {
        this.schoolClassService = schoolClassService;
        this.currentUser = currentUser;
    }

    // ---------- coach ----------

    @McpTool(name = "list_my_classes",
            description = "Coach only. Lists the classes the logged-in coach teaches, with dates, number of active "
                    + "students, courses and coaches, and status (PAST, ACTIVE or FUTURE).",
            annotations = @McpTool.McpAnnotations(readOnlyHint = true, destructiveHint = false))
    public List<SchoolClassSummaryResponseDto> listMyClasses() {
        return schoolClassService.getAllClassesByCoach(currentUser.keycloakId());
    }

    @McpTool(name = "list_all_classes",
            description = "Coach only. Lists every class of the school, sorted by start date, with counts and status. "
                    + "Use it to find a class id from its name.",
            annotations = @McpTool.McpAnnotations(readOnlyHint = true, destructiveHint = false))
    public List<SchoolClassSummaryResponseDto> listAllClasses() {
        return schoolClassService.getAllClasses();
    }

    @McpTool(name = "create_class",
            description = "Coach only. Creates a new class; the logged-in coach becomes its coach. "
                    + "Dates are ISO format (YYYY-MM-DD) and the end date must be after the start date. "
                    + "If the user gives relative dates ('next Monday'), ask for exact dates. "
                    + "Confirm name and dates with the user before calling.",
            annotations = @McpTool.McpAnnotations(readOnlyHint = false, destructiveHint = false))
    public SchoolClassResponseDto createClass(
            @McpToolParam(description = "Class name, max 100 characters, e.g. 'Java 2027 Spring'", required = true) String name,
            @McpToolParam(description = "First day of the class, YYYY-MM-DD", required = true) String startDate,
            @McpToolParam(description = "Last day of the class, YYYY-MM-DD", required = true) String endDate) {
        SchoolClassRequestDto requestDto = new SchoolClassRequestDto(name, LocalDate.parse(startDate), LocalDate.parse(endDate));
        return schoolClassService.createSchoolClass(requestDto, currentUser.keycloakId());
    }

    @McpTool(name = "rename_class",
            description = "Coach only. Changes the name of an existing class.",
            annotations = @McpTool.McpAnnotations(readOnlyHint = false, destructiveHint = false, idempotentHint = true))
    public SchoolClassResponseDto renameClass(
            @McpToolParam(description = "Id of the class, from list_my_classes or list_all_classes", required = true) Long classId,
            @McpToolParam(description = "New name, max 100 characters", required = true) String newName) {
        return schoolClassService.updateClass(classId, new UpdateClassNameRequestDto(newName));
    }

    // ---------- student ----------

    @McpTool(name = "list_my_enrolled_classes",
            description = "Student only. Lists the classes the logged-in student follows or followed (past, active "
                    + "and future), sorted by start date.",
            annotations = @McpTool.McpAnnotations(readOnlyHint = true, destructiveHint = false))
    public List<SchoolClassSummaryResponseDto> listMyEnrolledClasses() {
        return schoolClassService.getAllClassesByStudent(currentUser.keycloakId());
    }

    @McpTool(name = "list_future_classes",
            description = "Student only. Lists classes that have not started yet, with their dates and coaches. "
                    + "Use it to find the class id for enroll_me_in_class.",
            annotations = @McpTool.McpAnnotations(readOnlyHint = true, destructiveHint = false))
    public List<SchoolClassResponseDto> listFutureClasses() {
        return schoolClassService.getAllFutureClasses();
    }

    // ---------- both ----------

    @McpTool(name = "get_class",
            description = "Students and coaches. Returns one class with its dates and coaches.",
            annotations = @McpTool.McpAnnotations(readOnlyHint = true, destructiveHint = false))
    public SchoolClassResponseDto getSchoolClass(
            @McpToolParam(description = "Id of the class", required = true) Long classId) {
        return schoolClassService.getClassById(classId);
    }

    @McpTool(name = "get_class_overview",
            description = "Students and coaches. Returns one class with its coaches and its active students "
                    + "(students who left are not included).",
            annotations = @McpTool.McpAnnotations(readOnlyHint = true, destructiveHint = false))
    public SchoolClassOverviewResponseDto getClassOverview(
            @McpToolParam(description = "Id of the class", required = true) Long classId) {
        return schoolClassService.getClassOverviewById(classId);
    }
}
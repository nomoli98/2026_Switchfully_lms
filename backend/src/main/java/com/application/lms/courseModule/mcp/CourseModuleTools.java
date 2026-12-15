package com.application.lms.courseModule.mcp;

import com.application.lms.courseModule.service.CourseModuleService;
import com.application.lms.learningModule.dtos.LearningModuleSummaryResponseDto;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class CourseModuleTools {

    private final CourseModuleService courseModuleService;

    public CourseModuleTools(CourseModuleService courseModuleService) {
        this.courseModuleService = courseModuleService;
    }

    @McpTool(name = "assign_modules_to_course",
            description = "Coach only. Adds one or more learning modules to the end of a course, in the given order, "
                    + "and returns all modules of the course in order. Get the course id from list_courses and the "
                    + "module ids from list_learning_modules. Fails if a module is already in that course.",
            annotations = @McpTool.McpAnnotations(readOnlyHint = false, destructiveHint = false))
    public List<LearningModuleSummaryResponseDto> assignModulesToCourse(
            @McpToolParam(description = "Id of the course, from list_courses", required = true) Long courseId,
            @McpToolParam(description = "Ids of the modules to add, in order", required = true) List<Long> moduleIds) {
        return courseModuleService.assignModules(courseId, moduleIds);
    }

    @McpTool(name = "remove_module_from_course",
            description = "Coach only. Removes a learning module from a course (the module itself is kept). "
                    + "The remaining modules are renumbered. Confirm with the user before calling.",
            annotations = @McpTool.McpAnnotations(readOnlyHint = false, destructiveHint = true, idempotentHint = false))
    public String removeModuleFromCourse(
            @McpToolParam(description = "Id of the course, from list_courses", required = true) Long courseId,
            @McpToolParam(description = "Id of the module to remove", required = true) Long moduleId) {
        courseModuleService.removeModule(courseId, moduleId);
        return "Module " + moduleId + " was removed from course " + courseId + ".";
    }
}
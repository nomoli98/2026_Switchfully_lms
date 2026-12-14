package com.application.lms.learningModule.mcp;

import com.application.lms.learningModule.dtos.LearningModuleListingResponseDto;
import com.application.lms.learningModule.dtos.LearningModuleRequestDto;
import com.application.lms.learningModule.dtos.LearningModuleResponseDto;
import com.application.lms.learningModule.dtos.LearningModuleSummaryResponseDto;
import com.application.lms.learningModule.dtos.UpdateLearningModuleNameRequestDto;
import com.application.lms.learningModule.service.LearningModuleService;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class LearningModuleTools {

    private final LearningModuleService learningModuleService;

    public LearningModuleTools(LearningModuleService learningModuleService) {
        this.learningModuleService = learningModuleService;
    }

    @McpTool(name = "list_learning_modules",
            description = "Coach only. Lists every learning module, sorted by name, with its id, name and number of "
                    + "sub-modules. Use it to find a module id from its name.",
            annotations = @McpTool.McpAnnotations(readOnlyHint = true, destructiveHint = false))
    public List<LearningModuleListingResponseDto> listLearningModules() {
        return learningModuleService.getAllLearningModulesAsListing();
    }

    @McpTool(name = "list_modules_of_course",
            description = "Students and coaches. Lists the learning modules of one course in their order (position), "
                    + "with the number of sub-modules each.",
            annotations = @McpTool.McpAnnotations(readOnlyHint = true, destructiveHint = false))
    public List<LearningModuleSummaryResponseDto> listModulesOfCourse(
            @McpToolParam(description = "Id of the course", required = true) Long courseId) {
        return learningModuleService.getAllLearningModulesByCourse(courseId);
    }

    @McpTool(name = "get_learning_module",
            description = "Students and coaches. Returns one learning module (id and name).",
            annotations = @McpTool.McpAnnotations(readOnlyHint = true, destructiveHint = false))
    public LearningModuleResponseDto getLearningModule(
            @McpToolParam(description = "Id of the module, from list_learning_modules or list_modules_of_course",
                    required = true) Long learningModuleId) {
        return learningModuleService.getLearningModuleById(learningModuleId);
    }

    @McpTool(name = "create_learning_module",
            description = "Coach only. Creates a new learning module that is not yet in any course "
                    + "(use assign_modules_to_course for that). Confirm the name with the user before calling.",
            annotations = @McpTool.McpAnnotations(readOnlyHint = false, destructiveHint = false))
    public LearningModuleResponseDto createLearningModule(
            @McpToolParam(description = "Module name, max 100 characters, e.g. 'Streams'", required = true) String name) {
        return learningModuleService.createLearningModule(new LearningModuleRequestDto(name));
    }

    @McpTool(name = "rename_learning_module",
            description = "Coach only. Changes the name of an existing learning module. The new name shows up in "
                    + "every course that contains the module.",
            annotations = @McpTool.McpAnnotations(readOnlyHint = false, destructiveHint = false, idempotentHint = true))
    public LearningModuleResponseDto renameLearningModule(
            @McpToolParam(description = "Id of the module, from list_learning_modules", required = true) Long learningModuleId,
            @McpToolParam(description = "New name, max 100 characters", required = true) String newName) {
        return learningModuleService.updateLearningModule(learningModuleId, new UpdateLearningModuleNameRequestDto(newName));
    }
}
package com.application.lms.subModule.mcp;

import com.application.lms.subModule.dtos.*;
import com.application.lms.subModule.service.SubModuleService;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class SubModuleTools {

    private final SubModuleService subModuleService;

    public SubModuleTools(SubModuleService subModuleService) {
        this.subModuleService = subModuleService;
    }

    // ---------- reads ----------

    @McpTool(name = "list_submodules",
            description = "Coach only. Lists every sub-module, sorted by name, with its id, name and number of codelabs, "
                    + "assigned to a module or not. Use it to find a sub-module id from its name.",
            annotations = @McpTool.McpAnnotations(readOnlyHint = true, destructiveHint = false))
    public List<SubModuleListingResponseDto> listSubModules() {
        return subModuleService.getAllSubModulesAsListing();
    }

    @McpTool(name = "list_submodules_of_module",
            description = "Students and coaches. Lists the sub-modules of one learning module in their order (position), "
                    + "with the number of codelabs each.",
            annotations = @McpTool.McpAnnotations(readOnlyHint = true, destructiveHint = false))
    public List<SubModuleSummaryResponseDto> listSubModulesOfModule(
            @McpToolParam(description = "Id of the learning module, from list_modules_of_course or list_learning_modules",
                    required = true) Long learningModuleId) {
        return subModuleService.getAllSubModulesByLearningModule(learningModuleId);
    }

    @McpTool(name = "list_available_submodules",
            description = "Coach only. Lists sub-modules that are not assigned to any learning module yet. "
                    + "Only these can be used with assign_submodules_to_module.",
            annotations = @McpTool.McpAnnotations(readOnlyHint = true, destructiveHint = false))
    public List<SubModuleSummaryResponseDto> listAvailableSubModules() {
        return subModuleService.getAvailableSubModules();
    }

    @McpTool(name = "get_submodule",
            description = "Students and coaches. Returns one sub-module: id, name and position in its learning module.",
            annotations = @McpTool.McpAnnotations(readOnlyHint = true, destructiveHint = false))
    public SubModuleResponseDto getSubModule(
            @McpToolParam(description = "Id of the sub-module", required = true) Long subModuleId) {
        return subModuleService.getSubModuleById(subModuleId);
    }

    // ---------- writes ----------

    @McpTool(name = "create_submodule",
            description = "Coach only. Creates a new sub-module. If a learning module id is given, it is added at the "
                    + "end of that module; otherwise it stays unassigned. Confirm the name with the user first.",
            annotations = @McpTool.McpAnnotations(readOnlyHint = false, destructiveHint = false))
    public SubModuleResponseDto createSubModule(
            @McpToolParam(description = "Sub-module name, max 100 characters, e.g. 'Collections'", required = true) String name,
            @McpToolParam(description = "Optional id of the learning module to add it to", required = false) Long learningModuleId) {
        long target = learningModuleId == null ? 0L : learningModuleId;
        return subModuleService.createSubModule(new SubModuleRequestDto(name, target));
    }

    @McpTool(name = "rename_submodule",
            description = "Coach only. Changes the name of an existing sub-module.",
            annotations = @McpTool.McpAnnotations(readOnlyHint = false, destructiveHint = false, idempotentHint = true))
    public SubModuleResponseDto renameSubModule(
            @McpToolParam(description = "Id of the sub-module, from list_submodules", required = true) Long subModuleId,
            @McpToolParam(description = "New name, max 100 characters", required = true) String newName) {
        return subModuleService.updateSubModuleName(subModuleId, new UpdateSubModuleNameRequestDto(newName));
    }

    @McpTool(name = "assign_submodules_to_module",
            description = "Coach only. Adds one or more unassigned sub-modules to the end of a learning module, in the "
                    + "given order, and returns all sub-modules of that module. Get the ids from "
                    + "list_available_submodules. Fails if a sub-module is already in a module.",
            annotations = @McpTool.McpAnnotations(readOnlyHint = false, destructiveHint = false))
    public List<SubModuleSummaryResponseDto> assignSubModulesToModule(
            @McpToolParam(description = "Id of the learning module", required = true) Long learningModuleId,
            @McpToolParam(description = "Ids of the sub-modules to add, in order", required = true) List<Long> subModuleIds) {
        return subModuleService.assignSubModules(learningModuleId, new AssignSubModulesRequestDto(subModuleIds));
    }

    @McpTool(name = "unassign_submodule_from_module",
            description = "Coach only. Removes a sub-module from its learning module (the sub-module and its codelabs "
                    + "are kept and it becomes available). The remaining sub-modules are renumbered. "
                    + "Confirm with the user first.",
            annotations = @McpTool.McpAnnotations(readOnlyHint = false, destructiveHint = true, idempotentHint = false))
    public String unassignSubModuleFromModule(
            @McpToolParam(description = "Id of the learning module", required = true) Long learningModuleId,
            @McpToolParam(description = "Id of the sub-module to remove", required = true) Long subModuleId) {
        subModuleService.unassignSubModule(learningModuleId, subModuleId);
        return "Sub-module " + subModuleId + " was removed from module " + learningModuleId + ".";
    }
}
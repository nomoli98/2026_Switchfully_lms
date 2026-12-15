package com.application.lms.codelab.mcp;

import com.application.lms.codelab.dtos.AssignCodelabsRequestDto;
import com.application.lms.codelab.dtos.CodelabRequestDto;
import com.application.lms.codelab.dtos.CodelabResponseDto;
import com.application.lms.codelab.dtos.UpdateCodelabNameRequestDto;
import com.application.lms.codelab.service.CodelabService;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class CodelabTools {

    private final CodelabService codelabService;

    public CodelabTools(CodelabService codelabService) {
        this.codelabService = codelabService;
    }

    @McpTool(name = "find_codelabs_by_name",
            description = "Students and coaches. Finds codelabs whose name contains the given text (case-insensitive). "
                    + "Use it to get a codelab id from a name. If several match, ask the user which one.",
            annotations = @McpTool.McpAnnotations(readOnlyHint = true, destructiveHint = false))
    public List<CodelabResponseDto> findCodelabsByName(
            @McpToolParam(description = "Part of the codelab name, e.g. 'Streams'", required = true) String name) {
        return codelabService.findCodelabsByName(name);
    }

    @McpTool(name = "get_codelab",
            description = "Students and coaches. Returns one codelab: id, name and position in its sub-module.",
            annotations = @McpTool.McpAnnotations(readOnlyHint = true, destructiveHint = false))
    public CodelabResponseDto getCodelab(
            @McpToolParam(description = "Id of the codelab, from find_codelabs_by_name", required = true) Long codelabId) {
        return codelabService.getCodelabById(codelabId);
    }

    @McpTool(name = "list_codelabs_of_submodule",
            description = "Students and coaches. Lists the codelabs of one sub-module, in their order (position).",
            annotations = @McpTool.McpAnnotations(readOnlyHint = true, destructiveHint = false))
    public List<CodelabResponseDto> listCodelabsOfSubModule(
            @McpToolParam(description = "Id of the sub-module", required = true) Long subModuleId) {
        return codelabService.getAllCodelabBySubModule(subModuleId);
    }

    @McpTool(name = "list_all_codelabs",
            description = "Coach only. Lists every codelab, sorted by name, assigned or not.",
            annotations = @McpTool.McpAnnotations(readOnlyHint = true, destructiveHint = false))
    public List<CodelabResponseDto> listAllCodelabs() {
        return codelabService.getAllCodelabs();
    }

    @McpTool(name = "list_available_codelabs",
            description = "Coach only. Lists codelabs that are not assigned to any sub-module yet. "
                    + "Only these can be used with assign_codelabs_to_submodule.",
            annotations = @McpTool.McpAnnotations(readOnlyHint = true, destructiveHint = false))
    public List<CodelabResponseDto> listAvailableCodelabs() {
        return codelabService.getAvailableCodelabs();
    }

    @McpTool(name = "create_codelab",
            description = "Coach only. Creates a new codelab. If a sub-module id is given, the codelab is added "
                    + "at the end of that sub-module; otherwise it stays unassigned. Confirm the name with the user first.",
            annotations = @McpTool.McpAnnotations(readOnlyHint = false, destructiveHint = false))
    public CodelabResponseDto createCodelab(
            @McpToolParam(description = "Codelab name, max 100 characters, e.g. 'Streams'", required = true) String name,
            @McpToolParam(description = "Optional id of the sub-module to add it to", required = false) Long subModuleId) {
        long target = subModuleId == null ? 0L : subModuleId;
        return codelabService.createCodelab(new CodelabRequestDto(name, target));
    }

    @McpTool(name = "rename_codelab",
            description = "Coach only. Changes the name of an existing codelab.",
            annotations = @McpTool.McpAnnotations(readOnlyHint = false, destructiveHint = false, idempotentHint = true))
    public CodelabResponseDto renameCodelab(
            @McpToolParam(description = "Id of the codelab, from find_codelabs_by_name", required = true) Long codelabId,
            @McpToolParam(description = "New name, max 100 characters", required = true) String newName) {
        return codelabService.updateCodelabName(codelabId, new UpdateCodelabNameRequestDto(newName));
    }

    @McpTool(name = "assign_codelabs_to_submodule",
            description = "Coach only. Adds one or more unassigned codelabs to the end of a sub-module, in the given order. "
                    + "Get the ids from list_available_codelabs. Fails if a codelab is already in a sub-module.",
            annotations = @McpTool.McpAnnotations(readOnlyHint = false, destructiveHint = false))
    public List<CodelabResponseDto> assignCodelabsToSubModule(
            @McpToolParam(description = "Id of the sub-module", required = true) Long subModuleId,
            @McpToolParam(description = "Ids of the codelabs to add, in order", required = true) List<Long> codelabIds) {
        return codelabService.assignCodelabs(subModuleId, new AssignCodelabsRequestDto(codelabIds));
    }

    @McpTool(name = "unassign_codelab_from_submodule",
            description = "Coach only. Removes a codelab from a sub-module (the codelab itself is kept and becomes available). "
                    + "The remaining codelabs are renumbered. Confirm with the user first.",
            annotations = @McpTool.McpAnnotations(readOnlyHint = false, destructiveHint = true, idempotentHint = false))
    public String unassignCodelabFromSubModule(
            @McpToolParam(description = "Id of the sub-module", required = true) Long subModuleId,
            @McpToolParam(description = "Id of the codelab to remove", required = true) Long codelabId) {
        codelabService.unassignCodelab(subModuleId, codelabId);
        return "Codelab " + codelabId + " was removed from sub-module " + subModuleId + ".";
    }
}
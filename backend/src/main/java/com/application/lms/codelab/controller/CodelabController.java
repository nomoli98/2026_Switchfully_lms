package com.application.lms.codelab.controller;

import com.application.lms.codelab.dtos.AssignCodelabsRequestDto;
import com.application.lms.codelab.dtos.CodelabRequestDto;
import com.application.lms.codelab.dtos.CodelabResponseDto;
import com.application.lms.codelab.dtos.UpdateCodelabNameRequestDto;
import com.application.lms.codelab.service.CodelabService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping(path = "codelabs")
public class CodelabController {
    private final CodelabService codelabService;

    public CodelabController(CodelabService codelabService) {
        this.codelabService = codelabService;
    }

    @GetMapping(path = "/submodules/{id}", produces = "application/json")
    @PreAuthorize("hasAnyAuthority('coach', 'student')")
    public List<CodelabResponseDto> getAllCodelabsBySubModule(@PathVariable("id") Long subModuleId) {
        return codelabService.getAllCodelabBySubModule(subModuleId);
    }

    @PostMapping(consumes = "application/json", produces = "application/json")
    @PreAuthorize("hasAuthority('coach')")
    @ResponseStatus(HttpStatus.CREATED)
    public CodelabResponseDto createCodelab(@Valid @RequestBody CodelabRequestDto requestDto) {
        return codelabService.createCodelab(requestDto);
    }

    @GetMapping(path = "/{id}", produces = "application/json")
    @PreAuthorize("hasAnyAuthority('coach', 'student')")
    public CodelabResponseDto getCodelab(@PathVariable("id") Long codelabId) {
        return codelabService.getCodelabById(codelabId);
    }

    @PutMapping(path = "/{id}", produces = "application/json", consumes = "application/json")
    @PreAuthorize("hasAuthority('coach')")
    public CodelabResponseDto updateCodelab(@PathVariable("id") Long codelabId,
                                                @Valid @RequestBody UpdateCodelabNameRequestDto updateDto) {
        return codelabService.updateCodelabName(codelabId, updateDto);
    }

    @GetMapping(path = "/available", produces = "application/json")
    @PreAuthorize("hasAuthority('coach')")
    public List<CodelabResponseDto> getAvailableCodelabs() {
        return codelabService.getAvailableCodelabs();
    }

    @GetMapping(path = "/all", produces = "application/json")
    @PreAuthorize("hasAuthority('coach')")
    public List<CodelabResponseDto> getAllCodelabs() {
        return codelabService.getAllCodelabs();
    }

    @PostMapping(path = "/submodules/{subModuleId}", consumes = "application/json", produces = "application/json")
    @PreAuthorize("hasAuthority('coach')")
    @ResponseStatus(HttpStatus.CREATED)
    public List<CodelabResponseDto> assignCodelabs(@PathVariable("subModuleId") Long subModuleId,
                                                   @Valid @RequestBody AssignCodelabsRequestDto requestDto) {
        return codelabService.assignCodelabs(subModuleId, requestDto);
    }

    @DeleteMapping(path = "/submodules/{subModuleId}/{codelabId}")
    @PreAuthorize("hasAuthority('coach')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void unassignCodelab(@PathVariable("subModuleId") Long subModuleId,
                                @PathVariable("codelabId") Long codelabId) {
        codelabService.unassignCodelab(subModuleId, codelabId);
    }
}

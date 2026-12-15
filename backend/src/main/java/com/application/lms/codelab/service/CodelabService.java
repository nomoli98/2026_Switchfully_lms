package com.application.lms.codelab.service;

import com.application.lms.codelab.domain.Codelab;
import com.application.lms.codelab.dtos.AssignCodelabsRequestDto;
import com.application.lms.codelab.dtos.CodelabRequestDto;
import com.application.lms.codelab.dtos.CodelabResponseDto;
import com.application.lms.codelab.dtos.UpdateCodelabNameRequestDto;
import com.application.lms.codelab.mapper.CodelabMapper;
import com.application.lms.codelab.repository.CodelabRepository;
import com.application.lms.exception.ConflictException;
import com.application.lms.exception.notFound.CodelabNotFoundException;
import com.application.lms.exception.notFound.CodelabNotInSubModuleException;
import com.application.lms.exception.notFound.SubModuleNotFoundException;
import com.application.lms.subModule.domain.SubModule;
import com.application.lms.subModule.repository.SubModuleRepository;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;

@Transactional
@Service
@Validated
public class CodelabService {

    private final SubModuleRepository subModuleRepository;
    private final CodelabRepository codelabRepository;
    private final CodelabMapper codelabMapper;

    public CodelabService(SubModuleRepository subModuleRepository,
                          CodelabRepository codelabRepository,
                          CodelabMapper codelabMapper) {
        this.subModuleRepository = subModuleRepository;
        this.codelabRepository = codelabRepository;
        this.codelabMapper = codelabMapper;
    }

    @PreAuthorize("hasAnyAuthority('coach', 'student')")
    public List<CodelabResponseDto> getAllCodelabBySubModule(Long subModuleId) {
        List<Codelab> codelabs = codelabRepository.findAllBySubModule_IdOrderByPosition(subModuleId);
        return codelabs.stream()
                       .map(codelabMapper::toDto)
                       .toList();

    }

    public List<Codelab> getAllCodelabBySchoolClass(Long schoolClassId) {
        return codelabRepository.findAllBySchoolClassId(schoolClassId).stream()
                .distinct()
                .toList();
    }

    @PreAuthorize("hasAuthority('coach')")
    public List<CodelabResponseDto> getAllCodelabs() {
        List<Codelab> codelabs = codelabRepository.findAll(Sort.by("name"));
        return codelabMapper.toDto(codelabs);
    }

    @PreAuthorize("hasAuthority('coach')")
    public CodelabResponseDto createCodelab(CodelabRequestDto requestDto) {
        SubModule subModule;
        Long position;
        if (requestDto.subModuleId() > 0) {
            subModule = subModuleRepository.findById(requestDto.subModuleId())
                                           .orElseThrow(() -> new SubModuleNotFoundException(
                                                   requestDto.subModuleId()));
            position = codelabRepository.countBySubModuleId(requestDto.subModuleId()) + 1;
        } else {
            subModule = null;
            position = null;
        }
        Codelab newCodelab = codelabMapper.toDomain(requestDto, subModule, position);
        return codelabMapper.toDto(codelabRepository.save(newCodelab));
    }

    @PreAuthorize("hasAnyAuthority('coach', 'student')")
    public CodelabResponseDto getCodelabById(Long codelabId) {
        Codelab codelab = findById(codelabId);
        return codelabMapper.toDto(codelab);
    }

    @PreAuthorize("hasAuthority('coach')")
    public CodelabResponseDto updateCodelabName(Long codelabId, UpdateCodelabNameRequestDto updateDto) {
        Codelab codelab = findById(codelabId);
        codelab.changeName(updateDto.name().trim());
        return codelabMapper.toDto(codelab);
    }

    private Codelab findById(Long codelabId) {
        return codelabRepository.findById(codelabId)
                                .orElseThrow(() -> new CodelabNotFoundException(codelabId));
    }

    @PreAuthorize("hasAuthority('coach')")
    public List<CodelabResponseDto> getAvailableCodelabs() {
        return codelabRepository.findAllBySubModuleIsNullOrderByNameAsc()
                                .stream()
                                .map(codelabMapper::toDto)
                                .toList();
    }

    @PreAuthorize("hasAuthority('coach')")
    public List<CodelabResponseDto> assignCodelabs(Long subModuleId, AssignCodelabsRequestDto requestDto) {
        SubModule subModule = subModuleRepository.findById(subModuleId)
                                                 .orElseThrow(() -> new SubModuleNotFoundException(subModuleId));

        List<Codelab> codelabsToAssign = new ArrayList<>();
        for (Long codelabId : new LinkedHashSet<>(requestDto.codelabIds())) {
            Codelab codelab = findById(codelabId);
            if (codelab.getSubModule() != null) {
                throw new ConflictException("Codelab " + codelabId + " is already assigned to a sub-module");
            }
            codelabsToAssign.add(codelab);
        }

        long position = codelabRepository.countBySubModuleId(subModuleId);
        for (Codelab codelab : codelabsToAssign) {
            codelab.assignTo(subModule, ++position);
        }
        codelabRepository.flush();

        return getAllCodelabBySubModule(subModuleId);
    }

    @PreAuthorize("hasAuthority('coach')")
    public void unassignCodelab(Long subModuleId, Long codelabId) {
        if (!subModuleRepository.existsById(subModuleId)) {
            throw new SubModuleNotFoundException(subModuleId);
        }
        Codelab codelab = findById(codelabId);
        if (codelab.getSubModule() == null || !codelab.getSubModule().getId().equals(subModuleId)) {
            throw new CodelabNotInSubModuleException(subModuleId, codelabId);
        }
        codelab.unassign();
        codelabRepository.flush();

        List<Codelab> remaining = codelabRepository.findAllBySubModule_IdOrderByPosition(subModuleId);
        for (int index = 0; index < remaining.size(); index++) {
            remaining.get(index).moveTo(index + 1L);
        }
    }

    @PreAuthorize("hasAnyAuthority('coach', 'student')")
    @Transactional(readOnly = true)
    public List<CodelabResponseDto> findCodelabsByName(String name) {
        return codelabMapper.toDto(codelabRepository.findAllByNameContainingIgnoreCaseOrderByNameAsc(name));
    }
}

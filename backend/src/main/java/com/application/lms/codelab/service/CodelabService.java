package com.application.lms.codelab.service;

import com.application.lms.codelab.domain.Codelab;
import com.application.lms.codelab.dtos.CodelabRequestDto;
import com.application.lms.codelab.dtos.CodelabResponseDto;
import com.application.lms.codelab.dtos.UpdateCodelabNameRequestDto;
import com.application.lms.codelab.mapper.CodelabMapper;
import com.application.lms.codelab.repository.CodelabRepository;
import com.application.lms.exception.notFound.CodelabNotFoundException;
import com.application.lms.exception.notFound.SubModuleNotFoundException;
import com.application.lms.subModule.domain.SubModule;
import com.application.lms.subModule.repository.SubModuleRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Transactional
@Service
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

    public List<CodelabResponseDto> getAllCodelabBySubModule(Long subModuleId) {
        List<Codelab> codelabs = codelabRepository.findAllBySubModule_IdOrderByPosition(subModuleId);
        return codelabs.stream()
                .map(codelabMapper::toDto)
                .toList();

    }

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

    public CodelabResponseDto getCodelabById(Long codelabId) {
        Codelab codelab = findById(codelabId);
        return codelabMapper.toDto(codelab);
    }

    public CodelabResponseDto updateCodelabName(Long codelabId, UpdateCodelabNameRequestDto updateDto) {
        Codelab codelab = findById(codelabId);
        codelab.changeName(updateDto.name().trim());
        return codelabMapper.toDto(codelab);
    }

    private Codelab findById(Long codelabId) {
        return codelabRepository.findById(codelabId)
                .orElseThrow(() -> new CodelabNotFoundException(codelabId));
    }
}

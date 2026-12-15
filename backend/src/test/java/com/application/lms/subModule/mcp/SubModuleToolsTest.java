package com.application.lms.subModule.mcp;

import com.application.lms.subModule.dtos.*;
import com.application.lms.subModule.service.SubModuleService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SubModuleToolsTest {

    @Mock
    private SubModuleService subModuleService;

    @InjectMocks
    private SubModuleTools tools;

    @Test
    void listSubModules_usesListingWithCounts() {
        List<SubModuleListingResponseDto> subModules = List.of(new SubModuleListingResponseDto(1L, "Collections", 4L));
        when(subModuleService.getAllSubModulesAsListing()).thenReturn(subModules);

        assertThat(tools.listSubModules()).isEqualTo(subModules);
    }

    @Test
    void listSubModulesOfModule_delegates() {
        List<SubModuleSummaryResponseDto> subModules = List.of(summary());
        when(subModuleService.getAllSubModulesByLearningModule(7L)).thenReturn(subModules);

        assertThat(tools.listSubModulesOfModule(7L)).isEqualTo(subModules);
    }

    @Test
    void listAvailableSubModules_delegates() {
        List<SubModuleSummaryResponseDto> subModules = List.of(summary());
        when(subModuleService.getAvailableSubModules()).thenReturn(subModules);

        assertThat(tools.listAvailableSubModules()).isEqualTo(subModules);
    }

    @Test
    void getSubModule_delegates() {
        SubModuleResponseDto subModule = new SubModuleResponseDto(1L, "Collections", 1L);
        when(subModuleService.getSubModuleById(1L)).thenReturn(subModule);

        assertThat(tools.getSubModule(1L)).isEqualTo(subModule);
    }

    @Test
    void createSubModule_withoutModule_sendsZero() {
        SubModuleResponseDto created = new SubModuleResponseDto(1L, "Collections", null);
        when(subModuleService.createSubModule(new SubModuleRequestDto("Collections", 0L))).thenReturn(created);

        assertThat(tools.createSubModule("Collections", null)).isEqualTo(created);
    }

    @Test
    void createSubModule_withModule_passesModuleId() {
        SubModuleResponseDto created = new SubModuleResponseDto(1L, "Collections", 3L);
        when(subModuleService.createSubModule(new SubModuleRequestDto("Collections", 7L))).thenReturn(created);

        assertThat(tools.createSubModule("Collections", 7L)).isEqualTo(created);
    }

    @Test
    void renameSubModule_buildsUpdateDto() {
        SubModuleResponseDto renamed = new SubModuleResponseDto(1L, "Java Collections", 1L);
        when(subModuleService.updateSubModuleName(1L, new UpdateSubModuleNameRequestDto("Java Collections")))
                .thenReturn(renamed);

        assertThat(tools.renameSubModule(1L, "Java Collections")).isEqualTo(renamed);
    }

    @Test
    void assignSubModulesToModule_buildsRequestDto() {
        List<SubModuleSummaryResponseDto> subModules = List.of(summary());
        when(subModuleService.assignSubModules(7L, new AssignSubModulesRequestDto(List.of(2L, 1L))))
                .thenReturn(subModules);

        assertThat(tools.assignSubModulesToModule(7L, List.of(2L, 1L))).isEqualTo(subModules);
    }

    @Test
    void unassignSubModuleFromModule_delegatesAndConfirms() {
        String result = tools.unassignSubModuleFromModule(7L, 2L);

        verify(subModuleService).unassignSubModule(7L, 2L);
        assertThat(result).contains("Sub-module 2").contains("module 7");
    }

    private static SubModuleSummaryResponseDto summary() {
        return new SubModuleSummaryResponseDto(1L, "Collections", 4L, 1L);
    }
}
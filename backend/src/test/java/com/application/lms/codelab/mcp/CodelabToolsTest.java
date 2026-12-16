package com.application.lms.codelab.mcp;

import com.application.lms.codelab.dtos.CodelabRequestDto;
import com.application.lms.codelab.dtos.CodelabResponseDto;
import com.application.lms.codelab.service.CodelabService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CodelabToolsTest {

    @Mock
    CodelabService codelabService;
    @InjectMocks
    CodelabTools tools;

    @Test
    void createCodelab_withoutSubModule_sendsZero() {
        CodelabResponseDto dto = new CodelabResponseDto(1L, "Streams", null, null);
        when(codelabService.createCodelab(new CodelabRequestDto("Streams", 0L))).thenReturn(dto);

        assertThat(tools.createCodelab("Streams", null)).isEqualTo(dto);
    }

    @Test
    void unassignCodelab_delegatesAndConfirms() {
        String result = tools.unassignCodelabFromSubModule(3L, 8L);

        verify(codelabService).unassignCodelab(3L, 8L);
        assertThat(result).contains("8").contains("3");
    }
}
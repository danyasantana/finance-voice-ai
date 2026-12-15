package com.finance.voice.interfaces.rest;

import com.finance.voice.application.settings.AiSettingsService;
import com.finance.voice.application.settings.AiSettingsView;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(SettingsController.class)
class SettingsControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AiSettingsService aiSettingsService;

    @Test
    void shouldExposeActiveAiModels() throws Exception {
        when(aiSettingsService.current())
                .thenReturn(new AiSettingsView("ollama", "llama3.2", "nomic-embed-text"));

        mockMvc.perform(get("/api/v1/settings/ai"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.provider").value("ollama"))
                .andExpect(jsonPath("$.chatModel").value("llama3.2"))
                .andExpect(jsonPath("$.embeddingModel").value("nomic-embed-text"));
    }
}

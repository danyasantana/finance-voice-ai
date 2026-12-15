package com.finance.voice.interfaces.rest;

import com.finance.voice.application.moderation.ModerationService;
import com.finance.voice.application.moderation.ModerationVerdict;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ModerationController.class)
class ModerationControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ModerationService moderationService;

    @Test
    void shouldReturnApprovedVerdict() throws Exception {
        when(moderationService.check("olá"))
                .thenReturn(new ModerationVerdict(true, null, List.of()));

        mockMvc.perform(post("/api/v1/moderation/check")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"text\":\"olá\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.approved").value(true))
                .andExpect(jsonPath("$.categories.length()").value(0));
    }

    @Test
    void shouldReturnRejectedVerdictWithCategories() throws Exception {
        when(moderationService.check("spam"))
                .thenReturn(new ModerationVerdict(false, "Spam", List.of("spam")));

        mockMvc.perform(post("/api/v1/moderation/check")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"text\":\"spam\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.approved").value(false))
                .andExpect(jsonPath("$.reason").value("Spam"))
                .andExpect(jsonPath("$.categories[0]").value("spam"));
    }

    @Test
    void shouldRejectBlankText() throws Exception {
        mockMvc.perform(post("/api/v1/moderation/check")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"text\":\"  \"}"))
                .andExpect(status().isBadRequest());
    }
}

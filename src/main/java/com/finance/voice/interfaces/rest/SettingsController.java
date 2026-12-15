package com.finance.voice.interfaces.rest;

import com.finance.voice.application.settings.AiSettingsService;
import com.finance.voice.interfaces.rest.dto.AiSettingsResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/settings")
public class SettingsController {

    private final AiSettingsService aiSettingsService;

    public SettingsController(AiSettingsService aiSettingsService) {
        this.aiSettingsService = aiSettingsService;
    }

    @GetMapping("/ai")
    public ResponseEntity<AiSettingsResponse> ai() {
        return ResponseEntity.ok(AiSettingsResponse.from(aiSettingsService.current()));
    }
}

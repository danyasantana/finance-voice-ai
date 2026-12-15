package com.finance.voice.interfaces.rest;

import com.finance.voice.application.moderation.ModerationService;
import com.finance.voice.interfaces.rest.dto.ModerationRequest;
import com.finance.voice.interfaces.rest.dto.ModerationResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/moderation")
public class ModerationController {

    private static final Logger log = LoggerFactory.getLogger(ModerationController.class);

    private final ModerationService moderationService;

    public ModerationController(ModerationService moderationService) {
        this.moderationService = moderationService;
    }

    @PostMapping("/check")
    public ResponseEntity<ModerationResponse> check(@RequestBody ModerationRequest request) {
        log.debug("Moderation check request");
        return ResponseEntity.ok(ModerationResponse.from(moderationService.check(request.text())));
    }
}

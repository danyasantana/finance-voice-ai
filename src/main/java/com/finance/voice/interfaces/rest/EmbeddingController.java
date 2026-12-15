package com.finance.voice.interfaces.rest;

import com.finance.voice.application.embedding.SemanticSearchService;
import com.finance.voice.interfaces.rest.dto.EmbeddingRequest;
import com.finance.voice.interfaces.rest.dto.SemanticSearchResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/embedding")
public class EmbeddingController {

    private static final Logger log = LoggerFactory.getLogger(EmbeddingController.class);

    private final SemanticSearchService semanticSearchService;

    public EmbeddingController(SemanticSearchService semanticSearchService) {
        this.semanticSearchService = semanticSearchService;
    }

    @PostMapping("/search")
    public ResponseEntity<List<SemanticSearchResponse>> search(@RequestBody EmbeddingRequest request) {
        log.debug("Embedding search request (topK: {})", request.topK());

        List<SemanticSearchResponse> results = semanticSearchService
                .search(request.query(), request.topK())
                .stream()
                .map(SemanticSearchResponse::from)
                .toList();

        return ResponseEntity.ok(results);
    }
}

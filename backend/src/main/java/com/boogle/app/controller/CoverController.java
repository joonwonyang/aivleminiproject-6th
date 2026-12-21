package com.boogle.app.controller;

import com.boogle.app.dto.CoverRequest;
import com.boogle.app.service.AuthService;
import com.boogle.app.service.CoverPromptBuilder;
import com.boogle.app.service.CoverService;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;

@RestController
@RequiredArgsConstructor
public class CoverController {
    private final AuthService authService;
    private final CoverService coverService;

    @PostMapping("/covers")
    public Map<String, List<String>> generate(@Valid @RequestBody CoverRequest request, HttpSession session) {
        authService.requireLogin(session);
        String prompt = CoverPromptBuilder.build(request.getTitle(), request.getAuthor(), request.getContents(),
                request.getCategory(), request.getGenre());
        return Map.of("images", coverService.generate(prompt));
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Map<String, String>> handleCoverError(ResponseStatusException e) {
        return ResponseEntity.status(e.getStatusCode()).body(Map.of("message", e.getReason()));
    }
}

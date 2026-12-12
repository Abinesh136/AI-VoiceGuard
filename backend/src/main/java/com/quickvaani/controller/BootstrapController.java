package com.quickvaani.controller;

import com.quickvaani.model.User;
import com.quickvaani.repository.UserRepository;
import com.quickvaani.service.SupportedLanguage;
import com.quickvaani.service.TranslationService;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/api")
public class BootstrapController {

    private final UserRepository userRepository;
    private final TranslationService translationService;
    private final SimpMessagingTemplate messagingTemplate;

    public BootstrapController(UserRepository userRepository,
                               TranslationService translationService,
                               SimpMessagingTemplate messagingTemplate) {
        this.userRepository = userRepository;
        this.translationService = translationService;
        this.messagingTemplate = messagingTemplate;
    }

    @GetMapping("/health")
    public Map<String, Object> health() {
        return Map.of(
                "status", "UP",
                "service", "QuickVaani Multilingual Delivery AI Backend",
                "supportedLanguagesCount", SupportedLanguage.ALL.size()
        );
    }

    @GetMapping("/languages")
    public List<SupportedLanguage> getLanguages() {
        return SupportedLanguage.ALL;
    }

    @GetMapping("/users")
    public List<User> getUsers(@RequestParam(required = false) String role) {
        if (role != null && !role.isBlank()) {
            return userRepository.findByRole(role.toUpperCase());
        }
        return userRepository.findAll();
    }

    @PatchMapping("/users/{id}/language")
    public User updateUserLanguage(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("User not found: " + id));
        if (body.containsKey("preferredLanguage")) {
            user.setPreferredLanguage(SupportedLanguage.normalizeCode(String.valueOf(body.get("preferredLanguage"))));
        }
        if (body.containsKey("autoDetectEnabled")) {
            user.setAutoDetectEnabled(Boolean.parseBoolean(String.valueOf(body.get("autoDetectEnabled"))));
        }
        User saved = userRepository.save(user);
        messagingTemplate.convertAndSend("/topic/users/language", saved);
        return saved;
    }

    @GetMapping("/quick-phrases")
    public List<Map<String, String>> getQuickPhrases(
            @RequestParam(defaultValue = "CUSTOMER") String role,
            @RequestParam(defaultValue = "en-IN") String language) {
        return translationService.getQuickPhrasesForRole(role, language);
    }

    @PostMapping("/translate")
    public TranslationService.TranslationResult translateText(@RequestBody Map<String, Object> body) {
        String text = String.valueOf(body.getOrDefault("text", ""));
        String source = String.valueOf(body.getOrDefault("sourceLanguage", "en-IN"));
        String target = String.valueOf(body.getOrDefault("targetLanguage", "hi-IN"));
        boolean autoDetect = Boolean.parseBoolean(String.valueOf(body.getOrDefault("autoDetect", true)));
        return translationService.translate(text, source, target, autoDetect);
    }

    @SuppressWarnings("unchecked")
    @PostMapping("/translate/batch")
    public List<Map<String, Object>> translateBatch(@RequestBody Map<String, Object> body) {
        String target = SupportedLanguage.normalizeCode(String.valueOf(body.getOrDefault("targetLanguage", "en-IN")));
        List<Map<String, Object>> items = (List<Map<String, Object>>) body.getOrDefault("items", List.of());
        List<Map<String, Object>> results = new ArrayList<>();

        for (Map<String, Object> item : items) {
            Object id = item.get("id");
            String text = String.valueOf(item.getOrDefault("text", ""));
            String source = String.valueOf(item.getOrDefault("sourceLanguage", "en-IN"));
            TranslationService.TranslationResult tr = translationService.translate(text, source, target, false);

            Map<String, Object> out = new LinkedHashMap<>();
            out.put("id", id);
            out.put("targetLanguage", tr.targetLanguage());
            out.put("translatedText", tr.translatedText());
            results.add(out);
        }
        return results;
    }
}

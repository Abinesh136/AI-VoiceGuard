package com.quickvaani.service;

import java.util.*;

public record SupportedLanguage(
        String code,       // e.g., ta-IN
        String isoCode,    // e.g., ta
        String name,       // e.g., Tamil
        String nativeName, // e.g., தமிழ்
        String region      // e.g., Tamil Nadu
) {
    public static final List<SupportedLanguage> ALL = List.of(
            new SupportedLanguage("en-IN", "en", "English", "English", "Pan-India"),
            new SupportedLanguage("hi-IN", "hi", "Hindi", "हिन्दी", "North & Central India"),
            new SupportedLanguage("ta-IN", "ta", "Tamil", "தமிழ்", "Tamil Nadu"),
            new SupportedLanguage("te-IN", "te", "Telugu", "తెలుగు", "Andhra Pradesh & Telangana"),
            new SupportedLanguage("kn-IN", "kn", "Kannada", "ಕನ್ನಡ", "Karnataka"),
            new SupportedLanguage("ml-IN", "ml", "Malayalam", "മലയാളം", "Kerala"),
            new SupportedLanguage("bn-IN", "bn", "Bengali", "বাংলা", "West Bengal"),
            new SupportedLanguage("mr-IN", "mr", "Marathi", "मराठी", "Maharashtra")
    );

    public static Optional<SupportedLanguage> findByCode(String code) {
        if (code == null) return Optional.empty();
        String norm = code.trim().toLowerCase();
        return ALL.stream()
                .filter(l -> l.code().toLowerCase().equals(norm) || l.isoCode().equals(norm))
                .findFirst();
    }

    public static String normalizeCode(String code) {
        return findByCode(code).map(SupportedLanguage::code).orElse("en-IN");
    }

    public static String toIso(String code) {
        return findByCode(code).map(SupportedLanguage::isoCode).orElse("en");
    }

    public static String label(String code) {
        return findByCode(code).map(l -> l.name() + " (" + l.nativeName() + ")").orElse("English");
    }
}

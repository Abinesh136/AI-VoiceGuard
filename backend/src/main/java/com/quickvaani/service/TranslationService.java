package com.quickvaani.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.*;

@Service
public class TranslationService {

    private static final Logger log = LoggerFactory.getLogger(TranslationService.class);

    private final RestClient restClient;
    private final ObjectMapper objectMapper;

    @Value("${quickvaani.ai.translation-provider:builtin}")
    private String translationProvider;

    @Value("${quickvaani.ai.enable-live-http-translate:true}")
    private boolean enableLiveHttpTranslate;

    @Value("${quickvaani.ai.sarvam-api-key:}")
    private String sarvamApiKey;

    @Value("${quickvaani.ai.google-translate-api-key:}")
    private String googleApiKey;

    // Curated 8-language delivery, COD, escalation, and inbound phrasebook for instant zero-latency accuracy
    private final List<Map<String, String>> phrasebook = new ArrayList<>();

    public TranslationService(RestClient restClient, ObjectMapper objectMapper) {
        this.restClient = restClient;
        this.objectMapper = objectMapper;
        initPhrasebook();
    }

    public record TranslationResult(
            String detectedSourceLanguage,
            String targetLanguage,
            String originalText,
            String translatedText,
            String englishGloss,
            String providerUsed
    ) {}

    public String detectLanguage(String text, String fallbackCode) {
        String fallback = SupportedLanguage.normalizeCode(fallbackCode);
        if (text == null || text.isBlank()) {
            return fallback;
        }

        int devanagari = 0, tamil = 0, telugu = 0, kannada = 0, malayalam = 0, bengali = 0, latin = 0;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c >= '\u0900' && c <= '\u097F') devanagari++;
            else if (c >= '\u0B80' && c <= '\u0BFF') tamil++;
            else if (c >= '\u0C00' && c <= '\u0C7F') telugu++;
            else if (c >= '\u0C80' && c <= '\u0CFF') kannada++;
            else if (c >= '\u0D00' && c <= '\u0D7F') malayalam++;
            else if (c >= '\u0980' && c <= '\u09FF') bengali++;
            else if ((c >= 'A' && c <= 'Z') || (c >= 'a' && c <= 'z')) latin++;
        }

        if (tamil > 1) return "ta-IN";
        if (telugu > 1) return "te-IN";
        if (kannada > 1) return "kn-IN";
        if (malayalam > 1) return "ml-IN";
        if (bengali > 1) return "bn-IN";
        if (devanagari > 1) {
            // Distinguish Marathi from Hindi via Marathi-specific characters, pronouns, verbs & postpositions
            if (text.contains("ळ") || text.contains("आहे") || text.contains("आहेत") || text.contains("तुम्ही")
                    || text.contains("माझा") || text.contains("माझी") || text.contains("सांगा")
                    || text.contains("ठेवा") || text.contains("ठेवून") || text.contains("द्या")
                    || text.contains("करा") || text.contains("गेटवर") || text.contains("कुठे")
                    || text.contains("तुमची") || text.contains("डिलिव्हरी") || text.contains("मी ")) {
                return "mr-IN";
            }
            return "hi-IN";
        }

        // Code-switched Romanized Indic detection (Hinglish / Tanglish / Tenglish / Kanglish)
        String lower = text.toLowerCase(Locale.ROOT);
        if (containsAny(lower, "kahan hai", "bataiye", "kripya", "bahar hoon", "main gate par", "bhaiya", "jaldi", "paisa", "paise")) {
            return "hi-IN";
        }
        if (containsAny(lower, "vanakkam", "sollunga", "enge", "irukken", "romba late", "kudunga", "varen")) {
            return "ta-IN";
        }
        if (containsAny(lower, "ekkada", "cheppandi", "vachanu", "namaskaram", "gate daggara", "ivvandi")) {
            return "te-IN";
        }
        if (containsAny(lower, "ellide", "heli", "bandidini", "namaskara", "kodi", "beku")) {
            return "kn-IN";
        }
        if (containsAny(lower, "evide", "parayu", "ethiyittundu", "nanni", "tharu")) {
            return "ml-IN";
        }
        if (containsAny(lower, "kothay", "bolun", "esechi", "nomoshkar", "din", "ekhane")) {
            return "bn-IN";
        }
        if (containsAny(lower, "kuthe aahe", "sanga", "aalo aahe", "namaskar", "theva", "dya")) {
            return "mr-IN";
        }

        if (latin > 1) return "en-IN";
        return fallback;
    }

    public TranslationResult translate(String text, String sourceLanguage, String targetLanguage, boolean autoDetect) {
        if (text == null || text.isBlank()) {
            return new TranslationResult(
                    SupportedLanguage.normalizeCode(sourceLanguage),
                    SupportedLanguage.normalizeCode(targetLanguage),
                    "", "", "", "none"
            );
        }

        String detected = autoDetect
                ? detectLanguage(text, sourceLanguage)
                : SupportedLanguage.normalizeCode(sourceLanguage);
        String target = SupportedLanguage.normalizeCode(targetLanguage);

        String translated;
        String provider = "builtin-phrasebook";

        if (detected.equals(target)) {
            translated = text;
            provider = "same-language";
        } else {
            Optional<String> phraseHit = lookupPhrasebook(text, target);
            if (phraseHit.isPresent()) {
                translated = phraseHit.get();
                provider = "quickvaani-indic-phrasebook";
            } else {
                String remote = tryRemoteTranslate(text, detected, target);
                if (remote != null && !remote.isBlank()) {
                    translated = remote;
                    provider = resolveActiveProviderName();
                } else {
                    translated = buildGracefulFallback(text, detected, target);
                    provider = "offline-fallback";
                }
            }
        }

        String englishGloss = detected.equals("en-IN")
                ? text
                : (target.equals("en-IN") ? translated : lookupEnglishGloss(text, detected));

        return new TranslationResult(detected, target, text, translated, englishGloss, provider);
    }

    public List<Map<String, String>> getQuickPhrasesForRole(String role, String languageCode) {
        String lang = SupportedLanguage.normalizeCode(languageCode);
        List<Map<String, String>> result = new ArrayList<>();
        int start = "PARTNER".equalsIgnoreCase(role) ? 4 : 0;
        int end = "PARTNER".equalsIgnoreCase(role) ? 8 : 4;
        for (int i = start; i < Math.min(end, phrasebook.size()); i++) {
            Map<String, String> entry = phrasebook.get(i);
            Map<String, String> item = new LinkedHashMap<>();
            item.put("id", "qp-" + i);
            item.put("english", entry.get("en-IN"));
            item.put("localized", entry.getOrDefault(lang, entry.get("en-IN")));
            item.put("language", lang);
            result.add(item);
        }
        return result;
    }

    private String lookupEnglishGloss(String text, String detected) {
        Optional<String> hit = lookupPhrasebook(text, "en-IN");
        if (hit.isPresent()) return hit.get();
        String remote = tryRemoteTranslate(text, detected, "en-IN");
        return (remote != null && !remote.isBlank()) ? remote : text;
    }

    private Optional<String> lookupPhrasebook(String text, String targetLang) {
        String cleaned = normalizeForMatch(text);
        for (Map<String, String> row : phrasebook) {
            for (String candidate : row.values()) {
                if (normalizeForMatch(candidate).equals(cleaned)) {
                    return Optional.ofNullable(row.get(targetLang));
                }
            }
        }
        return Optional.empty();
    }

    private String resolveActiveProviderName() {
        if ("sarvam".equalsIgnoreCase(translationProvider) && !sarvamApiKey.isBlank()) return "sarvam-ai";
        if ("google".equalsIgnoreCase(translationProvider) && !googleApiKey.isBlank()) return "google-cloud";
        return "mymemory-live-api";
    }

    private String tryRemoteTranslate(String text, String sourceLang, String targetLang) {
        try {
            if ("sarvam".equalsIgnoreCase(translationProvider) && !sarvamApiKey.isBlank()) {
                Map<String, Object> body = Map.of(
                        "input", text,
                        "source_language_code", sourceLang,
                        "target_language_code", targetLang,
                        "model", "mayura:v1"
                );
                String resp = restClient.post()
                        .uri("https://api.sarvam.ai/translate")
                        .header("api-subscription-key", sarvamApiKey)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(body)
                        .retrieve()
                        .body(String.class);
                JsonNode root = objectMapper.readTree(resp);
                if (root.has("translated_text")) {
                    return root.get("translated_text").asText();
                }
            }

            if ("google".equalsIgnoreCase(translationProvider) && !googleApiKey.isBlank()) {
                String url = "https://translation.googleapis.com/language/translate/v2?key=" + googleApiKey;
                Map<String, Object> body = Map.of(
                        "q", text,
                        "source", SupportedLanguage.toIso(sourceLang),
                        "target", SupportedLanguage.toIso(targetLang),
                        "format", "text"
                );
                String resp = restClient.post()
                        .uri(url)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(body)
                        .retrieve()
                        .body(String.class);
                JsonNode root = objectMapper.readTree(resp);
                JsonNode node = root.path("data").path("translations");
                if (node.isArray() && !node.isEmpty()) {
                    return node.get(0).path("translatedText").asText();
                }
            }

            if (enableLiveHttpTranslate) {
                String srcIso = SupportedLanguage.toIso(sourceLang);
                String tgtIso = SupportedLanguage.toIso(targetLang);
                String encoded = URLEncoder.encode(text, StandardCharsets.UTF_8);
                String url = "https://api.mymemory.translated.net/get?q=" + encoded + "&langpair=" + srcIso + "|" + tgtIso;
                String resp = restClient.get()
                        .uri(url)
                        .retrieve()
                        .body(String.class);
                JsonNode root = objectMapper.readTree(resp);
                int status = root.path("responseStatus").asInt(0);
                String translatedText = root.path("responseData").path("translatedText").asText("");
                if (status == 200 && !translatedText.isBlank() && !translatedText.toUpperCase().contains("MYMEMORY WARNING")) {
                    return translatedText;
                }
            }
        } catch (Exception ex) {
            log.debug("Live translation provider skipped/unavailable ({} -> {}): {}", sourceLang, targetLang, ex.getMessage());
        }
        return null;
    }

    private String buildGracefulFallback(String text, String detected, String target) {
        String langName = SupportedLanguage.findByCode(target).map(SupportedLanguage::nativeName).orElse(target);
        return "[" + langName + "] " + text;
    }

    private String normalizeForMatch(String s) {
        return s.toLowerCase(Locale.ROOT)
                .replaceAll("[.,!?।₹\"']", "")
                .replaceAll("\\s+", " ")
                .trim();
    }

    private boolean containsAny(String haystack, String... needles) {
        for (String n : needles) {
            if (haystack.contains(n)) return true;
        }
        return false;
    }

    private void addPhrase(String en, String hi, String ta, String te, String kn, String ml, String bn, String mr) {
        Map<String, String> row = new LinkedHashMap<>();
        row.put("en-IN", en);
        row.put("hi-IN", hi);
        row.put("ta-IN", ta);
        row.put("te-IN", te);
        row.put("kn-IN", kn);
        row.put("ml-IN", ml);
        row.put("bn-IN", bn);
        row.put("mr-IN", mr);
        phrasebook.add(row);
    }

    private void initPhrasebook() {
        // 0..3: Customer Quick Delivery Phrases (8 Indian Languages)
        addPhrase(
                "Please leave the order at the security gate.",
                "कृपया ऑर्डर सिक्योरिटी गेट पर रख दीजिए।",
                "தயவுசெய்து ஆர்டரை செக்யூரிட்டி கேட்டில் வைத்துவிடுங்கள்.",
                "దయచేసి ఆర్డర్‌ను సెక్యూరిటీ గేట్ వద్ద ఉంచండి.",
                "ದಯವಿಟ್ಟು ಆರ್ಡರ್ ಅನ್ನು ಸೆಕ್ಯುರಿಟಿ ಗೇಟ್ ಬಳಿ ಇಡಿ.",
                "ദയവായി ഓർഡർ സെക്യൂരിറ്റി ഗേറ്റിൽ വയ്ക്കുക.",
                "অনুগ্রহ করে অর্ডারটি সিকিউরিটি গেটে রেখে দিন।",
                "कृपया ऑर्डर सिक्युरिटी गेटवर ठेवून द्या."
        );
        addPhrase(
                "Please do not ring the bell, call me when you arrive.",
                "कृपया घंटी मत बजाइए, पहुँचने पर मुझे कॉल कीजिए।",
                "தயவுசெய்து பெல் அடிக்க வேண்டாம், வந்ததும் எனக்கு கால் செய்யுங்கள்.",
                "దయచేసి బెల్ కొట్టవద్దు, మీరు వచ్చినప్పుడు నాకు కాల్ చేయండి.",
                "ದಯವಿಟ್ಟು ಬೆಲ್ ಒತ್ತಬೇಡಿ, ಬಂದ ತಕ್ಷಣ ನನಗೆ ಕರೆ ಮಾಡಿ.",
                "ദയവായി ബെൽ അടിക്കരുത്, എത്തുമ്പോൾ എന്നെ വിളിക്കുക.",
                "অনুগ্রহ করে বেল বাজাবেন না, এসে পৌঁছালে আমাকে কল করুন।",
                "कृपया बेल वाजवू नका, पोहोचल्यावर मला कॉल करा."
        );
        addPhrase(
                "I am coming down to the main gate in one minute.",
                "मैं एक मिनट में मेन गेट पर नीचे आ रही हूँ।",
                "நான் ஒரு நிமிடத்தில் மெயின் கேட்டுக்கு கீழே வருகிறேன்.",
                "నేను ఒక్క నిమిషంలో మెయిన్ గేట్ దగ్గరకు కిందకు వస్తున్నాను.",
                "ನಾನು ಒಂದು ನಿಮಿಷದಲ್ಲಿ ಮೇನ್ ಗೇಟ್ ಬಳಿ ಕೆಳಗೆ ಬರುತ್ತಿದ್ದೇನೆ.",
                "ഞാൻ ഒരു മിനിറ്റിനുള്ളിൽ മെയിൻ ഗേറ്റിലേക്ക് താഴെ വരുന്നു.",
                "আমি এক মিনিটের মধ্যে মেইন গেটে নিচে আসছি।",
                "मी एका मिनिटात मेन गेटवर खाली येत आहे."
        );
        addPhrase(
                "I will pay ₹345 via UPI link right now.",
                "मैं अभी UPI लिंक से ₹345 का भुगतान कर रही हूँ।",
                "நான் இப்போது UPI இணைப்பு மூலம் ₹345 செலுத்துகிறேன்.",
                "నేను ఇప్పుడే UPI లింక్ ద్వారా ₹345 చెల్లిస్తాను.",
                "ನಾನು ಈಗಲೇ UPI ಲಿಂಕ್ ಮೂಲಕ ₹345 ಪಾವತಿಸುತ್ತೇನೆ.",
                "ഞാൻ ഇപ്പോൾ തന്നെ UPI ലിങ്ക് വഴി ₹345 അടയ്ക്കാം.",
                "আমি এখনই UPI লিঙ্কের মাধ্যমে ₹345 পেমেন্ট করছি।",
                "मी आत्ताच UPI लिंकद्वारे ₹345 भरते आहे."
        );

        // 4..7: Delivery Partner Quick Voice Assist Phrases (8 Indian Languages)
        addPhrase(
                "Hello! I have reached the main gate with your QuickVaani order.",
                "नमस्ते! मैं आपका QuickVaani ऑर्डर लेकर मेन गेट पर पहुँच गया हूँ।",
                "வணக்கம்! உங்கள் QuickVaani ஆர்டருடன் மெயின் கேட்டுக்கு வந்துவிட்டேன்.",
                "నమస్కారం! మీ QuickVaani ఆర్డర్‌తో మెయిన్ గేట్ వద్దకు చేరుకున్నాను.",
                "ನಮಸ್ಕಾರ! ನಿಮ್ಮ QuickVaani ಆರ್ಡರ್ ತೆಗೆದುಕೊಂಡು ಮೇನ್ ಗೇಟ್ ಬಳಿ ಬಂದಿದ್ದೇನೆ.",
                "നമസ്കാരം! നിങ്ങളുടെ QuickVaani ഓർഡറുമായി ഞാൻ മെയിൻ ഗേറ്റിൽ എത്തി.",
                "নমস্কার! আপনার QuickVaani অর্ডার নিয়ে আমি মেইন গেটে পৌঁছে গেছি।",
                "नमस्कार! तुमची QuickVaani ऑर्डर घेऊन मी मेन गेटवर पोहोचलो आहे."
        );
        addPhrase(
                "Please share the 4-digit delivery OTP to complete handover.",
                "डिलीवरी पूरी करने के लिए कृपया 4 अंकों का OTP बताइए।",
                "டெலிவரியை முடிக்க 4 இலக்க OTP எண்ணைச் சொல்லுங்கள்.",
                "డెలివరీ పూర్తి చేయడానికి దయచేసి 4 అంకెల OTP చెప్పండి.",
                "ಡೆಲಿವರಿ ಪೂರ್ಣಗೊಳಿಸಲು ದಯವಿಟ್ಟು 4 ಅಂಕಿಯ OTP ತಿಳಿಸಿ.",
                "ഡെലിവറി പൂർത്തിയാക്കാൻ ദയവായി 4 അക്ക OTP പറയൂ.",
                "ডেলিভারি সম্পূর্ণ করতে অনুগ্রহ করে ৪ সংখ্যার OTP বলুন।",
                "डिलिव्हरी पूर्ण करण्यासाठी कृपया 4 अंकी OTP सांगा."
        );
        addPhrase(
                "Your Cash on Delivery amount is ₹345. I can share a UPI QR or payment link.",
                "आपकी कैश ऑन डिलीवरी राशि ₹345 है। मैं UPI QR या पेमेंट लिंक भेज सकता हूँ।",
                "உங்கள் கேஷ் ஆன் டெலிவரி தொகை ₹345. நான் UPI QR அல்லது பேமெண்ட் லிங்க் அனுப்பலாம்.",
                "మీ క్యాష్ ఆన్ డెలివరీ మొత్తం ₹345. నేను UPI QR లేదా పేమెంట్ లింక్ పంపగలను.",
                "ನಿಮ್ಮ ಕ್ಯಾಶ್ ಆನ್ ಡೆಲಿವರಿ ಮೊತ್ತ ₹345. ನಾನು UPI QR ಅಥವಾ ಪೇಮೆಂಟ್ ಲಿಂಕ್ ಕಳುಹಿಸಬಹುದು.",
                "നിങ്ങളുടെ ക്യാഷ് ഓൺ ഡെലിവറി തുക ₹345 ആണ്. എനിക്ക് UPI QR അല്ലെങ്കിൽ പേയ്‌മെന്റ് ലിങ്ക് അയയ്ക്കാം.",
                "আপনার ক্যাশ অন ডেলিভারি পরিমাণ ₹345। আমি UPI QR বা পেমেন্ট লিঙ্ক পাঠাতে পারি।",
                "तुमची कॅश ऑन डिलिव्हरी रक्कम ₹345 आहे. मी UPI QR किंवा पेमेंट लिंक पाठवू शकतो."
        );
        addPhrase(
                "I am outside Tower B security desk, waiting for you.",
                "मैं टावर B सिक्योरिटी डेस्क के बाहर आपका इंतज़ार कर रहा हूँ।",
                "நான் டவர் B செக்யூரிட்டி டெஸ்க் வெளியே உங்களுக்காக காத்திருக்கிறேன்.",
                "నేను టవర్ B సెక్యూరిటీ డెస్క్ బయట మీ కోసం వేచి ఉన్నాను.",
                "ನಾನು ಟವರ್ B ಸೆಕ್ಯುರಿಟಿ ಡೆಸ್ಕ್ ಹೊರಗೆ ನಿಮಗಾಗಿ ಕಾಯುತ್ತಿದ್ದೇನೆ.",
                "ഞാൻ ടവർ B സെക്യൂരിറ്റി ഡെസ്കിന് പുറത്ത് നിങ്ങളെ കാത്തിരിക്കുന്നു.",
                "আমি টাওয়ার B সিকিউরিটি ডেস্কের বাইরে আপনার জন্য অপেক্ষা করছি।",
                "मी टॉवर B सिक्युरिटी डेस्कच्या बाहेर तुमची वाट पाहत आहे."
        );

        // Additional ConvoZen Demo Phrases (Escalation, COD, Inbound)
        addPhrase(
                "Where is my order? It is very late, cancel it and give me a refund!",
                "मेरा ऑर्डर कहाँ है? बहुत देर हो गई है, इसे कैंसल करो और रिफंड दो!",
                "என் ஆர்டர் எங்கே? ரொம்ப லேட் ஆகுது, கேன்சல் செய்து ரீஃபண்ட் கொடுங்கள்!",
                "నా ఆర్డర్ ఎక్కడ ఉంది? చాలా ఆలస్యం అయింది, క్యాన్సిల్ చేసి రిఫండ్ ఇవ్వండి!",
                "ನನ್ನ ಆರ್ಡರ್ ಎಲ್ಲಿದೆ? ತುಂಬಾ ತಡವಾಗಿದೆ, ಕ್ಯಾನ್ಸಲ್ ಮಾಡಿ ರೀಫಂಡ್ ಕೊಡಿ!",
                "എന്റെ ഓർഡർ എവിടെ? വളരെ വൈകി, ക്യാൻസൽ ചെയ്ത് റീഫണ്ട് തരൂ!",
                "আমার অর্ডার কোথায়? অনেক দেরি হয়ে গেছে, ক্যানসেল করে রিফান্ড দিন!",
                "माझी ऑर्डर कुठे आहे? खूप उशीर झाला आहे, कॅन्सल करा आणि रिफंड द्या!"
        );
        addPhrase(
                "Thank you, payment received and order delivered safely.",
                "धन्यवाद, पेमेंट मिल गया है और ऑर्डर सुरक्षित डिलीवर हो गया है।",
                "நன்றி, பணம் கிடைத்தது மற்றும் ஆர்டர் பாதுகாப்பாக வழங்கப்பட்டது.",
                "ధన్యవాదాలు, చెల్లింపు అందింది మరియు ఆర్డర్ సురక్షితంగా డెలివరీ చేయబడింది.",
                "ಧನ್ಯವಾದಗಳು, ಪಾವತಿ ಸ್ವೀಕರಿಸಲಾಗಿದೆ ಮತ್ತು ಆರ್ಡರ್ ಸುರಕ್ಷಿತವಾಗಿ ತಲುಪಿಸಲಾಗಿದೆ.",
                "നന്ദി, പേയ്‌മെന്റ് ലഭിച്ചു, ഓർഡർ സുരക്ഷിതമായി ഡെലിവറി ചെയ്തു.",
                "ধন্যবাদ, পেমেন্ট পাওয়া গেছে এবং অর্ডার নিরাপদে ডেলিভারি করা হয়েছে।",
                "धन्यवाद, पेमेंट मिळाले आहे आणि ऑर्डर सुरक्षितपणे डिलिव्हर झाली आहे."
        );
    }
}

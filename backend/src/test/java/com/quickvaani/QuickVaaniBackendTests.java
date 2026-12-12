package com.quickvaani;

import com.quickvaani.controller.BootstrapController;
import com.quickvaani.model.CodCollection;
import com.quickvaani.model.EscalationAlert;
import com.quickvaani.model.InboundTicket;
import com.quickvaani.service.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = "quickvaani.ai.enable-live-http-translate=false")
@ActiveProfiles("h2")
class QuickVaaniBackendTests {

    @Autowired
    private TranslationService translationService;

    @Autowired
    private AiIntelligenceService aiIntelligenceService;

    @Autowired
    private CodCollectionsService codCollectionsService;

    @Autowired
    private InboundAiAgentService inboundAiAgentService;

    @Autowired
    private BootstrapController bootstrapController;

    @Test
    void supportsAtLeastSixIndianLanguagesAndAutoDetectsScripts() {
        assertThat(SupportedLanguage.ALL.size()).isGreaterThanOrEqualTo(8);
        assertThat(translationService.detectLanguage("தயவுசெய்து ஆர்டரை செக்யூரிட்டி கேட்டில் வைத்துவிடுங்கள்.", "en-IN")).isEqualTo("ta-IN");
        assertThat(translationService.detectLanguage("कृपया ऑर्डर सिक्योरिटी गेट पर रख दीजिए।", "en-IN")).isEqualTo("hi-IN");
        assertThat(translationService.detectLanguage("దయచేసి ఆర్డర్‌ను సెక్యూరిటీ గేట్ వద్ద ఉంచండి.", "en-IN")).isEqualTo("te-IN");
        assertThat(translationService.detectLanguage("ದಯವಿಟ್ಟು ಆರ್ಡರ್ ಅನ್ನು ಸೆಕ್ಯುರಿಟಿ ಗೇಟ್ ಬಳಿ ಇಡಿ.", "en-IN")).isEqualTo("kn-IN");
        assertThat(translationService.detectLanguage("ദയവായി ഓർഡർ സെക്യൂരിറ്റി ഗേറ്റിൽ വയ്ക്കുക.", "en-IN")).isEqualTo("ml-IN");
        assertThat(translationService.detectLanguage("অনুগ্রহ করে অর্ডারটি সিকিউরিটি গেটে রেখে দিন।", "en-IN")).isEqualTo("bn-IN");
        assertThat(translationService.detectLanguage("कृपया ऑर्डर सिक्युरिटी गेटवर ठेवून द्या.", "en-IN")).isEqualTo("mr-IN");
    }

    @Test
    void translatesBetweenMultipleIndianLanguagePairs() {
        TranslationService.TranslationResult taToHi = translationService.translate(
                "தயவுசெய்து ஆர்டரை செக்யூரிட்டி கேட்டில் வைத்துவிடுங்கள்.", "ta-IN", "hi-IN", true);
        assertThat(taToHi.detectedSourceLanguage()).isEqualTo("ta-IN");
        assertThat(taToHi.translatedText()).contains("सिक्योरिटी गेट");

        TranslationService.TranslationResult teToKn = translationService.translate(
                "దయచేసి బెల్ కొట్టవద్దు, మీరు వచ్చినప్పుడు నాకు కాల్ చేయండి.", "te-IN", "kn-IN", true);
        assertThat(teToKn.detectedSourceLanguage()).isEqualTo("te-IN");
        assertThat(teToKn.translatedText()).contains("ಬೆಲ್");

        TranslationService.TranslationResult mlToBn = translationService.translate(
                "നമസ്കാരം! നിങ്ങളുടെ QuickVaani ഓർഡറുമായി ഞാൻ മെയിൻ ഗേറ്റിൽ എത്തി.", "ml-IN", "bn-IN", true);
        assertThat(mlToBn.detectedSourceLanguage()).isEqualTo("ml-IN");
        assertThat(mlToBn.translatedText()).contains("মেইন গেটে");
    }

    @Test
    void testCase1EscalationMonitoringDetectsHighRiskAndTriggers() {
        AiIntelligenceService.UtteranceAnalysis analysis = aiIntelligenceService.analyzeUtterance(
                "என் ஆர்டர் எங்கே? ரொம்ப லேட் ஆகுது, கேன்சல் செய்து ரீஃபண்ட் கொடுங்கள்!",
                "Where is my order? It is very late, cancel it and give me a refund!"
        );
        assertThat(analysis.escalationTriggered()).isTrue();
        assertThat(analysis.riskLevel()).isEqualTo("HIGH");
        assertThat(analysis.sentimentScore()).isLessThan(-0.4);
        assertThat(analysis.triggerTags()).contains("Late Delivery Frustration", "Refund Demand", "Cancellation Intent");
    }

    @Test
    void testCase2CollectionsGuardrailsTrackComplianceAndUpi() {
        CodCollection updated = codCollectionsService.sendUpiLink(1L);
        assertThat(updated.getPaymentStatus()).isEqualTo("UPI_LINK_SENT");
        assertThat(updated.getUpiLink()).startsWith("upi://pay?");
        assertThat(updated.getComplianceViolations()).isEqualTo(0);
        assertThat(updated.getComplianceScore()).isGreaterThanOrEqualTo(90);
    }

    @Test
    void testCase3InboundAiAgentResolvesAndRoutesMultilingualQueries() {
        InboundTicket tracking = inboundAiAgentService.handleInboundQuery(
                "Priya", "QD-4821", "मेरा ऑर्डर कहाँ है?", "hi-IN");
        assertThat(tracking.getDetectedLanguage()).isEqualTo("hi-IN");
        assertThat(tracking.getDetectedIntent()).isEqualTo("ORDER_TRACKING");
        assertThat(tracking.getResolutionStatus()).isEqualTo("AI_RESOLVED");

        InboundTicket missing = inboundAiAgentService.handleInboundQuery(
                "Sohini", "QD-4819", "One item is missing from my box, need refund", "en-IN");
        assertThat(missing.getDetectedIntent()).isEqualTo("MISSING_ITEM_REFUND");
        assertThat(missing.getResolutionStatus()).isEqualTo("SMART_ROUTED");
        assertThat(missing.getRoutedTeam()).contains("Refunds");
    }

    @Test
    void batchRetranslatesLiveMessagesWhenPreferredLanguageChanges() {
        List<Map<String, Object>> toTelugu = bootstrapController.translateBatch(Map.of(
                "targetLanguage", "te-IN",
                "items", List.of(Map.of(
                        "id", 101,
                        "sourceLanguage", "hi-IN",
                        "text", "नमस्ते! मैं आपका QuickVaani ऑर्डर लेकर मेन गेट पर पहुँच गया हूँ।"
                ))
        ));
        assertThat(toTelugu).hasSize(1);
        assertThat(toTelugu.get(0).get("targetLanguage")).isEqualTo("te-IN");
        assertThat(String.valueOf(toTelugu.get(0).get("translatedText"))).contains("మెయిన్ గేట్");

        List<Map<String, Object>> toMalayalam = bootstrapController.translateBatch(Map.of(
                "targetLanguage", "ml-IN",
                "items", List.of(Map.of(
                        "id", 101,
                        "sourceLanguage", "hi-IN",
                        "text", "नमस्ते! मैं आपका QuickVaani ऑर्डर लेकर मेन गेट पर पहुँच गया हूँ।"
                ))
        ));
        assertThat(toMalayalam.get(0).get("targetLanguage")).isEqualTo("ml-IN");
        assertThat(String.valueOf(toMalayalam.get(0).get("translatedText"))).contains("മെയിൻ ഗേറ്റിൽ");
    }
}

package com.voiceguard.config;

import java.util.List;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Binds custom VoiceGuard application, latency threshold, simulation,
 * and security properties from application.properties or environment variables.
 */
@ConfigurationProperties(prefix = "voiceguard")
public class VoiceGuardProperties {

    private Application application = new Application();
    private Thresholds thresholds = new Thresholds();
    private Simulation simulation = new Simulation();
    private Security security = new Security();

    public Application getApplication() {
        return application;
    }

    public void setApplication(Application application) {
        this.application = application;
    }

    public Thresholds getThresholds() {
        return thresholds;
    }

    public void setThresholds(Thresholds thresholds) {
        this.thresholds = thresholds;
    }

    public Simulation getSimulation() {
        return simulation;
    }

    public void setSimulation(Simulation simulation) {
        this.simulation = simulation;
    }

    public Security getSecurity() {
        return security;
    }

    public void setSecurity(Security security) {
        this.security = security;
    }

    public static class Application {
        private String name = "VoiceGuard";
        private String version = "1.0.0-SNAPSHOT";
        private boolean simulationMode = true;

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

        public String getVersion() {
            return version;
        }

        public void setVersion(String version) {
            this.version = version;
        }

        public boolean isSimulationMode() {
            return simulationMode;
        }

        public void setSimulationMode(boolean simulationMode) {
            this.simulationMode = simulationMode;
        }
    }

    public static class Thresholds {
        private long highLatencyMs = 1500L;
        private long asrLatencyMs = 600L;
        private long llmLatencyMs = 800L;
        private long ttsLatencyMs = 500L;
        private int webhookMaxRetries = 2;
        private double asrConfidenceMin = 0.65;
        private double wordErrorRateMax = 0.25;
        private double minSnrDb = 10.0;

        public long getHighLatencyMs() {
            return highLatencyMs;
        }

        public void setHighLatencyMs(long highLatencyMs) {
            this.highLatencyMs = highLatencyMs;
        }

        public long getAsrLatencyMs() {
            return asrLatencyMs;
        }

        public void setAsrLatencyMs(long asrLatencyMs) {
            this.asrLatencyMs = asrLatencyMs;
        }

        public long getLlmLatencyMs() {
            return llmLatencyMs;
        }

        public void setLlmLatencyMs(long llmLatencyMs) {
            this.llmLatencyMs = llmLatencyMs;
        }

        public long getTtsLatencyMs() {
            return ttsLatencyMs;
        }

        public void setTtsLatencyMs(long ttsLatencyMs) {
            this.ttsLatencyMs = ttsLatencyMs;
        }

        public int getWebhookMaxRetries() {
            return webhookMaxRetries;
        }

        public void setWebhookMaxRetries(int webhookMaxRetries) {
            this.webhookMaxRetries = webhookMaxRetries;
        }

        public double getAsrConfidenceMin() {
            return asrConfidenceMin;
        }

        public void setAsrConfidenceMin(double asrConfidenceMin) {
            this.asrConfidenceMin = asrConfidenceMin;
        }

        public double getWordErrorRateMax() {
            return wordErrorRateMax;
        }

        public void setWordErrorRateMax(double wordErrorRateMax) {
            this.wordErrorRateMax = wordErrorRateMax;
        }

        public double getMinSnrDb() {
            return minSnrDb;
        }

        public void setMinSnrDb(double minSnrDb) {
            this.minSnrDb = minSnrDb;
        }
    }

    public static class Simulation {
        private boolean autoSeed = true;
        private int seedCount = 520;

        public boolean isAutoSeed() {
            return autoSeed;
        }

        public void setAutoSeed(boolean autoSeed) {
            this.autoSeed = autoSeed;
        }

        public int getSeedCount() {
            return seedCount;
        }

        public void setSeedCount(int seedCount) {
            this.seedCount = seedCount;
        }
    }

    public static class Security {
        private String adminUsername = "admin";
        private String adminPassword = "";
        private String analystUsername = "analyst";
        private String analystPassword = "";
        private List<String> corsAllowedOrigins = List.of("http://localhost:3000", "http://localhost:4200");

        public String getAdminUsername() {
            return adminUsername;
        }

        public void setAdminUsername(String adminUsername) {
            this.adminUsername = adminUsername;
        }

        public String getAdminPassword() {
            return adminPassword;
        }

        public void setAdminPassword(String adminPassword) {
            this.adminPassword = adminPassword;
        }

        public String getAnalystUsername() {
            return analystUsername;
        }

        public void setAnalystUsername(String analystUsername) {
            this.analystUsername = analystUsername;
        }

        public String getAnalystPassword() {
            return analystPassword;
        }

        public void setAnalystPassword(String analystPassword) {
            this.analystPassword = analystPassword;
        }

        public List<String> getCorsAllowedOrigins() {
            return corsAllowedOrigins;
        }

        public void setCorsAllowedOrigins(List<String> corsAllowedOrigins) {
            this.corsAllowedOrigins = corsAllowedOrigins;
        }
    }
}

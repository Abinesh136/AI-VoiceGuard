export interface AuthUser {
  username: string;
  roles: string[];
  authenticated: boolean;
}

export interface SystemHealth {
  applicationName: string;
  version: string;
  status: string;
  simulationMode: boolean;
  databaseStatus: string;
  configuredThresholdsMs: Record<string, number>;
  timestamp: string;
}

export interface PagedResponse<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  last: boolean;
}

export interface AnalyticsSummary {
  totalCalls: number;
  successfulCalls: number;
  failedCalls: number;
  droppedCalls: number;
  successPercentage: number;
  failurePercentage: number;
  averageCallDurationSeconds: number;
  averageLatencyMs: number;
  highLatencyCalls: number;
  webhookFailureCount: number;
  openIncidents: number;
  topFailureCategory: string;
  dataOriginLabel: string;
}

export interface ComponentFailureStat {
  component: string;
  failureCount: number;
}

export interface CategoryFailureStat {
  category: string;
  failureCount: number;
}

export interface LanguageFailureStat {
  language: string;
  totalCalls: number;
  failedCalls: number;
  failureRatePercent: number;
}

export interface ComponentBreakdown {
  byComponent: ComponentFailureStat[];
  byCategory: CategoryFailureStat[];
  byLanguage: LanguageFailureStat[];
}

export interface TrendPoint {
  period: string;
  totalCalls: number;
  successfulCalls: number;
  failedCalls: number;
  failureRatePercent: number;
}

export interface TrendsResponse {
  dailyTrends: TrendPoint[];
  weeklyTrends: TrendPoint[];
}

export interface AgentCallStat {
  agentId: string;
  totalCalls: number;
  successfulCalls: number;
  failedCalls: number;
  avgDurationSeconds: number;
  avgLatencyMs: number;
  failureRatePercent: number;
}

export interface CallRecordDto {
  id: number;
  callId: string;
  agentId: string;
  customerRef: string;
  callStatus: string;
  language: string;
  durationSeconds: number;
  totalLatencyMs: number;
  callCost: number;
  callStartTime: string;
  callEndTime?: string;
  failureReason?: string;
  referenceTranscript?: string;
  asrTranscript?: string;
  llmResponse?: string;
  asrConfidence?: number;
  wordErrorRate?: number;
  audioSnrDb?: number;
  detectedIntent?: string;
  simulated: boolean;
  dataOriginLabel: string;
}

export interface LatencyAnalytics {
  avgCallDurationSeconds: number;
  avgTotalLatencyMs: number;
  maxTotalLatencyMs: number;
  highLatencyCallCount: number;
  highLatencyThresholdMs: number;
  avgLatencyByComponentMs: Record<string, number>;
  highLatencyCalls: CallRecordDto[];
}

export interface CallEventDto {
  id: number;
  eventId: string;
  callId: string;
  component: string;
  eventType: string;
  eventStatus: string;
  latencyMs: number;
  errorCode?: string;
  errorMessage?: string;
  eventTimestamp: string;
}

export interface FailureDto {
  id: number;
  failureId: string;
  callId: string;
  component: string;
  failureCategory: string;
  severity: string;
  errorDescription: string;
  automatedDetection: boolean;
  detectionTimestamp: string;
  investigationStatus: string;
}

export interface InvestigationNoteDto {
  id: number;
  author: string;
  noteContent: string;
  verificationNote: boolean;
  createdAt: string;
}

export interface RcaReportDto {
  id: number;
  reportId: string;
  callId: string;
  problemDescription: string;
  affectedComponent: string;
  failureCategory: string;
  suspectedRootCause: string;
  verifiedRootCause?: string;
  supportingEvidence: string;
  confidenceScore: number;
  severity: string;
  customerImpact: string;
  recommendedAction: string;
  verificationResults?: string;
  resolutionStatus: string;
  humanVerified: boolean;
  investigationTimestamp: string;
  notes: InvestigationNoteDto[];
}

export interface WebhookDto {
  id: number;
  webhookId: string;
  callId: string;
  destinationEndpoint: string;
  httpMethod: string;
  idempotencyKey?: string;
  idempotentSafeToRetry: boolean;
  httpStatusCode?: number;
  deliveryStatus: string;
  retryCount: number;
  requestTimestamp: string;
  responseTimestamp?: string;
  errorDetails?: string;
  failureClassification: string;
}

export interface EndpointFailureStat {
  endpoint: string;
  failureCount: number;
  totalRetries: number;
}

export interface WebhookSummary {
  totalDeliveries: number;
  successfulDeliveries: number;
  failedDeliveries: number;
  timeoutDeliveries: number;
  totalRetryAttempts: number;
  repeatedFailureCount: number;
  httpStatusDistribution: Record<string, number>;
  failedEndpoints: EndpointFailureStat[];
}

export interface SimulationResult {
  scenario: string;
  dataOriginLabel: string;
  message: string;
  callsGenerated: number;
  eventsGenerated: number;
  webhooksGenerated: number;
  failuresDetected: number;
  rcaReportsGenerated: number;
  injectedCall?: CallRecordDto;
  injectedEvents?: CallEventDto[];
  detectedFailures?: FailureDto[];
  generatedRcaReport?: RcaReportDto;
}

export interface SpeechAnalysisDto {
  referenceTranscript: string;
  asrTranscript: string;
  wordErrorRate: number;
  asrConfidence: number;
  audioSnrDb: number;
  noiseLevel: string;
  expectedIntent: string;
  detectedIntent: string;
  intentFlipDetected: boolean;
  qualityStatus: string;
  diagnosticSummary: string;
  wordCount: number;
  speakingRateWpm: number;
}

export interface LiveTurnResponseDto {
  call: CallRecordDto;
  speechAnalysis?: SpeechAnalysisDto;
  agentReply?: string;
  events: CallEventDto[];
  detectedFailures: FailureDto[];
  rcaReport?: RcaReportDto;
  turnLatencyMs: number;
  faultProfileApplied: string;
}

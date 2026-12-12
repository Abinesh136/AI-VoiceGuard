export interface SupportedLanguage {
  code: string;
  isoCode: string;
  name: string;
  nativeName: string;
  region: string;
}

export interface User {
  id: number;
  name: string;
  phone: string;
  role: 'CUSTOMER' | 'PARTNER' | 'SUPERVISOR';
  preferredLanguage: string;
  autoDetectEnabled: boolean;
  avatarInitials: string;
  rating: number;
  vehicleInfo?: string;
}

export interface DeliveryOrder {
  id: number;
  orderCode: string;
  customerId: number;
  partnerId: number;
  itemsSummary: string;
  totalAmount: number;
  paymentMode: 'PREPAID' | 'COD';
  codAmount: number;
  codStatus: string;
  status: 'PLACED' | 'PACKED' | 'OUT_FOR_DELIVERY' | 'ARRIVING' | 'DELIVERED' | 'CANCELLED';
  pickupAddress: string;
  dropAddress: string;
  deliveryOtp: string;
  etaMinutes: number;
  distanceKm: number;
  deliveryInstructions?: string;
  createdAt?: string;
}

export interface EnrichedOrder {
  order: DeliveryOrder;
  customer: User;
  partner: User;
}

export interface CallSession {
  id: number;
  sessionCode: string;
  orderId: number;
  customerId: number;
  partnerId: number;
  customerLanguage: string;
  partnerLanguage: string;
  autoDetectEnabled: boolean;
  status: 'RINGING' | 'ACTIVE' | 'ENDED' | 'ESCALATED';
  avgSentiment: number;
  riskLevel: 'LOW' | 'MEDIUM' | 'HIGH';
  aiSummary?: string;
  outcomeTag?: string;
  durationSeconds?: number;
  startedAt: string;
  endedAt?: string;
}

export interface EnrichedCall {
  session: CallSession;
  order: DeliveryOrder;
  customer: User;
  partner: User;
  transcriptCount: number;
}

export interface CallTranscript {
  id: number;
  callSessionId: number;
  speakerRole: 'CUSTOMER' | 'PARTNER' | 'AI_AGENT' | 'SUPERVISOR';
  speakerName: string;
  detectedLanguage: string;
  originalText: string;
  targetLanguage: string;
  translatedText: string;
  englishGloss?: string;
  sentimentScore: number;
  triggerTags?: string;
  createdAt: string;
}

export interface QuickMessage {
  id: number;
  orderId: number;
  senderRole: string;
  senderName: string;
  sourceLanguage: string;
  originalText: string;
  targetLanguage: string;
  translatedText: string;
  createdAt: string;
}

export interface QuickPhrase {
  id: string;
  english: string;
  localized: string;
  language: string;
}

export interface EscalationAlert {
  id: number;
  orderId: number;
  callSessionId?: number;
  orderCode: string;
  customerName: string;
  detectedLanguage: string;
  triggerType: string;
  severity: 'MEDIUM' | 'HIGH' | 'CRITICAL';
  sentimentScore: number;
  utteranceExcerpt: string;
  englishExcerpt: string;
  contextSummary: string;
  nextBestAction: string;
  handoffStatus: 'OPEN' | 'HANDED_OFF' | 'RESOLVED';
  assignedSupervisor?: string;
  createdAt: string;
}

export interface CodCollection {
  id: number;
  orderId: number;
  orderCode: string;
  customerName: string;
  partnerName: string;
  amount: number;
  paymentStatus: 'PENDING' | 'UPI_LINK_SENT' | 'PTP_SCHEDULED' | 'PAID' | 'DISPUTED';
  upiLink?: string;
  ptpTime?: string;
  politeGreetingVerified: boolean;
  amountDisclosedVerified: boolean;
  upiOrReceiptOffered: boolean;
  ptpOrPaymentLogged: boolean;
  complianceViolations: number;
  complianceScore: number;
  disputeReason?: string;
  notes?: string;
  updatedAt?: string;
}

export interface InboundTicket {
  id: number;
  ticketCode: string;
  orderCode?: string;
  customerName: string;
  detectedLanguage: string;
  originalQuery: string;
  englishTranslation: string;
  detectedIntent: string;
  aiResponseEnglish: string;
  aiResponseLocalized: string;
  confidenceScore: number;
  resolutionStatus: 'AI_RESOLVED' | 'SMART_ROUTED' | 'ESCALATED';
  routedTeam: string;
  createdAt: string;
}

export interface OpsOverview {
  kpis: {
    activeCalls: number;
    totalCalls: number;
    openEscalations: number;
    totalCodVerified: number;
    avgComplianceScore: number;
    inboundResolutionRate: number;
  };
  escalations: EscalationAlert[];
  collections: CodCollection[];
  inboundTickets: InboundTicket[];
}

export const FALLBACK_LANGUAGES: SupportedLanguage[] = [
  { code: 'en-IN', isoCode: 'en', name: 'English', nativeName: 'English', region: 'Pan-India' },
  { code: 'hi-IN', isoCode: 'hi', name: 'Hindi', nativeName: 'हिन्दी', region: 'North & Central India' },
  { code: 'ta-IN', isoCode: 'ta', name: 'Tamil', nativeName: 'தமிழ்', region: 'Tamil Nadu' },
  { code: 'te-IN', isoCode: 'te', name: 'Telugu', nativeName: 'తెలుగు', region: 'Andhra Pradesh & Telangana' },
  { code: 'kn-IN', isoCode: 'kn', name: 'Kannada', nativeName: 'ಕನ್ನಡ', region: 'Karnataka' },
  { code: 'ml-IN', isoCode: 'ml', name: 'Malayalam', nativeName: 'മലയാളം', region: 'Kerala' },
  { code: 'bn-IN', isoCode: 'bn', name: 'Bengali', nativeName: 'বাংলা', region: 'West Bengal' },
  { code: 'mr-IN', isoCode: 'mr', name: 'Marathi', nativeName: 'मराठी', region: 'Maharashtra' }
];

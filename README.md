# QuickVaani — AI-Powered Multilingual Delivery Communication Application

An AI-powered quick-commerce delivery communication platform (inspired by **Zepto**, **Blinkit**, and **Swiggy Instamart**) that eliminates language barriers between customers and delivery partners through **real-time two-way voice translation**, **live dynamic dual subtitles**, **WebRTC audio**, **WebSocket STOMP sync**, and **ConvoZen-inspired conversational intelligence**.

---

## Key Features

- **Separate Role-Based Interfaces:**
  - **Customer App (`/customer`):** Quick-commerce store & 1-click checkout (COD/Prepaid), live delivery tracker with SVG route map, ETA & OTP, 8-language selector with Auto-Detect, one-tap auto-translated quick delivery messages, live voice call launch, 24/7 Inbound Multilingual AI Support, and Call History.
  - **Delivery Partner App (`/partner`):** High-contrast rider dashboard with pickup/drop addresses, COD collection & compliance banner (`Send UPI Link`, `Log Promise-to-Pay`, `Mark Paid`, `Flag Dispute`), 8-language bridge, thumb-friendly one-tap translated voice alerts, and Call History with AI-Generated Call Summaries & transcript replay.
  - **Split Live Demo (`/demo`):** Side-by-side Customer and Delivery Partner view to test real-time multilingual translation across any language pair on a single screen.
  - **AI Operations & ConvoZen Console (`/ops`):** Live KPIs, Escalation Monitoring with sentiment trend & supervisor handoff, COD Compliance Guardrails checklist, and Inbound Multilingual Support Queue.
  - **Use Case Differences (`/use-cases`):** Dedicated side-by-side reference explaining the three ConvoZen use cases implemented in QuickVaani.
- **Dynamic Live Re-Translation:** Changing a user's preferred language immediately re-translates all displayed quick delivery messages and active call subtitles into the newly selected language in real time.
- **Two-Way Real-Time Voice & Subtitles:** WebRTC peer-to-peer audio (with AI voice ducking) + STOMP WebSocket signaling + Browser Web Speech API STT/TTS + pluggable cloud AI adapters (**Sarvam AI**, **Google Cloud Translate**, **OpenAI**).

---

## Supported Indian Languages (8 Languages)

| # | Language | Native Script | Speech / Locale Code | Region | Auto-Detection |
|---|---|---|---|---|---|
| 1 | **English (India)** | English | `en-IN` | Pan-India | Supported |
| 2 | **Hindi** | हिन्दी | `hi-IN` | North & Central India | Devanagari + Hinglish |
| 3 | **Tamil** | தமிழ் | `ta-IN` | Tamil Nadu | Tamil Script + Tanglish |
| 4 | **Telugu** | తెలుగు | `te-IN` | Andhra Pradesh & Telangana | Telugu Script + Tenglish |
| 5 | **Kannada** | ಕನ್ನಡ | `kn-IN` | Karnataka | Kannada Script + Kanglish |
| 6 | **Malayalam** | മലയാളം | `ml-IN` | Kerala | Malayalam Script |
| 7 | **Bengali** | বাংলা | `bn-IN` | West Bengal | Bengali Script |
| 8 | **Marathi** | मराठी | `mr-IN` | Maharashtra | Devanagari Marathi Markers |

---

## System Architecture

```mermaid
flowchart LR
    subgraph Angular["Angular Frontend (Standalone Components + Signals)"]
        C["Customer App\n(/customer)"]
        P["Delivery Partner App\n(/partner)"]
        D["Split Live Demo\n(/demo)"]
        O["AI Ops & ConvoZen Console\n(/ops & /use-cases)"]
    end

    subgraph Realtime["Real-Time Communication Layer"]
        WRTC["WebRTC P2P Audio\n(with Raw Voice Ducking)"]
        WS["Spring STOMP WebSocket\n(/ws-native, /ws)"]
    end

    subgraph Backend["Java 17 + Spring Boot 3.3 Backend"]
        REST["REST Controllers\n(Orders, Calls, Ops, Translate)"]
        TR["TranslationService\n(8 Languages + Auto-Detect + Batch)"]
        AI["ConvoZen Intelligence Engines\n(Escalation, COD Guardrails, Inbound AI)"]
    end

    subgraph Data["Persistence & Pluggable AI"]
        DB[("MySQL 8 Database\n(+ Optional H2 Profile)")]
        EXT["Zero-Key Built-in Engine\n/ Sarvam AI / Google Cloud"]
    end

    Angular <--> WRTC
    Angular <--> WS
    Angular <--> REST
    WS <--> Backend
    TR <--> EXT
    Backend <--> DB
```

---

## Differences Between the 3 ConvoZen Reference Use Cases

| Dimension | 1. Escalation Monitoring | 2. Collections (COD Resolution) | 3. Inbound Multilingual AI Support |
|---|---|---|---|
| **Reference** | `convozen.ai/use-cases/escalation-monitoring` | `convozen.ai/use-cases/collections` | `convozen.ai/use-cases/inbound` |
| **Core Objective** | Detect high-risk, frustrated delivery calls in real time and transfer to a supervisor before churn or complaints. | Recover Cash-on-Delivery (COD) payments smoothly while enforcing polite, compliant rider communication. | Resolve incoming customer delivery queries 24/7 in any of 8 Indian languages with zero wait time. |
| **When It Runs** | Continuously during live **Customer ⇄ Partner** calls. | On every active **COD order** during doorstep handover & payment collection. | Whenever a **Customer** initiates a support query via voice or text. |
| **Key AI Signals** | Live sentiment drop, late-delivery anger, refund/cancel demands, legal/social threats. | 4-point compliance guardrail checklist (Greeting, Amount Disclosure, UPI/Receipt, PTP/Paid) + tone violations & disputes. | Auto-detected Indic language + intent classification (`ORDER_TRACKING`, `MISSING_ITEM_REFUND`, `ADDRESS_CHANGE`, `COD_DISPUTE`). |
| **Primary Output** | `HIGH`/`CRITICAL` alert, Next-Best-Action & **1-click Supervisor Handoff** with full translated context. | Compliance Score (0–100%), instant **UPI Payment Link**, PTP schedule, or Dispute routing. | Localized AI text + TTS voice reply (`AI_RESOLVED`) or **Smart-Routed Ticket**. |
| **Backend Service & Table** | `AiIntelligenceService` → `escalation_alerts` | `CodCollectionsService` → `cod_collections` | `InboundAiAgentService` → `inbound_tickets` |

---

## Project Structure

```text
.
├── Makefile                                  # Standardized build, run, test & cleanup commands
├── .env.example                              # Environment variable template (MySQL & optional AI keys)
├── .gitignore                                # Clean Git ignore rules (excludes target, node_modules, dist)
├── README.md                                 # Project documentation & setup guide
├── database/
│   ├── schema.sql                            # MySQL 8+ DDL (8 normalized tables)
│   └── seed.sql                              # Sample Indian users & initial data
├── backend/                                  # Java 17 + Spring Boot 3.3 Backend
│   ├── pom.xml                               # Maven dependencies (Web, WebSocket, JPA, MySQL, H2)
│   ├── mvnw / mvnw.cmd                       # Cross-platform Maven Wrapper
│   └── src/
│       ├── main/
│       │   ├── java/com/quickvaani/
│       │   │   ├── QuickVaaniApplication.java
│       │   │   ├── config/                   # WebSocketConfig, CorsConfig, DataInitializer
│       │   │   ├── controller/               # Bootstrap, Order, Call, Ops, Signaling controllers
│       │   │   ├── model/                    # 8 JPA Entities (User, DeliveryOrder, CallSession, etc.)
│       │   │   ├── repository/               # 8 Spring Data JPA Repositories
│       │   │   └── service/                  # SupportedLanguage, Translation, AiIntelligence, CodCollections, InboundAiAgent
│       │   └── resources/
│       │       ├── application.yml           # Default MySQL 8 + AI Provider configuration
│       │       └── application-h2.yml        # Optional zero-config H2 MySQL-mode profile
│       └── test/java/com/quickvaani/
│           └── QuickVaaniBackendTests.java   # Integration tests (8 languages, batch re-translate, 3 use cases)
└── frontend/                                 # Angular Responsive Web Application
    ├── angular.json
    ├── package.json
    ├── tsconfig.json
    └── src/
        ├── index.html
        ├── styles.css                        # QuickVaani design system tokens & utilities
        └── app/
            ├── app.ts / app.html / app.css   # Top navigation shell & live WebSocket indicator
            ├── app.config.ts / app.routes.ts # App routing & HttpClient setup
            ├── core/                         # models.ts, api.service.ts, realtime.service.ts, speech.service.ts, webrtc.service.ts
            └── features/
                ├── customer/                 # Customer Tracking, Store, Quick Messages & Inbound AI
                ├── partner/                  # Rider Dashboard, COD Banner, Voice Assist & AI Summaries
                ├── call-overlay/             # Live WebRTC Multilingual Call & Dynamic Dual Subtitles
                ├── demo/                     # Side-by-Side Split Live Translation Playground
                ├── ops-console/              # ConvoZen Operations Dashboard (Escalation, COD, Inbound)
                └── use-cases/                # Dedicated Use Case Differences reference page
```

---

## Getting Started

### Prerequisites
- **Java 17+** (`java -version`)
- **Node.js 20+** & **npm** (`node -v`)
- **MySQL 8+** *(optional if running the embedded H2 smoke-test profile)*
- **Chrome or Edge** *(recommended for native Browser Web Speech STT and Indic TTS voices)*

### 1. Environment Setup
Copy `.env.example` or export environment variables if your MySQL credentials differ from `root`/`root`:
```bash
cp .env.example .env
```

### 2. Using `Makefile` Commands
```bash
# View all available commands
make help

# Install Angular frontend dependencies
make setup

# Initialize MySQL database (optional — Spring Boot also auto-creates quickvaani_db)
make db-init

# Run Spring Boot backend (MySQL)
make backend

# OR run Spring Boot backend in zero-config H2 MySQL-compatibility mode
make backend-h2

# Run Angular frontend dev server (Terminal 2)
make frontend

# Run backend test suite
make test

# Build full-stack production artifacts
make build
```

### 3. Manual Run (Windows PowerShell)
```powershell
# Terminal 1 — Backend
cd backend
.\mvnw.cmd spring-boot:run
# Or without local MySQL setup:
# .\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=h2"

# Terminal 2 — Frontend
cd frontend
npm install
npm start
```
Open **`http://localhost:4200`** in your browser.

---

## Key REST & WebSocket Endpoints

| Protocol | Endpoint | Description |
|---|---|---|
| `GET` | `/api/languages` | Returns all 8 supported Indian languages |
| `PATCH` | `/api/users/{id}/language` | Updates user's preferred language & broadcasts sync via WebSocket |
| `POST` | `/api/translate/batch` | Re-translates live messages/subtitles immediately on language change |
| `GET` / `POST` | `/api/orders` | List or place quick-commerce delivery orders (`COD` / `PREPAID`) |
| `POST` | `/api/orders/{id}/quick-messages` | Sends & auto-translates one-tap quick delivery messages |
| `POST` | `/api/calls/start` | Starts a live multilingual call session |
| `POST` | `/api/calls/{code}/utterance` | Auto-detects, translates, runs sentiment/escalation/COD analysis & broadcasts dual subtitles |
| `POST` | `/api/calls/{code}/end` | Ends call and generates & stores AI Call Summary |
| `GET` | `/api/ops/overview` | ConvoZen Operations KPIs, escalations, COD guardrails & inbound queue |
| `POST` | `/api/ops/escalations/{id}/handoff` | 1-click AI-to-Human Supervisor Handoff with full context |
| `POST` | `/api/ops/collections/{orderId}/upi` | Dispatches verified UPI payment link & updates COD compliance score |
| `POST` | `/api/ops/inbound/query` | Submits multilingual inbound customer query to AI Support Agent |
| `WS (STOMP)` | `/ws-native` & `/ws` | Real-time WebRTC signaling (`/app/signal/{code}`), live subtitles, quick messages & ops alerts |

---

## Optional Production Cloud AI Providers
QuickVaani works **out of the box with zero API keys** using Browser Web Speech STT/TTS, its built-in 8-language Indic delivery phrasebook, live MyMemory HTTP translation, and local ConvoZen NLP engines.

To upgrade to commercial cloud Indic voice/translation APIs, configure environment variables before launching the backend:
- **Sarvam AI:** `AI_TRANSLATION_PROVIDER=sarvam` + `SARVAM_API_KEY=<your_key>`
- **Google Cloud Translate:** `AI_TRANSLATION_PROVIDER=google` + `GOOGLE_TRANSLATE_API_KEY=<your_key>`
- **OpenAI:** `OPENAI_API_KEY=<your_key>`

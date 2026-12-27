# PitchPulse AI (Android / Kotlin)

PitchPulse AI is a native Android application built with **Kotlin**, **Jetpack Compose**, **Material 3 Adaptive**, **MVVM**, **Hilt**, **Repository Pattern**, **Navigation Compose**, **Firebase AI Logic (Gemini 2.5 Flash)**, and **Cloud Firestore**.

## Features & Screens
1. **Home** (`HomeScreen`): Enter a startup idea (`20..1000` chars) and target customer (`5..250` chars) with live character counters, quick persona chips, inline input validation, non-destructive error banners, recent saved pitches, and one-tap **Preview Sample Bakery Analysis**.
2. **Analysis Dashboard** (`AnalysisDashboardScreen`): Visual Material 3 cards and custom Compose Canvas charts—**Idea Readiness Score** gauge, **Signal Breakdown** horizontal bars (Problem Urgency, ICP Clarity, Willingness to Pay, Execution Risk), **Problem**, **Solution & Value Prop**, **Target Customer**, **Biggest Risk**, Strengths, and Blind Spots.
3. **Assumption Matrix** (`AssumptionMatrixScreen`): Interactive 2×2 **Risk vs. Uncertainty** scatter plot (`TEST IMMEDIATELY`, `VALIDATE NEXT`, `MONITOR`, `DEFER / WATCH`) with clickable numbered pins and expandable detail cards.
4. **Interview Questions** (`InterviewQuestionsScreen`): Generates **5 unbiased Mom-Test customer discovery questions** with validation tags and interview tips. Supports copying, **editing**, and **deleting** (with Undo) before Human Approval.
5. **Human Approval** (`HumanApprovalScreen`): Human-in-the-loop review checklist with progress meter, per-section **Approve / Request Edit** toggles, inline question editing/deletion, optional Founder Notes, and **Approve & Save to Firebase**.

## Architecture
- `domain/model`: Immutable Kotlin domain models (`PitchAnalysis`, `Assumption`, `DiscoveryQuestion`, `DataOutcome`).
- `domain/validation`: `InputValidator` and `AiOutputValidator` (enforcing `problem`, `solution`, `targetCustomerInsight`, `biggestRisk`, `assumptions`, and 5 discovery questions).
- `domain/error`: Sealed `PitchPulseError` hierarchy (`Validation`, `Offline`, `Timeout`, `RateLimited`, `SafetyBlocked`, `MalformedAiOutput`, `ConfigurationMissing`, `AuthFailed`, `FirestoreSyncFailed`).
- `data/source`: `FirebaseGeminiAnalysisDataSource` (Firebase AI Logic `Schema.obj` + `withTimeout` + 1x repair retry) and `FirebaseFirestorePitchDataSource` (Firebase Anonymous Auth + Cloud Firestore real-time snapshots).
- `data/repository`: `PitchRepository` & `DefaultPitchRepository` combining Gemini inference, local reactive state, and graceful Cloud Firestore sync fallback.
- `ui/`: Screen-level `@HiltViewModel`s collecting `StateFlow` via `collectAsStateWithLifecycle`, Navigation Compose (`NavHost` + `@Serializable` routes), and `NavigationSuiteScaffold` adaptive chrome (`NavigationBar` ↔ `NavigationRail`).

## Setup Firebase & Gemini
1. In the Firebase Console, create/open your project and register Android app `com.pitchpulse.ai`.
2. Download `google-services.json` and place it at `app/google-services.json`.
3. Enable **Firebase AI Logic** (Gemini Developer API), **Authentication → Anonymous**, and **Cloud Firestore** (deploy [firestore.rules](firestore.rules)).

## Build & Unit Tests
```powershell
.\gradlew.bat testDebugUnitTest assembleDebug
```

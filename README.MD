# Token Calculator 🧮

**An Android app that answers one question: *how far does my AI budget go?***

Enter your balance once, and instantly see how many tokens it buys across AI models — with per-1M-token pricing, live exchange rates, and a usage mix you control. Built for developers comparing LLM API costs for side projects and production traffic alike.

[![Android](https://img.shields.io/badge/Android-minSdk%2024%20%C2%B7%20targetSdk%2037-3DDC84?logo=android&logoColor=white)](https://developer.android.com)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.5-7F52FF?logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white)](https://developer.android.com/compose)  
[![](https://i.imgur.com/vbFJRFm.png)](https://play.google.com/store/apps/details?id=com.yoesuv.tokencalculator)

---

## ✨ Features

- **Budget → token coverage** — enter a balance in **USD or IDR** and see the estimated token coverage for each model, computed from cache-read / input / output rates per 1M tokens and your own usage mix.
- **Compare up to 5 models side by side** — estimated coverage plus input and output prices at a glance.
- **Adjustable usage mix** — fine-tune the cache read / input / output split (default 65% / 25% / 10%) with a live preview and one-tap reset. Shares always total 100%.
- **Smart coverage states** — clear *Unlimited* and *Unavailable* states instead of misleading zero-token results.
- **Searchable model catalog** — open model details for context window, max output, modalities, release date, knowledge cutoff, and cache-read pricing.
- **Price overrides** — try your own rates with session-only overrides that never touch the catalog.
- **Live FX rates** — balance in IDR is converted with live exchange rates (cached offline via DataStore).
- **Offline-first catalog** — a bundled snapshot of 77 models from 17 providers shows instantly, then refreshes from the live catalog when the network is available.
- **Adaptive layouts** — purpose-built UIs for phones, tablets, foldables, and landscape, driven by window size classes and fold posture. Dark theme included.

### Model coverage

The catalog spans models from **17 providers**, including OpenAI, Anthropic (Claude), Google (Gemini), DeepSeek, xAI (Grok), Qwen, Mistral, Meta, Moonshot (Kimi), Z.ai (GLM), MiniMax, StepFun, Tencent (Hunyuan), Thinking Machines, Upstage, Xiaomi, and Amazon Bedrock.

## 🧮 How the math works

A simple token counter assumes every token costs the same. This app doesn't:

```
blended price = (cache% × cache price) + (input% × input price) + (output% × output price)
token coverage = (balance ÷ blended price) × 1,000,000
```

Your usage mix mirrors real traffic — agent-heavy workloads with lots of cache hits get honest estimates, not worst-case guesses.

## 🛠 Tech stack

| Layer | Choices |
| --- | --- |
| UI | Jetpack Compose · Material 3 · Navigation Compose · adaptive layouts (WindowSizeClass + FoldingFeature) |
| Architecture | MVVM · unidirectional state flow · pure-Kotlin domain layer |
| Data | Firebase (live catalog, protected by App Check with Play Integrity; Analytics + Crashlytics) · Ktor client · DataStore preferences · kotlinx.serialization |
| Platform | Kotlin 2.5 · AGP 9.5 · compileSdk 37 · minSdk 24 · core library desugaring |
| Quality | 16 unit-test suites covering pricing math, usage-mix editing, catalog validation, adaptive layout, and ViewModels |

## 📁 Project structure

```
app/src/main/java/com/yoesuv/tokencalculator/
├── adaptive/      # Window size classes, fold features, layout resolution
├── data/          # Catalog (bundled + Firebase), FX rates, preferences
├── domain/        # Pure Kotlin: pricing, coverage, usage mix, formatting
├── navigation/    # Compose navigation destinations
└── ui/
    ├── components/   # Model cards, provider marks, adaptive top bar, …
    ├── screens/      # Calculator, Add Models, Splash, About
    └── theme/        # Material 3 theme, tokens, dark mode
```

The `docs/mobile-ui-ux/` directory contains the full 10-part UI/UX design plan the app was built against (foundation → theme → pricing rules → screens → accessibility).

## 🚀 Getting started

1. Clone the repo and open it in **Android Studio**.
2. Create `app/.env` with your Firebase configuration (every `KEY=VALUE` becomes a `BuildConfig` field):

   ```env
   FIREBASE_API_KEY=…
   FIREBASE_PROJECT_ID=…
   FIREBASE_APP_ID=…
   # Optional: App Check debug token, catalog endpoint, FX endpoint
   ```

3. Build and run:

   ```bash
   ./gradlew assembleDebug     # debug APK
   ./gradlew testDebugUnitTest # unit tests
   ```

> **Note:** the live catalog request is protected by Firebase App Check (Play Integrity). Without valid Firebase config, the app still works using the bundled offline snapshot — but no live refresh or FX update will occur.

## ⚠️ Data accuracy

Model pricing is collected manually from various sources and may be inaccurate or out of date. Always verify prices with the official model provider before making decisions. Token Calculator is **not affiliated with any AI model provider**.

## 🔗 Links

- 🌐 **Web version** — [token-calculator-43db8.web.app](https://token-calculator-43db8.web.app/)
- 💬 **X (Twitter)** — [@yoesuv](https://x.com/yoesuv)
- ☕ **Buy me a coffee** — [buymeacoffee.com/yoesuv](https://buymeacoffee.com/yoesuv)

---

Made with ❤️ by [yoesuv](https://x.com/yoesuv)

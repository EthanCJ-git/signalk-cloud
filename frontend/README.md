# SignalK Cloud — Frontend

React + TypeScript web client for the SignalK Cloud platform. Provides Cognito
login, a live boat dashboard (speed, wind, battery, depth, connection status)
fed over MQTT-over-WebSocket from AWS IoT Core, and subscription/upgrade UI.

> **Status:** initial scaffold. The component/service/store code was reconstructed
> from the original design conversation; the Vite build tooling and entry point
> (`main.tsx`, `index.html`, configs) were added to make it runnable. Config
> values in `src/config/aws.ts` are **placeholders** — wire them to real Cognito
> / IoT Core values (ideally via env vars) before use.

## Stack

- [Vite](https://vitejs.dev/) + React 18 + TypeScript
- [zustand](https://github.com/pmndrs/zustand) for state (`src/store/`)
- [AWS Amplify v6](https://docs.amplify.aws/) auth (`@aws-amplify/auth`, `@aws-amplify/core`)
- [mqtt](https://github.com/mqttjs/MQTT.js) for the live IoT Core WebSocket connection

## Layout

```
src/
├── App.tsx                     # Auth gate → LoginPage or Dashboard; wires MQTT lifecycle
├── main.tsx                    # Vite entry point
├── config/aws.ts               # Cognito + IoT endpoint config (PLACEHOLDERS)
├── context/AuthContext.tsx     # Amplify auth provider, credentials for IoT
├── services/mqttService.ts     # SigV4-signed MQTT-over-WSS client to IoT Core
├── store/
│   ├── boatStore.ts            # Live sensor state
│   └── subscriptionStore.ts    # Subscription tier / feature gating
└── components/
    ├── Dashboard.tsx           # Dashboard layout
    ├── SpeedDisplay.tsx / WindDisplay.tsx / BatteryDisplay.tsx / DepthDisplay.tsx
    ├── ConnectionStatus.tsx
    ├── LoginPage.tsx
    ├── PolarChart.tsx          # Polar performance chart (gated feature)
    └── UpgradePrompt.tsx
```

## Develop

```bash
npm install
npm run dev        # start Vite dev server on http://localhost:5173
npm run typecheck  # tsc --noEmit
npm run build      # production build to dist/
```

## Follow-ups

Tracked on GitHub — see the frontend development issue. Known next steps:
placeholder AWS config → env-driven, styling/CSS, error/loading states,
routing if more views are added, and tests.

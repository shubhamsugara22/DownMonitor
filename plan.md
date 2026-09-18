# DownMonitor — Project Plan

> Single dashboard Android app showing real-time status of cloud services.
> Dark UI · Real service icons · Push alerts on downtime.

---

## Vision

A DevOps engineer's best friend on mobile. Open the app and know in 3 seconds
whether GitHub, AWS, Datadog, or any other service you depend on is down —
before your Slack blows up.

---

## Current Status (Phase 1 — Done)

- [x] Android Studio set up
- [x] Project created (Kotlin + Jetpack Compose)
- [x] Retrofit API calls working
- [x] MVVM architecture in place
- [x] Live status showing for: GitHub, Cloudflare, Atlassian, Vercel
- [x] Color-coded status badges (green / amber / red)
- [x] Real phone testing working
- [x] Code pushed to GitHub

---

## Next Session — Phase 2 (UI Overhaul + Notifications)

### Week Goals

| # | Task | Priority |
|---|------|----------|
| 1 | Dark theme implementation | High |
| 2 | Real service icons (SVG/PNG) | High |
| 3 | Fix Datadog URL | High |
| 4 | Add MongoDB + CircleCI | Medium |
| 5 | WorkManager background polling (15 min) | High |
| 6 | Push notification on status change | High |
| 7 | AWS custom parser | Medium |

---

## UI Design Spec

### Theme
- **Background:** #0D0D0D (near black)
- **Surface / Cards:** #1A1A1A
- **Primary accent:** #FFFFFF (white text, icons)
- **Secondary text:** #9E9E9E (grey)
- **Status colors:**
    - Operational → #00C853 (bright green)
    - Minor issue → #FFD600 (yellow)
    - Major outage → #FF6D00 (orange)
    - Critical → #D50000 (red)
    - Unreachable → #424242 (dark grey)

### Layout
```
┌─────────────────────────────────┐
│  DownMonitor          🔔  ↻     │  ← TopBar (dark)
├─────────────────────────────────┤
│  ✅ All Systems Operational      │  ← Summary banner
├─────────────────────────────────┤
│  🟢 [GitHub icon]  GitHub        │
│     All Systems Operational  →  │
├─────────────────────────────────┤
│  🟡 [Cloudflare icon] Cloudflare │
│     Minor Service Disruption → │
├─────────────────────────────────┤
│  🟢 [Datadog icon]  Datadog      │
│     No Incidents             →  │
└─────────────────────────────────┘
```

### Cards
- Rounded corners: 12dp
- Real service logo (left) — 36×36dp
- Service name bold white (right of logo)
- Status description in grey below name
- Colored dot indicator (right edge)
- Tap card → Incident detail screen

### Animations
- Shimmer loading effect while fetching
- Pulse animation on red/critical status dot
- Smooth color transition on status change

---

## Services Roadmap

### Phase 2 — Confirmed working (standard Statuspage API)
| Service | Base URL |
|---------|----------|
| GitHub | githubstatus.com |
| Cloudflare | cloudflarestatus.com |
| Atlassian | jira-software.status.atlassian.com |
| Vercel | vercel-status.com |
| Datadog | status.datadoghq.com ← fix URL |
| MongoDB | status.mongodb.com ← add |
| CircleCI | status.circleci.com ← add |

### Phase 3 — Custom parsers needed
| Service | API Type |
|---------|----------|
| AWS | Custom JSON |
| GCP | XML feed |
| PagerDuty | JS-rendered (RSS fallback) |

---

## Notification Plan

### Trigger
WorkManager polls every 15 minutes in background.
Compares new status vs cached status in DataStore.
If indicator changes from "none" → anything else: fire notification.

### Notification design
```
[App icon]  DownMonitor
GitHub is experiencing issues
Major service disruption · 2 mins ago
[View Details]  [Dismiss]
```

### Notification channels
- **Downtime Alerts** — HIGH priority, sound on
- **Recovery Alerts** — DEFAULT priority, silent

---

## Monetization (Freemium)

| Feature | Free | Pro (₹299/month) |
|---------|------|-------------------|
| Services shown | 5 | Unlimited |
| Notification alerts | ❌ | ✅ |
| Custom service URLs | ❌ | ✅ |
| Refresh interval | Manual | 15 min auto |
| Incident history | ❌ | 7 days |

---

## Tech Stack

| Layer | Technology |
|-------|-----------|
| Language | Kotlin |
| UI | Jetpack Compose + Material3 |
| Networking | Retrofit + OkHttp |
| Architecture | MVVM + StateFlow |
| Background work | WorkManager |
| Local storage | DataStore |
| Notifications | NotificationManager + WorkManager |
| Icons | Coil (image loading) |
| Payments | Google Play Billing (Phase 4) |

---

## Phase Breakdown

| Phase | Focus | Timeline |
|-------|-------|----------|
| 1 ✅ | Core fetch + display | Done |
| 2 | Dark UI + icons + notifications | Week 2 |
| 3 | AWS/GCP custom parsers + incident detail | Week 3–4 |
| 4 | Freemium + Play Store publish | Week 5–6 |

---

## GitHub
- Repo: github.com/yourname/down-monitor
- Branch strategy: `main` (stable) + `dev` (work in progress)
- Commit after every working feature

---

*Last updated: Session 2*
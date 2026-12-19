# AutoPilot - Automation & VPN Agent

AutoPilot is a high-performance Android & Capacitor application featuring automated browsing sessions, proxy routing, scheduling, workflow rules, and VPN protection.

## Project Structure
- **Home**: Dashboard with status pill, stats counters, quick automations, active tasks, and schedules.
- **Agent**: Popup Agent session runner with target links management, identity switcher, session timer, and live simulation logs.
- **Automate**: Workflows and rules manager with timed sessions and proxy rotation rules.
- **VPN**: Residential proxy protection with latency pings, Paid Pro servers, and Free ISP nodes.
- **Profile**: Account details, root access checks, JSON backup/restore, and Capacitor/APK readiness checklist.

---

## Getting Started & Pushing to GitHub

1. Initialize Git and commit your project:
   ```bash
   git init
   git add .
   git commit -m "Initial commit for AutoPilot"
   ```

2. Add your GitHub remote and push:
   ```bash
   git remote add origin https://github.com/your-username/autopilot.git
   git branch -M main
   git push -u origin main
   ```

---

## Building Locally & Capacitor Sync

To build web assets and sync with Capacitor:
```bash
npm install
npm run build
npx cap sync android
```

To build the debug APK locally via Gradle:
```bash
chmod +x gradlew
./gradlew assembleDebug
```
The resulting debug APK will be located at `app/build/outputs/apk/debug/app-debug.apk`.

---

## GitHub Actions Automated APK Builds

Every push to `main` triggers the GitHub Actions workflow (`.github/workflows/android-apk.yml`), which compiles the project and generates `autopilot-debug-apk` as a downloadable workflow artifact.

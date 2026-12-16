import type { CapacitorConfig } from "@capacitor/cli";

// The standalone mobile repository ships the reviewed web bundle under the
// Android assets directory. The parent web repository can replace that bundle
// before running `npx cap sync android`.
const config: CapacitorConfig = {
  appId: "app.fittrack.mobile",
  appName: "AI FitTrack",
  webDir: "app/src/main/assets/public",
  android: { allowMixedContent: false },
  server: { androidScheme: "https" },
};

export default config;

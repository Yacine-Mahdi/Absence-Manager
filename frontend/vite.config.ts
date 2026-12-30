import { defineConfig } from "vite";
import { resolve } from "node:path";

export default defineConfig({
  server: {
    port: 5173,
    proxy: {
      // Same origin for the browser => session cookie + CSRF work without CORS.
      "/api": "http://localhost:8080",
      // Regex keys (^...$) so that /login.html is NOT proxied, only POST /login.
      "^/login$": "http://localhost:8080",
      "^/logout$": "http://localhost:8080",
    },
  },
  build: {
    outDir: "../src/main/resources/static", // Spring Boot serves the build output
    emptyOutDir: true,
    rollupOptions: {
      input: {
        main: resolve(__dirname, "index.html"),
        login: resolve(__dirname, "login.html"),
        "access-denied": resolve(__dirname, "access-denied.html"),
        teams: resolve(__dirname, "hr/teams.html"),
        users: resolve(__dirname, "hr/users.html"),
        holidays: resolve(__dirname, "hr/holidays.html"),
        "new-request": resolve(__dirname, "employee/new-request.html"),
        "my-requests": resolve(__dirname, "employee/my-requests.html"),
        team: resolve(__dirname, "employee/team.html"),
        inbox: resolve(__dirname, "manager/inbox.html"),
        calendar: resolve(__dirname, "calendar.html"),
        dashboard: resolve(__dirname, "manager/dashboard.html"),
      },
    },
  },
});

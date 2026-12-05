# Setup & Run Guide (New Device)

## Project: No Student Left Behind
A full-stack academic progress tracking, subject-level remediation, and AI career guidance platform.

---

## 1. Prerequisites

Install the following on the new device before cloning:

| Tool | Required Version | Notes |
| :--- | :--- | :--- |
| **Git** | Latest | For cloning the repository |
| **Java (JDK)** | **JDK 21** (e.g., Eclipse Temurin / Corretto 21) | Required by `backend/build.gradle` |
| **Node.js & npm** | **Node.js 20+** (includes `npm`) | Matches `.github/workflows/ci.yml` |
| **PostgreSQL** | **PostgreSQL 16+** (local or Neon cloud DB) | H2 in-memory DB is also bundled for quick offline testing |
| **IDE (Optional)** | IntelliJ IDEA / VS Code | Recommended for running/debugging Java & React |

Verify installations in a terminal:

```bash
git --version
java -version
node -v
npm -v
```

---

## 2. Clone the Repository

```bash
git clone https://github.com/akshay-hole/No-Student-Left-Behind.git
cd No-Student-Left-Behind
git checkout feature/student-module-phase-1
```

*(Use `main` if your latest changes have been merged to `main`.)*

---

## 3. Backend Setup & Run (`http://localhost:8080`)

### 3.1 Environment Configuration
Create or update `backend/.env` (or set system/IDE environment variables) with your database, JWT, and AI credentials:

```env
# Database (PostgreSQL / Neon)
SPRING_DATASOURCE_URL=jdbc:postgresql://<HOST>:5432/<DB_NAME>?sslmode=require
SPRING_DATASOURCE_USERNAME=<DB_USER>
SPRING_DATASOURCE_PASSWORD=<DB_PASSWORD>

# JWT Secret (minimum 256-bit / 32+ characters)
JWT_SECRET=<YOUR_BASE64_OR_HEX_JWT_SECRET>
JWT_EXPIRATION_MS=86400000

# AI Provider ('gemini' or 'groq')
AI_PROVIDER=gemini
GEMINI_API_KEY=<YOUR_GEMINI_API_KEY>
GEMINI_MODEL=gemini-flash-lite-latest
GROQ_API_KEY=<OPTIONAL_GROQ_API_KEY>

# CORS & Seeding
CORS_ALLOWED_ORIGINS=http://localhost:5173,http://127.0.0.1:5173
APP_SEED_ENABLED=false
APP_SEED_FORCE_RESET=false
```

> **Note:** Set `APP_SEED_ENABLED=true` on your very first run if you are starting with an empty database and want sample departments, roles, and accounts auto-created. Set it back to `false` afterward.
> Hibernate uses `ddl-auto: update` (no Flyway migrations are used), so tables are created/updated automatically on startup.

### 3.2 Run Backend via Terminal

**Windows (PowerShell / CMD):**
```bat
cd backend
.\gradlew.bat bootRun
```

**macOS / Linux:**
```bash
cd backend
chmod +x gradlew
./gradlew bootRun
```

### 3.3 Run Backend via IntelliJ IDEA
1. Open the `backend` folder (or root repo) in IntelliJ IDEA and let Gradle sync using **JDK 21**.
2. Open `BackendApplication.java` and click **Run**.
3. **Important:** If you see IPv6/network issues connecting to PostgreSQL, add this VM option in your IntelliJ Run Configuration:
   ```text
   -Djava.net.preferIPv4Stack=true
   ```
   *(Gradle's `bootRun` task already sets this automatically in `backend/build.gradle`.)*

### 3.4 Verify Backend Is Running
Once you see `Started BackendApplication in ... seconds`, test the health endpoint:
- Health check: `http://localhost:8080/api/v1/health`

---

## 4. Frontend Setup & Run (`http://localhost:5173`)

The frontend uses **React 19 + TypeScript + Vite 8**. Vite proxies all `/api/*` requests directly to `http://localhost:8080` (configured in `frontend/vite.config.ts`), so no separate proxy setup is needed for local development.

### 4.1 Install Dependencies & Start Dev Server

Open a **new terminal** window:

```bash
cd frontend
npm install
npm run dev
```

You should see:
```text
VITE v8.x.x ready in ... ms
➜  Local:   http://localhost:5173/
```

### 4.2 Production Typecheck & Build Check (Optional)

```bash
cd frontend
npm run build
```

---

## 5. Open & Test the Application

1. Make sure **both** terminals are running:
   - **Backend:** `http://localhost:8080`
   - **Frontend:** `http://localhost:5173`
2. Open **`http://localhost:5173/login`** in your browser.
3. Log in with your seeded/database credentials:
   - **Super Admin:** `admin` / `password123`
   - **Department Admin (Computer):** `deptadmin_comp` / `password123`
   - **Faculty:** `prof.kulkarni` / `password123`
   - **Student:** `ananya` / `password123`

---

## 6. Common Troubleshooting

| Issue | Cause | Fix |
| :--- | :--- | :--- |
| **`502 Bad Gateway` on `/api/v1/...`** | Frontend is running on `5173`, but Backend on `8080` is not running yet. | Start the backend (`.\gradlew.bat bootRun`) and wait for `Started BackendApplication`. |
| **`Port 8080 was already in use`** | An older Java/Spring Boot process is still running on port `8080`. | Windows: `netstat -ano \| findstr :8080` then `taskkill /PID <PID> /F`. macOS/Linux: `lsof -ti:8080 \| xargs kill -9`. |
| **`NoRouteToHostException` / DB connection failed** | Network/VPN blocks port `5432`, or device is offline. | Check internet/VPN access to PostgreSQL port `5432`, or verify `SPRING_DATASOURCE_URL`. |
| **`401 Unauthorized` in browser console** | Stale JWT token in `localStorage` from a previous session/DB. | Refresh or log out and sign in again at `http://localhost:5173/login`. |
| **`npm run dev` fails on new device** | Missing or outdated `node_modules` / Node `< 20`. | Upgrade to Node.js 20+, delete `frontend/node_modules`, and run `npm install`. |

# 🎙️ Smart AI Interview Coach

A production-ready full-stack AI Interview Coach platform built on Java (Spring Boot) and React. It leverages the browser Web Speech API for zero-cost, high-fidelity real-time voice recognition and OpenAI GPT models to evaluate technical answer accuracy, structural communication flow, and provide resume skill gap analyses.

---

## 🏗️ Architecture

```
                    ┌─────────────────────────┐
                    │      React Frontend     │
                    │   (Web Speech API Mic)  │
                    └────────────┬────────────┘
                                 │ HTTP / JWT
                                 ▼
                    ┌─────────────────────────┐
                    │   Spring Boot Backend   │
                    │   (Spring Security)     │
                    └────────────┬────────────┘
                                 │
                   ┌─────────────┴─────────────┐
                   ▼                           ▼
       ┌──────────────────────┐    ┌──────────────────────┐
       │   PostgreSQL Database│    │      OpenAI API      │
       │   (Session History)  │    │  (Question/Scores)   │
       └──────────────────────┘    └──────────────────────┘
```

---

## ⚡ Key Features

1. **Dual Mode Submission**: Candidates can type or speak their answers.
2. **Web Speech Recognition**: Translates speaking to text dynamically in the browser (zero paid API dependencies).
3. **Countdown Timers**: Auto-submits answers on expiration.
4. **Speech Metrics Analysis**: Measures word counts, pause indicators, and Speaking Speed (WPM).
5. **Detailed Scoreboard Evaluation**: Separates scores into Technical Accuracy, Grammar, Confidence, Completeness, and Communication.
6. **Resume Parsing & Skill Gap Analysis**: Upload a resume PDF and compare matching skills against a target Job Description.

---

## ⚙️ Development Installation

### Prerequisites
- Java 17 or higher
- Node.js 18+
- PostgreSQL
- OpenAI API Key

### Backend Setup
1. Duplicate `.env.example` to `.env` and fill in your variables:
   ```bash
   cp .env.example .env
   ```
2. Build and run the Spring Boot application:
   ```bash
   mvn clean spring-boot:run
   ```

### Frontend Setup
1. Navigate to the `frontend` folder:
   ```bash
   cd frontend
   ```
2. Install dependencies and start the Vite dev server:
   ```bash
   npm install
   npm run dev
   ```

---

## 🐳 Docker Deployment

To launch the entire stack (Postgres database, Spring Boot API, and Nginx-powered React client) instantly:

```bash
docker-compose up --build
```
- Access Frontend client: `http://localhost:3000`
- Access Backend API: `http://localhost:8080`

---

## 🛡️ Security Best Practices Implemented
- **PDF Bomb Protection**: Strictly limits files to 5MB and enforces `application/pdf` validation.
- **Dynamic CORS Policy**: Replaces open wildcard origins with whitelist patterns matching development/production ports.
- **Global Error Handling**: Custom Spring `@RestControllerAdvice` prevents leaking sensitive internal stack traces to HTTP responses.

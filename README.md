# SentinelTwin — Digital Twin Framework for Intelligent Hospital Security

SentinelTwin is a full-stack hospital security management and 3D digital twin platform built with **Java Spring Boot 3.4**, **PostgreSQL 17**, **React.js + Three.js**, **STOMP WebSockets**, and **YOLOv8 / OpenCV**.

## Architecture

- `backend/` — Spring Boot 3.4.5 REST API, JWT role-based authentication (`ADMIN`, `SECURITY_OFFICER`, `RECEPTIONIST`), Flyway + JPA PostgreSQL persistence, Explainable Adaptive Threat Prioritization Engine (`ATPE`), and STOMP/SockJS real-time messaging (`/ws`, `/topic/alerts`, `/topic/rooms`).
- `frontend/` — Vite + React + Three.js 3D hospital clinical digital twin, live WebSocket alerts, visitor pass & QR badge generator, QR/ID gate scanner (with Rahul authorized & Shyam unauthorized presets), and ATPE incident lifecycle workflow.
- `vision/` — Python FastAPI + OpenCV + YOLOv8 service for camera object detection and QR badge decoding.
- `scripts/` — Helper script (`start-postgres.ps1`) to manage the local PostgreSQL 17 server.

## Demo Accounts & Scenarios

| Role | Username | Password | Permissions |
| :--- | :--- | :--- | :--- |
| System Admin | `admin` | `Admin@123` | Full access |
| Security Officer | `officer` | `Officer@123` | Gate QR checks, event simulation, acknowledge/resolve incidents |
| Reception Desk | `receptionist` | `Reception@123` | Register visitors, issue & revoke QR passes |

### Visitor Access Control Examples
- **Rahul Sharma (Authorized Visitor)**: Token `ST-RAHUL-2026` — Active pass permitted for `Reception`, `Corridor`, and `General Ward` (denied in restricted `ICU`, `Pharmacy`, `Emergency`).
- **Shyam Verma (Unauthorized Visitor)**: Token `ST-SHYAM-2026` — Revoked pass/credential; scanning triggers `ACCESS_DENIED` (`CREDENTIAL_REVOKED`), an ATPE threat score, an open incident, a real-time WebSocket alert, and a 3D room status highlight.

## Running Locally

1. **Start PostgreSQL 17**:
   ```powershell
   .\scripts\start-postgres.cmd
   ```
2. **Start Spring Boot Backend** (`http://localhost:8080`):
   ```powershell
   $env:JAVA_HOME = "C:\Program Files\Eclipse Adoptium\jdk-21.0.13.10002-hotspot"
   cd backend
   & "$env:USERPROFILE\.m2\tools\apache-maven-3.9.9\bin\mvn.cmd" spring-boot:run
   ```
3. **Start Vision Service** (`http://localhost:8001`):
   ```powershell
   cd vision
   python -m uvicorn app:app --host 0.0.0.0 --port 8001
   ```
4. **Start Frontend** (`http://localhost:5173`):
   ```powershell
   cd frontend
   npm.cmd run dev
   ```

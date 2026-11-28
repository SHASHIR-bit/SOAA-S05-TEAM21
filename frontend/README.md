# EduAssess — Lightweight Frontend

A lightweight, zero-dependency web frontend (HTML5, CSS3, Vanilla JavaScript) integrated directly with the EduAssess Spring Boot microservices ecosystem via the **API Gateway** (`http://localhost:9090`).

---

## 🚀 How to Run

Because this frontend has **zero npm dependencies**, you can run it in seconds using any of these methods:

### Option 1: Direct in Browser
Simply double-click `index.html` (or drag and drop it into Chrome, Edge, or Firefox).

### Option 2: Lightweight Python Server (Recommended)
Open a terminal in the `frontend` folder and run:
```bash
python -m http.server 3000
```
Then open [http://localhost:3000](http://localhost:3000) in your browser.

### Option 3: VS Code / Eclipse Live Server
Right-click `index.html` and select **"Open with Live Server"**.

---

## 🌟 Key Features

1. **Role-Based Authentication**:
   - **Student**: Browse active exams, take examinations with live timers, select MCQ options (A/B/C/D), submit attempts, and view immediate auto-graded score cards.
   - **Admin / Instructor**: Publish new exams, manage question banks (with answer keys), and review evaluation logs.
2. **Instant Automated Grading**:
   - Compares student answers against `ExamService`'s internal answer key via `EvaluationService`'s OpenFeign client.
   - Computes earned marks, percentage, and detailed performance remarks instantly.
3. **Gateway Status Monitor**:
   - The top navbar automatically pings `http://localhost:9090` every 10 seconds and shows a live **Online/Offline** status pill.
4. **Quick Demo Sign In**:
   - One-click buttons to quickly fill demo credentials for testing (`Admin` or `Student`).

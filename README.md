# HabitLock v2.0 – NT118 (Nhóm 7 – Myid_15)

Ứng dụng di động **HabitLock** theo dõi & rèn luyện thói quen kỷ luật trên nền tảng **Android (Java 11 + XML + Retrofit2 + ZXing QR + Foreground Service)** kết hợp **Backend Node.js (Express 5 + SQLite + JWT + Nodemailer OTP Gmail)** triển khai 24/7 trên VPS.

## Cấu trúc thư mục
- `Front-end/HabitLock/` — Dự án Android Studio (AGP `9.3.0`, compileSdk `37`, JDK `11+`).
- `Back-end/HabitLock-Backend/` — RESTful API Server (`Node.js >= v22.5.0`, Express 5, `node:sqlite`).

## Backend Online (VPS 24/7)
- Base URL: `https://habitlock-api.duckdns.org/`
- Health Check: `https://habitlock-api.duckdns.org/api/health`

## Chạy nhanh (Reproducibility)
### 1. Back-end (Local)
```bash
cd Back-end/HabitLock-Backend
copy .env.example .env
npm install
node test_smoke.js
node server.js
```

### 2. Front-end (Android Studio)
1. Mở **Android Studio** → **File → Open** → chọn `Front-end/HabitLock`.
2. Đợi **Gradle Sync** hoàn tất → chọn Emulator/thiết bị Android (API 26+) → nhấn **Run (`Shift + F10`)**.
3. Mặc định app kết nối thẳng tới VPS `https://habitlock-api.duckdns.org/`.

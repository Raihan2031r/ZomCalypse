# ZomCalypse Backend (Express.js)

Backend JavaScript berbasis **Express.js** sebagai alternatif / pengganti drop-in untuk backend Spring Boot di folder `../backend`. Menggunakan skema PostgreSQL yang sama (`../dump.sql`) dan kontrak REST API + JWT yang kompatibel dengan `../frontend`.

## Setup

```bash
cd backend-express
npm install
cp .env.example .env
```

Isi variabel di `.env`:
- `PORT` (default `8081`)
- `DATABASE_URL` atau `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USER`, `DB_PASSWORD`
- `DB_SSL` (`true` jika pakai PostgreSQL cloud seperti Neon/Railway)
- `JWT_SECRET` (string acak yang kuat)
- `JWT_EXPIRATION` (dalam milidetik, default `86400000` / 24 jam)

## Menjalankan Server

```bash
# Development (auto-reload)
npm run dev

# Production
npm start
```

## Endpoints

| Method | Endpoint | Auth | Deskripsi |
| --- | --- | --- | --- |
| `GET` | `/api/info` | Publik | Health check backend |
| `POST` | `/auth/signup` | Publik | Registrasi player baru |
| `POST` | `/auth/login` | Publik | Login dan dapatkan JWT `token` |
| `GET` | `/api/players/leaderboard/high-score?limit=5` | Publik | Top leaderboard skor |
| `GET` | `/api/players/me` | Bearer JWT | Data player yang sedang login |
| `GET` | `/api/players` | Bearer JWT | Daftar semua player |
| `POST` | `/api/games/save` | Bearer JWT | Simpan state game ke database |
| `GET` | `/api/games` | Bearer JWT | Ambil daftar save game milik player |
| `POST` | `/api/scores` | Bearer JWT | Kirim skor akhir game |

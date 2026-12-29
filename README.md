# SafeMulti — Android APK Builder

Paket ini membungkus aplikasi web **SafeMulti** (`www/index.html`) menjadi file **`.apk` Android** otomatis memakai **Capacitor** dan **GitHub Actions** — jadi kamu tidak perlu install Android Studio di HP atau PC.

## Cara Build APK di GitHub (Gratis, ±3 Menit)

1. Ekstrak seluruh isi ZIP ini lalu upload ke repositori GitHub baru (bisa Private atau Public).
2. Buka tab **Actions** di repositori GitHub tersebut.
3. Workflow **Build SafeMulti APK** akan berjalan otomatis (atau klik **Run workflow**).
4. Setelah selesai (centang hijau), buka hasil build lalu unduh **SafeMulti-APK** (`app-debug.apk`).
5. Pasang `app-debug.apk` di HP Android kamu.

## Alternatif Build Lokal (Jika Ada Android Studio)

```bash
npm install
npx cap add android
npx cap sync android
npx cap open android
```

Lalu di Android Studio pilih **Build -> Build Bundle(s) / APK(s) -> Build APK(s)**.

## Catatan Keamanan

- Semua data tersimpan lokal di perangkat (`localStorage` / WebView storage).
- Aplikasi tidak meminta cookie, password, atau mengirim data ke server mana pun.
- Pastikan tidak memasukkan kata sandi atau token rahasia ke kolom catatan.

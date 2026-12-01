# Aplikasi Keuangan Bulanan (Murni Android Kotlin + Auto Build APK via GitHub)

Aplikasi manajemen keuangan bulanan **murni Android** berbasis **Kotlin + Jetpack Compose + SQLite lokal** yang berjalan langsung di HP tanpa server eksternal, dilengkapi **GitHub Actions** untuk build APK otomatis.

## Fitur Utama
- **Saldo, Pemasukan & Pengeluaran**: Perhitungan saldo keseluruhan dan arus kas bulanan tersimpan di SQLite lokal (`AppDatabaseHelper`).
- **Planning Pembelian**: Catat rencana pembelian beserta estimasi harga & prioritas, serta tombol **Tandai Terbeli** yang otomatis mencatat pengeluaran.
- **Dark & Light Mode**: Mode Terang, Gelap, dan Ikuti Sistem (tersimpan per pengguna).
- **Multi-User & Akun Google**: Registrasi/login beberapa akun berbeda di satu perangkat (isolasi data per `user_id`), serta login/tautkan **Akun Google**.
- **Download Excel (.xlsx) & PDF (.pdf)**: Dihasilkan langsung di HP Android melalui `LocalExportService` (`PdfDocument` & `ZipOutputStream`).
- **Riwayat Bulanan & Grafik Sebulan**: Grafik batang pemasukan & pengeluaran harian 1 bulan penuh (`MonthlyIncomeExpenseChart`) dan rekap riwayat bulanan.

---

## Cara Build APK Otomatis via GitHub (Tanpa Install Android Studio)
1. Buat repository baru di [GitHub](https://github.com/new) (misalnya `keuangan-bulanan-android`).
2. Upload seluruh isi folder project ini ke repository tersebut:
   - **Cara termudah (via Web)**: Klik **Add file → Upload files**, lalu tarik semua folder (`android-kotlin`, `.github`, `.gitignore`, `README.md`) dan klik **Commit changes**.
   - **Atau via Git CLI** (jika Git sudah terpasang):
     ```bash
     git init
     git add .
     git commit -m "Initial commit aplikasi keuangan android"
     git branch -M main
     git remote add origin https://github.com/USERNAME/keuangan-bulanan-android.git
     git push -u origin main
     ```
3. Buka tab **Actions** di repository GitHub Anda, lalu pilih workflow **Build Android APK** (`.github/workflows/build-apk.yml`).
4. Setelah proses selesai (centang hijau), scroll ke bagian **Artifacts** dan download **`keuangan-bulanan-debug-apk`**.
5. Ekstrak file ZIP tersebut, pindahkan `app-debug.apk` ke HP Android Anda, lalu install.

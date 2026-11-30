# ROOMA Android — Room Availability Management

Aplikasi Android untuk **SMK Telkom Purwokerto**: manajemen ketersediaan ruangan, peminjaman kelas, dan progres akademik.
Dibuat dengan **Android Studio (template Empty Views Activity)**, **Kotlin + XML (ViewBinding)**, dan **Room (SQLite)** sebagai database lokal.

Data tersimpan **di dalam HP** (offline), jadi aplikasi tetap jalan tanpa server/XAMPP.

---

## 1. Fitur

### Login
- Login dengan email + kata sandi (akun demo bisa diketuk untuk mengisi otomatis).
- Sesi disimpan di SharedPreferences → tidak perlu login ulang saat aplikasi dibuka kembali.

### Beranda (semua peran)
- Sapaan sesuai waktu (pagi/siang/sore/malam) dan nama pengguna.
- 4 kartu statistik: total ruangan, ruangan tersedia, menunggu persetujuan, disetujui/booking saya.
- Daftar **jadwal hari ini** dan aktivitas booking terakhir.

### Ruangan
- Daftar ruangan (nama, kode, gedung, lantai, kapasitas, fasilitas, status).
- Pencarian nama/kode/gedung.
- Status real-time: **Tersedia / Dipakai / Perbaikan / Nonaktif**.
- **Admin**: tambah, edit, hapus ruangan.
- **Guru & Admin**: tombol **Pinjam** langsung membuka form booking.

### Booking
- Ajukan peminjaman: ruangan, tanggal (date picker dengan navigasi bulan/tahun), jam mulai/selesai (time picker), jumlah peserta, tujuan, dan **catatan tambahan** (opsional, maks. 500 karakter).
- **Tanggal bebas**: semua tanggal mendatang bisa dipilih tanpa batas (bukan hanya besok); tanggal lampau dikunci mengikuti zona waktu **WIB (Asia/Jakarta)**.
- Filter status: Semua / Menunggu / Disetujui / Ditolak / Dibatalkan.
- **Admin**: setujui / tolak (dengan alasan).
- **Pemilik booking**: batalkan pengajuan.
- **Anti double booking**: jadwal yang sudah disetujui tidak bisa dipinjam ulang pada jam yang sama.

### Akademik
- **Siswa**: rata-rata, predikat, nilai per mata pelajaran (progress bar), riwayat penilaian.
- **Guru/Admin**: pilih kelas → rekap nilai siswa → tombol **Input Nilai** (tugas/ujian).

### Pengguna (Admin)
- Daftar pengguna + pencarian.
- Tambah / edit pengguna, aktif–nonaktifkan akun, hapus akun.
- Role: Admin, Guru/Wali Kelas, Siswa.

### Profil
- Informasi akun (email, NIP/NIS, kelas, telepon) + tombol keluar.

---

## 2. Teknologi

| Bagian | Teknologi |
|---|---|
| Bahasa | Kotlin |
| Template | **Empty Views Activity** (XML layout + ViewBinding) |
| UI | Material Components 3 (MaterialCardView, TextInputLayout, Chip, FAB, BottomNavigationView) |
| Database | **Room 2.6.1** (SQLite) — 6 tabel + query relasi |
| Async | Kotlin Coroutines + Flow (`repeatOnLifecycle`) |
| Build | AGP 8.5.2, Kotlin 1.9.24, KSP 1.9.24-1.0.20, Gradle 8.7 |
| minSdk / targetSdk | 24 / 34 |

---

## 3. Struktur Proyek

```
app/src/main/java/com/smk/rooma/
├── LoginActivity.kt              # layar login (launcher)
├── MainActivity.kt               # shell + bottom navigation per peran
├── Session.kt                    # simpan sesi login
├── data/
│   ├── Entities.kt               # User, SchoolClass, RoomEntity, Booking, Subject, Score
│   ├── Daos.kt                   # query Room (Flow + suspend)
│   ├── AppDatabase.kt            # konfigurasi database "rooma.db"
│   ├── Seed.kt                   # data contoh + hash kata sandi
│   └── Repo.kt                   # aturan bisnis (bentrok jadwal, hak akses)
├── ui/
│   ├── UiUtils.kt                # badge status/predikat
│   ├── Dialogs.kt                # 5 dialog form (ruangan, booking, nilai, pengguna, tolak)
│   ├── dashboard/                # DashboardFragment
│   ├── rooms/                    # RoomsFragment + RoomAdapter
│   ├── bookings/                 # BookingsFragment + BookingAdapter
│   ├── academic/                 # AcademicFragment
│   ├── users/                    # UsersFragment + UserAdapter
│   └── profile/                  # ProfileFragment
└── util/Formats.kt               # format tanggal Indonesia, status, predikat
```

Layout XML ada di `app/src/main/res/layout/` (activity, fragment, item, dialog).

---

## 4. Cara Membuka di Android Studio

1. Buka **Android Studio** → **File > Open**.
2. Pilih folder `D:\Downloads\RoomAvailabilityAndroid` (folder yang berisi `settings.gradle.kts`).
3. Tunggu **Gradle Sync** selesai (butuh internet pada sync pertama).
4. Sambungkan HP (USB debugging aktif) atau buat emulator, lalu tekan **Run ▶**.

Build lewat terminal (opsional):

```bash
cd D:\Downloads\RoomAvailabilityAndroid
gradlew assembleDebug      # jika wrapper tersedia
# atau memakai Gradle yang sudah terpasang:
gradle assembleDebug
```

APK hasil build: `app/build/outputs/apk/debug/app-debug.apk`.

---

## 5. Akun Demo

| Peran | Email | Kata sandi |
|---|---|---|
| Admin | `admin@admin.smktelkom-pwt.sch.id` | `Admin7510` |
| Wali Kelas | `ibu.peri@smktelkom-pwt.sch.id` | `Nadia0mdpl` |
| Siswa | `47@student.smktelkom-pwt.sch.id` | `hihuuu123` |
| Siswa | `77@student.smktelkom-pwt.sch.id` | `hihuuu123` |
| Siswa | `26@student.smktelkom-pwt.sch.id` | `hihuuu123` |
| Siswa | `50@student.smktelkom-pwt.sch.id` | `hihuuu123` |
| Siswa | `41@student.smktelkom-pwt.sch.id` | `hihuuu123` |

Akun demo lama tetap ada: `budi.santoso@…` (`guru123`) dan siswa `andi.saputra@…`, `siti.aminah@…`, `rizky.pratama@…`, `nadia.kusuma@…`, `clara.maharani@…`, `bagas.wirawan@…`, `fajar.nugroho@…` (sandi `siswa123`).

---

## 6. Database di Perangkat

- Nama file: **`rooma.db`** (SQLite), dibuat otomatis saat aplikasi pertama kali dijalankan.
- Lokasi: penyimpanan internal aplikasi — **bukan** di folder proyek.
- Data contoh diisi sekali (12 ruangan, 12 pengguna, 6 kelas, 5 mapel, 15 booking, 60+ nilai).

**Melihat isi database saat demo:**

1. Jalankan aplikasi di HP/emulator.
2. Di Android Studio: **View > Tool Windows > App Inspection**.
3. Pilih tab **Database Inspector** → pilih proses aplikasi → `rooma.db` → **Browse Data**.
4. Coba lakukan booking di aplikasi → klik **Refresh** → baris baru muncul.

---

## 7. Aturan Anti Double Booking

1. Saat mengajukan, `Repo.createBooking()` menolak jika ada booking **approved** atau **pending** pada ruangan, tanggal, dan jam yang beririsan.
2. Dua rentang dianggap bentrok bila `start_A < end_B AND end_A > start_B`.
3. Saat admin menyetujui, pengecekan diulang (mengecualikan booking itu sendiri) — mencegah dua booking disetujui pada slot yang sama.
4. Validasi lain: tanggal tidak boleh masa lalu, jam selesai > jam mulai, peserta ≤ kapasitas ruangan, ruangan tidak berstatus perbaikan.

---

## 8. Keamanan

- Kata sandi disimpan sebagai **hash SHA-256**, bukan teks biasa.
- Semua query memakai **parameter terikat** Room (aman dari SQL injection).
- Hak akses ditegakkan di `Repo` (bukan hanya menyembunyikan tombol).
- Sesi login disimpan lokal; logout menghapus sesi dan mengembalikan ke layar login.

Catatan: untuk produksi, gunakan hashing dengan salt (bcrypt/Argon2) dan tambahkan autentikasi server.

---

## 9. Catatan Instalasi di HP Xiaomi/Redmi (MIUI)

Jika muncul **"Installation via USB is disabled"** / `INSTALL_FAILED_USER_RESTRICTED`:

1. **Pengaturan > Tentang ponsel** → ketuk **Versi MIUI** 7× untuk mengaktifkan Opsi Pengembang.
2. **Opsi Pengembang** → aktifkan **USB debugging** dan **Install via USB**.
3. Kalau "Install via USB" abu-abu: masuk akun Mi, pasang SIM, dan sambungkan internet.
4. Alternatif tanpa ADB: salin `app-debug.apk` ke HP → buka lewat File Manager → izinkan "instal aplikasi tidak dikenal".

---

## 10. Perbedaan dengan Versi Web

| Aspek | Web (PHP + MySQL) | Android (Kotlin + Room) |
|---|---|---|
| Database | MySQL di PC (XAMPP) | SQLite di dalam HP |
| Server | Perlu Apache + MySQL | Tidak perlu server |
| Akses | Browser (localhost / IP LAN) | Aplikasi terpasang |
| Data | Satu database terpusat | Data per perangkat (offline) |
| Fitur | Sama (login, ruangan, booking, persetujuan, akademik, pengguna) | Sama, disesuaikan untuk layar HP |

Kalau nanti ingin Android memakai data yang sama dengan web, ganti `Repo` agar memanggil REST API PHP
(`backend/api/...`) menggunakan Retrofit/OkHttp — struktur layar tidak perlu diubah.

---

## 11. Pengujian Otomatis

Proyek sudah dilengkapi unit test (Robolectric) yang menjalankan logika aplikasi sungguhan
(Room + seed + login + aturan booking) tanpa perlu emulator/HP:

```
cd D:\Downloads\RoomAvailabilityAndroid
gradlew testDebugUnitTest
```

Hasil terakhir: **4 test, 0 gagal**

| Test | Yang dibuktikan |
|---|---|
| `seedMembuatAkunSekolah` | Login admin (`Admin7510`), wali kelas (`Nadia0mdpl`), siswa (`hihuuu123`) berhasil; sandi salah ditolak |
| `bookingTanggalLampauDitolak` | Tanggal lampau ditolak dengan pesan "masa lalu" |
| `bookingJauhKeDepanDiterimaDanCatatanTersimpan` | Booking 30 hari ke depan diterima, tanggal tidak digeser, catatan tersimpan |
| `tanggalBerbedaTidakBentrok` | Jam sama di tanggal berbeda tidak bentrok; jam beririsan di tanggal sama ditolak |

> Catatan: versi database dinaikkan ke **v2** (tambah kolom `notes`). Saat APK baru dipasang
> menimpa versi lama, data lokal di HP akan di-reset dan diisi ulang dari seed.

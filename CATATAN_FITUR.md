# Catatan Fitur - Aplikasi Keuangan Komplek

Data disimpan lokal di HP memakai **SQLite lewat Room** (AppDatabase, Entity, DAO).
Tidak perlu internet / server. File database ada di penyimpanan internal tiap perangkat,
jadi data di HP dan di emulator/laptop TIDAK otomatis sama.

## Akun demo (dibuat otomatis saat aplikasi pertama dibuka)
| Peran | Email | Password |
|-------|-------|----------|
| Admin | admin@komplek.com | admin123 |
| Warga | nadeyaa@komplek.com / bibill@komplek.com / seseyee@komplek.com | 123456 |

Warga baru bisa mendaftar sendiri lewat tombol "Daftar di sini" di halaman login (RegisterActivity).

## Tabel Room (AppDatabase, versi 1)
users, iuran, transaksi (IURAN/MASUK/KELUAR), pengumuman, pengajuan, notifikasi, pengaturan.
Relasi: transaksi.warga_id -> users (SET NULL), pengajuan.warga_id -> users (CASCADE),
notifikasi.user_id -> users (CASCADE). Email unik; blok + no. rumah unik untuk warga (dicek di aplikasi).

## Pemetaan fitur -> kode
1. Registrasi warga ............... RegisterActivity
2. Login admin & warga ............ MainActivity, SessionManager
3. Dashboard admin & warga ........ AdminDashboard, WargaDashboard
4. Data warga .................... DataWarga (tambah/ubah/hapus/cari/reset password)
5. Iuran bulanan ................. ActivityIuranBulanan
6. Pembayaran iuran .............. ActivityCatatPembayaran
7. Pemasukan kas ................. ActivityKasForm (MASUK)
8. Pengeluaran kas ............... ActivityKasForm (KELUAR)
9. Riwayat transaksi .............. Riwayat (per warga, foto nota, cetak nota/PDF)
10. Laporan keuangan ............... LaporanKeuangan (PDF / bagikan teks)
11. Status pembayaran warga ....... StatusPembayaran
12. Pengumuman kegiatan ........... PengumumanActivity
13. Profil ........................ ProfilActivity (+ PengajuanActivity untuk verifikasi admin)
14. Pengingat tagihan ............. PengingatTagihan (admin)
15. Notifikasi (lonceng + popup) .. NotifHelper, NotifikasiActivity, Utils.showSystemNotification

Data: AppDatabase + *Entity + *Dao | DbHelper (penghubung Entity <-> Models) | Utilitas: Utils.java, Ui.java, Adapters.java
Data dari versi lama ("keuangan_komplek.db") disalin otomatis sekali oleh LegacyImporter.

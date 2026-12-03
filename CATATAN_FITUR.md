# Catatan Fitur - Aplikasi Keuangan Komplek

Data disimpan lokal di HP (SQLite). Tidak perlu internet / server.

## Akun demo (dibuat otomatis saat aplikasi pertama dibuka)
| Peran | Email | Password |
|-------|-------|----------|
| Admin | admin@komplek.com | admin123 |
| Warga | budi@komplek.com / siti@komplek.com / andi@komplek.com | 123456 |

## Pemetaan 13 fitur -> kode
1. Login admin & warga ............ MainActivity, SessionManager
2. Dashboard admin & warga ........ AdminDashboard, WargaDashboard
3. Data warga .................... DataWarga (tambah/ubah/hapus/cari/reset password)
4. Iuran bulanan ................. ActivityIuranBulanan
5. Pembayaran iuran .............. ActivityCatatPembayaran
6. Pemasukan kas ................. ActivityKasForm (MASUK)
7. Pengeluaran kas ............... ActivityKasForm (KELUAR)
8. Riwayat transaksi .............. Riwayat (per warga, foto nota, cetak nota/PDF)
9. Laporan keuangan ............... LaporanKeuangan (PDF / bagikan teks)
10. Status pembayaran warga ....... StatusPembayaran
11. Pengumuman kegiatan ........... PengumumanActivity
12. Profil ........................ ProfilActivity (+ PengajuanActivity untuk verifikasi admin)
13. Pengingat tagihan ............. PengingatTagihan (admin), NotifikasiActivity (warga)

Data: DbHelper.java | Utilitas: Utils.java, Ui.java, Adapters.java

package com.example.apkcompfin;

import android.content.Context;
import android.database.sqlite.SQLiteConstraintException;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Pintu akses data untuk seluruh Activity.
 * Semua data disimpan lewat Room (lihat AppDatabase, *Entity, *Dao); kelas ini hanya
 * menerjemahkan Entity <-> Models dan menyimpan aturan bisnis (saldo, tunggakan, notifikasi).
 */
public class DbHelper {
    public static final String DEFAULT_PASSWORD = "123456";

    private static DbHelper instance;

    public static synchronized DbHelper get(Context c) {
        if (instance == null) instance = new DbHelper(c.getApplicationContext());
        return instance;
    }

    private final Context app;
    private final AppDatabase db;

    private DbHelper(Context c) {
        app = c;
        db = AppDatabase.getInstance(c);
        siapkanDataAwal();
    }

    /** Pertama kali dibuka: salin data versi lama kalau ada, kalau tidak isi akun demo. */
    private void siapkanDataAwal() {
        if (db.userDao().count() == 0) {
            boolean dariLama = LegacyImporter.importIfAny(app, db);
            if (!dariLama) seed();
        }
        if (db.pengaturanDao().get() == null) db.pengaturanDao().save(new PengaturanEntity());
    }

    private void seed() {
        db.runInTransaction(new Runnable() {
            @Override
            public void run() {
                seedUser("Bendahara", "admin@komplek.com", "admin123", Models.ROLE_ADMIN, "", "", "081234567890");
                seedUser("Bu Nadia", "nadeyaa@komplek.com", DEFAULT_PASSWORD, Models.ROLE_WARGA, "B", "12", "081300000001");
                seedUser("Bu Nabila", "bibill@komplek.com", DEFAULT_PASSWORD, Models.ROLE_WARGA, "A", "05", "081300000002");
                seedUser("Bu Shelvya", "seseyee@komplek.com", DEFAULT_PASSWORD, Models.ROLE_WARGA, "C", "03", "081300000003");

                long now = System.currentTimeMillis();
                Object[] p = Utils.parsePeriode(Utils.currentPeriode());
                IuranEntity i = new IuranEntity();
                i.periode = (String) p[0];
                i.periodeKey = (Integer) p[1];
                i.nominal = 150000;
                i.tanggalDibuat = Utils.formatDate(now);
                db.iuranDao().insert(i);

                PengumumanEntity pg = new PengumumanEntity();
                pg.judul = "Selamat Datang di Aplikasi Keuangan Komplek";
                pg.isi = "Pembayaran iuran dan laporan kas komplek kini bisa dipantau langsung dari aplikasi ini.";
                pg.tanggal = Utils.formatDate(now);
                pg.ts = now;
                db.pengumumanDao().insert(pg);
            }
        });
    }

    private void seedUser(String nama, String email, String pass, String role, String blok, String no, String hp) {
        UserEntity u = new UserEntity();
        u.nama = nama;
        u.email = email;
        u.passwordHash = Utils.hash(pass);
        u.role = role;
        u.blok = blok;
        u.noRumah = no;
        u.hp = hp;
        u.dibuatPada = System.currentTimeMillis();
        db.userDao().insert(u);
    }

    private static String nz(String s) { return s == null ? "" : s; }

    // ================================================================= USER

    private Models.User toUser(UserEntity e) {
        if (e == null) return null;
        Models.User u = new Models.User();
        u.id = e.id;
        u.nama = nz(e.nama);
        u.email = nz(e.email);
        u.role = nz(e.role);
        u.blok = nz(e.blok);
        u.noRumah = nz(e.noRumah);
        u.hp = nz(e.hp);
        return u;
    }

    public Models.User login(String email, String password) {
        return toUser(db.userDao().login(email.trim(), Utils.hash(password)));
    }


    public Models.User getUser(long id) {
        UserEntity e = db.userDao().byId(id);
        if (e != null && !"AKTIF".equals(e.status)) return null;
        return toUser(e);
    }

    public Models.User getAdmin() {
        return toUser(db.userDao().firstByRole(Models.ROLE_ADMIN));
    }

    public List<Models.User> listWarga(String query) {
        List<Models.User> out = new ArrayList<>();
        String q = query == null ? "" : query.trim().toLowerCase();
        for (UserEntity e : db.userDao().listByRole(Models.ROLE_WARGA)) {
            Models.User u = toUser(e);
            if (q.isEmpty() || u.nama.toLowerCase().contains(q) || u.unit().toLowerCase().contains(q)
                    || (u.blok + " " + u.noRumah).toLowerCase().contains(q)
                    || u.email.toLowerCase().contains(q)) out.add(u);
        }
        return out;
    }

    public boolean emailExists(String email, long exceptId) {
        return db.userDao().countEmail(email.trim(), exceptId) > 0;
    }

    /** Apakah kombinasi blok + nomor rumah sudah dipakai warga lain? */
    public boolean unitExists(String blok, String no, long exceptId) {
        return db.userDao().countUnit(blok.trim(), no.trim(), exceptId) > 0;
    }

    /** @return id baru, atau -1 kalau gagal (mis. email dobel). */
    public long insertWarga(String nama, String email, String password, String blok, String no, String hp) {
        UserEntity u = new UserEntity();
        u.nama = nama.trim();
        u.email = email.trim();
        u.passwordHash = Utils.hash(password);
        u.role = Models.ROLE_WARGA;
        u.blok = blok.trim();
        u.noRumah = no.trim();
        u.hp = hp.trim();
        u.dibuatPada = System.currentTimeMillis();
        try {
            return db.userDao().insert(u);
        } catch (SQLiteConstraintException e) {
            return -1;
        }
    }

    public void updateWarga(long id, String nama, String email, String blok, String no, String hp) {
        UserEntity u = db.userDao().byId(id);
        if (u == null) return;
        u.nama = nama.trim();
        u.email = email.trim();
        u.blok = blok.trim();
        u.noRumah = no.trim();
        u.hp = hp.trim();
        db.userDao().update(u);
    }

    /** Notifikasi & pengajuan ikut terhapus (CASCADE); riwayat transaksi tetap ada. */
    public void nonaktifkanWarga(long id) {
        db.userDao().nonaktifkan(id);
    }
    public List<Models.User> listWargaNonaktif() {
        List<Models.User> out = new ArrayList<>();
        for (UserEntity e : db.userDao().listNonaktif(Models.ROLE_WARGA)) out.add(toUser(e));
        return out;
    }

    public void aktifkanWarga(long id) {
        db.userDao().aktifkan(id);
    }

    public void updateHp(long id, String hp) {
        db.userDao().updateHp(id, hp.trim());
    }

    public boolean checkPassword(long id, String pass) {
        return db.userDao().countPassword(id, Utils.hash(pass)) > 0;
    }

    public void updatePassword(long id, String newPass) {
        db.userDao().updatePassword(id, Utils.hash(newPass));
    }

    public void updateRumah(long id, String blok, String no) {
        db.userDao().updateRumah(id, blok.trim(), no.trim());
    }

    // ================================================================ IURAN

    private Models.Iuran toIuran(IuranEntity e) {
        if (e == null) return null;
        Models.Iuran i = new Models.Iuran();
        i.id = e.id;
        i.periode = nz(e.periode);
        i.key = e.periodeKey;
        i.nominal = e.nominal;
        return i;
    }

    /** Urut dari periode terbaru. */
    public List<Models.Iuran> listIuran() {
        List<Models.Iuran> out = new ArrayList<>();
        for (IuranEntity e : db.iuranDao().all()) out.add(toIuran(e));
        return out;
    }

    public Models.Iuran getIuran(String periode) {
        return toIuran(db.iuranDao().byPeriode(periode));
    }

    /** @return true kalau periode baru (insert), false kalau memperbarui yang sudah ada. */
    public boolean saveIuran(String periode, int key, long nominal) {
        IuranEntity ex = db.iuranDao().byPeriode(periode);
        if (ex == null) {
            IuranEntity i = new IuranEntity();
            i.periode = periode;
            i.periodeKey = key;
            i.nominal = nominal;
            i.tanggalDibuat = Utils.formatDate(System.currentTimeMillis());
            db.iuranDao().insert(i);
            return true;
        }
        ex.periodeKey = key;
        ex.nominal = nominal;
        db.iuranDao().update(ex);
        return false;
    }

    public int countPembayaranPeriode(String periode) {
        return db.transaksiDao().countTipePeriode(Models.TIPE_IURAN, periode);
    }

    public void deleteIuran(long id) {
        db.iuranDao().delete(id);
    }

    public long sumIuranPeriode(String periode) {
        return db.transaksiDao().sumTipePeriode(Models.TIPE_IURAN, periode);
    }

    /** Peta "wargaId|periode" -> total yang sudah dibayar. */
    public Map<String, Long> paidMap() {
        Map<String, Long> m = new HashMap<>();
        for (PaidRow r : db.transaksiDao().paidRows(Models.TIPE_IURAN)) {
            m.put(r.wargaId + "|" + r.periode, r.total);
        }
        return m;
    }

    public long paidFor(long wargaId, String periode) {
        Long v = paidMap().get(wargaId + "|" + periode);
        return v == null ? 0 : v;
    }

    public int countLunas(Models.Iuran i) {
        Map<String, Long> paid = paidMap();
        int n = 0;
        for (Models.User w : listWarga("")) {
            Long v = paid.get(w.id + "|" + i.periode);
            if (v != null && v >= i.nominal) n++;
        }
        return n;
    }

    // ============================================================ TRANSAKSI

    private Models.Trx toTrx(TransaksiEntity e) {
        if (e == null) return null;
        Models.Trx t = new Models.Trx();
        t.id = e.id;
        t.tipe = e.tipe;
        t.judul = nz(e.judul);
        t.nominal = e.nominal;
        t.tanggal = nz(e.tanggal);
        t.ts = e.ts;
        t.wargaId = e.wargaId == null ? 0 : e.wargaId;
        t.wargaNama = nz(e.wargaNama);
        t.wargaUnit = nz(e.wargaUnit);
        t.periode = nz(e.periode);
        t.keterangan = nz(e.keterangan);
        t.bukti = nz(e.bukti);
        return t;
    }

    public long insertTrx(Models.Trx t) {
        TransaksiEntity e = new TransaksiEntity();
        e.tipe = t.tipe;
        e.judul = t.judul;
        e.nominal = t.nominal;
        e.tanggal = t.tanggal;
        e.ts = t.ts;
        boolean wargaAda = t.wargaId > 0 && db.userDao().byId(t.wargaId) != null;
        e.wargaId = wargaAda ? Long.valueOf(t.wargaId) : null;
        e.wargaNama = t.wargaNama;
        e.wargaUnit = t.wargaUnit;
        e.periode = t.periode;
        e.keterangan = t.keterangan;
        e.bukti = t.bukti;
        return db.transaksiDao().insert(e);
    }

    /** @param wargaId 0 = semua warga. Urut dari yang terbaru. */
    public List<Models.Trx> listTrx(long wargaId) {
        List<Models.Trx> out = new ArrayList<>();
        List<TransaksiEntity> src = wargaId > 0 ? db.transaksiDao().byWarga(wargaId) : db.transaksiDao().all();
        for (TransaksiEntity e : src) out.add(toTrx(e));
        return out;
    }

    public Models.Trx getTrx(long id) {
        return toTrx(db.transaksiDao().byId(id));
    }

    public void updateBukti(long id, String path) {
        db.transaksiDao().updateBukti(id, path);
    }

    public void deleteTrx(long id) {
        db.transaksiDao().delete(id);
    }

    public long totalMasuk() {
        return db.transaksiDao().sumTipe(Utils.listOf(Models.TIPE_IURAN, Models.TIPE_MASUK));
    }

    public long totalKeluar() {
        return db.transaksiDao().sumTipe(Utils.listOf(Models.TIPE_KELUAR));
    }

    public long saldoAwal() {
        PengaturanEntity p = db.pengaturanDao().get();
        return p == null ? 0 : p.saldoAwal;
    }

    /** Saldo = saldo awal + total pemasukan - total pengeluaran. */
    public long saldo() {
        return saldoAwal() + totalMasuk() - totalKeluar();
    }

    // ========================================================== PENGUMUMAN

    public List<Models.Pengumuman> listPengumuman() {
        List<Models.Pengumuman> out = new ArrayList<>();
        for (PengumumanEntity e : db.pengumumanDao().all()) {
            Models.Pengumuman p = new Models.Pengumuman();
            p.id = e.id;
            p.judul = nz(e.judul);
            p.isi = nz(e.isi);
            p.tanggal = nz(e.tanggal);
            p.ts = e.ts;
            out.add(p);
        }
        return out;
    }

    public long insertPengumuman(String judul, String isi) {
        long now = System.currentTimeMillis();
        PengumumanEntity e = new PengumumanEntity();
        e.judul = judul.trim();
        e.isi = isi.trim();
        e.tanggal = Utils.formatDate(now);
        e.ts = now;
        return db.pengumumanDao().insert(e);
    }

    public void updatePengumuman(long id, String judul, String isi) {
        db.pengumumanDao().update(id, judul.trim(), isi.trim());
    }

    public void deletePengumuman(long id) {
        db.pengumumanDao().delete(id);
    }

    // ============================================================ PENGAJUAN

    private Models.Pengajuan toPengajuan(PengajuanEntity e) {
        if (e == null) return null;
        Models.Pengajuan p = new Models.Pengajuan();
        p.id = e.id;
        p.wargaId = e.wargaId;
        p.wargaNama = nz(e.wargaNama);
        p.blokLama = nz(e.blokLama);
        p.noLama = nz(e.noLama);
        p.blokBaru = nz(e.blokBaru);
        p.noBaru = nz(e.noBaru);
        p.status = e.status;
        p.ts = e.ts;
        return p;
    }

    public long insertPengajuan(Models.User w, String blokBaru, String noBaru) {
        PengajuanEntity e = new PengajuanEntity();
        e.wargaId = w.id;
        e.wargaNama = w.nama;
        e.blokLama = w.blok;
        e.noLama = w.noRumah;
        e.blokBaru = blokBaru.trim();
        e.noBaru = noBaru.trim();
        e.status = Models.STATUS_PENDING;
        e.ts = System.currentTimeMillis();
        return db.pengajuanDao().insert(e);
    }

    public List<Models.Pengajuan> listPengajuan(long wargaId) {
        List<Models.Pengajuan> out = new ArrayList<>();
        List<PengajuanEntity> src = wargaId > 0 ? db.pengajuanDao().byWarga(wargaId) : db.pengajuanDao().all();
        for (PengajuanEntity e : src) out.add(toPengajuan(e));
        return out;
    }

    public Models.Pengajuan getPengajuan(long id) {
        return toPengajuan(db.pengajuanDao().byId(id));
    }

    public boolean hasPendingPengajuan(long wargaId) {
        return db.pengajuanDao().countByWargaStatus(wargaId, Models.STATUS_PENDING) > 0;
    }

    public int countPendingPengajuan() {
        return db.pengajuanDao().countByStatus(Models.STATUS_PENDING);
    }

    public void setStatusPengajuan(long id, String status) {
        db.pengajuanDao().setStatus(id, status);
    }

    // ============================================================ NOTIFIKASI

    public void insertNotif(long userId, String judul, String isi) {
        if (db.userDao().byId(userId) == null) return;
        NotifikasiEntity n = new NotifikasiEntity();
        n.userId = userId;
        n.judul = judul;
        n.isi = isi;
        n.ts = System.currentTimeMillis();
        db.notifikasiDao().insert(n);
    }

    public void insertNotifSemuaWarga(final String judul, final String isi) {
        db.runInTransaction(new Runnable() {
            @Override
            public void run() {
                for (Models.User w : listWarga("")) insertNotif(w.id, judul, isi);
            }
        });
    }

    /** Kirim notifikasi ke semua admin/bendahara (mis. ada warga baru mendaftar / pengajuan baru). */
    public void insertNotifAdmin(String judul, String isi) {
        for (UserEntity a : db.userDao().allByRole(Models.ROLE_ADMIN)) insertNotif(a.id, judul, isi);
    }

    public boolean hasNotif(long userId, String judul) {
        return db.notifikasiDao().countJudul(userId, judul) > 0;
    }

    private Models.Notif toNotif(NotifikasiEntity e) {
        Models.Notif n = new Models.Notif();
        n.id = e.id;
        n.userId = e.userId;
        n.judul = nz(e.judul);
        n.isi = nz(e.isi);
        n.ts = e.ts;
        n.dibaca = e.dibaca;
        return n;
    }

    public List<Models.Notif> listNotif(long userId) {
        List<Models.Notif> out = new ArrayList<>();
        for (NotifikasiEntity e : db.notifikasiDao().byUser(userId)) out.add(toNotif(e));
        return out;
    }

    public int countUnread(long userId) {
        return db.notifikasiDao().countUnread(userId);
    }

    public void markAllRead(long userId) {
        db.notifikasiDao().markAllRead(userId);
    }

    /** Ambil notifikasi yang belum pernah muncul sebagai popup, lalu tandai sudah. */
    public List<Models.Notif> takeUnshown(long userId) {
        List<Models.Notif> out = new ArrayList<>();
        for (NotifikasiEntity e : db.notifikasiDao().unshown(userId)) out.add(toNotif(e));
        if (!out.isEmpty()) db.notifikasiDao().markShown(userId);
        return out;
    }

    // ============================================================ TUNGGAKAN

    /** Satu baris tunggakan per warga. */
    public static class Tunggakan {
        public Models.User warga;
        public List<String> periode = new ArrayList<>();
        public long total;
    }

    /**
     * Hitung tunggakan semua warga.
     * @param periodeFilter null / "" = semua periode, selain itu hanya periode itu.
     */
    public List<Tunggakan> hitungTunggakan(String periodeFilter) {
        List<Tunggakan> out = new ArrayList<>();
        Map<String, Long> paid = paidMap();
        List<Models.Iuran> iurans = listIuran();
        for (Models.User w : listWarga("")) {
            Tunggakan t = new Tunggakan();
            t.warga = w;
            for (Models.Iuran i : iurans) {
                if (periodeFilter != null && !periodeFilter.isEmpty() && !periodeFilter.equals(i.periode)) continue;
                Long p = paid.get(w.id + "|" + i.periode);
                long bayar = p == null ? 0 : p;
                if (bayar < i.nominal) {
                    t.periode.add(i.periode);
                    t.total += (i.nominal - bayar);
                }
            }
            if (!t.periode.isEmpty()) out.add(t);
        }
        return out;
    }
}

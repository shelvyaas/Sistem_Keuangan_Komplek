package com.example.apkcompfin;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Database SQLite lokal untuk seluruh data aplikasi. */
public class DbHelper extends SQLiteOpenHelper {
    private static final String DB_NAME = "keuangan_komplek.db";
    private static final int DB_VER = 1;

    public static final String DEFAULT_PASSWORD = "123456";

    private static DbHelper instance;

    public static synchronized DbHelper get(Context c) {
        if (instance == null) instance = new DbHelper(c.getApplicationContext());
        return instance;
    }

    private DbHelper(Context c) {
        super(c, DB_NAME, null, DB_VER);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE users (id INTEGER PRIMARY KEY AUTOINCREMENT, nama TEXT NOT NULL, " +
                "email TEXT NOT NULL UNIQUE, password TEXT NOT NULL, role TEXT NOT NULL, " +
                "blok TEXT, no_rumah TEXT, hp TEXT)");
        db.execSQL("CREATE TABLE iuran (id INTEGER PRIMARY KEY AUTOINCREMENT, periode TEXT NOT NULL UNIQUE, " +
                "periode_key INTEGER NOT NULL, nominal INTEGER NOT NULL)");
        db.execSQL("CREATE TABLE transaksi (id INTEGER PRIMARY KEY AUTOINCREMENT, tipe TEXT NOT NULL, " +
                "judul TEXT NOT NULL, nominal INTEGER NOT NULL, tanggal TEXT NOT NULL, ts INTEGER NOT NULL, " +
                "warga_id INTEGER DEFAULT 0, warga_nama TEXT, warga_unit TEXT, periode TEXT, " +
                "keterangan TEXT, bukti TEXT)");
        db.execSQL("CREATE TABLE pengumuman (id INTEGER PRIMARY KEY AUTOINCREMENT, judul TEXT NOT NULL, " +
                "isi TEXT NOT NULL, tanggal TEXT NOT NULL, ts INTEGER NOT NULL)");
        db.execSQL("CREATE TABLE pengajuan (id INTEGER PRIMARY KEY AUTOINCREMENT, warga_id INTEGER NOT NULL, " +
                "warga_nama TEXT, blok_lama TEXT, no_lama TEXT, blok_baru TEXT, no_baru TEXT, " +
                "status TEXT NOT NULL, ts INTEGER NOT NULL)");
        db.execSQL("CREATE TABLE notifikasi (id INTEGER PRIMARY KEY AUTOINCREMENT, user_id INTEGER NOT NULL, " +
                "judul TEXT NOT NULL, isi TEXT NOT NULL, ts INTEGER NOT NULL, dibaca INTEGER DEFAULT 0, " +
                "shown INTEGER DEFAULT 0)");

        // ---- data awal (akun demo) ----
        seedUser(db, "Bendahara", "admin@komplek.com", "admin123", Models.ROLE_ADMIN, "", "", "081234567890");
        seedUser(db, "Bu Nadia ", "nadeyaa@komplek.com", DEFAULT_PASSWORD, Models.ROLE_WARGA, "B", "12", "081300000001");
        seedUser(db, "Bu Nabila", "bibill@komplek.com", DEFAULT_PASSWORD, Models.ROLE_WARGA, "A", "05", "081300000002");
        seedUser(db, "Bu Shelvya", "seseyee@komplek.com", DEFAULT_PASSWORD, Models.ROLE_WARGA, "C", "03", "081300000003");

        Object[] p = Utils.parsePeriode(Utils.currentPeriode());
        ContentValues iv = new ContentValues();
        iv.put("periode", (String) p[0]);
        iv.put("periode_key", (Integer) p[1]);
        iv.put("nominal", 150000);
        db.insert("iuran", null, iv);

        long now = System.currentTimeMillis();
        ContentValues pv = new ContentValues();
        pv.put("judul", "Selamat Datang di Aplikasi Keuangan Komplek");
        pv.put("isi", "Pembayaran iuran dan laporan kas komplek kini bisa dipantau langsung dari aplikasi ini.");
        pv.put("tanggal", Utils.formatDate(now));
        pv.put("ts", now);
        db.insert("pengumuman", null, pv);
    }

    private void seedUser(SQLiteDatabase db, String nama, String email, String pass, String role,
                          String blok, String no, String hp) {
        ContentValues v = new ContentValues();
        v.put("nama", nama);
        v.put("email", email);
        v.put("password", Utils.hash(pass));
        v.put("role", role);
        v.put("blok", blok);
        v.put("no_rumah", no);
        v.put("hp", hp);
        db.insert("users", null, v);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldV, int newV) {
        // belum ada migrasi (versi 1)
    }

    // ================================================================= USER

    private Models.User readUser(Cursor c) {
        Models.User u = new Models.User();
        u.id = c.getLong(c.getColumnIndexOrThrow("id"));
        u.nama = nz(c.getString(c.getColumnIndexOrThrow("nama")));
        u.email = nz(c.getString(c.getColumnIndexOrThrow("email")));
        u.role = nz(c.getString(c.getColumnIndexOrThrow("role")));
        u.blok = nz(c.getString(c.getColumnIndexOrThrow("blok")));
        u.noRumah = nz(c.getString(c.getColumnIndexOrThrow("no_rumah")));
        u.hp = nz(c.getString(c.getColumnIndexOrThrow("hp")));
        return u;
    }

    private static String nz(String s) { return s == null ? "" : s; }

    public Models.User login(String email, String password) {
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT * FROM users WHERE LOWER(email)=LOWER(?) AND password=?",
                new String[]{email.trim(), Utils.hash(password)});
        try {
            return c.moveToFirst() ? readUser(c) : null;
        } finally {
            c.close();
        }
    }

    public Models.User getUser(long id) {
        Cursor c = getReadableDatabase().rawQuery("SELECT * FROM users WHERE id=?", new String[]{String.valueOf(id)});
        try {
            return c.moveToFirst() ? readUser(c) : null;
        } finally {
            c.close();
        }
    }

    public Models.User getAdmin() {
        Cursor c = getReadableDatabase().rawQuery("SELECT * FROM users WHERE role=? ORDER BY id LIMIT 1",
                new String[]{Models.ROLE_ADMIN});
        try {
            return c.moveToFirst() ? readUser(c) : null;
        } finally {
            c.close();
        }
    }

    public List<Models.User> listWarga(String query) {
        List<Models.User> out = new ArrayList<>();
        String q = query == null ? "" : query.trim().toLowerCase();
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT * FROM users WHERE role=? ORDER BY blok COLLATE NOCASE, CAST(no_rumah AS INTEGER), nama COLLATE NOCASE",
                new String[]{Models.ROLE_WARGA});
        try {
            while (c.moveToNext()) {
                Models.User u = readUser(c);
                if (q.isEmpty() || u.nama.toLowerCase().contains(q) || u.unit().toLowerCase().contains(q)
                        || (u.blok + " " + u.noRumah).toLowerCase().contains(q)
                        || u.email.toLowerCase().contains(q)) out.add(u);
            }
        } finally {
            c.close();
        }
        return out;
    }

    public boolean emailExists(String email, long exceptId) {
        Cursor c = getReadableDatabase().rawQuery("SELECT id FROM users WHERE LOWER(email)=LOWER(?) AND id<>?",
                new String[]{email.trim(), String.valueOf(exceptId)});
        try {
            return c.moveToFirst();
        } finally {
            c.close();
        }
    }

    /** @return id baru, atau -1 kalau gagal (mis. email dobel). */
    public long insertWarga(String nama, String email, String password, String blok, String no, String hp) {
        ContentValues v = new ContentValues();
        v.put("nama", nama.trim());
        v.put("email", email.trim());
        v.put("password", Utils.hash(password));
        v.put("role", Models.ROLE_WARGA);
        v.put("blok", blok.trim());
        v.put("no_rumah", no.trim());
        v.put("hp", hp.trim());
        return getWritableDatabase().insert("users", null, v);
    }

    public void updateWarga(long id, String nama, String email, String blok, String no, String hp) {
        ContentValues v = new ContentValues();
        v.put("nama", nama.trim());
        v.put("email", email.trim());
        v.put("blok", blok.trim());
        v.put("no_rumah", no.trim());
        v.put("hp", hp.trim());
        getWritableDatabase().update("users", v, "id=?", new String[]{String.valueOf(id)});
    }

    public void deleteWarga(long id) {
        SQLiteDatabase db = getWritableDatabase();
        String[] a = {String.valueOf(id)};
        db.delete("users", "id=?", a);
        db.delete("notifikasi", "user_id=?", a);
        db.delete("pengajuan", "warga_id=?", a);
    }

    public void updateHp(long id, String hp) {
        ContentValues v = new ContentValues();
        v.put("hp", hp.trim());
        getWritableDatabase().update("users", v, "id=?", new String[]{String.valueOf(id)});
    }

    public boolean checkPassword(long id, String pass) {
        Cursor c = getReadableDatabase().rawQuery("SELECT id FROM users WHERE id=? AND password=?",
                new String[]{String.valueOf(id), Utils.hash(pass)});
        try {
            return c.moveToFirst();
        } finally {
            c.close();
        }
    }

    public void updatePassword(long id, String newPass) {
        ContentValues v = new ContentValues();
        v.put("password", Utils.hash(newPass));
        getWritableDatabase().update("users", v, "id=?", new String[]{String.valueOf(id)});
    }

    public void updateRumah(long id, String blok, String no) {
        ContentValues v = new ContentValues();
        v.put("blok", blok.trim());
        v.put("no_rumah", no.trim());
        getWritableDatabase().update("users", v, "id=?", new String[]{String.valueOf(id)});
    }

    // ================================================================ IURAN

    private Models.Iuran readIuran(Cursor c) {
        Models.Iuran i = new Models.Iuran();
        i.id = c.getLong(c.getColumnIndexOrThrow("id"));
        i.periode = c.getString(c.getColumnIndexOrThrow("periode"));
        i.key = c.getInt(c.getColumnIndexOrThrow("periode_key"));
        i.nominal = c.getLong(c.getColumnIndexOrThrow("nominal"));
        return i;
    }

    /** Urut dari periode terbaru. */
    public List<Models.Iuran> listIuran() {
        List<Models.Iuran> out = new ArrayList<>();
        Cursor c = getReadableDatabase().rawQuery("SELECT * FROM iuran ORDER BY periode_key DESC", null);
        try {
            while (c.moveToNext()) out.add(readIuran(c));
        } finally {
            c.close();
        }
        return out;
    }

    public Models.Iuran getIuran(String periode) {
        Cursor c = getReadableDatabase().rawQuery("SELECT * FROM iuran WHERE periode=?", new String[]{periode});
        try {
            return c.moveToFirst() ? readIuran(c) : null;
        } finally {
            c.close();
        }
    }

    /** @return true kalau periode baru (insert), false kalau memperbarui yang sudah ada. */
    public boolean saveIuran(String periode, int key, long nominal) {
        SQLiteDatabase db = getWritableDatabase();
        Models.Iuran ex = getIuran(periode);
        ContentValues v = new ContentValues();
        v.put("periode", periode);
        v.put("periode_key", key);
        v.put("nominal", nominal);
        if (ex == null) {
            db.insert("iuran", null, v);
            return true;
        }
        db.update("iuran", v, "id=?", new String[]{String.valueOf(ex.id)});
        return false;
    }

    public int countPembayaranPeriode(String periode) {
        Cursor c = getReadableDatabase().rawQuery("SELECT COUNT(*) FROM transaksi WHERE tipe=? AND periode=?",
                new String[]{Models.TIPE_IURAN, periode});
        try {
            return c.moveToFirst() ? c.getInt(0) : 0;
        } finally {
            c.close();
        }
    }

    public void deleteIuran(long id) {
        getWritableDatabase().delete("iuran", "id=?", new String[]{String.valueOf(id)});
    }

    public long sumIuranPeriode(String periode) {
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT COALESCE(SUM(nominal),0) FROM transaksi WHERE tipe=? AND periode=?",
                new String[]{Models.TIPE_IURAN, periode});
        try {
            return c.moveToFirst() ? c.getLong(0) : 0;
        } finally {
            c.close();
        }
    }

    /** Peta "wargaId|periode" -> total yang sudah dibayar. */
    public Map<String, Long> paidMap() {
        Map<String, Long> m = new HashMap<>();
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT warga_id, periode, SUM(nominal) FROM transaksi WHERE tipe=? GROUP BY warga_id, periode",
                new String[]{Models.TIPE_IURAN});
        try {
            while (c.moveToNext()) m.put(c.getLong(0) + "|" + c.getString(1), c.getLong(2));
        } finally {
            c.close();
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

    private Models.Trx readTrx(Cursor c) {
        Models.Trx t = new Models.Trx();
        t.id = c.getLong(c.getColumnIndexOrThrow("id"));
        t.tipe = c.getString(c.getColumnIndexOrThrow("tipe"));
        t.judul = nz(c.getString(c.getColumnIndexOrThrow("judul")));
        t.nominal = c.getLong(c.getColumnIndexOrThrow("nominal"));
        t.tanggal = nz(c.getString(c.getColumnIndexOrThrow("tanggal")));
        t.ts = c.getLong(c.getColumnIndexOrThrow("ts"));
        t.wargaId = c.getLong(c.getColumnIndexOrThrow("warga_id"));
        t.wargaNama = nz(c.getString(c.getColumnIndexOrThrow("warga_nama")));
        t.wargaUnit = nz(c.getString(c.getColumnIndexOrThrow("warga_unit")));
        t.periode = nz(c.getString(c.getColumnIndexOrThrow("periode")));
        t.keterangan = nz(c.getString(c.getColumnIndexOrThrow("keterangan")));
        t.bukti = nz(c.getString(c.getColumnIndexOrThrow("bukti")));
        return t;
    }

    public long insertTrx(Models.Trx t) {
        ContentValues v = new ContentValues();
        v.put("tipe", t.tipe);
        v.put("judul", t.judul);
        v.put("nominal", t.nominal);
        v.put("tanggal", t.tanggal);
        v.put("ts", t.ts);
        v.put("warga_id", t.wargaId);
        v.put("warga_nama", t.wargaNama);
        v.put("warga_unit", t.wargaUnit);
        v.put("periode", t.periode);
        v.put("keterangan", t.keterangan);
        v.put("bukti", t.bukti);
        return getWritableDatabase().insert("transaksi", null, v);
    }

    /** @param wargaId 0 = semua warga. Urut dari yang terbaru. */
    public List<Models.Trx> listTrx(long wargaId) {
        List<Models.Trx> out = new ArrayList<>();
        Cursor c;
        if (wargaId > 0) {
            c = getReadableDatabase().rawQuery("SELECT * FROM transaksi WHERE warga_id=? ORDER BY ts DESC, id DESC",
                    new String[]{String.valueOf(wargaId)});
        } else {
            c = getReadableDatabase().rawQuery("SELECT * FROM transaksi ORDER BY ts DESC, id DESC", null);
        }
        try {
            while (c.moveToNext()) out.add(readTrx(c));
        } finally {
            c.close();
        }
        return out;
    }

    public Models.Trx getTrx(long id) {
        Cursor c = getReadableDatabase().rawQuery("SELECT * FROM transaksi WHERE id=?", new String[]{String.valueOf(id)});
        try {
            return c.moveToFirst() ? readTrx(c) : null;
        } finally {
            c.close();
        }
    }

    public void updateBukti(long id, String path) {
        ContentValues v = new ContentValues();
        v.put("bukti", path);
        getWritableDatabase().update("transaksi", v, "id=?", new String[]{String.valueOf(id)});
    }

    public void deleteTrx(long id) {
        getWritableDatabase().delete("transaksi", "id=?", new String[]{String.valueOf(id)});
    }

    private long sumTipe(String... tipe) {
        StringBuilder q = new StringBuilder("SELECT COALESCE(SUM(nominal),0) FROM transaksi WHERE tipe IN (");
        for (int i = 0; i < tipe.length; i++) q.append(i == 0 ? "?" : ",?");
        q.append(")");
        Cursor c = getReadableDatabase().rawQuery(q.toString(), tipe);
        try {
            return c.moveToFirst() ? c.getLong(0) : 0;
        } finally {
            c.close();
        }
    }

    public long totalMasuk() { return sumTipe(Models.TIPE_IURAN, Models.TIPE_MASUK); }

    public long totalKeluar() { return sumTipe(Models.TIPE_KELUAR); }

    public long saldo() { return totalMasuk() - totalKeluar(); }

    // ========================================================== PENGUMUMAN

    public List<Models.Pengumuman> listPengumuman() {
        List<Models.Pengumuman> out = new ArrayList<>();
        Cursor c = getReadableDatabase().rawQuery("SELECT * FROM pengumuman ORDER BY ts DESC, id DESC", null);
        try {
            while (c.moveToNext()) {
                Models.Pengumuman p = new Models.Pengumuman();
                p.id = c.getLong(c.getColumnIndexOrThrow("id"));
                p.judul = c.getString(c.getColumnIndexOrThrow("judul"));
                p.isi = c.getString(c.getColumnIndexOrThrow("isi"));
                p.tanggal = c.getString(c.getColumnIndexOrThrow("tanggal"));
                p.ts = c.getLong(c.getColumnIndexOrThrow("ts"));
                out.add(p);
            }
        } finally {
            c.close();
        }
        return out;
    }

    public long insertPengumuman(String judul, String isi) {
        long now = System.currentTimeMillis();
        ContentValues v = new ContentValues();
        v.put("judul", judul.trim());
        v.put("isi", isi.trim());
        v.put("tanggal", Utils.formatDate(now));
        v.put("ts", now);
        return getWritableDatabase().insert("pengumuman", null, v);
    }

    public void updatePengumuman(long id, String judul, String isi) {
        ContentValues v = new ContentValues();
        v.put("judul", judul.trim());
        v.put("isi", isi.trim());
        getWritableDatabase().update("pengumuman", v, "id=?", new String[]{String.valueOf(id)});
    }

    public void deletePengumuman(long id) {
        getWritableDatabase().delete("pengumuman", "id=?", new String[]{String.valueOf(id)});
    }

    // ============================================================ PENGAJUAN

    private Models.Pengajuan readPengajuan(Cursor c) {
        Models.Pengajuan p = new Models.Pengajuan();
        p.id = c.getLong(c.getColumnIndexOrThrow("id"));
        p.wargaId = c.getLong(c.getColumnIndexOrThrow("warga_id"));
        p.wargaNama = nz(c.getString(c.getColumnIndexOrThrow("warga_nama")));
        p.blokLama = nz(c.getString(c.getColumnIndexOrThrow("blok_lama")));
        p.noLama = nz(c.getString(c.getColumnIndexOrThrow("no_lama")));
        p.blokBaru = nz(c.getString(c.getColumnIndexOrThrow("blok_baru")));
        p.noBaru = nz(c.getString(c.getColumnIndexOrThrow("no_baru")));
        p.status = c.getString(c.getColumnIndexOrThrow("status"));
        p.ts = c.getLong(c.getColumnIndexOrThrow("ts"));
        return p;
    }

    public long insertPengajuan(Models.User w, String blokBaru, String noBaru) {
        ContentValues v = new ContentValues();
        v.put("warga_id", w.id);
        v.put("warga_nama", w.nama);
        v.put("blok_lama", w.blok);
        v.put("no_lama", w.noRumah);
        v.put("blok_baru", blokBaru.trim());
        v.put("no_baru", noBaru.trim());
        v.put("status", Models.STATUS_PENDING);
        v.put("ts", System.currentTimeMillis());
        return getWritableDatabase().insert("pengajuan", null, v);
    }

    public List<Models.Pengajuan> listPengajuan(long wargaId) {
        List<Models.Pengajuan> out = new ArrayList<>();
        Cursor c;
        if (wargaId > 0) {
            c = getReadableDatabase().rawQuery("SELECT * FROM pengajuan WHERE warga_id=? ORDER BY ts DESC",
                    new String[]{String.valueOf(wargaId)});
        } else {
            c = getReadableDatabase().rawQuery(
                    "SELECT * FROM pengajuan ORDER BY CASE status WHEN 'MENUNGGU' THEN 0 ELSE 1 END, ts DESC", null);
        }
        try {
            while (c.moveToNext()) out.add(readPengajuan(c));
        } finally {
            c.close();
        }
        return out;
    }

    public Models.Pengajuan getPengajuan(long id) {
        Cursor c = getReadableDatabase().rawQuery("SELECT * FROM pengajuan WHERE id=?", new String[]{String.valueOf(id)});
        try {
            return c.moveToFirst() ? readPengajuan(c) : null;
        } finally {
            c.close();
        }
    }

    public boolean hasPendingPengajuan(long wargaId) {
        Cursor c = getReadableDatabase().rawQuery("SELECT id FROM pengajuan WHERE warga_id=? AND status=?",
                new String[]{String.valueOf(wargaId), Models.STATUS_PENDING});
        try {
            return c.moveToFirst();
        } finally {
            c.close();
        }
    }

    public int countPendingPengajuan() {
        Cursor c = getReadableDatabase().rawQuery("SELECT COUNT(*) FROM pengajuan WHERE status=?",
                new String[]{Models.STATUS_PENDING});
        try {
            return c.moveToFirst() ? c.getInt(0) : 0;
        } finally {
            c.close();
        }
    }

    public void setStatusPengajuan(long id, String status) {
        ContentValues v = new ContentValues();
        v.put("status", status);
        getWritableDatabase().update("pengajuan", v, "id=?", new String[]{String.valueOf(id)});
    }

    // ============================================================ NOTIFIKASI

    public void insertNotif(long userId, String judul, String isi) {
        ContentValues v = new ContentValues();
        v.put("user_id", userId);
        v.put("judul", judul);
        v.put("isi", isi);
        v.put("ts", System.currentTimeMillis());
        v.put("dibaca", 0);
        v.put("shown", 0);
        getWritableDatabase().insert("notifikasi", null, v);
    }

    public void insertNotifSemuaWarga(String judul, String isi) {
        for (Models.User w : listWarga("")) insertNotif(w.id, judul, isi);
    }

    public boolean hasNotif(long userId, String judul) {
        Cursor c = getReadableDatabase().rawQuery("SELECT id FROM notifikasi WHERE user_id=? AND judul=?",
                new String[]{String.valueOf(userId), judul});
        try {
            return c.moveToFirst();
        } finally {
            c.close();
        }
    }

    private Models.Notif readNotif(Cursor c) {
        Models.Notif n = new Models.Notif();
        n.id = c.getLong(c.getColumnIndexOrThrow("id"));
        n.userId = c.getLong(c.getColumnIndexOrThrow("user_id"));
        n.judul = c.getString(c.getColumnIndexOrThrow("judul"));
        n.isi = c.getString(c.getColumnIndexOrThrow("isi"));
        n.ts = c.getLong(c.getColumnIndexOrThrow("ts"));
        n.dibaca = c.getInt(c.getColumnIndexOrThrow("dibaca")) == 1;
        return n;
    }

    public List<Models.Notif> listNotif(long userId) {
        List<Models.Notif> out = new ArrayList<>();
        Cursor c = getReadableDatabase().rawQuery("SELECT * FROM notifikasi WHERE user_id=? ORDER BY ts DESC, id DESC",
                new String[]{String.valueOf(userId)});
        try {
            while (c.moveToNext()) out.add(readNotif(c));
        } finally {
            c.close();
        }
        return out;
    }

    public int countUnread(long userId) {
        Cursor c = getReadableDatabase().rawQuery("SELECT COUNT(*) FROM notifikasi WHERE user_id=? AND dibaca=0",
                new String[]{String.valueOf(userId)});
        try {
            return c.moveToFirst() ? c.getInt(0) : 0;
        } finally {
            c.close();
        }
    }

    public void markAllRead(long userId) {
        ContentValues v = new ContentValues();
        v.put("dibaca", 1);
        getWritableDatabase().update("notifikasi", v, "user_id=?", new String[]{String.valueOf(userId)});
    }

    /** Ambil notifikasi yang belum pernah ditampilkan sebagai notifikasi sistem, lalu tandai sudah. */
    public List<Models.Notif> takeUnshown(long userId) {
        List<Models.Notif> out = new ArrayList<>();
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT * FROM notifikasi WHERE user_id=? AND shown=0 ORDER BY ts ASC",
                new String[]{String.valueOf(userId)});
        try {
            while (c.moveToNext()) out.add(readNotif(c));
        } finally {
            c.close();
        }
        if (!out.isEmpty()) {
            ContentValues v = new ContentValues();
            v.put("shown", 1);
            getWritableDatabase().update("notifikasi", v, "user_id=? AND shown=0", new String[]{String.valueOf(userId)});
        }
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

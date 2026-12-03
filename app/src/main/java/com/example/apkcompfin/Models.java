package com.example.apkcompfin;

/** Kumpulan model data sederhana yang dipakai di seluruh aplikasi. */
public final class Models {
    private Models() {}

    public static final String ROLE_ADMIN = "ADMIN";
    public static final String ROLE_WARGA = "WARGA";

    public static final String TIPE_IURAN = "IURAN";
    public static final String TIPE_MASUK = "MASUK";
    public static final String TIPE_KELUAR = "KELUAR";

    public static final String STATUS_PENDING = "MENUNGGU";
    public static final String STATUS_SETUJU = "DISETUJUI";
    public static final String STATUS_TOLAK = "DITOLAK";

    public static class User {
        public long id;
        public String nama = "";
        public String email = "";
        public String role = ROLE_WARGA;
        public String blok = "";
        public String noRumah = "";
        public String hp = "";

        public boolean isAdmin() { return ROLE_ADMIN.equals(role); }

        /** Contoh: B12 */
        public String unit() {
            String u = (blok == null ? "" : blok.trim()) + (noRumah == null ? "" : noRumah.trim());
            return u;
        }
    }

    public static class Iuran {
        public long id;
        public String periode = "";
        public int key;
        public long nominal;
    }

    public static class Trx {
        public long id;
        public String tipe = TIPE_IURAN;
        public String judul = "";
        public long nominal;
        public String tanggal = "";
        public long ts;
        public long wargaId;
        public String wargaNama = "";
        public String wargaUnit = "";
        public String periode = "";
        public String keterangan = "";
        public String bukti = "";

        public boolean isMasuk() { return !TIPE_KELUAR.equals(tipe); }
    }

    public static class Pengumuman {
        public long id;
        public String judul = "";
        public String isi = "";
        public String tanggal = "";
        public long ts;
    }

    public static class Pengajuan {
        public long id;
        public long wargaId;
        public String wargaNama = "";
        public String blokLama = "";
        public String noLama = "";
        public String blokBaru = "";
        public String noBaru = "";
        public String status = STATUS_PENDING;
        public long ts;
    }

    public static class Notif {
        public long id;
        public long userId;
        public String judul = "";
        public String isi = "";
        public long ts;
        public boolean dibaca;
    }
}

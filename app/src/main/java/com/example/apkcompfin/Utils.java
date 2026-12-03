package com.example.apkcompfin;

import android.app.Activity;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Build;
import android.print.PrintAttributes;
import android.print.PrintDocumentAdapter;
import android.print.PrintManager;
import android.util.Base64;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;

import androidx.core.app.NotificationCompat;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.security.MessageDigest;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public final class Utils {
    private Utils() {}

    public static final String[] BULAN = {
            "Januari", "Februari", "Maret", "April", "Mei", "Juni",
            "Juli", "Agustus", "September", "Oktober", "November", "Desember"
    };

    // ID baru: importance channel tidak bisa diubah setelah dibuat, jadi perlu channel baru agar muncul sebagai popup.
    private static final String CHANNEL_ID = "notif_komplek_popup";

    // ---------------------------------------------------------------- format

    public static String rupiah(long n) {
        DecimalFormatSymbols sym = new DecimalFormatSymbols(Locale.US);
        sym.setGroupingSeparator('.');
        DecimalFormat df = new DecimalFormat("#,###", sym);
        String s = df.format(Math.abs(n));
        return (n < 0 ? "- Rp " : "Rp ") + s;
    }

    public static void toast(Context c, String msg) {
        Toast.makeText(c, msg, Toast.LENGTH_SHORT).show();
    }

    public static String today() {
        return new SimpleDateFormat("dd/MM/yyyy", Locale.US).format(new Date());
    }

    /** Parse dd/MM/yyyy -> millis, -1 kalau tidak valid. */
    public static long parseDate(String s) {
        try {
            SimpleDateFormat f = new SimpleDateFormat("dd/MM/yyyy", Locale.US);
            f.setLenient(false);
            Date d = f.parse(s.trim());
            return d == null ? -1 : d.getTime();
        } catch (Exception e) {
            return -1;
        }
    }

    public static String formatDate(long ts) {
        return new SimpleDateFormat("dd/MM/yyyy", Locale.US).format(new Date(ts));
    }

    public static String formatDateTime(long ts) {
        return new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.US).format(new Date(ts));
    }

    /** "Desember 2026" dari timestamp. */
    public static String monthLabel(long ts) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(ts);
        return BULAN[c.get(Calendar.MONTH)] + " " + c.get(Calendar.YEAR);
    }

    /** Periode hari ini, mis. "Desember 2026". */
    public static String currentPeriode() {
        return monthLabel(System.currentTimeMillis());
    }

    /**
     * Normalisasi input periode ("desember 2026", "Des 2026", "12/2026") -> {label, key}.
     * Mengembalikan null kalau format tidak dikenali.
     */
    public static Object[] parsePeriode(String input) {
        if (input == null) return null;
        String s = input.trim().toLowerCase(Locale.ROOT).replace("-", " ").replace("/", " ");
        s = s.replaceAll("\\s+", " ");
        String[] parts = s.split(" ");
        if (parts.length != 2) return null;
        int year;
        try {
            year = Integer.parseInt(parts[1]);
        } catch (NumberFormatException e) {
            return null;
        }
        if (year < 2000 || year > 2100) return null;
        int month = -1;
        try {
            int m = Integer.parseInt(parts[0]);
            if (m >= 1 && m <= 12) month = m - 1;
        } catch (NumberFormatException ignored) {
            for (int i = 0; i < 12; i++) {
                String full = BULAN[i].toLowerCase(Locale.ROOT);
                if (full.equals(parts[0]) || (parts[0].length() >= 3 && full.startsWith(parts[0]))) {
                    month = i;
                    break;
                }
            }
        }
        if (month < 0) return null;
        return new Object[]{BULAN[month] + " " + year, year * 100 + (month + 1)};
    }

    public static String hash(String plain) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] d = md.digest(("komplek|" + plain).getBytes("UTF-8"));
            StringBuilder sb = new StringBuilder();
            for (byte b : d) sb.append(String.format(Locale.US, "%02x", b));
            return sb.toString();
        } catch (Exception e) {
            return plain;
        }
    }

    public static long parseLong(String s) {
        try {
            return Long.parseLong(s.trim().replace(".", "").replace(",", ""));
        } catch (Exception e) {
            return -1;
        }
    }

    public static String esc(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\n", "<br>");
    }

    public static String namaTipe(String tipe) {
        if (Models.TIPE_IURAN.equals(tipe)) return "Iuran";
        if (Models.TIPE_MASUK.equals(tipe)) return "Pemasukan Kas";
        return "Pengeluaran Kas";
    }

    // ----------------------------------------------------------------- foto

    public static File buktiDir(Context c) {
        File d = new File(c.getFilesDir(), "bukti");
        if (!d.exists()) d.mkdirs();
        return d;
    }

    public static File newBuktiFile(Context c) {
        return new File(buktiDir(c), "nota_" + System.currentTimeMillis() + ".jpg");
    }

    /** Salin gambar dari galeri ke penyimpanan internal aplikasi (diperkecil). Return path atau null. */
    public static String saveFromUri(Context c, Uri uri) {
        try {
            InputStream in = c.getContentResolver().openInputStream(uri);
            if (in == null) return null;
            Bitmap bmp = BitmapFactory.decodeStream(in);
            in.close();
            if (bmp == null) return null;
            bmp = scaleDown(bmp, 1600);
            File out = newBuktiFile(c);
            FileOutputStream fos = new FileOutputStream(out);
            bmp.compress(Bitmap.CompressFormat.JPEG, 85, fos);
            fos.close();
            return out.getAbsolutePath();
        } catch (Exception e) {
            return null;
        }
    }

    public static Bitmap scaleDown(Bitmap b, int max) {
        int w = b.getWidth(), h = b.getHeight();
        int big = Math.max(w, h);
        if (big <= max) return b;
        float r = (float) max / big;
        return Bitmap.createScaledBitmap(b, Math.round(w * r), Math.round(h * r), true);
    }

    public static Bitmap decodeScaled(String path, int maxPx) {
        try {
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(path, o);
            int sample = 1;
            while (Math.max(o.outWidth, o.outHeight) / sample > maxPx * 2) sample *= 2;
            BitmapFactory.Options o2 = new BitmapFactory.Options();
            o2.inSampleSize = sample;
            Bitmap b = BitmapFactory.decodeFile(path, o2);
            return b == null ? null : scaleDown(b, maxPx);
        } catch (Exception e) {
            return null;
        }
    }

    public static void deleteFile(String path) {
        if (path == null || path.isEmpty()) return;
        try {
            new File(path).delete();
        } catch (Exception ignored) {
        }
    }

    private static String bitmapToDataUri(String path) {
        Bitmap b = decodeScaled(path, 700);
        if (b == null) return null;
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        b.compress(Bitmap.CompressFormat.JPEG, 70, bos);
        return "data:image/jpeg;base64," + Base64.encodeToString(bos.toByteArray(), Base64.NO_WRAP);
    }

    // ---------------------------------------------------------- cetak / PDF

    private static WebView printWebView; // jaga referensi sampai halaman selesai dimuat

    /** Buka dialog cetak Android (bisa "Simpan sebagai PDF"). */
    public static void printHtml(final Activity act, String html, final String jobName) {
        WebView wv = new WebView(act);
        wv.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageFinished(WebView view, String url) {
                try {
                    PrintManager pm = (PrintManager) act.getSystemService(Context.PRINT_SERVICE);
                    PrintDocumentAdapter adapter = view.createPrintDocumentAdapter(jobName);
                    pm.print(jobName, adapter, new PrintAttributes.Builder().build());
                } catch (Exception e) {
                    toast(act, "Gagal membuka fitur cetak");
                }
                printWebView = null;
            }
        });
        printWebView = wv;
        wv.loadDataWithBaseURL(null, html, "text/HTML", "UTF-8", null);
    }

    private static final String CSS =
            "<style>body{font-family:sans-serif;color:#1E293B;padding:24px;}" +
            "h1{color:#2E4378;margin:0;font-size:22px;} h2{color:#425B9A;font-size:16px;margin-top:22px;}" +
            ".sub{color:#64748B;font-size:12px;margin-bottom:14px;}" +
            "table{width:100%;border-collapse:collapse;font-size:12px;}" +
            "th{background:#2E4378;color:#fff;text-align:left;padding:6px;}" +
            "td{border-bottom:1px solid #E2E8F0;padding:6px;vertical-align:top;}" +
            ".r{text-align:right;} .in{color:#16A34A;font-weight:bold;} .out{color:#DC2626;font-weight:bold;}" +
            ".box{border:1px solid #CBE8F8;background:#FFFDF5;border-radius:10px;padding:12px;margin-top:10px;}" +
            "img{max-width:100%;border-radius:8px;margin-top:10px;}</style>";

    public static String buildNotaHtml(Context c, Models.Trx t) {
        StringBuilder sb = new StringBuilder();
        sb.append("<html><head><meta charset='utf-8'>").append(CSS).append("</head><body>");
        sb.append("<h1>Nota Transaksi</h1><div class='sub'>Keuangan Komplek &bull; No. Nota #")
                .append(t.id).append("</div>");
        sb.append("<table>");
        row(sb, "Jenis", namaTipe(t.tipe));
        row(sb, "Keterangan", t.judul);
        row(sb, "Tanggal", t.tanggal);
        if (t.wargaNama != null && !t.wargaNama.isEmpty())
            row(sb, "Warga", t.wargaNama + (t.wargaUnit.isEmpty() ? "" : " (No. " + t.wargaUnit + ")"));
        if (t.periode != null && !t.periode.isEmpty()) row(sb, "Periode", t.periode);
        if (t.keterangan != null && !t.keterangan.isEmpty()) row(sb, "Catatan", t.keterangan);
        sb.append("</table>");
        sb.append("<div class='box'><div class='sub'>Nominal</div><div class='")
                .append(t.isMasuk() ? "in" : "out").append("' style='font-size:22px'>")
                .append(t.isMasuk() ? "+ " : "- ").append(esc(rupiah(t.nominal))).append("</div></div>");
        if (t.bukti != null && !t.bukti.isEmpty()) {
            String uri = bitmapToDataUri(t.bukti);
            if (uri != null) sb.append("<h2>Bukti Foto Nota</h2><img src='").append(uri).append("'/>");
        }
        sb.append("<p class='sub' style='margin-top:30px'>Dicetak: ").append(formatDateTime(System.currentTimeMillis()))
                .append("</p></body></html>");
        return sb.toString();
    }

    private static void row(StringBuilder sb, String k, String v) {
        sb.append("<tr><td style='width:28%;color:#64748B'>").append(esc(k)).append("</td><td><b>")
                .append(esc(v)).append("</b></td></tr>");
    }

    public static String buildLaporanHtml(Context c) {
        DbHelper db = DbHelper.get(c);
        long masuk = db.totalMasuk(), keluar = db.totalKeluar();
        StringBuilder sb = new StringBuilder();
        sb.append("<html><head><meta charset='utf-8'>").append(CSS).append("</head><body>");
        sb.append("<h1>Laporan Keuangan Komplek</h1><div class='sub'>Per ")
                .append(formatDateTime(System.currentTimeMillis())).append("</div>");
        sb.append("<div class='box'><table>");
        sb.append("<tr><td>Total Pemasukan</td><td class='r in'>").append(esc(rupiah(masuk))).append("</td></tr>");
        sb.append("<tr><td>Total Pengeluaran</td><td class='r out'>").append(esc(rupiah(keluar))).append("</td></tr>");
        sb.append("<tr><td><b>Saldo Kas Akhir</b></td><td class='r'><b>").append(esc(rupiah(db.saldo())))
                .append("</b></td></tr></table></div>");

        sb.append("<h2>Rekap Iuran per Periode</h2><table><tr><th>Periode</th><th class='r'>Tarif</th>")
                .append("<th class='r'>Lunas</th><th class='r'>Terkumpul</th></tr>");
        List<Models.Iuran> iurans = db.listIuran();
        int totalWarga = db.listWarga("").size();
        for (Models.Iuran i : iurans) {
            sb.append("<tr><td>").append(esc(i.periode)).append("</td><td class='r'>").append(esc(rupiah(i.nominal)))
                    .append("</td><td class='r'>").append(db.countLunas(i)).append(" / ").append(totalWarga)
                    .append("</td><td class='r'>").append(esc(rupiah(db.sumIuranPeriode(i.periode)))).append("</td></tr>");
        }
        if (iurans.isEmpty()) sb.append("<tr><td colspan='4'>Belum ada data iuran.</td></tr>");
        sb.append("</table>");

        sb.append("<h2>Daftar Transaksi</h2><table><tr><th>Tanggal</th><th>Keterangan</th><th>Jenis</th>")
                .append("<th class='r'>Nominal</th></tr>");
        List<Models.Trx> list = db.listTrx(0);
        for (Models.Trx t : list) {
            String who = t.wargaNama.isEmpty() ? "" : "<br><span class='sub'>" + esc(t.wargaNama) + "</span>";
            sb.append("<tr><td>").append(esc(t.tanggal)).append("</td><td>").append(esc(t.judul)).append(who)
                    .append("</td><td>").append(esc(namaTipe(t.tipe))).append("</td><td class='r ")
                    .append(t.isMasuk() ? "in" : "out").append("'>").append(t.isMasuk() ? "+ " : "- ")
                    .append(esc(rupiah(t.nominal))).append("</td></tr>");
        }
        if (list.isEmpty()) sb.append("<tr><td colspan='4'>Belum ada transaksi.</td></tr>");
        sb.append("</table></body></html>");
        return sb.toString();
    }

    public static String buildLaporanText(Context c) {
        DbHelper db = DbHelper.get(c);
        long masuk = db.totalMasuk(), keluar = db.totalKeluar();
        StringBuilder sb = new StringBuilder();
        sb.append("LAPORAN KEUANGAN KOMPLEK\n");
        sb.append("Per ").append(formatDateTime(System.currentTimeMillis())).append("\n\n");
        sb.append("Total Pemasukan : ").append(rupiah(masuk)).append("\n");
        sb.append("Total Pengeluaran: ").append(rupiah(keluar)).append("\n");
        sb.append("Saldo Kas Akhir : ").append(rupiah(db.saldo())).append("\n\n");
        sb.append("Rekap Iuran:\n");
        List<Models.Iuran> iurans = db.listIuran();
        int totalWarga = db.listWarga("").size();
        for (Models.Iuran i : iurans) {
            sb.append("- ").append(i.periode).append(": ").append(db.countLunas(i)).append("/").append(totalWarga)
                    .append(" warga lunas, terkumpul ").append(rupiah(db.sumIuranPeriode(i.periode))).append("\n");
        }
        sb.append("\nTransaksi:\n");
        for (Models.Trx t : db.listTrx(0)) {
            sb.append(t.tanggal).append(" | ").append(t.judul);
            if (!t.wargaNama.isEmpty()) sb.append(" (").append(t.wargaNama).append(")");
            sb.append(" | ").append(t.isMasuk() ? "+" : "-").append(rupiah(t.nominal)).append("\n");
        }
        return sb.toString();
    }

    // ------------------------------------------------------------ notifikasi

    public static void showSystemNotification(Context c, int id, String title, String text) {
        try {
            NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm == null) return;
            if (Build.VERSION.SDK_INT >= 26) {
                NotificationChannel ch = new NotificationChannel(CHANNEL_ID, "Notifikasi Komplek",
                        NotificationManager.IMPORTANCE_HIGH);
                ch.setDescription("Pengumuman, tagihan iuran, pengingat, dan pengajuan warga");
                nm.createNotificationChannel(ch);
            }
            Intent i = new Intent(c, MainActivity.class);
            i.putExtra(MainActivity.EXTRA_OPEN_NOTIF, true);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            PendingIntent pi = PendingIntent.getActivity(c, id, i, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
            NotificationCompat.Builder b = new NotificationCompat.Builder(c, CHANNEL_ID)
                    .setSmallIcon(R.drawable.ic_bell)
                    .setContentTitle(title)
                    .setContentText(text)
                    .setStyle(new NotificationCompat.BigTextStyle().bigText(text))
                    .setPriority(NotificationCompat.PRIORITY_HIGH)
                    .setCategory(NotificationCompat.CATEGORY_MESSAGE)
                    .setDefaults(NotificationCompat.DEFAULT_ALL)
                    .setAutoCancel(true)
                    .setContentIntent(pi);
            nm.notify(id, b.build());
        } catch (SecurityException ignored) {
            // izin notifikasi belum diberikan
        }
    }

    /** Buka WhatsApp ke nomor tertentu dengan pesan siap kirim. */
    public static void openWhatsApp(Context c, String hp, String message) {
        String n = hp == null ? "" : hp.replaceAll("[^0-9]", "");
        if (n.startsWith("0")) n = "62" + n.substring(1);
        try {
            Uri u = Uri.parse("https://wa.me/" + n + "?text=" + Uri.encode(message));
            c.startActivity(new Intent(Intent.ACTION_VIEW, u));
        } catch (Exception e) {
            toast(c, "Tidak bisa membuka WhatsApp");
        }
    }

    public static List<String> listOf(String... s) {
        List<String> l = new ArrayList<>();
        for (String x : s) l.add(x);
        return l;
    }
}

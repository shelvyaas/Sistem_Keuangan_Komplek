package com.example.apkcompfin;

import android.content.ActivityNotFoundException;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.AdapterView;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.view.View;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.FileProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Riwayat transaksi: filter, cari, bukti foto nota, cetak nota / arsip. */
public class Riwayat extends AppCompatActivity {

    public static final String EXTRA_WARGA_ID = "warga_id";

    private static final String STATE_TRX = "pending_trx";
    private static final String STATE_FOTO = "pending_foto";

    private Spinner spKategori, spPeriode;
    private EditText etSearch;
    private Adapters.RowAdapter adapter;
    private boolean isAdmin;
    private long filterWargaId = 0;

    private List<Models.Trx> semua = new ArrayList<>();
    private List<String> periodeList = new ArrayList<>();

    private long pendingTrxId = 0;
    private String pendingFotoPath = null;
    private ActivityResultLauncher<String> pickImage;
    private ActivityResultLauncher<Uri> takePicture;

    private static final String[] KATEGORI = {"Semua Kategori", "Iuran", "Pemasukan Kas", "Pengeluaran Kas"};

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_riwayat);

        if (savedInstanceState != null) {
            pendingTrxId = savedInstanceState.getLong(STATE_TRX, 0);
            pendingFotoPath = savedInstanceState.getString(STATE_FOTO);
        }

        Models.User me = new SessionManager(this).currentUser(this);
        isAdmin = me != null && me.isAdmin();
        filterWargaId = isAdmin ? getIntent().getLongExtra(EXTRA_WARGA_ID, 0) : 0;

        Ui.onBack(this, R.id.btnBack);
        spKategori = findViewById(R.id.spFilterKategori);
        spPeriode = findViewById(R.id.spFilterPeriode);
        etSearch = findViewById(R.id.etSearchRiwayat);

        if (filterWargaId > 0) {
            Models.User w = DbHelper.get(this).getUser(filterWargaId);
            if (w != null) ((TextView) findViewById(R.id.tvJudulRiwayat)).setText("Riwayat: " + w.nama);
        }

        RecyclerView rv = findViewById(R.id.rvRiwayatTransaksi);
        rv.setLayoutManager(new LinearLayoutManager(this));
        adapter = new Adapters.RowAdapter(r -> showMenu(r.id));
        rv.setAdapter(adapter);

        Ui.setupSpinner(spKategori, Utils.listOf(KATEGORI));
        Ui.setupSpinner(spPeriode, Utils.listOf("Semua Periode"));

        AdapterView.OnItemSelectedListener l = new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> p, View v, int pos, long id) { applyFilter(); }

            @Override
            public void onNothingSelected(AdapterView<?> p) {}
        };
        spKategori.setOnItemSelectedListener(l);
        spPeriode.setOnItemSelectedListener(l);
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) { applyFilter(); }
            @Override public void afterTextChanged(Editable s) {}
        });

        pickImage = registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
            if (uri == null || pendingTrxId <= 0) return;
            String path = Utils.saveFromUri(this, uri);
            if (path == null) {
                Utils.toast(this, "Gagal membaca foto");
                return;
            }
            simpanBukti(pendingTrxId, path);
        });

        takePicture = registerForActivityResult(new ActivityResultContracts.TakePicture(), ok -> {
            String path = pendingFotoPath;
            pendingFotoPath = null;
            if (path == null) return;
            if (ok && pendingTrxId > 0) {
                // perkecil ukuran foto kamera supaya hemat penyimpanan
                Bitmap b = Utils.decodeScaled(path, 1600);
                if (b != null) {
                    try {
                        java.io.FileOutputStream fos = new java.io.FileOutputStream(path);
                        b.compress(Bitmap.CompressFormat.JPEG, 85, fos);
                        fos.close();
                    } catch (Exception ignored) {
                    }
                }
                simpanBukti(pendingTrxId, path);
            } else {
                Utils.deleteFile(path);
            }
        });
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putLong(STATE_TRX, pendingTrxId);
        out.putString(STATE_FOTO, pendingFotoPath);
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadData();
    }

    private void loadData() {
        semua = DbHelper.get(this).listTrx(filterWargaId);

        // isi spinner periode dari data transaksi
        String keepSel = spPeriode.getSelectedItem() == null ? null : spPeriode.getSelectedItem().toString();
        periodeList = new ArrayList<>();
        periodeList.add("Semua Periode");
        for (Models.Trx t : semua) {
            String lbl = Utils.monthLabel(t.ts);
            if (!periodeList.contains(lbl)) periodeList.add(lbl);
        }
        Ui.setupSpinner(spPeriode, periodeList);
        int idx = keepSel == null ? 0 : periodeList.indexOf(keepSel);
        spPeriode.setSelection(Math.max(idx, 0), false);
        applyFilter();
    }

    private void applyFilter() {
        int kat = spKategori.getSelectedItemPosition();
        String periode = spPeriode.getSelectedItem() == null ? "Semua Periode" : spPeriode.getSelectedItem().toString();
        String q = etSearch.getText().toString().trim().toLowerCase(Locale.ROOT);

        List<Adapters.Row> rows = new ArrayList<>();
        for (Models.Trx t : semua) {
            if (kat == 1 && !Models.TIPE_IURAN.equals(t.tipe)) continue;
            if (kat == 2 && !Models.TIPE_MASUK.equals(t.tipe)) continue;
            if (kat == 3 && !Models.TIPE_KELUAR.equals(t.tipe)) continue;
            if (!"Semua Periode".equals(periode) && !Utils.monthLabel(t.ts).equals(periode)) continue;
            if (!q.isEmpty()) {
                String hay = (t.judul + " " + t.wargaNama + " " + t.wargaUnit + " " + t.keterangan + " " + t.tanggal)
                        .toLowerCase(Locale.ROOT);
                if (!hay.contains(q)) continue;
            }
            Adapters.Row r = new Adapters.Row();
            r.id = t.id;
            r.judul = t.judul;
            String who = t.wargaNama.isEmpty() ? "" : " | No. " + t.wargaUnit + " " + t.wargaNama;
            r.sub = t.tanggal + who + (t.bukti.isEmpty() ? "" : " | [Ada bukti]");
            r.nominal = (t.isMasuk() ? "+ " : "- ") + Utils.rupiah(t.nominal);
            r.nominalColor = t.isMasuk() ? R.color.status_lunas : R.color.status_keluar;
            r.badge = Utils.namaTipe(t.tipe);
            r.badgeBg = t.isMasuk() ? R.drawable.bg_btn_sky : R.drawable.bg_btn_coral;
            rows.add(r);
        }
        adapter.submit(rows);
    }

    // ---------------------------------------------------------------- menu

    private void showMenu(final long trxId) {
        final Models.Trx t = DbHelper.get(this).getTrx(trxId);
        if (t == null) return;

        final List<String> labels = new ArrayList<>();
        final List<Runnable> actions = new ArrayList<>();

        if (!t.bukti.isEmpty()) {
            labels.add("Lihat Bukti Foto Nota");
            actions.add(() -> lihatBukti(t));
        }
        if (isAdmin) {
            labels.add(t.bukti.isEmpty() ? "Ambil Foto Nota (Kamera)" : "Ganti Foto Nota (Kamera)");
            actions.add(() -> ambilFoto(t.id));
            labels.add("Pilih Foto Nota dari Galeri");
            actions.add(() -> {
                pendingTrxId = t.id;
                pickImage.launch("image/*");
            });
        }
        labels.add("Cetak Nota / Simpan PDF");
        actions.add(() -> Utils.printHtml(this, Utils.buildNotaHtml(this, t), "Nota-" + t.id));
        if (isAdmin) {
            labels.add("Hapus Transaksi");
            actions.add(() -> Ui.confirm(this, "Hapus Transaksi",
                    "Hapus \"" + t.judul + "\" (" + Utils.rupiah(t.nominal) + ")? Saldo kas akan menyesuaikan.", "Hapus", () -> {
                        Utils.deleteFile(t.bukti);
                        DbHelper.get(this).deleteTrx(t.id);
                        loadData();
                    }));
        }

        new AlertDialog.Builder(this)
                .setTitle(t.judul + " - " + Utils.rupiah(t.nominal))
                .setItems(labels.toArray(new String[0]), (d, which) -> actions.get(which).run())
                .show();
    }

    private void ambilFoto(long trxId) {
        try {
            File f = Utils.newBuktiFile(this);
            Uri uri = FileProvider.getUriForFile(this, getPackageName() + ".fileprovider", f);
            pendingTrxId = trxId;
            pendingFotoPath = f.getAbsolutePath();
            takePicture.launch(uri);
        } catch (ActivityNotFoundException e) {
            pendingFotoPath = null;
            Utils.toast(this, "Aplikasi kamera tidak ditemukan, gunakan pilihan Galeri");
        } catch (Exception e) {
            pendingFotoPath = null;
            Utils.toast(this, "Tidak bisa membuka kamera");
        }
    }

    private void simpanBukti(long trxId, String newPath) {
        DbHelper db = DbHelper.get(this);
        Models.Trx old = db.getTrx(trxId);
        if (old != null && !old.bukti.isEmpty() && !old.bukti.equals(newPath)) Utils.deleteFile(old.bukti);
        db.updateBukti(trxId, newPath);
        Utils.toast(this, "Bukti foto nota disimpan");
        loadData();
    }

    private void lihatBukti(Models.Trx t) {
        Bitmap bmp = Utils.decodeScaled(t.bukti, 1200);
        if (bmp == null) {
            Utils.toast(this, "File foto tidak ditemukan");
            return;
        }
        ImageView iv = new ImageView(this);
        iv.setAdjustViewBounds(true);
        iv.setImageBitmap(bmp);
        iv.setPadding(24, 24, 24, 24);
        ScrollView sv = new ScrollView(this);
        sv.addView(iv);
        new AlertDialog.Builder(this)
                .setTitle("Bukti Foto Nota")
                .setView(sv)
                .setPositiveButton("Tutup", null)
                .show();
    }
}

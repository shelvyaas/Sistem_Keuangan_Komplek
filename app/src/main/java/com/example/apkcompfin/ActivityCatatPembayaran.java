package com.example.apkcompfin;

import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.EditText;
import android.widget.Spinner;

import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;
import java.util.List;

/** Pencatatan pembayaran iuran warga. */
public class ActivityCatatPembayaran extends AppCompatActivity {

    public static final String EXTRA_WARGA_ID = "warga_id";
    public static final String EXTRA_PERIODE = "periode";

    private Spinner spWarga, spPeriode;
    private EditText etNominal, etTanggal;
    private List<Models.User> wargaList;
    private List<Models.Iuran> iuranList;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_catat_pembayaran);

        Ui.onBack(this, R.id.btnBackBayar);
        spWarga = findViewById(R.id.spPilihWarga);
        spPeriode = findViewById(R.id.spPeriodeBayar);
        etNominal = findViewById(R.id.etNominalBayar);
        etTanggal = findViewById(R.id.etTanggalBayar);

        DbHelper db = DbHelper.get(this);
        wargaList = db.listWarga("");
        iuranList = db.listIuran();

        if (wargaList.isEmpty()) {
            Utils.toast(this, "Belum ada data warga. Tambahkan dulu di Data Warga.");
            finish();
            return;
        }
        if (iuranList.isEmpty()) {
            Utils.toast(this, "Belum ada tagihan iuran. Atur dulu di Iuran Bulanan.");
            finish();
            return;
        }

        List<String> wargaLabels = new ArrayList<>();
        for (Models.User w : wargaList) wargaLabels.add(w.nama + " (No. " + w.unit() + ")");
        Ui.setupSpinner(spWarga, wargaLabels);

        List<String> periodeLabels = new ArrayList<>();
        for (Models.Iuran i : iuranList) periodeLabels.add(i.periode);
        Ui.setupSpinner(spPeriode, periodeLabels);

        // Pilihan awal (dari layar Status Pembayaran)
        long wid = getIntent().getLongExtra(EXTRA_WARGA_ID, 0);
        String per = getIntent().getStringExtra(EXTRA_PERIODE);
        for (int i = 0; i < wargaList.size(); i++) if (wargaList.get(i).id == wid) spWarga.setSelection(i);
        if (per != null) for (int i = 0; i < iuranList.size(); i++) if (iuranList.get(i).periode.equals(per)) spPeriode.setSelection(i);

        Ui.bindDatePicker(etTanggal);
        etTanggal.setText(Utils.today());

        AdapterView.OnItemSelectedListener autoFill = new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) { isiNominalOtomatis(); }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        };
        spWarga.setOnItemSelectedListener(autoFill);
        spPeriode.setOnItemSelectedListener(autoFill);
        isiNominalOtomatis();

        findViewById(R.id.btnSimpanPembayaran).setOnClickListener(v -> simpan());
    }

    /** Nominal otomatis = sisa tagihan warga di periode terpilih. */
    private void isiNominalOtomatis() {
        if (spWarga.getSelectedItemPosition() < 0 || spPeriode.getSelectedItemPosition() < 0) return;
        Models.User w = wargaList.get(spWarga.getSelectedItemPosition());
        Models.Iuran i = iuranList.get(spPeriode.getSelectedItemPosition());
        long sisa = i.nominal - DbHelper.get(this).paidFor(w.id, i.periode);
        etNominal.setText(String.valueOf(sisa > 0 ? sisa : i.nominal));
    }

    private void simpan() {
        final Models.User w = wargaList.get(spWarga.getSelectedItemPosition());
        final Models.Iuran i = iuranList.get(spPeriode.getSelectedItemPosition());
        final long nominal = Utils.parseLong(etNominal.getText().toString());
        long ts = Utils.parseDate(etTanggal.getText().toString());
        if (nominal <= 0) {
            etNominal.setError("Nominal harus lebih dari 0");
            return;
        }
        if (ts < 0) {
            etTanggal.setError("Format tanggal dd/MM/yyyy");
            return;
        }
        final DbHelper db = DbHelper.get(this);
        long sudahBayar = db.paidFor(w.id, i.periode);
        if (sudahBayar >= i.nominal) {
            Ui.confirm(this, "Sudah Lunas", w.nama + " sudah lunas untuk periode " + i.periode
                    + ". Tetap catat pembayaran tambahan?", "Tetap Catat", () -> prosesSimpan(db, w, i, nominal));
        } else {
            prosesSimpan(db, w, i, nominal);
        }
    }

    private void prosesSimpan(DbHelper db, Models.User w, Models.Iuran i, long nominal) {
        long ts = Utils.parseDate(etTanggal.getText().toString());
        Models.Trx t = new Models.Trx();
        t.tipe = Models.TIPE_IURAN;
        t.judul = "Iuran " + i.periode;
        t.nominal = nominal;
        t.tanggal = etTanggal.getText().toString().trim();
        // tambahkan jam sekarang supaya urutan transaksi di hari yang sama tetap benar (tetap di hari yang dipilih)
        java.util.Calendar now = java.util.Calendar.getInstance();
        long sejakTengahMalam = (now.get(java.util.Calendar.HOUR_OF_DAY) * 3600L
                + now.get(java.util.Calendar.MINUTE) * 60L + now.get(java.util.Calendar.SECOND)) * 1000L;
        t.ts = ts + sejakTengahMalam;
        t.wargaId = w.id;
        t.wargaNama = w.nama;
        t.wargaUnit = w.unit();
        t.periode = i.periode;
        long id = db.insertTrx(t);
        if (id < 0) {
            Utils.toast(this, "Gagal menyimpan pembayaran");
            return;
        }
        long total = db.paidFor(w.id, i.periode);
        String status = total >= i.nominal ? "LUNAS" : "kurang " + Utils.rupiah(i.nominal - total);
        db.insertNotif(w.id, "Pembayaran iuran diterima",
                "Pembayaran iuran " + i.periode + " sebesar " + Utils.rupiah(nominal) + " sudah dicatat (" + status + ").");
        Utils.toast(this, "Pembayaran dicatat (" + status + ")");
        finish();
    }
}

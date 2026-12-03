package com.example.apkcompfin;

import android.os.Bundle;
import android.widget.EditText;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

/** Form pencatatan pemasukan / pengeluaran kas komplek. */
public class ActivityKasForm extends AppCompatActivity {

    public static final String EXTRA_TIPE = "tipe";

    private String tipe;
    private EditText etJudul, etNominal, etKeterangan;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_kas_form);

        tipe = getIntent().getStringExtra(EXTRA_TIPE);
        if (!Models.TIPE_KELUAR.equals(tipe)) tipe = Models.TIPE_MASUK;

        Ui.onBack(this, R.id.btnBackKas);
        ((TextView) findViewById(R.id.tvJudulKas)).setText(
                Models.TIPE_MASUK.equals(tipe) ? "Pencatatan Pemasukan Kas" : "Pencatatan Pengeluaran Kas");

        etJudul = findViewById(R.id.etJudulKas);
        etNominal = findViewById(R.id.etNominalKas);
        etKeterangan = findViewById(R.id.etKeteranganKas);

        findViewById(R.id.btnSimpanKas).setOnClickListener(v -> simpan());
    }

    private void simpan() {
        String judul = etJudul.getText().toString().trim();
        long nominal = Utils.parseLong(etNominal.getText().toString());
        if (judul.isEmpty()) {
            etJudul.setError("Judul wajib diisi");
            etJudul.requestFocus();
            return;
        }
        if (nominal <= 0) {
            etNominal.setError("Nominal harus lebih dari 0");
            etNominal.requestFocus();
            return;
        }
        DbHelper db = DbHelper.get(this);
        if (Models.TIPE_KELUAR.equals(tipe) && nominal > db.saldo()) {
            Ui.info(this, "Saldo Tidak Cukup",
                    "Saldo kas saat ini " + Utils.rupiah(db.saldo()) + ", tidak cukup untuk pengeluaran " + Utils.rupiah(nominal) + ".");
            return;
        }
        long now = System.currentTimeMillis();
        Models.Trx t = new Models.Trx();
        t.tipe = tipe;
        t.judul = judul;
        t.nominal = nominal;
        t.tanggal = Utils.formatDate(now);
        t.ts = now;
        t.keterangan = etKeterangan.getText().toString().trim();
        if (db.insertTrx(t) < 0) {
            Utils.toast(this, "Gagal menyimpan transaksi");
            return;
        }
        Utils.toast(this, Models.TIPE_MASUK.equals(tipe) ? "Pemasukan kas dicatat" : "Pengeluaran kas dicatat");
        finish();
    }
}

package com.example.apkcompfin;

import android.os.Bundle;
import android.widget.EditText;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

/** Pengelolaan tarif & periode iuran bulanan. */
public class ActivityIuranBulanan extends AppCompatActivity {

    private EditText etPeriode, etNominal;
    private Adapters.RowAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_iuran_bulanan);

        Ui.onBack(this, R.id.btnBackIuran);
        etPeriode = findViewById(R.id.etPeriodeIuran);
        etNominal = findViewById(R.id.etNominalIuran);

        RecyclerView rv = findViewById(R.id.rvDaftarIuran);
        rv.setLayoutManager(new LinearLayoutManager(this));
        rv.setNestedScrollingEnabled(false);
        adapter = new Adapters.RowAdapter(this::showMenu);
        rv.setAdapter(adapter);

        findViewById(R.id.btnSimpanIuran).setOnClickListener(v -> simpan());
        etPeriode.setText(Utils.currentPeriode());
    }

    @Override
    protected void onResume() {
        super.onResume();
        refresh();
    }

    private void simpan() {
        Object[] p = Utils.parsePeriode(etPeriode.getText().toString());
        if (p == null) {
            etPeriode.setError("Format: Desember 2026");
            etPeriode.requestFocus();
            return;
        }
        long nominal = Utils.parseLong(etNominal.getText().toString());
        if (nominal <= 0) {
            etNominal.setError("Nominal harus lebih dari 0");
            etNominal.requestFocus();
            return;
        }
        String periode = (String) p[0];
        int key = (Integer) p[1];
        DbHelper db = DbHelper.get(this);
        boolean baru = db.saveIuran(periode, key, nominal);
        if (baru) {
            db.insertNotifSemuaWarga("Tagihan iuran " + periode,
                    "Iuran periode " + periode + " sebesar " + Utils.rupiah(nominal) + " sudah terbit. Mohon dibayarkan tepat waktu.");
            Utils.toast(this, "Iuran " + periode + " dibuat & warga diberi notifikasi");
        } else {
            Utils.toast(this, "Tarif iuran " + periode + " diperbarui");
        }
        etNominal.setText("");
        etPeriode.setText("");
        refresh();
    }

    private void refresh() {
        DbHelper db = DbHelper.get(this);
        int totalWarga = db.listWarga("").size();
        List<Adapters.Row> rows = new ArrayList<>();
        for (Models.Iuran i : db.listIuran()) {
            Adapters.Row r = new Adapters.Row();
            r.id = i.id;
            r.judul = "Iuran " + i.periode;
            int lunas = db.countLunas(i);
            r.sub = "Terkumpul " + Utils.rupiah(db.sumIuranPeriode(i.periode));
            r.nominal = Utils.rupiah(i.nominal);
            r.nominalColor = R.color.navy_dark;
            r.badge = lunas + "/" + totalWarga + " lunas";
            r.badgeBg = (totalWarga > 0 && lunas >= totalWarga) ? R.drawable.bg_btn_sky : R.drawable.bg_btn_coral;
            rows.add(r);
        }
        adapter.submit(rows);
    }

    private void showMenu(final Adapters.Row row) {
        final DbHelper db = DbHelper.get(this);
        final Models.Iuran target = findIuran(row.id);
        if (target == null) return;
        new AlertDialog.Builder(this)
                .setTitle("Iuran " + target.periode)
                .setItems(new String[]{"Ubah Tarif", "Hapus Periode"}, (d, which) -> {
                    if (which == 0) {
                        etPeriode.setText(target.periode);
                        etNominal.setText(String.valueOf(target.nominal));
                        etNominal.requestFocus();
                        etNominal.setSelection(etNominal.getText().length());
                        Utils.toast(this, "Ubah nominal lalu tekan Simpan");
                    } else if (db.countPembayaranPeriode(target.periode) > 0) {
                        Ui.info(this, "Tidak bisa dihapus",
                                "Periode ini sudah memiliki catatan pembayaran. Hapus dulu transaksinya di Riwayat Transaksi.");
                    } else {
                        Ui.confirm(this, "Hapus Periode", "Hapus iuran " + target.periode + "?", "Hapus", () -> {
                            db.deleteIuran(target.id);
                            refresh();
                        });
                    }
                })
                .show();
    }

    private Models.Iuran findIuran(long id) {
        for (Models.Iuran i : DbHelper.get(this).listIuran()) if (i.id == id) return i;
        return null;
    }
}

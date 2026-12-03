package com.example.apkcompfin;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

/** Laporan keuangan komplek + unduh (PDF) / bagikan. */
public class LaporanKeuangan extends AppCompatActivity {

    private TextView tvSaldo, tvMasuk, tvKeluar;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_laporan_keuangan);

        Ui.onBack(this, R.id.btnBackLaporan);
        tvSaldo = findViewById(R.id.tvSaldoLaporan);
        tvMasuk = findViewById(R.id.tvRekapPemasukan);
        tvKeluar = findViewById(R.id.tvRekapPengeluaran);

        findViewById(R.id.btnExportLaporan).setOnClickListener(v -> exportMenu());
    }

    @Override
    protected void onResume() {
        super.onResume();
        DbHelper db = DbHelper.get(this);
        long masuk = db.totalMasuk(), keluar = db.totalKeluar();
        tvSaldo.setText(Utils.rupiah(masuk - keluar));
        tvMasuk.setText("Total Pemasukan: " + Utils.rupiah(masuk));
        tvKeluar.setText("Total Pengeluaran: " + Utils.rupiah(keluar));
    }

    private void exportMenu() {
        new AlertDialog.Builder(this)
                .setTitle("Unduh / Bagikan Laporan")
                .setItems(new String[]{"Simpan / Cetak sebagai PDF", "Bagikan sebagai Teks (WhatsApp, dll.)"}, (d, which) -> {
                    if (which == 0) {
                        Utils.printHtml(this, Utils.buildLaporanHtml(this), "Laporan-Keuangan-Komplek");
                    } else {
                        Intent send = new Intent(Intent.ACTION_SEND);
                        send.setType("text/plain");
                        send.putExtra(Intent.EXTRA_SUBJECT, "Laporan Keuangan Komplek");
                        send.putExtra(Intent.EXTRA_TEXT, Utils.buildLaporanText(this));
                        startActivity(Intent.createChooser(send, "Bagikan laporan"));
                    }
                })
                .show();
    }
}

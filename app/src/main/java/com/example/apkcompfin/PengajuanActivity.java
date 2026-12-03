package com.example.apkcompfin;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

/** Admin: verifikasi pengajuan perubahan blok / no. rumah dari warga. */
public class PengajuanActivity extends AppCompatActivity {

    private Adapters.RowAdapter adapter;
    private TextView tvKosong;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_daftar_umum);

        Ui.onBack(this, R.id.btnBackDaftar);
        ((TextView) findViewById(R.id.tvJudulHalaman)).setText("Pengajuan Perubahan Rumah");
        tvKosong = findViewById(R.id.tvKosong);
        tvKosong.setText("Belum ada pengajuan dari warga.");

        RecyclerView rv = findViewById(R.id.rvDaftar);
        rv.setLayoutManager(new LinearLayoutManager(this));
        adapter = new Adapters.RowAdapter(r -> showDialog(r.id));
        rv.setAdapter(adapter);
    }

    @Override
    protected void onResume() {
        super.onResume();
        refresh();
    }

    private static String unit(String blok, String no) { return (blok + no).trim().isEmpty() ? "-" : blok + no; }

    private void refresh() {
        List<Adapters.Row> rows = new ArrayList<>();
        for (Models.Pengajuan p : DbHelper.get(this).listPengajuan(0)) {
            Adapters.Row r = new Adapters.Row();
            r.id = p.id;
            r.judul = p.wargaNama;
            r.sub = "No. " + unit(p.blokLama, p.noLama) + "  ->  No. " + unit(p.blokBaru, p.noBaru)
                    + " | " + Utils.formatDate(p.ts);
            r.badge = p.status;
            if (Models.STATUS_PENDING.equals(p.status)) r.badgeBg = R.drawable.bg_btn_coral;
            rows.add(r);
        }
        adapter.submit(rows);
        tvKosong.setVisibility(rows.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void showDialog(long id) {
        final DbHelper db = DbHelper.get(this);
        final Models.Pengajuan p = db.getPengajuan(id);
        if (p == null) return;
        if (!Models.STATUS_PENDING.equals(p.status)) {
            Ui.info(this, p.wargaNama, "Pengajuan ini sudah " + p.status.toLowerCase() + ".");
            return;
        }
        final String lama = unit(p.blokLama, p.noLama), baru = unit(p.blokBaru, p.noBaru);
        new AlertDialog.Builder(this)
                .setTitle("Pengajuan " + p.wargaNama)
                .setMessage("Warga mengajukan perubahan:\nNo. rumah " + lama + "  ->  " + baru
                        + "\n\nSetujui perubahan ini?")
                .setPositiveButton("Setujui", (d, w) -> {
                    db.updateRumah(p.wargaId, p.blokBaru, p.noBaru);
                    db.setStatusPengajuan(p.id, Models.STATUS_SETUJU);
                    db.insertNotif(p.wargaId, "Pengajuan perubahan rumah disetujui",
                            "Blok/No. rumah Anda sudah diperbarui menjadi " + baru + ".");
                    Utils.toast(this, "Pengajuan disetujui");
                    refresh();
                })
                .setNegativeButton("Tolak", (d, w) -> {
                    db.setStatusPengajuan(p.id, Models.STATUS_TOLAK);
                    db.insertNotif(p.wargaId, "Pengajuan perubahan rumah ditolak",
                            "Pengajuan perubahan ke No. " + baru + " ditolak admin. Silakan hubungi admin untuk info lebih lanjut.");
                    Utils.toast(this, "Pengajuan ditolak");
                    refresh();
                })
                .setNeutralButton("Tutup", null)
                .show();
    }
}

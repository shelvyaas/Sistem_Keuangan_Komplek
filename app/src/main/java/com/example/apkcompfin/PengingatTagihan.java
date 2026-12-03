package com.example.apkcompfin;

import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

/** Admin: daftar warga yang menunggak + kirim pengingat tagihan. */
public class PengingatTagihan extends AppCompatActivity {

    private Spinner spPeriode;
    private TextView tvRingkasan;
    private Adapters.RowAdapter adapter;
    private List<DbHelper.Tunggakan> current = new ArrayList<>();
    private boolean ready = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_pengingat);

        Ui.onBack(this, R.id.btnBackPengingat);
        spPeriode = findViewById(R.id.spPeriodePengingat);
        tvRingkasan = findViewById(R.id.tvRingkasanTunggakan);

        RecyclerView rv = findViewById(R.id.rvPengingat);
        rv.setLayoutManager(new LinearLayoutManager(this));
        adapter = new Adapters.RowAdapter(r -> showMenu(r.id));
        rv.setAdapter(adapter);

        List<String> labels = new ArrayList<>();
        labels.add("Semua Periode");
        for (Models.Iuran i : DbHelper.get(this).listIuran()) labels.add(i.periode);
        Ui.setupSpinner(spPeriode, labels);
        spPeriode.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> p, View v, int pos, long id) { if (ready) refresh(); }

            @Override
            public void onNothingSelected(AdapterView<?> p) {}
        });
        ready = true;

        findViewById(R.id.btnKirimSemuaPengingat).setOnClickListener(v -> kirimSemua());
    }

    @Override
    protected void onResume() {
        super.onResume();
        refresh();
    }

    private String periodeFilter() {
        return spPeriode.getSelectedItemPosition() <= 0 ? null : spPeriode.getSelectedItem().toString();
    }

    private void refresh() {
        current = DbHelper.get(this).hitungTunggakan(periodeFilter());
        long total = 0;
        List<Adapters.Row> rows = new ArrayList<>();
        for (DbHelper.Tunggakan t : current) {
            total += t.total;
            Adapters.Row r = new Adapters.Row();
            r.id = t.warga.id;
            r.judul = t.warga.nama;
            r.sub = "No. " + t.warga.unit() + " | " + join(t.periode);
            r.nominal = Utils.rupiah(t.total);
            r.nominalColor = R.color.status_keluar;
            r.badge = "Menunggak";
            r.badgeBg = R.drawable.bg_btn_coral;
            rows.add(r);
        }
        adapter.submit(rows);
        tvRingkasan.setText(current.isEmpty()
                ? "Tidak ada warga yang menunggak"
                : current.size() + " warga menunggak, total " + Utils.rupiah(total));
    }

    private static String join(List<String> l) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < l.size(); i++) {
            if (i > 0) sb.append(", ");
            sb.append(l.get(i));
        }
        return sb.toString();
    }

    private static String pesan(DbHelper.Tunggakan t) {
        return "Halo " + t.warga.nama + ", iuran komplek periode " + join(t.periode)
                + " belum lunas. Total tunggakan: " + Utils.rupiah(t.total) + ". Mohon segera melakukan pembayaran. Terima kasih.";
    }

    private void kirimNotif(DbHelper.Tunggakan t) {
        DbHelper.get(this).insertNotif(t.warga.id, "Pengingat tagihan iuran", pesan(t));
    }

    private void kirimSemua() {
        if (current.isEmpty()) {
            Utils.toast(this, "Tidak ada warga yang menunggak");
            return;
        }
        Ui.confirm(this, "Kirim Pengingat", "Kirim notifikasi pengingat ke " + current.size() + " warga yang menunggak?",
                "Kirim", () -> {
                    for (DbHelper.Tunggakan t : current) kirimNotif(t);
                    Utils.toast(this, "Pengingat terkirim ke " + current.size() + " warga");
                });
    }

    private void showMenu(long wargaId) {
        DbHelper.Tunggakan found = null;
        for (DbHelper.Tunggakan t : current) if (t.warga.id == wargaId) found = t;
        if (found == null) return;
        final DbHelper.Tunggakan t = found;

        List<String> labels = new ArrayList<>();
        List<Runnable> actions = new ArrayList<>();
        labels.add("Kirim Notifikasi di Aplikasi");
        actions.add(() -> {
            kirimNotif(t);
            Utils.toast(this, "Pengingat dikirim ke " + t.warga.nama);
        });
        if (!t.warga.hp.isEmpty()) {
            labels.add("Kirim via WhatsApp");
            actions.add(() -> Utils.openWhatsApp(this, t.warga.hp, pesan(t)));
        }
        new AlertDialog.Builder(this)
                .setTitle(t.warga.nama)
                .setItems(labels.toArray(new String[0]), (d, which) -> actions.get(which).run())
                .show();
    }
}

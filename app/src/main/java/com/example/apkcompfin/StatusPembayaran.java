package com.example.apkcompfin;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.Spinner;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Status pembayaran iuran: admin melihat semua warga, warga melihat statusnya sendiri. */
public class StatusPembayaran extends AppCompatActivity {

    private Spinner spPeriode, spStatus;
    private Adapters.RowAdapter adapter;
    private boolean isAdmin;
    private Models.User me;
    private final List<String> periodeLabels = new ArrayList<>();
    private boolean ready = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_status_pembayaran);

        me = new SessionManager(this).currentUser(this);
        isAdmin = me != null && me.isAdmin();

        Ui.onBack(this, R.id.btnBackStatus);
        spPeriode = findViewById(R.id.spFilterPeriodeStatus);
        spStatus = findViewById(R.id.spFilterStatusBayar);

        RecyclerView rv = findViewById(R.id.rvStatusPembayaran);
        rv.setLayoutManager(new LinearLayoutManager(this));
        adapter = new Adapters.RowAdapter(r -> {
            if (isAdmin) showMenu(r);
        });
        rv.setAdapter(adapter);

        Ui.setupSpinner(spStatus, Utils.listOf("Semua Status", "Lunas", "Belum Lunas"));

        List<Models.Iuran> iurans = DbHelper.get(this).listIuran();
        periodeLabels.add("Semua Periode");
        for (Models.Iuran i : iurans) periodeLabels.add(i.periode);
        Ui.setupSpinner(spPeriode, periodeLabels);
        // default: periode terbaru
        if (periodeLabels.size() > 1) spPeriode.setSelection(1);

        AdapterView.OnItemSelectedListener l = new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> p, View v, int pos, long id) { if (ready) refresh(); }

            @Override
            public void onNothingSelected(AdapterView<?> p) {}
        };
        spPeriode.setOnItemSelectedListener(l);
        spStatus.setOnItemSelectedListener(l);
        ready = true;
    }

    @Override
    protected void onResume() {
        super.onResume();
        refresh();
    }

    private void refresh() {
        if (me == null) return;
        DbHelper db = DbHelper.get(this);
        String periodeSel = spPeriode.getSelectedItemPosition() <= 0 ? null : spPeriode.getSelectedItem().toString();
        int statusSel = spStatus.getSelectedItemPosition(); // 0 semua, 1 lunas, 2 belum

        Map<String, Long> paid = db.paidMap();
        List<Models.User> wargas = new ArrayList<>();
        if (isAdmin) wargas.addAll(db.listWarga(""));
        else wargas.add(me);

        List<Adapters.Row> rows = new ArrayList<>();
        for (Models.Iuran i : db.listIuran()) {
            if (periodeSel != null && !periodeSel.equals(i.periode)) continue;
            for (Models.User w : wargas) {
                Long p = paid.get(w.id + "|" + i.periode);
                long bayar = p == null ? 0 : p;
                boolean lunas = bayar >= i.nominal;
                if (statusSel == 1 && !lunas) continue;
                if (statusSel == 2 && lunas) continue;

                Adapters.Row r = new Adapters.Row();
                r.id = w.id;
                r.judul = isAdmin ? w.nama : "Iuran " + i.periode;
                r.sub = isAdmin ? "No. " + w.unit() + " | " + i.periode
                        : "Tarif " + Utils.rupiah(i.nominal) + (lunas ? "" : " | Kurang " + Utils.rupiah(i.nominal - bayar));
                r.nominal = Utils.rupiah(bayar) + " / " + Utils.rupiah(i.nominal);
                r.nominalColor = lunas ? R.color.status_lunas : R.color.status_keluar;
                r.badge = lunas ? "Lunas" : "Belum Lunas";
                r.badgeBg = lunas ? R.drawable.bg_btn_sky : R.drawable.bg_btn_coral;
                r.tag = i.periode;
                rows.add(r);
            }
        }
        adapter.submit(rows);
    }

    private void showMenu(final Adapters.Row row) {
        final Models.User w = DbHelper.get(this).getUser(row.id);
        if (w == null) return;
        final String periode = row.tag;
        final Models.Iuran iuran = DbHelper.get(this).getIuran(periode);
        if (iuran == null) return;
        final long kurang = iuran.nominal - DbHelper.get(this).paidFor(w.id, periode);

        List<String> labels = new ArrayList<>();
        List<Runnable> actions = new ArrayList<>();
        labels.add("Catat Pembayaran");
        actions.add(() -> {
            Intent i = new Intent(this, ActivityCatatPembayaran.class);
            i.putExtra(ActivityCatatPembayaran.EXTRA_WARGA_ID, w.id);
            i.putExtra(ActivityCatatPembayaran.EXTRA_PERIODE, periode);
            startActivity(i);
        });
        if (kurang > 0) {
            labels.add("Kirim Pengingat (Notifikasi Aplikasi)");
            actions.add(() -> {
                DbHelper.get(this).insertNotif(w.id, "Pengingat iuran " + periode,
                        "Iuran periode " + periode + " belum lunas. Kekurangan: " + Utils.rupiah(kurang) + ".");
                Utils.toast(this, "Pengingat dikirim ke " + w.nama);
            });
            if (!w.hp.isEmpty()) {
                labels.add("Kirim Pengingat via WhatsApp");
                actions.add(() -> Utils.openWhatsApp(this, w.hp, "Halo " + w.nama + ", mengingatkan iuran komplek periode "
                        + periode + " belum lunas. Kekurangan: " + Utils.rupiah(kurang) + ". Terima kasih."));
            }
        }
        new AlertDialog.Builder(this)
                .setTitle(w.nama + " - " + periode)
                .setItems(labels.toArray(new String[0]), (d, which) -> actions.get(which).run())
                .show();
    }
}

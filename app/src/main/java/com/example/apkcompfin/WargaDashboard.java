package com.example.apkcompfin;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import java.util.List;

public class WargaDashboard extends AppCompatActivity {

    private TextView tvGreeting, tvSaldo, tvStatus;
    private ActivityResultLauncher<String> notifPermission;
    private boolean askedPermission = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        SessionManager session = new SessionManager(this);
        Models.User me = session.currentUser(this);
        if (me == null || me.isAdmin()) {
            session.logout();
            startActivity(new Intent(this, MainActivity.class));
            finish();
            return;
        }

        setContentView(R.layout.activity_warga_dashboard);
        tvGreeting = findViewById(R.id.tvGreetingWarga);
        tvSaldo = findViewById(R.id.tvSaldoKasWarga);
        tvStatus = findViewById(R.id.tvStatusIuranWarga);
        NotifHelper.bindBell(this);

        notifPermission = registerForActivityResult(new ActivityResultContracts.RequestPermission(),
                granted -> {
                    if (granted) NotifHelper.showNewPopups(this, session.getUserId());
                });

        findViewById(R.id.btnCekStatusIuran).setOnClickListener(v -> startActivity(new Intent(this, StatusPembayaran.class)));
        findViewById(R.id.btnRiwayatWarga).setOnClickListener(v -> startActivity(new Intent(this, Riwayat.class)));
        findViewById(R.id.btnLaporanWarga).setOnClickListener(v -> startActivity(new Intent(this, LaporanKeuangan.class)));
        findViewById(R.id.btnPengumumanWarga).setOnClickListener(v -> startActivity(new Intent(this, PengumumanActivity.class)));
        findViewById(R.id.btnProfilWarga).setOnClickListener(v -> startActivity(new Intent(this, ProfilActivity.class)));

        findViewById(R.id.btnLogoutWarga).setOnClickListener(v ->
                Ui.confirm(this, "Keluar", "Yakin ingin keluar dari akun ini?", "Keluar", () -> {
                    session.logout();
                    Intent i = new Intent(this, MainActivity.class);
                    i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(i);
                    finish();
                }));

        if (getIntent().getBooleanExtra(MainActivity.EXTRA_OPEN_NOTIF, false)) {
            getIntent().removeExtra(MainActivity.EXTRA_OPEN_NOTIF);
            startActivity(new Intent(this, NotifikasiActivity.class));
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (tvSaldo == null) return;
        DbHelper db = DbHelper.get(this);
        Models.User me = new SessionManager(this).currentUser(this);
        if (me == null) {
            finish();
            return;
        }
        tvGreeting.setText("Halo,\n" + me.nama);
        tvSaldo.setText(Utils.rupiah(db.saldo()));

        buatPengingatOtomatis(db, me);
        tampilkanStatusIuran(db, me);

        NotifHelper.updateBadge(this, me.id);

        // Popup notifikasi (Android 13+ butuh izin; diminta sekali)
        if (NotifHelper.canPost(this)) {
            NotifHelper.showNewPopups(this, me.id);
        } else if (!askedPermission) {
            askedPermission = true;
            notifPermission.launch(NotifHelper.permissionName());
        }
    }

    /** Status periode iuran terbaru + total tunggakan. */
    private void tampilkanStatusIuran(DbHelper db, Models.User me) {
        List<Models.Iuran> iurans = db.listIuran();
        if (iurans.isEmpty()) {
            tvStatus.setText("Belum ada tagihan iuran");
            tvStatus.setTextColor(getColor(R.color.text_muted));
            return;
        }
        Models.Iuran terbaru = iurans.get(0);
        long bayar = db.paidFor(me.id, terbaru.periode);
        StringBuilder sb = new StringBuilder();
        if (bayar >= terbaru.nominal) {
            sb.append("Lunas - Periode ").append(terbaru.periode);
            tvStatus.setTextColor(getColor(R.color.status_lunas));
        } else {
            sb.append("Belum Lunas - Periode ").append(terbaru.periode)
                    .append("\nKurang ").append(Utils.rupiah(terbaru.nominal - bayar));
            tvStatus.setTextColor(getColor(R.color.status_keluar));
        }
        long tunggak = 0;
        int bulan = 0;
        for (DbHelper.Tunggakan t : db.hitungTunggakan(null)) {
            if (t.warga.id == me.id) {
                tunggak = t.total;
                bulan = t.periode.size();
            }
        }
        if (bulan > 1 || (bulan == 1 && bayar >= terbaru.nominal)) {
            sb.append("\nTotal tunggakan: ").append(Utils.rupiah(tunggak)).append(" (").append(bulan).append(" periode)");
            tvStatus.setTextColor(getColor(R.color.status_keluar));
        }
        tvStatus.setText(sb.toString());
    }

    /** Pengingat tunggakan otomatis: dibuat sekali per periode yang belum dibayar. */
    private void buatPengingatOtomatis(DbHelper db, Models.User me) {
        for (DbHelper.Tunggakan t : db.hitungTunggakan(null)) {
            if (t.warga.id != me.id) continue;
            for (String periode : t.periode) {
                String judul = "Tagihan iuran " + periode + " belum dibayar";
                if (!db.hasNotif(me.id, judul)) {
                    Models.Iuran i = db.getIuran(periode);
                    long kurang = i == null ? 0 : i.nominal - db.paidFor(me.id, periode);
                    db.insertNotif(me.id, judul, "Mohon segera melunasi iuran periode " + periode
                            + ". Kekurangan: " + Utils.rupiah(kurang) + ".");
                }
            }
        }
    }
}

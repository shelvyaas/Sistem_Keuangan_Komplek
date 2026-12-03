package com.example.apkcompfin;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

public class AdminDashboard extends AppCompatActivity {

    private TextView tvGreeting, tvSaldo, tvMasuk, tvKeluar;
    private ActivityResultLauncher<String> notifPermission;
    private boolean askedPermission = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        SessionManager session = new SessionManager(this);
        Models.User me = session.currentUser(this);
        if (me == null || !me.isAdmin()) {
            session.logout();
            startActivity(new Intent(this, MainActivity.class));
            finish();
            return;
        }

        setContentView(R.layout.activity_admin_dashboard);
        tvGreeting = findViewById(R.id.tvGreeting);
        tvSaldo = findViewById(R.id.tvSaldoKas);
        tvMasuk = findViewById(R.id.tvTotalPemasukan);
        tvKeluar = findViewById(R.id.tvTotalPengeluaran);
        NotifHelper.bindBell(this);
        notifPermission = registerForActivityResult(new ActivityResultContracts.RequestPermission(),
                granted -> {
                    if (granted) NotifHelper.showNewPopups(this, session.getUserId());
                });

        open(R.id.btnProfile, ProfilActivity.class);
        open(R.id.btnDataWarga, DataWarga.class);
        open(R.id.btnIuranBulanan, ActivityIuranBulanan.class);
        open(R.id.btnCatatPembayaran, ActivityCatatPembayaran.class);
        open(R.id.btnStatusPembayaran, StatusPembayaran.class);
        open(R.id.btnRiwayatTransaksi, Riwayat.class);
        open(R.id.btnLaporanKeuangan, LaporanKeuangan.class);
        open(R.id.btnPengumuman, PengumumanActivity.class);
        open(R.id.btnPengingatTagihan, PengingatTagihan.class);
        open(R.id.btnPengajuanWarga, PengajuanActivity.class);

        findViewById(R.id.btnPemasukanKas).setOnClickListener(v -> {
            Intent i = new Intent(this, ActivityKasForm.class);
            i.putExtra(ActivityKasForm.EXTRA_TIPE, Models.TIPE_MASUK);
            startActivity(i);
        });
        findViewById(R.id.btnPengeluaranKas).setOnClickListener(v -> {
            Intent i = new Intent(this, ActivityKasForm.class);
            i.putExtra(ActivityKasForm.EXTRA_TIPE, Models.TIPE_KELUAR);
            startActivity(i);
        });

        findViewById(R.id.btnKeluarAdmin).setOnClickListener(v ->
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

    private void open(int viewId, Class<?> target) {
        findViewById(viewId).setOnClickListener(v -> startActivity(new Intent(this, target)));
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (tvSaldo == null) return;
        DbHelper db = DbHelper.get(this);
        Models.User me = new SessionManager(this).currentUser(this);
        if (me != null) tvGreeting.setText("Halo, " + me.nama);
        long masuk = db.totalMasuk(), keluar = db.totalKeluar();
        tvSaldo.setText(Utils.rupiah(db.saldo()));
        tvMasuk.setText(Utils.rupiah(masuk));
        tvKeluar.setText(Utils.rupiah(keluar));
        int pending = db.countPendingPengajuan();
        ((TextView) findViewById(R.id.btnPengajuanWarga)).setText(pending > 0 ? "Pengajuan Warga (" + pending + ")" : "Pengajuan Warga");

        if (me != null) {
            NotifHelper.updateBadge(this, me.id);
            if (NotifHelper.canPost(this)) {
                NotifHelper.showNewPopups(this, me.id);
            } else if (!askedPermission) {
                askedPermission = true;
                notifPermission.launch(NotifHelper.permissionName());
            }
        }
    }
}

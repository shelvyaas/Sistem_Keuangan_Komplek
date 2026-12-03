package com.example.apkcompfin;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

/** Daftar notifikasi (pengumuman, tagihan, pengingat, pengajuan) untuk admin & warga. */
public class NotifikasiActivity extends AppCompatActivity {

    private Adapters.InfoAdapter adapter;
    private TextView tvKosong;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_daftar_umum);

        Ui.onBack(this, R.id.btnBackDaftar);
        ((TextView) findViewById(R.id.tvJudulHalaman)).setText("Notifikasi");
        tvKosong = findViewById(R.id.tvKosong);
        tvKosong.setText("Belum ada notifikasi.");

        RecyclerView rv = findViewById(R.id.rvDaftar);
        rv.setLayoutManager(new LinearLayoutManager(this));
        adapter = new Adapters.InfoAdapter(null);
        rv.setAdapter(adapter);
    }

    @Override
    protected void onResume() {
        super.onResume();
        Models.User me = new SessionManager(this).currentUser(this);
        if (me == null) return;
        DbHelper db = DbHelper.get(this);
        List<Adapters.Info> rows = new ArrayList<>();
        for (Models.Notif n : db.listNotif(me.id)) {
            Adapters.Info i = new Adapters.Info();
            i.id = n.id;
            i.judul = (n.dibaca ? "" : "\u25CF ") + n.judul;
            i.tanggal = Utils.formatDateTime(n.ts);
            i.isi = n.isi;
            rows.add(i);
        }
        adapter.submit(rows);
        tvKosong.setVisibility(rows.isEmpty() ? View.VISIBLE : View.GONE);
        db.markAllRead(me.id);
    }
}

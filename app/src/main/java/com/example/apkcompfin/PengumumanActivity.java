package com.example.apkcompfin;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

/** Informasi / pengumuman kegiatan komplek. Admin bisa kelola, warga hanya membaca. */
public class PengumumanActivity extends AppCompatActivity {

    private boolean isAdmin;
    private Adapters.InfoAdapter adapter;
    private TextView tvKosong;
    private List<Models.Pengumuman> data = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_daftar_umum);

        Models.User me = new SessionManager(this).currentUser(this);
        isAdmin = me != null && me.isAdmin();

        Ui.onBack(this, R.id.btnBackDaftar);
        ((TextView) findViewById(R.id.tvJudulHalaman)).setText(isAdmin ? "Kelola Pengumuman" : "Pengumuman Komplek");
        tvKosong = findViewById(R.id.tvKosong);
        tvKosong.setText("Belum ada pengumuman.");

        RecyclerView rv = findViewById(R.id.rvDaftar);
        rv.setLayoutManager(new LinearLayoutManager(this));
        adapter = new Adapters.InfoAdapter(i -> {
            if (isAdmin) showMenu(i.id);
        });
        rv.setAdapter(adapter);

        View fab = findViewById(R.id.fabTambah);
        if (isAdmin) {
            fab.setVisibility(View.VISIBLE);
            fab.setOnClickListener(v -> showForm(null));
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        refresh();
    }

    private void refresh() {
        data = DbHelper.get(this).listPengumuman();
        List<Adapters.Info> rows = new ArrayList<>();
        for (Models.Pengumuman p : data) {
            Adapters.Info i = new Adapters.Info();
            i.id = p.id;
            i.judul = p.judul;
            i.tanggal = p.tanggal;
            i.isi = p.isi;
            rows.add(i);
        }
        adapter.submit(rows);
        tvKosong.setVisibility(rows.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private Models.Pengumuman find(long id) {
        for (Models.Pengumuman p : data) if (p.id == id) return p;
        return null;
    }

    private void showMenu(long id) {
        final Models.Pengumuman p = find(id);
        if (p == null) return;
        new AlertDialog.Builder(this)
                .setTitle(p.judul)
                .setItems(new String[]{"Ubah", "Hapus"}, (d, which) -> {
                    if (which == 0) {
                        showForm(p);
                    } else {
                        Ui.confirm(this, "Hapus Pengumuman", "Hapus \"" + p.judul + "\"?", "Hapus", () -> {
                            DbHelper.get(this).deletePengumuman(p.id);
                            refresh();
                        });
                    }
                })
                .show();
    }

    private void showForm(final Models.Pengumuman edit) {
        View form = LayoutInflater.from(this).inflate(R.layout.dialog_pengumuman_form, null);
        final EditText etJudul = form.findViewById(R.id.etInfoJudul);
        final EditText etIsi = form.findViewById(R.id.etInfoIsi);
        if (edit != null) {
            etJudul.setText(edit.judul);
            etIsi.setText(edit.isi);
        }
        final AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(edit == null ? "Pengumuman Baru" : "Ubah Pengumuman")
                .setView(form)
                .setPositiveButton(edit == null ? "Publikasikan" : "Simpan", null)
                .setNegativeButton("Batal", null)
                .create();
        dialog.show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String judul = etJudul.getText().toString().trim();
            String isi = etIsi.getText().toString().trim();
            if (judul.isEmpty()) { etJudul.setError("Judul wajib diisi"); return; }
            if (isi.isEmpty()) { etIsi.setError("Isi wajib diisi"); return; }
            DbHelper db = DbHelper.get(this);
            if (edit == null) {
                db.insertPengumuman(judul, isi);
                db.insertNotifSemuaWarga("Pengumuman: " + judul, isi);
                Utils.toast(this, "Pengumuman dipublikasikan ke semua warga");
            } else {
                db.updatePengumuman(edit.id, judul, isi);
                Utils.toast(this, "Pengumuman diperbarui");
            }
            dialog.dismiss();
            refresh();
        });
    }
}

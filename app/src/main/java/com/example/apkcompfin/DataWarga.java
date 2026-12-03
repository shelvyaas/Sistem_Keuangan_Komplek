package com.example.apkcompfin;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Patterns;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

/** Pengelolaan data warga (tambah, ubah, hapus, reset password, lihat riwayat). */
public class DataWarga extends AppCompatActivity {

    private Adapters.WargaAdapter adapter;
    private EditText etCari;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_data_warga);

        Ui.onBack(this, R.id.btnBackWarga);
        etCari = findViewById(R.id.etCariWarga);

        RecyclerView rv = findViewById(R.id.rvDataWarga);
        rv.setLayoutManager(new LinearLayoutManager(this));
        adapter = new Adapters.WargaAdapter(this::showMenu);
        rv.setAdapter(adapter);

        etCari.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) { refresh(); }
            @Override public void afterTextChanged(Editable s) {}
        });

        findViewById(R.id.fabTambahWarga).setOnClickListener(v ->
                new AlertDialog.Builder(this)
                        .setItems(new String[]{"Tambah Warga", "Aktifkan Warga Nonaktif"}, (d, which) -> {
                            if (which == 0) showForm(null);
                            else showNonaktif();
                        })
                        .show());
    }

    @Override
    protected void onResume() {
        super.onResume();
        refresh();
    }

    private void refresh() {
        adapter.submit(DbHelper.get(this).listWarga(etCari.getText().toString()));
    }

    private void showMenu(final Models.User u) {
        String[] items = {"Ubah Data", "Lihat Riwayat Transaksi", "Reset Password (" + DbHelper.DEFAULT_PASSWORD + ")", "Nonaktifkan Warga"};
        new AlertDialog.Builder(this)
                .setTitle(u.nama)
                .setItems(items, (d, which) -> {
                    if (which == 0) {
                        showForm(u);
                    } else if (which == 1) {
                        Intent i = new Intent(this, Riwayat.class);
                        i.putExtra(Riwayat.EXTRA_WARGA_ID, u.id);
                        startActivity(i);
                    } else if (which == 2) {
                        Ui.confirm(this, "Reset Password", "Password " + u.nama + " akan diubah menjadi "
                                + DbHelper.DEFAULT_PASSWORD + ". Lanjutkan?", "Reset", () -> {
                            DbHelper.get(this).updatePassword(u.id, DbHelper.DEFAULT_PASSWORD);
                            DbHelper.get(this).insertNotif(u.id, "Password direset",
                                    "Password akun Anda direset oleh admin. Segera ganti di menu Profil Saya.");
                            Utils.toast(this, "Password direset");
                        });
                    } else {
                        Ui.confirm(this, "Nonaktifkan Warga", u.nama + " akan dinonaktifkan: tidak bisa login dan tidak muncul di "
                                + "daftar warga, tetapi riwayat transaksinya tetap tersimpan di laporan.", "Nonaktifkan", () -> {
                            DbHelper.get(this).nonaktifkanWarga(u.id);
                            Utils.toast(this, "Warga dinonaktifkan");
                            refresh();
                        });
                    }
                })
                .show();
    }
    /** Daftar warga nonaktif; pilih salah satu untuk diaktifkan kembali. */
    private void showNonaktif() {
        final DbHelper db = DbHelper.get(this);
        final java.util.List<Models.User> list = db.listWargaNonaktif();
        if (list.isEmpty()) {
            Ui.info(this, "Warga Nonaktif", "Tidak ada warga yang dinonaktifkan.");
            return;
        }
        String[] labels = new String[list.size()];
        for (int i = 0; i < list.size(); i++) {
            labels[i] = list.get(i).nama + " (No. " + list.get(i).unit() + ")";
        }
        new AlertDialog.Builder(this)
                .setTitle("Pilih warga yang diaktifkan")
                .setItems(labels, (d, which) -> {
                    Models.User u = list.get(which);
                    // rumahnya bisa saja sudah dipakai warga lain selama dia nonaktif
                    if (db.unitExists(u.blok, u.noRumah, u.id)) {
                        Ui.info(this, "Tidak Bisa Diaktifkan",
                                "Blok/No. rumah " + u.unit() + " sudah dipakai warga lain. "
                                        + "Ubah dulu data rumah salah satunya.");
                        return;
                    }
                    db.aktifkanWarga(u.id);
                    Utils.toast(this, u.nama + " diaktifkan kembali");
                    refresh();
                })
                .setNegativeButton("Batal", null)
                .show();
    }

    /** @param edit null = tambah warga baru. */
    private void showForm(final Models.User edit) {
        View form = LayoutInflater.from(this).inflate(R.layout.dialog_warga_form, null);
        final EditText etNama = form.findViewById(R.id.etFormNama);
        final EditText etEmail = form.findViewById(R.id.etFormEmail);
        final EditText etPass = form.findViewById(R.id.etFormPassword);
        final EditText etBlok = form.findViewById(R.id.etFormBlok);
        final EditText etNo = form.findViewById(R.id.etFormNoRumah);
        final EditText etHp = form.findViewById(R.id.etFormHp);
        TextView lblPass = form.findViewById(R.id.tvLabelFormPass);

        if (edit != null) {
            etNama.setText(edit.nama);
            etEmail.setText(edit.email);
            etBlok.setText(edit.blok);
            etNo.setText(edit.noRumah);
            etHp.setText(edit.hp);
            etPass.setVisibility(View.GONE);
            lblPass.setVisibility(View.GONE);
        }

        final AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(edit == null ? "Tambah Warga" : "Ubah Data Warga")
                .setView(form)
                .setPositiveButton("Simpan", null)
                .setNegativeButton("Batal", null)
                .create();
        dialog.show();

        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String nama = etNama.getText().toString().trim();
            String email = etEmail.getText().toString().trim();
            String pass = etPass.getText().toString();
            String blok = etBlok.getText().toString().trim();
            String no = etNo.getText().toString().trim();
            String hp = etHp.getText().toString().trim();

            if (nama.isEmpty()) { etNama.setError("Nama wajib diisi"); return; }
            if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) { etEmail.setError("Email tidak valid"); return; }
            if (blok.isEmpty()) { etBlok.setError("Wajib"); return; }
            if (no.isEmpty()) { etNo.setError("Wajib"); return; }
            if (edit == null && pass.length() < 6) { etPass.setError("Minimal 6 karakter"); return; }

            DbHelper db = DbHelper.get(this);
            if (db.emailExists(email, edit == null ? 0 : edit.id)) {
                etEmail.setError("Email sudah dipakai warga lain");
                return;
            }
            if (db.unitExists(blok, no, edit == null ? 0 : edit.id)) {
                etNo.setError("Blok/No. rumah sudah terdaftar");
                return;
            }
            if (edit == null) {
                long id = db.insertWarga(nama, email, pass, blok, no, hp);
                if (id < 0) { Utils.toast(this, "Gagal menyimpan warga"); return; }
                Utils.toast(this, "Warga ditambahkan");
            } else {
                db.updateWarga(edit.id, nama, email, blok, no, hp);
                Utils.toast(this, "Data warga diperbarui");
            }
            dialog.dismiss();
            refresh();
        });
    }
}

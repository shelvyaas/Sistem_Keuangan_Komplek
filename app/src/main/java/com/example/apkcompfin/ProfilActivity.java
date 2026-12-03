package com.example.apkcompfin;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import java.util.List;

/** Pengelolaan profil: ubah password & no. HP, ajukan perubahan blok/no. rumah (warga). */
public class ProfilActivity extends AppCompatActivity {

    private Models.User me;
    private EditText etHp, etPassLama, etPassBaru, etPassKonf, etBlokBaru, etNoBaru;
    private TextView tvNama, tvEmail, tvRumah, tvStatusPengajuan;
    private TextView btnVerifikasi;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profil);

        me = new SessionManager(this).currentUser(this);
        if (me == null) {
            finish();
            return;
        }

        Ui.onBack(this, R.id.btnBackProfil);
        tvNama = findViewById(R.id.tvProfilNama);
        tvEmail = findViewById(R.id.tvProfilEmail);
        tvRumah = findViewById(R.id.tvProfilRumah);
        tvStatusPengajuan = findViewById(R.id.tvStatusPengajuan);
        etHp = findViewById(R.id.etProfilHp);
        etPassLama = findViewById(R.id.etPassLama);
        etPassBaru = findViewById(R.id.etPassBaru);
        etPassKonf = findViewById(R.id.etPassKonfirmasi);
        etBlokBaru = findViewById(R.id.etBlokBaru);
        etNoBaru = findViewById(R.id.etNoBaru);
        btnVerifikasi = findViewById(R.id.btnVerifikasiPengajuan);

        findViewById(R.id.btnSimpanHp).setOnClickListener(v -> simpanHp());
        findViewById(R.id.btnSimpanPassword).setOnClickListener(v -> simpanPassword());
        findViewById(R.id.btnAjukanRumah).setOnClickListener(v -> ajukanRumah());
        btnVerifikasi.setOnClickListener(v -> startActivity(new Intent(this, PengajuanActivity.class)));

        if (me.isAdmin()) {
            findViewById(R.id.cardPengajuanRumah).setVisibility(View.GONE);
            tvRumah.setVisibility(View.GONE);
            btnVerifikasi.setVisibility(View.VISIBLE);
        }
        etHp.setText(me.hp);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (me == null) return;
        DbHelper db = DbHelper.get(this);
        me = db.getUser(me.id);
        if (me == null) {
            finish();
            return;
        }
        tvNama.setText(me.nama);
        tvEmail.setText(me.email + (me.isAdmin() ? "  (Admin)" : ""));
        tvRumah.setText("Blok " + (me.blok.isEmpty() ? "-" : me.blok) + " | No. " + (me.noRumah.isEmpty() ? "-" : me.noRumah));

        if (me.isAdmin()) {
            int n = db.countPendingPengajuan();
            btnVerifikasi.setText(n > 0 ? "Verifikasi Pengajuan Warga (" + n + " menunggu)" : "Verifikasi Pengajuan Warga");
        } else {
            List<Models.Pengajuan> list = db.listPengajuan(me.id);
            if (list.isEmpty()) {
                tvStatusPengajuan.setText("");
            } else {
                Models.Pengajuan p = list.get(0);
                tvStatusPengajuan.setText("Pengajuan terakhir: No. " + (p.blokBaru + p.noBaru) + " - " + p.status);
            }
        }
    }

    private void simpanHp() {
        String hp = etHp.getText().toString().trim();
        String digits = hp.replaceAll("[^0-9]", "");
        if (digits.length() < 9 || digits.length() > 15) {
            etHp.setError("No. HP tidak valid");
            etHp.requestFocus();
            return;
        }
        DbHelper.get(this).updateHp(me.id, hp);
        Utils.toast(this, "No. HP diperbarui");
    }

    private void simpanPassword() {
        String lama = etPassLama.getText().toString();
        String baru = etPassBaru.getText().toString();
        String konf = etPassKonf.getText().toString();
        DbHelper db = DbHelper.get(this);
        if (!db.checkPassword(me.id, lama)) {
            etPassLama.setError("Password lama salah");
            etPassLama.requestFocus();
            return;
        }
        if (baru.length() < 6) {
            etPassBaru.setError("Minimal 6 karakter");
            etPassBaru.requestFocus();
            return;
        }
        if (baru.equals(lama)) {
            etPassBaru.setError("Password baru harus berbeda");
            etPassBaru.requestFocus();
            return;
        }
        if (!baru.equals(konf)) {
            etPassKonf.setError("Konfirmasi tidak sama");
            etPassKonf.requestFocus();
            return;
        }
        db.updatePassword(me.id, baru);
        etPassLama.setText("");
        etPassBaru.setText("");
        etPassKonf.setText("");
        Utils.toast(this, "Password berhasil diubah");
    }

    private void ajukanRumah() {
        String blok = etBlokBaru.getText().toString().trim();
        String no = etNoBaru.getText().toString().trim();
        if (blok.isEmpty()) {
            etBlokBaru.setError("Wajib diisi");
            return;
        }
        if (no.isEmpty()) {
            etNoBaru.setError("Wajib diisi");
            return;
        }
        if (blok.equalsIgnoreCase(me.blok) && no.equalsIgnoreCase(me.noRumah)) {
            Utils.toast(this, "Blok/No. rumah sama dengan data saat ini");
            return;
        }
        DbHelper db = DbHelper.get(this);
        if (db.hasPendingPengajuan(me.id)) {
            Ui.info(this, "Masih Diproses", "Anda masih punya pengajuan yang menunggu konfirmasi admin.");
            return;
        }
        if (db.unitExists(blok, no, me.id)) {
            Ui.info(this, "Rumah Sudah Terdaftar", "Blok/No. rumah tersebut sudah terdaftar atas nama warga lain.");
            return;
        }
        db.insertPengajuan(me, blok, no);
        db.insertNotifAdmin("Pengajuan perubahan rumah baru",
                me.nama + " mengajukan perubahan rumah ke No. " + blok.toUpperCase() + no + ". Mohon diverifikasi.");
        etBlokBaru.setText("");
        etNoBaru.setText("");
        Utils.toast(this, "Pengajuan dikirim, menunggu konfirmasi admin");
        onResume();
    }
}

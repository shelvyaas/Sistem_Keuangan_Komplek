package com.example.apkcompfin;

import android.content.Intent;
import android.os.Bundle;
import android.util.Patterns;
import android.widget.EditText;

import androidx.appcompat.app.AppCompatActivity;

import java.util.Locale;

/** Registrasi mandiri akun Warga. Akun Admin/Bendahara tidak bisa dibuat dari sini. */
public class RegisterActivity extends AppCompatActivity {

    public static final String EXTRA_EMAIL = "email";

    private EditText etNama, etEmail, etHp, etBlok, etNo, etPass, etPassKonf;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        etNama = findViewById(R.id.etRegNama);
        etEmail = findViewById(R.id.etRegEmail);
        etHp = findViewById(R.id.etRegHp);
        etBlok = findViewById(R.id.etRegBlok);
        etNo = findViewById(R.id.etRegNo);
        etPass = findViewById(R.id.etRegPass);
        etPassKonf = findViewById(R.id.etRegPassKonf);

        findViewById(R.id.btnDaftar).setOnClickListener(v -> daftar());
        findViewById(R.id.tvKembaliLogin).setOnClickListener(v -> finish());
    }

    private boolean salah(EditText et, String pesan) {
        et.setError(pesan);
        et.requestFocus();
        return false;
    }

    private boolean valid(String nama, String email, String hp, String blok, String no,
                          String pass, String konf) {
        if (nama.length() < 3) return salah(etNama, "Nama minimal 3 huruf");
        if (!nama.matches("^[\\p{L} .'-]+$")) return salah(etNama, "Nama hanya boleh huruf");
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) return salah(etEmail, "Format email tidak valid");
        if (!hp.matches("^(\\+62|62|0)[0-9]{8,13}$")) return salah(etHp, "No. HP tidak valid (contoh 081234567890)");
        if (!blok.matches("^[A-Za-z0-9]{1,5}$")) return salah(etBlok, "Blok 1-5 huruf/angka");
        if (!no.matches("^[0-9]{1,4}[A-Za-z]?$")) return salah(etNo, "No. rumah tidak valid");
        if (pass.length() < 6) return salah(etPass, "Password minimal 6 karakter");
        if (!pass.equals(konf)) return salah(etPassKonf, "Konfirmasi password tidak sama");
        return true;
    }

    private void daftar() {
        String nama = etNama.getText().toString().trim().replaceAll("\\s+", " ");
        String email = etEmail.getText().toString().trim();
        String hp = etHp.getText().toString().replaceAll("[\\s-]", "");
        String blok = etBlok.getText().toString().trim().toUpperCase(Locale.ROOT);
        String no = etNo.getText().toString().trim().toUpperCase(Locale.ROOT);
        String pass = etPass.getText().toString();
        String konf = etPassKonf.getText().toString();

        if (!valid(nama, email, hp, blok, no, pass, konf)) return;

        DbHelper db = DbHelper.get(this);
        if (db.emailExists(email, 0)) {
            salah(etEmail, "Email sudah terdaftar, silakan masuk");
            return;
        }
        if (db.unitExists(blok, no, 0)) {
            salah(etNo, "Blok/No. rumah ini sudah terdaftar");
            Ui.info(this, "Rumah Sudah Terdaftar",
                    "Rumah " + blok + no + " sudah punya akun kepala keluarga. "
                            + "Jika itu rumah Anda, hubungi Admin/Bendahara komplek.");
            return;
        }

        long id = db.insertWarga(nama, email, pass, blok, no, hp);
        if (id < 0) {
            Utils.toast(this, "Pendaftaran gagal, coba lagi");
            return;
        }
        db.insertNotifAdmin("Warga baru mendaftar",
                nama + " (No. " + blok + no + ") baru saja mendaftar akun warga.");
        db.insertNotif(id, "Selamat datang, " + nama,
                "Pendaftaran berhasil. Anda bisa memantau iuran, pengumuman, dan kas komplek dari aplikasi ini.");

        Utils.toast(this, "Pendaftaran berhasil, silakan masuk");
        Intent result = new Intent();
        result.putExtra(EXTRA_EMAIL, email);
        setResult(RESULT_OK, result);
        finish();
    }
}

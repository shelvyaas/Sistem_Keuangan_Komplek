package com.example.apkcompfin;

import android.content.Intent;
import android.os.Bundle;
import android.widget.EditText;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

/** Layar login admin & warga. */
public class MainActivity extends AppCompatActivity {

    private EditText etEmail, etPassword;

    /** Arahkan user ke dashboard sesuai role-nya. */
    public static void goHome(android.app.Activity from, Models.User u) {
        Class<?> target = u.isAdmin() ? AdminDashboard.class : WargaDashboard.class;
        Intent i = new Intent(from, target);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        from.startActivity(i);
        from.finish();
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Sudah login sebelumnya -> langsung ke dashboard
        SessionManager session = new SessionManager(this);
        Models.User current = session.currentUser(this);
        if (current != null) {
            goHome(this, current);
            return;
        }

        setContentView(R.layout.activity_login);
        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);

        findViewById(R.id.btnLogin).setOnClickListener(v -> doLogin());
        findViewById(R.id.tvHubungiAdmin).setOnClickListener(v -> hubungiAdmin());
    }

    private void doLogin() {
        String email = etEmail.getText().toString().trim();
        String pass = etPassword.getText().toString();
        if (email.isEmpty()) {
            etEmail.setError("Email wajib diisi");
            etEmail.requestFocus();
            return;
        }
        if (pass.isEmpty()) {
            etPassword.setError("Password wajib diisi");
            etPassword.requestFocus();
            return;
        }
        Models.User u = DbHelper.get(this).login(email, pass);
        if (u == null) {
            Utils.toast(this, "Email atau password salah");
            return;
        }
        new SessionManager(this).login(u.id);
        Utils.toast(this, "Selamat datang, " + u.nama);
        goHome(this, u);
    }

    private void hubungiAdmin() {
        final Models.User admin = DbHelper.get(this).getAdmin();
        String hp = admin == null ? "" : admin.hp;
        AlertDialog.Builder b = new AlertDialog.Builder(this)
                .setTitle("Hubungi Admin")
                .setMessage("Akun warga dibuat oleh Admin (Bendahara) komplek.\n\n"
                        + (hp.isEmpty() ? "Silakan temui pengurus komplek." : "No. HP / WhatsApp Admin:\n" + hp))
                .setNegativeButton("Tutup", null);
        if (!hp.isEmpty()) {
            final String number = hp;
            b.setPositiveButton("Chat WhatsApp", (d, w) ->
                    Utils.openWhatsApp(this, number, "Halo Admin, saya warga komplek dan ingin dibuatkan akun aplikasi keuangan komplek."));
        }
        b.show();
    }
}

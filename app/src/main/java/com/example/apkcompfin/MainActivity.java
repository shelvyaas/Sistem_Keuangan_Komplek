package com.example.apkcompfin;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.widget.EditText;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

/** Layar login admin & warga. */
public class MainActivity extends AppCompatActivity {

    private EditText etEmail;
    private EditText etPassword;

    /** Arahkan user ke dashboard sesuai role-nya. */
    public static void goHome(Activity from, Models.User user) {
        if (from == null || user == null) {
            return;
        }
        Class<?> target = user.isAdmin() ? AdminDashboard.class : WargaDashboard.class;
        Intent intent = new Intent(from, target);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        from.startActivity(intent);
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

        android.view.View btnLogin = findViewById(R.id.btnLogin);
        if (btnLogin != null) {
            btnLogin.setOnClickListener(v -> doLogin());
        }

        TextView tvHubungiAdmin = findViewById(R.id.tvHubungiAdmin);
        if (tvHubungiAdmin != null) {
            tvHubungiAdmin.setOnClickListener(v -> hubungiAdmin());
        }
    }

    private void doLogin() {
        String email = etEmail != null ? etEmail.getText().toString().trim() : "";
        String pass = etPassword != null ? etPassword.getText().toString() : "";

        if (email.isEmpty()) {
            if (etEmail != null) {
                etEmail.setError("Email wajib diisi");
                etEmail.requestFocus();
            }
            return;
        }
        if (pass.isEmpty()) {
            if (etPassword != null) {
                etPassword.setError("Password wajib diisi");
                etPassword.requestFocus();
            }
            return;
        }

        Models.User user = DbHelper.get(this).login(email, pass);
        if (user == null) {
            Utils.toast(this, "Email atau password salah");
            return;
        }

        new SessionManager(this).login(user.id);
        Utils.toast(this, "Selamat datang, " + user.nama);
        goHome(this, user);
    }

    private void hubungiAdmin() {
        Models.User admin = DbHelper.get(this).getAdmin();
        String hp = (admin == null || admin.hp == null) ? "" : admin.hp.trim();

        AlertDialog.Builder builder = new AlertDialog.Builder(this)
                .setTitle("Hubungi Admin")
                .setMessage("Akun warga dibuat oleh Admin (Bendahara) komplek.\n\n"
                        + (hp.isEmpty()
                        ? "Silakan temui pengurus komplek."
                        : "No. HP / WhatsApp Admin:\n" + hp))
                .setNegativeButton("Tutup", null);

        if (!hp.isEmpty()) {
            final String number = hp;
            builder.setPositiveButton("Chat WhatsApp", (dialog, which) ->
                    Utils.openWhatsApp(
                            this,
                            number,
                            "Halo Admin, saya warga komplek dan ingin dibuatkan akun aplikasi keuangan komplek."
                    ));
        }

        builder.show();
    }
}
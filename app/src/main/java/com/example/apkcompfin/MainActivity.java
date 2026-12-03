package com.example.apkcompfin;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.widget.EditText;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

/** Layar login admin & warga. */
public class MainActivity extends AppCompatActivity {

    /** Dikirim oleh notifikasi sistem: setelah masuk dashboard, langsung buka daftar notifikasi. */
    public static final String EXTRA_OPEN_NOTIF = "open_notif";

    private EditText etEmail;
    private EditText etPassword;
    private ActivityResultLauncher<Intent> registerLauncher;

    /** Arahkan user ke dashboard sesuai role-nya. */
    public static void goHome(Activity from, Models.User user) {
        goHome(from, user, false);
    }

    public static void goHome(Activity from, Models.User user, boolean openNotif) {
        if (from == null || user == null) {
            return;
        }
        Class<?> target = user.isAdmin() ? AdminDashboard.class : WargaDashboard.class;
        Intent intent = new Intent(from, target);
        if (openNotif) intent.putExtra(EXTRA_OPEN_NOTIF, true);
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
            goHome(this, current, getIntent().getBooleanExtra(EXTRA_OPEN_NOTIF, false));
            return;
        }

        setContentView(R.layout.activity_login);
        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);

        registerLauncher = registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
            if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                String email = result.getData().getStringExtra(RegisterActivity.EXTRA_EMAIL);
                if (email != null && etEmail != null) {
                    etEmail.setText(email);
                    if (etPassword != null) {
                        etPassword.setText("");
                        etPassword.requestFocus();
                    }
                }
            }
        });
        TextView tvDaftar = findViewById(R.id.tvDaftar);
        if (tvDaftar != null) {
            tvDaftar.setOnClickListener(v -> registerLauncher.launch(new Intent(this, RegisterActivity.class)));
        }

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
                .setMessage("Warga bisa mendaftar sendiri lewat tombol \"Daftar di sini\". Jika ada kendala, hubungi Admin (Bendahara) komplek.\n\n"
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
                            "Halo Admin, saya warga komplek dan butuh bantuan untuk akun aplikasi keuangan komplek."
                    ));
        }

        builder.show();
    }
}
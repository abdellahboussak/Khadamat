/*
 * Projet : KHADAMAT
 * Fichier : LoginActivity.java
 * Description : Ecran de connexion relie a l'API (session, redirection selon le role) et cycle de vie
 * Responsable(s) :
 * - BOUSSAK Abderrahman
 */
package com.example.khadamat;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.example.khadamat.core.AppContainer;
import com.example.khadamat.core.Constants;
import com.example.khadamat.core.ErrorMapper;
import com.example.khadamat.viewmodel.AuthViewModel;

public class LoginActivity extends AppCompatActivity {

    private static final String TAG = "KhadamatCycleVie";

    private EditText etEmail;
    private EditText etPassword;
    private Button btnLogin;
    private Button btnCreateAccount;
    private ProgressBar progress;
    private AuthViewModel viewModel;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Log.d(TAG, "LoginActivity : onCreate()");

        // Session deja ouverte : on saute l'ecran de connexion.
        String savedRole = AppContainer.get().session.getRole();
        if (AppContainer.get().session.isLoggedIn()
                && ("CLIENT".equals(savedRole) || "PROFESSIONAL".equals(savedRole))) {
            routeByRole(savedRole, AppContainer.get().session.getFirstName());
            return;
        }
        if (AppContainer.get().session.isLoggedIn()) {
            AppContainer.get().session.clear(); // session incomplete ou inattendue : on repart de zero
        }

        setContentView(R.layout.activity_login);
        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        btnLogin = findViewById(R.id.btnLogin);
        btnCreateAccount = findViewById(R.id.btnCreateAccount);
        progress = findViewById(R.id.progress);
        viewModel = new ViewModelProvider(this).get(AuthViewModel.class);

        viewModel.loading.observe(this, loading -> {
            boolean busy = Boolean.TRUE.equals(loading);
            progress.setVisibility(busy ? View.VISIBLE : View.GONE);
            btnLogin.setEnabled(!busy);
        });
        viewModel.loggedInUser.observe(this, user -> {
            if (user != null) {
                viewModel.clearLoggedInUser();
                routeByRole(user.role, user.firstName);
            }
        });
        viewModel.error.observe(this, code -> {
            if (code != null) {
                viewModel.clearError();
                Toast.makeText(this, ErrorMapper.messageRes(code), Toast.LENGTH_LONG).show();
            }
        });

        btnLogin.setOnClickListener(v -> {
            String email = etEmail.getText().toString().trim();
            String password = etPassword.getText().toString();
            if (email.isEmpty()) {
                Toast.makeText(this, R.string.msg_login_empty, Toast.LENGTH_SHORT).show();
            } else if (password.isEmpty()) {
                Toast.makeText(this, R.string.msg_password_empty, Toast.LENGTH_SHORT).show();
            } else {
                viewModel.login(email, password);
            }
        });

        btnCreateAccount.setOnClickListener(v ->
                startActivity(new Intent(LoginActivity.this, RegisterActivity.class)));
    }

    private void routeByRole(String role, String firstName) {
        Intent intent;
        if ("PROFESSIONAL".equals(role)) {
            intent = new Intent(this, ProviderHomeActivity.class);
        } else if ("CLIENT".equals(role)) {
            intent = new Intent(this, ServiceSearchActivity.class);
        } else {
            // Les administrateurs utilisent le tableau de bord web, pas l'application mobile.
            AppContainer.get().auth.logout();
            Toast.makeText(this, R.string.msg_admin_web_only, Toast.LENGTH_LONG).show();
            return;
        }
        intent.putExtra(Constants.EXTRA_USERNAME, firstName);
        startActivity(intent);
        finish();
    }

    // ----- Cycle de vie (visible dans Logcat, filtre : KhadamatCycleVie) -----
    @Override
    protected void onStart() {
        super.onStart();
        Log.d(TAG, "LoginActivity : onStart()");
    }

    @Override
    protected void onResume() {
        super.onResume();
        Log.d(TAG, "LoginActivity : onResume()");
    }

    @Override
    protected void onPause() {
        super.onPause();
        Log.d(TAG, "LoginActivity : onPause()");
    }

    @Override
    protected void onStop() {
        super.onStop();
        Log.d(TAG, "LoginActivity : onStop()");
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        Log.d(TAG, "LoginActivity : onDestroy()");
    }
}

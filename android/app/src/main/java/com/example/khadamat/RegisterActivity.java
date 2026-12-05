/*
 * Projet : KHADAMAT
 * Fichier : RegisterActivity.java
 * Description : Ecran de creation de compte (Client ou Professionnel) relie a l'API
 * Responsable(s) :
 * - BOUSSAK Abdellah
 */
package com.example.khadamat;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.RadioGroup;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.example.khadamat.core.ErrorMapper;
import com.example.khadamat.data.remote.dto.RegisterRequest;
import com.example.khadamat.viewmodel.AuthViewModel;

public class RegisterActivity extends AppCompatActivity {

    private RadioGroup rgAccountType;
    private EditText etNom, etPrenom, etRegEmail, etNumTel, etRegPassword, etRegPasswordConfirm;
    private EditText etCity, etBusinessName;
    private LinearLayout layoutPrestataire;
    private ProgressBar progress;
    private Button btnRegister;
    private AuthViewModel viewModel;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        rgAccountType = findViewById(R.id.rgAccountType);
        etNom = findViewById(R.id.etNom);
        etPrenom = findViewById(R.id.etPrenom);
        etRegEmail = findViewById(R.id.etRegEmail);
        etNumTel = findViewById(R.id.etNumTel);
        etRegPassword = findViewById(R.id.etRegPassword);
        etRegPasswordConfirm = findViewById(R.id.etRegPasswordConfirm);
        etCity = findViewById(R.id.etCity);
        etBusinessName = findViewById(R.id.etBusinessName);
        layoutPrestataire = findViewById(R.id.layoutPrestataire);
        progress = findViewById(R.id.progress);
        btnRegister = findViewById(R.id.btnRegister);
        viewModel = new ViewModelProvider(this).get(AuthViewModel.class);

        // Afficher / cacher les champs du professionnel (View.VISIBLE / View.GONE)
        rgAccountType.setOnCheckedChangeListener((group, checkedId) ->
                layoutPrestataire.setVisibility(checkedId == R.id.rbRegPrestataire ? View.VISIBLE : View.GONE));
        layoutPrestataire.setVisibility(
                rgAccountType.getCheckedRadioButtonId() == R.id.rbRegPrestataire ? View.VISIBLE : View.GONE);

        viewModel.loading.observe(this, loading -> {
            boolean busy = Boolean.TRUE.equals(loading);
            progress.setVisibility(busy ? View.VISIBLE : View.GONE);
            btnRegister.setEnabled(!busy);
        });
        viewModel.registered.observe(this, done -> {
            if (Boolean.TRUE.equals(done)) {
                viewModel.clearRegistered();
                Toast.makeText(this, R.string.msg_register_success, Toast.LENGTH_LONG).show();
                finish(); // retour a la connexion
            }
        });
        viewModel.error.observe(this, code -> {
            if (code != null) {
                viewModel.clearError();
                Toast.makeText(this, ErrorMapper.messageRes(code), Toast.LENGTH_LONG).show();
            }
        });

        btnRegister.setOnClickListener(v -> inscrire());
    }

    private void inscrire() {
        String nom = etNom.getText().toString().trim();
        String prenom = etPrenom.getText().toString().trim();
        String email = etRegEmail.getText().toString().trim();
        String tel = etNumTel.getText().toString().trim();
        String password = etRegPassword.getText().toString();
        String confirm = etRegPasswordConfirm.getText().toString();
        boolean professional = rgAccountType.getCheckedRadioButtonId() == R.id.rbRegPrestataire;

        if (nom.isEmpty() || prenom.isEmpty() || email.isEmpty() || tel.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, R.string.msg_fields_empty, Toast.LENGTH_SHORT).show();
            return;
        }
        if (!email.contains("@")) {
            Toast.makeText(this, R.string.msg_email_invalid, Toast.LENGTH_SHORT).show();
            return;
        }
        if (!password.equals(confirm)) {
            Toast.makeText(this, R.string.msg_password_mismatch, Toast.LENGTH_SHORT).show();
            return;
        }
        String city = etCity.getText().toString().trim();
        if (professional && city.isEmpty()) {
            Toast.makeText(this, R.string.err_city_required, Toast.LENGTH_SHORT).show();
            return;
        }
        // Les autres regles (mot de passe, telephone marocain, doublons) sont verifiees par le serveur.
        String business = etBusinessName.getText().toString().trim();
        viewModel.register(new RegisterRequest(professional ? "PROFESSIONAL" : "CLIENT", prenom, nom, email, tel,
                password, professional && !business.isEmpty() ? business : null, professional ? city : null));
    }
}

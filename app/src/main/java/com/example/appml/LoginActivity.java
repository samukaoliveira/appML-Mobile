package com.example.appml;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.appml.models.LoginResponse;
import com.example.appml.models.UsuarioLoginRequest;
import com.example.appml.services.ApiService;
import com.example.appml.services.SessionStore;
import com.example.appml.worker.WorkScheduler;
import com.example.appml.services.RetrofitInstance;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class LoginActivity extends BaseActivity {

    private EditText emailEditText, passwordEditText;
    private TextView flashMessage;
    private CheckBox rememberMeCheckBox;
    private Button loginButton;

    private ApiService apiService;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        emailEditText = findViewById(R.id.emailEditText);
        passwordEditText = findViewById(R.id.passwordEditText);
        rememberMeCheckBox = findViewById(R.id.rememberMeCheckBox);
        loginButton = findViewById(R.id.loginButton);
        flashMessage = findViewById(R.id.flashMessage);

        apiService = RetrofitInstance.getRetrofitInstance(this).create(ApiService.class);

        Button recover = new Button(this);
        recover.setText("Esqueci minha senha");
        android.view.ViewGroup root = (android.view.ViewGroup) findViewById(android.R.id.content);
        android.view.ViewGroup layout = (android.view.ViewGroup) root.getChildAt(0);
        if (layout instanceof androidx.constraintlayout.widget.ConstraintLayout) {
            recover.setId(View.generateViewId());
            androidx.constraintlayout.widget.ConstraintLayout.LayoutParams lp =
                    new androidx.constraintlayout.widget.ConstraintLayout.LayoutParams(-2, -2);
            lp.startToStart = androidx.constraintlayout.widget.ConstraintLayout.LayoutParams.PARENT_ID;
            lp.endToEnd = androidx.constraintlayout.widget.ConstraintLayout.LayoutParams.PARENT_ID;
            lp.topToBottom = R.id.loginButton;
            layout.addView(recover, lp);
        }
        recover.setOnClickListener(v -> recoverPassword());
        loginButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {

                String email = emailEditText.getText().toString().trim();
                String password = passwordEditText.getText().toString();
                boolean rememberMe = rememberMeCheckBox.isChecked();

                if (email.isEmpty() || password.isEmpty()) {
                    Toast.makeText(LoginActivity.this, "Por favor, preencha todos os campos", Toast.LENGTH_SHORT).show();
                    flashMessage.setText("Por favor, preencha todos os campos!");
                    return;
                }

                UsuarioLoginRequest request = new UsuarioLoginRequest(email, password);

                loginButton.setEnabled(false);
                apiService.login(request).enqueue(new Callback<LoginResponse>() {
                    @Override
                    public void onResponse(Call<LoginResponse> call, Response<LoginResponse> response) {
                        loginButton.setEnabled(true);
                        if (response.isSuccessful() && response.body() != null) {
                            String token = response.body().getToken();

                            if (!SessionStore.save(LoginActivity.this, token)) {
                                flashMessage.setText("Não foi possível proteger a sessão neste dispositivo.");
                                loginButton.setEnabled(true);
                                return;
                            }
                            WorkScheduler.schedule(LoginActivity.this);

                            Intent intent = new Intent(LoginActivity.this, MainActivity.class);
                            startActivity(intent);
                            finish();

                        } else {
                            Toast.makeText(LoginActivity.this, "Erro: " + response.message(), Toast.LENGTH_SHORT).show();
                            flashMessage.setText(response.code() == 401 ? "Email ou senha inválidos." : "Falha ao entrar. Tente novamente.");
                        }
                    }

                    public String traduzErroLogin(String erro){
                        if (erro.contains("unauthorized")) {
                            return "Email e/ou senha inválidos!";
                        }
                        return erro;
                    }

                    @Override
                    public void onFailure(Call<LoginResponse> call, Throwable t) {
                        loginButton.setEnabled(true);
                        Toast.makeText(LoginActivity.this, "Erro de conexão",
                                Toast.LENGTH_SHORT).show();
                        flashMessage.setText("Erro de conexão. Tente novamente.");
                    }
                });
            }
        });
    }
    private void recoverPassword() {
        EditText email = new EditText(this);
        email.setHint("Email"); email.setInputType(android.text.InputType.TYPE_CLASS_TEXT |
                android.text.InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        new androidx.appcompat.app.AlertDialog.Builder(this).setTitle("Recuperar senha").setView(email)
                .setNegativeButton("Cancelar", null).setPositiveButton("Solicitar", (d,w) -> {
                    String value = email.getText().toString().trim();
                    if (value.isEmpty()) return;
                    com.google.gson.JsonObject body = new com.google.gson.JsonObject();
                    body.addProperty("email", value);
                    apiService.create("password/recuperar", body).enqueue(new retrofit2.Callback<com.google.gson.JsonElement>() {
                        public void onResponse(retrofit2.Call<com.google.gson.JsonElement> c, retrofit2.Response<com.google.gson.JsonElement> r) {
                            flashMessage.setText(r.isSuccessful() || r.code() == 422
                                ? "Se o email estiver cadastrado, receberá instruções." : "Falha ao solicitar recuperação.");
                        }
                        public void onFailure(retrofit2.Call<com.google.gson.JsonElement> c, Throwable t) {
                            flashMessage.setText("Falha de conexão. Tente novamente.");
                        }
                    });
                }).show();
    }

}

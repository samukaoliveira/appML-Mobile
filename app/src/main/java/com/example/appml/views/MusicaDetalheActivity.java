package com.example.appml.views;

import android.annotation.SuppressLint;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.view.View;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.appml.BaseActivity;
import com.example.appml.R;
import com.example.appml.models.escala.EscalaDetalhada;
import com.example.appml.models.musica.Musica;
import com.example.appml.models.musica.MusicaDetalhada;
import com.example.appml.models.musica.Versao;
import com.example.appml.services.ApiService;
import com.example.appml.services.HomeService;
import com.example.appml.services.RetrofitInstance;
import com.google.gson.Gson;

import java.util.ArrayList;
import java.util.List;

import okhttp3.logging.HttpLoggingInterceptor;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class MusicaDetalheActivity extends BaseActivity {

    private TextView tvNome, tvInterprete, tvTomOriginal, tvUltimoTomTocado;
    private TextView tvBpmOriginal;
    private TextView tvUltimoBpmTocado;
    private TextView tvObservacoes;

    private RecyclerView rvVersoes;
    private TextView tvVersoesVazio;

    private VersaoAdapter versaoAdapter;
    private List<Versao> versions = new ArrayList<>();
    private String source;
    private final com.example.appml.services.MusicService.PlayerCallback playback = new com.example.appml.services.MusicService.PlayerCallback() {
        public void onMusicChanged(String name, int index) {}
        public void onPlayStateChanged(boolean playing) {}
        public void onError() { Toast.makeText(MusicaDetalheActivity.this, "Falha ao reproduzir áudio.", Toast.LENGTH_SHORT).show(); }
    };
    @Override protected void atualizarFooterGlobal() {
        super.atualizarFooterGlobal();
        if (musicService != null) musicService.addCallback(playback);
    }
    @Override protected void onStop() {
        if (musicService != null) musicService.removeCallback(playback);
        super.onStop();
    }

    ImageButton btnHome;

    @SuppressLint({"MissingInflatedId", "WrongViewCast"})
    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_musica_detalhe);

        btnHome = findViewById(R.id.btnHome);
        HomeService.VoltaPraHome(btnHome, this);

        // Referências dos TextViews no layout (confirme os IDs no seu XML)
        tvNome = findViewById(R.id.tvNome);
        tvInterprete = findViewById(R.id.tvInterprete);
        tvTomOriginal = findViewById(R.id.tvTomOriginal);
        tvUltimoTomTocado = findViewById(R.id.tvUltimoTomTocado);
        tvBpmOriginal = findViewById(R.id.tvBpmOriginal);
        tvUltimoBpmTocado = findViewById(R.id.tvUltimoBpmTocado);
        tvObservacoes = findViewById(R.id.tvObservacoes);

        // RecyclerView e TextView para mensagem de vazio
        rvVersoes = findViewById(R.id.rvVersoes);
        tvVersoesVazio = findViewById(R.id.tvVersoesVazio);

        // Configura RecyclerView
        versaoAdapter = new VersaoAdapter(row -> {
            if (musicService != null && row >= 0)
                com.example.appml.services.Playlist.playVersions(musicService, versions, row, source);
        });
        rvVersoes.setLayoutManager(new LinearLayoutManager(this));
        rvVersoes.setAdapter(versaoAdapter);


        int musicaId = getIntent().getIntExtra("musica_id", -1);
        if (musicaId == -1) {
            Toast.makeText(this, "Música inválida", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        source = "musica:" + musicaId;
        carregarDetalheMusica(musicaId);
    }

    private void carregarDetalheMusica(int id) {
        ApiService apiService = RetrofitInstance.getRetrofitInstance(this).create(ApiService.class);
        Call<MusicaDetalhada> call = apiService.getDetalheMusica(id);

        call.enqueue(new Callback<MusicaDetalhada>() {
            @Override
            public void onResponse(Call<MusicaDetalhada> call, Response<MusicaDetalhada> response) {
                if (response.isSuccessful() && response.body() != null) {
                    MusicaDetalhada musica = response.body();

                    tvNome.setText(musica.getNome());
                    tvInterprete.setText("Intérprete: " + displayValor(musica.getInterprete()));
                    tvTomOriginal.setText("Tom Original: " + displayValor(musica.getTomOriginal()));

                    tvUltimoTomTocado.setText("Último Tom Tocado: " + displayValor(musica.getUltimoTomTocado()));
                    tvBpmOriginal.setText("BPM Original: " + displayValor(musica.getBpmOriginal()));
                    tvUltimoBpmTocado.setText("Último BPM Tocado: " + displayValor(musica.getUltimoBpmTocado()));

                    tvObservacoes.setText("Observações: " + displayValor(musica.getObservacoes()));
                    // Atualiza lista de músicas no adapter
                    List<Versao> versoes = musica.getVersoes();
                    versions = versoes == null ? new ArrayList<>() : versoes;

                    if (versoes == null || versoes.isEmpty()) {
                        tvVersoesVazio.setVisibility(View.VISIBLE);
                        rvVersoes.setVisibility(View.GONE);
                    } else {
                        tvVersoesVazio.setVisibility(View.GONE);
                        rvVersoes.setVisibility(View.VISIBLE);

                        versaoAdapter.setVersoes(versoes);
                    }




                } else {
                    showLoadError(id);
                }
            }

            @Override
            public void onFailure(Call<MusicaDetalhada> call, Throwable t) {
                showLoadError(id);
            }
        });
    }

    private void showLoadError(int id) {
        if (isFinishing()) return;
        new androidx.appcompat.app.AlertDialog.Builder(this).setMessage("Não foi possível carregar a música.")
                .setNegativeButton("Voltar", (d,w) -> finish())
                .setPositiveButton("Tentar novamente", (d,w) -> carregarDetalheMusica(id)).show();
    }

    private String displayValor(String valor) {
        if (valor == null || valor.equals("-") || valor.trim().isEmpty()) {
            return "---";
        }
        return valor;
    }
}

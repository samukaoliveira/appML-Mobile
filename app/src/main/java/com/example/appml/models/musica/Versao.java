package com.example.appml.models.musica;
import com.google.gson.annotations.SerializedName;

public class Versao {
    private int id;
    private String nome;
    @SerializedName("link_youtube") private String linkYoutube;
    @SerializedName(value="audio_url", alternate={"arquivo_audio"}) private String arquivoAudio;
    public int getId() { return id; }
    public String getNome() { return nome; }
    public String getLinkYoutube() { return linkYoutube; }
    public String getArquivoAudio() { return arquivoAudio; }
}

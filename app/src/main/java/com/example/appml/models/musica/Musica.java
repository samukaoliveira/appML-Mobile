package com.example.appml.models.musica;
import com.google.gson.annotations.SerializedName;

public class Musica {
    private int id;
    @SerializedName(value="nome", alternate={"titulo"}) private String nome;
    private String interprete;
    private Versao versao;
    private String tom;
    public int getId() { return id; }
    public String getNome() { return nome; }
    public String getInterprete() { return interprete; }
    public String getTom() { return tom; }
    public Versao getVersao() { return versao; }
    public String getLinkYoutube() { return versao == null ? "" : versao.getLinkYoutube(); }
    public String getArquivoAudio() { return versao == null ? "" : versao.getArquivoAudio(); }
    public String getNomeVersao() { return versao == null ? "" : versao.getNome(); }
    public String getPath() { return getArquivoAudio(); }
}

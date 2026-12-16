package com.example.appml.models.musica;

import com.google.gson.annotations.SerializedName;
import java.util.List;

public class MusicaDetalhada {
    private int id;
    @SerializedName(value="nome", alternate={"titulo"}) private String nome;
    private String interprete;
    @SerializedName(value="tom_original", alternate={"tomOriginal"}) private String tomOriginal;
    @SerializedName(value="ultimo_tom_tocado", alternate={"ultimoTomTocado"}) private String ultimoTomTocado;
    @SerializedName(value="bmp_original", alternate={"bpm_original","bpmOriginal"}) private String bpmOriginal;
    @SerializedName(value="ultimo_bpm_tocado", alternate={"ultimoBpmTocado"}) private String ultimoBpmTocado;
    @SerializedName(value="obs", alternate={"observacoes"}) private String observacoes;
    private List<Versao> versoes;
    public int getId() { return id; }
    public String getNome() { return nome; }
    public String getInterprete() { return interprete; }
    public String getTomOriginal() { return tomOriginal; }
    public String getUltimoTomTocado() { return ultimoTomTocado; }
    public String getBpmOriginal() { return bpmOriginal; }
    public String getUltimoBpmTocado() { return ultimoBpmTocado; }
    public String getObservacoes() { return observacoes; }
    public List<Versao> getVersoes() { return versoes; }
}

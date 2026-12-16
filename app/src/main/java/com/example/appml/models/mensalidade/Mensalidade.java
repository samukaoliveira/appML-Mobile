package com.example.appml.models.mensalidade;

import com.example.appml.core.AppRules;
import com.google.gson.annotations.SerializedName;
import java.math.BigDecimal;

public class Mensalidade {
    private int id, mes, ano;
    @SerializedName("membro_id") private int membroId;
    @SerializedName("ministerio_nome") private String ministerio;
    private String status;
    private BigDecimal valor;
    @SerializedName(value="pix_payload", alternate={"chave_pix"}) private String pix;
    public int getId() { return id; }
    public int getMes() { return mes; }
    public int getAno() { return ano; }
    public String getMinisterio() { return ministerio; }
    public String getStatus() { return status; }
    public BigDecimal getValor() { return valor; }
    public String getPix() { return pix; }
    public boolean canCopyPix() { return AppRules.isPending(status) && pix != null && com.example.appml.core.PixPayload.valid(pix, valor, id); }
}

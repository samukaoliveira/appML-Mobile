package com.example.appml;

import com.example.appml.models.musica.MusicaDetalhada;
import com.example.appml.models.mensalidade.Mensalidade;
import com.example.appml.management.ManagementData;
import com.google.gson.Gson;
import com.google.gson.JsonObject;
import org.junit.Test;
import static org.junit.Assert.*;

public class ContractTest {
    private final Gson gson=new Gson();
    @Test public void mapsLegacyFieldsAndOptionalAudio() {
        MusicaDetalhada m=gson.fromJson("{\"nome\":\"Canção\",\"tom_original\":\"C\",\"bmp_original\":120,\"obs\":\"Teste\",\"versoes\":[{\"id\":2,\"nome\":\"Ao vivo\",\"audio_url\":\"https://example.org/a.mp3\"}]}",MusicaDetalhada.class);
        assertEquals("C",m.getTomOriginal());
        assertEquals("120",m.getBpmOriginal());
        assertEquals("Teste",m.getObservacoes());
        assertEquals("https://example.org/a.mp3",m.getVersoes().get(0).getArquivoAudio());
    }
    @Test public void neverCopiesUnknownOrPaidCharges() {
        Mensalidade m=gson.fromJson("{\"id\":4,\"status\":\"pago\",\"valor\":15,\"chave_pix\":\"invalid\"}",Mensalidade.class);
        assertFalse(m.canCopyPix());
        m=gson.fromJson("{\"id\":4,\"status\":\"pendente\",\"valor\":15,\"chave_pix\":\"invalid\"}",Mensalidade.class);
        assertFalse(m.canCopyPix());
    }
    @Test public void capabilitiesAreExplicit() {
        JsonObject user=gson.fromJson("{\"role\":\"admin\",\"capabilities\":[\"musicas.read\"]}",JsonObject.class);
        assertTrue(ManagementData.allowed(ManagementData.capabilities(user),"musicas","read"));
        assertFalse(ManagementData.allowed(ManagementData.capabilities(user),"musicas","delete"));
    }
}

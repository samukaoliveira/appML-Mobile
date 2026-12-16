package com.example.appml;

import com.example.appml.core.AppRules;
import com.example.appml.core.PixPayload;
import org.junit.Test;
import java.math.BigDecimal;
import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.TimeZone;
import java.util.Locale;
import static org.junit.Assert.*;

public class AppRulesTest {
    private String tlv(String tag,String value) { return tag+String.format(Locale.ROOT,"%02d",value.length())+value; }
    private String pix(String amount,String tx) {
        String p=tlv("00","01")+tlv("26",tlv("00","br.gov.bcb.pix")+tlv("01","teste@example.com"))
                +tlv("52","0000")+tlv("53","986")+tlv("54",amount)+tlv("58","BR")
                +tlv("59","TESTE")+tlv("60","RIO")+tlv("62",tlv("05",tx))+"6304";
        return p+String.format(Locale.ROOT,"%04X",PixPayload.crc(p));
    }
    @Test public void pixMustMatchChargeAndChecksum() {
        assertEquals(0x29B1,PixPayload.crc("123456789"));
        String p=pix("15.90","ML42");
        assertTrue(PixPayload.valid(p,new BigDecimal("15.90"),42));
        assertFalse(PixPayload.valid(p,new BigDecimal("15.00"),42));
        assertFalse(PixPayload.valid(p,new BigDecimal("15.90"),43));
        assertFalse(PixPayload.valid(p.substring(0,p.length()-1)+"Z",new BigDecimal("15.90"),42));
        assertFalse(PixPayload.valid("invalid",BigDecimal.ONE,42));
        assertTrue(AppRules.isPending(" PENDENTE "));
        assertFalse(AppRules.isPending("desconhecido"));
    }
    @Test public void urlsAndQueue() {
        assertTrue(AppRules.safeWebUrl("https://youtu.be/abc",true));
        assertFalse(AppRules.safeWebUrl("https://youtube.com.evil.test/x",true));
        assertFalse(AppRules.safeWebUrl("javascript:alert(1)",false));
        assertFalse(AppRules.safeWebUrl("https://youtube.com@evil.test/",true));
        assertEquals(1,AppRules.queueIndex(Arrays.asList(0,2,4),2));
        assertEquals(-1,AppRules.queueIndex(Arrays.asList(0,2,4),1));
        assertEquals("R$ 15,90",AppRules.money(new BigDecimal("15.9")));
    }
    @Test public void weekBoundariesAndDates() throws Exception {
        SimpleDateFormat f=new SimpleDateFormat("yyyy-MM-dd",Locale.ROOT);
        f.setTimeZone(TimeZone.getTimeZone("America/Sao_Paulo"));
        long now=f.parse("2026-12-16").getTime();
        assertEquals("Escala recente",AppRules.periodLabel("14/12/2026",now));
        assertEquals("Próxima escala",AppRules.periodLabel("Escala - 2026-12-16",now));
        assertEquals("Próxima escala",AppRules.periodLabel("20/12/2026",now));
        assertEquals("Escala seguinte",AppRules.periodLabel("21/12/2026",now));
        assertEquals("Escala seguinte",AppRules.periodLabel("03/01/2027",now));
        assertEquals("",AppRules.periodLabel("04/01/2027",now));
        assertTrue(AppRules.validIsoDate("2028-02-29"));
        assertFalse(AppRules.validIsoDate("2027-02-29"));
        assertEquals("",AppRules.periodLabel(null,now));
    }
}

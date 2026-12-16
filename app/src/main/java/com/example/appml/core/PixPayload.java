package com.example.appml.core;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/** Validates the charge-specific BR Code before exposing copy-and-paste. */
public final class PixPayload {
    private PixPayload() {}
    public static boolean valid(String payload, BigDecimal amount, int chargeId) {
        if (payload == null || amount == null || amount.signum() <= 0 || chargeId <= 0 ||
                payload.length() > 512 || !payload.matches("[ -~]+") || !payload.matches(".*6304[0-9A-Fa-f]{4}")) return false;
        try {
            Map<String,String> fields = parse(payload);
            if (!"01".equals(fields.get("00")) || !"986".equals(fields.get("53")) ||
                    !"BR".equals(fields.get("58")) || empty(fields.get("59")) || empty(fields.get("60")) ||
                    !fields.containsKey("54") || new BigDecimal(fields.get("54")).compareTo(amount) != 0) return false;
            boolean pix = false;
            for (int i=26; i<=51; i++) {
                String account=fields.get(String.format(java.util.Locale.ROOT,"%02d",i));
                if (account != null) {
                    Map<String,String> sub=parse(account);
                    if ("br.gov.bcb.pix".equalsIgnoreCase(sub.get("00")) &&
                            (!empty(sub.get("01")) || !empty(sub.get("25")))) pix=true;
                }
            }
            Map<String,String> additional=parse(fields.get("62"));
            if (!("ML"+chargeId).equals(additional.get("05")) || !pix) return false;
            String expected=payload.substring(payload.length()-4);
            return String.format(java.util.Locale.ROOT,"%04X",crc(payload.substring(0,payload.length()-4))).equalsIgnoreCase(expected);
        } catch (RuntimeException e) { return false; }
    }
    private static boolean empty(String s) { return s==null || s.trim().isEmpty(); }
    private static Map<String,String> parse(String text) {
        if (text==null) throw new IllegalArgumentException();
        Map<String,String> result=new HashMap<>();
        int i=0;
        while(i<text.length()) {
            if(i+4>text.length()) throw new IllegalArgumentException();
            String tag=text.substring(i,i+2), len=text.substring(i+2,i+4);
            if(!tag.matches("[0-9]{2}") || !len.matches("[0-9]{2}")) throw new IllegalArgumentException();
            int n=Integer.parseInt(len); i+=4;
            if(i+n>text.length() || result.containsKey(tag)) throw new IllegalArgumentException();
            result.put(tag,text.substring(i,i+n)); i+=n;
        }
        return result;
    }
    public static int crc(String text) {
        int crc=0xffff;
        for(byte b:text.getBytes(StandardCharsets.US_ASCII)) {
            crc^=(b & 255)<<8;
            for(int bit=0;bit<8;bit++) crc=(crc & 0x8000)!=0 ? ((crc<<1)^0x1021)&0xffff : (crc<<1)&0xffff;
        }
        return crc;
    }
}

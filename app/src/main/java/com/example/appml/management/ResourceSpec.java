package com.example.appml.management;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** The writable fields and paths exposed by each administrative resource. */
public final class ResourceSpec {
    public static final class Field {
        final String key, label, kind, lookup;
        final boolean required;
        final List<String> choices;
        Field(String key, String label, String kind, boolean required, String lookup, String... choices) {
            this.key=key; this.label=label; this.kind=kind; this.required=required;
            this.lookup=lookup; this.choices=Arrays.asList(choices);
        }
    }
    final String key, title, singular, path, capability, wrapper;
    final boolean writable;
    final List<Field> fields = new ArrayList<>();
    private ResourceSpec(String key,String title,String singular,String path,String cap,String wrapper,boolean writable) {
        this.key=key; this.title=title; this.singular=singular; this.path=path;
        this.capability=cap; this.wrapper=wrapper; this.writable=writable;
    }
    private ResourceSpec field(String key,String label,String kind,boolean required,String lookup,String... choices) {
        fields.add(new Field(key,label,kind,required,lookup,choices)); return this;
    }
    private ResourceSpec text(String k,String l,boolean r) { return field(k,l,"text",r,null); }
    private ResourceSpec lookup(String k,String l,boolean r,String p) { return field(k,l,"lookup",r,p); }
    public static ResourceSpec get(String key, int parent) {
        switch (key) {
            case "escalas": {
                ResourceSpec s = new ResourceSpec(key,"Escalas","escala","admin/escalas",key,"escala",true)
                        .text("nome","Nome",true).field("data","Data","date",true,null)
                        .field("hora","Hora","time",false,null)
                        .lookup("ministerio_id","Ministério",true,"ministerios");
                String[] roles={"Bateria","Baixo","Teclado","Guitarra","Violão","Sax","Voz 1","Voz 2","Voz 3","Voz 4"};
                String[] keys={"baterista_id","baixista_id","tecladista_id","guitarrista_id","violonista_id","saxofonista_id",
                        "vocalista_id","vocalista_2_id","vocalista_3_id","vocalista_4_id"};
                for(int i=0;i<roles.length;i++) {
                    String role=i>=6?"Voz":roles[i];
                    s.lookup(keys[i],roles[i],false,"ministerios/{ministerio_id}/candidatos?funcao="+encodeRole(role));
                }
                for(int i=1;i<=4;i++) {
                    s.lookup("musica_id_"+i,"Música "+i,false,"musicas");
                    s.lookup("versao_id_"+i,"Versão "+i,false,"musicas/{musica_id_"+i+"}/versoes");
                    s.text("tom_"+i,"Tom "+i,false);
                }
                return s.text("obs","Observações",false);
            }
            case "musicas": return new ResourceSpec(key,"Músicas","música","musicas",key,"musica",true)
                    .text("nome","Nome",true).text("interprete","Intérprete",true)
                    .text("tom_original","Tom original",false).text("ultimo_tom_tocado","Último tom",false)
                    .field("bmp_original","BPM original","number",false,null)
                    .field("ultimo_bpm_tocado","Último BPM","number",false,null).text("obs","Observações",false);
            case "versoes": return new ResourceSpec(key,"Versões","versão","musicas/"+parent+"/versoes",key,"versao",true)
                    .text("nome","Nome",true).text("link_youtube","Link do YouTube",false)
                    .field("audio","Arquivo de áudio (opcional)","audio",false,null);
            case "ministerios": return new ResourceSpec(key,"Ministérios","ministério","ministerios",key,"ministerio",true)
                    .text("nome","Nome",true).lookup("lider_id","Líder",true,"usuarios/candidatos")
                    .lookup("administrador_id","Administrador",false,"usuarios/candidatos");
            case "membros": return new ResourceSpec(key,"Membros","vínculo","ministerios/"+parent+"/membros",key,"membro",true)
                    .lookup("usuario_id","Usuário",true,"ministerios/"+parent+"/candidatos?disponiveis=true");
            case "usuarios": return new ResourceSpec(key,"Usuários","usuário","usuarios",key,"usuario",true)
                    .text("nome","Nome",true).field("email","Email","email",true,null)
                    .field("role","Papel","choice",true,null,"usuario","moderador","admin")
                    .field("ativo","Ativo","bool",false,null)
                    .field("tipo_skill_ids","Habilidades","multi",false,"tipo_skills")
                    .field("password","Senha (na criação)","password",false,null);
            case "tipo_skills": return new ResourceSpec(key,"Tipos de função","tipo de função","tipo_skills",key,"tipo_skill",true)
                    .text("nome","Nome",true);
            case "mensalidades": return new ResourceSpec(key,"Mensalidades e caixa","mensalidade","admin/mensalidades",key,"mensalidade",false);
            case "gerar": return new ResourceSpec(key,"Gerar mensalidades","mensalidades","ministerios/"+parent+"/mensalidades",
                    "mensalidades","mensalidades",true).field("mes","Mês","number",true,null)
                    .field("ano","Ano","number",true,null).field("valor","Valor em reais","money",true,null);
            case "mais_tocadas": case "mais_escalas": case "musicas_esquecidas": case "por_instrumento":
                String title=key.equals("mais_tocadas")?"Músicas mais tocadas":key.equals("mais_escalas")?
                        "Membros com mais escalas":key.equals("musicas_esquecidas")?"Músicas esquecidas":"Escalas por instrumento";
                return new ResourceSpec(key,title,title,"relatorios/"+key,"relatorios","",false);
            default: throw new IllegalArgumentException("Recurso desconhecido");
        }
    }
    private static String encodeRole(String s) {
        try { return java.net.URLEncoder.encode(s, "UTF-8"); }
        catch (java.io.UnsupportedEncodingException e) { throw new IllegalStateException(e); }
    }
}

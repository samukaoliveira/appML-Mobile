package com.example.appml.views;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.recyclerview.widget.RecyclerView;
import com.example.appml.R;
import com.example.appml.models.musica.Versao;
import com.example.appml.services.MediaLinks;
import java.util.ArrayList;
import java.util.List;

public class VersaoAdapter extends RecyclerView.Adapter<VersaoAdapter.Holder> {
    public interface Listener { void play(int row); }
    private List<Versao> versions = new ArrayList<>();
    private final Listener listener;
    public VersaoAdapter(Listener listener) { this.listener = listener; }
    public void setVersoes(List<Versao> value) {
        versions = value == null ? new ArrayList<>() : value; notifyDataSetChanged();
    }
    public static class Holder extends RecyclerView.ViewHolder {
        TextView name, link;
        Holder(View v) { super(v); name = v.findViewById(R.id.tvNome); link = v.findViewById(R.id.tvMusicaLink); }
    }
    @Override public Holder onCreateViewHolder(ViewGroup p, int t) {
        return new Holder(LayoutInflater.from(p.getContext()).inflate(R.layout.item_versao, p, false));
    }
    @Override public void onBindViewHolder(Holder h, int pos) {
        Versao v = versions.get(pos);
        if (v == null) { h.itemView.setVisibility(View.GONE); return; }
        h.itemView.setVisibility(View.VISIBLE);
        h.name.setText((pos + 1) + "ª " + v.getNome());
        boolean audio = MediaLinks.audio(v.getArquivoAudio()) != null;
        boolean youtube = com.example.appml.core.AppRules.safeWebUrl(v.getLinkYoutube(), true);
        h.link.setText(youtube ? "Abrir YouTube" : "Sem link do YouTube");
        h.link.setVisibility(youtube ? View.VISIBLE : View.GONE);
        h.link.setOnClickListener(view -> MediaLinks.openYoutube(view.getContext(), v.getLinkYoutube()));
        h.itemView.setContentDescription(audio ? "Reproduzir " + v.getNome() : v.getNome());
        h.itemView.setOnClickListener(audio ? view -> listener.play(h.getAdapterPosition()) :
                youtube ? view -> MediaLinks.openYoutube(view.getContext(), v.getLinkYoutube()) : null);
    }
    @Override public int getItemCount() { return versions.size(); }
}

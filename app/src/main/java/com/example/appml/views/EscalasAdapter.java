package com.example.appml.views;

import android.content.Context;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.appml.R;
import com.example.appml.models.escala.EscalaSimples;

import java.util.List;

public class EscalasAdapter extends RecyclerView.Adapter<EscalasAdapter.EscalaViewHolder> {

    private List<EscalaSimples> escalas;
    private OnEscalaClickListener listener;

    public interface OnEscalaClickListener {
        void onEscalaClick(int escalaId);
    }

    public EscalasAdapter(List<EscalaSimples> escalas, OnEscalaClickListener listener) {
        this.escalas = escalas;
        this.listener = listener;
    }

    @NonNull
    @Override
    public EscalaViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_escala_simples, parent, false);
        return new EscalaViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull EscalaViewHolder holder, int position) {
        EscalaSimples escala = escalas.get(position);

        holder.nome.setText(escala.getNome());
        String label = com.example.appml.core.AppRules.periodLabel(escala.getData(), System.currentTimeMillis());
        holder.dataMinisterio.setText(escala.getData() + " · " + (escala.getHora() == null ? "" : escala.getHora())
                + " · " + (escala.getMinisterio() == null ? "" : escala.getMinisterio())
                + (label.isEmpty() ? "" : "\n" + label));
        holder.funcao.setText(escala.getFuncao() == null ? "" : escala.getFuncao());
        holder.funcao.setTextColor(ContextCompat.getColor(holder.itemView.getContext(),
                escala.semFuncao() ? R.color.black : R.color.red));

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onEscalaClick(escala.getId());
            }
        });
    }

    @Override
    public int getItemCount() {
        return escalas.size();
    }

    public static class EscalaViewHolder extends RecyclerView.ViewHolder {
        TextView nome, dataMinisterio, funcao, semFuncao;

        public EscalaViewHolder(@NonNull View itemView) {
            super(itemView);
            nome = itemView.findViewById(R.id.nome_escala);
            dataMinisterio = itemView.findViewById(R.id.data_ministerio);
            funcao = itemView.findViewById(R.id.funcao);
        }
    }
}

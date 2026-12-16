package com.example.appml.views;
import android.content.Intent;
import androidx.recyclerview.widget.RecyclerView;
import com.example.appml.models.escala.EscalaSimples;
import com.example.appml.services.RetrofitInstance;
import java.util.List;
import retrofit2.Call;

public class MinhasEscalasActivity extends SearchListActivity<EscalaSimples> implements EscalasAdapter.OnEscalaClickListener {
    protected String title() { return "Minhas escalas"; }
    protected Call<List<EscalaSimples>> request(String q, String cursor) { return RetrofitInstance.api(this).getMinhasEscalas(q, cursor); }
    protected String searchable(EscalaSimples e) { return e.getNome()+" "+e.getData()+" "+e.getMinisterio(); }
    protected RecyclerView.Adapter<?> adapter(List<EscalaSimples> items) { return new EscalasAdapter(items, this); }
    public void onEscalaClick(int id) { startActivity(new Intent(this, EscalaDetalheActivity.class).putExtra("escala_id", id)); }
}

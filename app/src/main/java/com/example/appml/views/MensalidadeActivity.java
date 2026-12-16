package com.example.appml.views;

import androidx.recyclerview.widget.RecyclerView;
import com.example.appml.models.mensalidade.Mensalidade;
import com.example.appml.services.RetrofitInstance;
import java.util.ArrayList;
import java.util.List;
import retrofit2.Call;

public class MensalidadeActivity extends SearchListActivity<Mensalidade> {
    protected String title() { return "Minhas mensalidades"; }
    protected Call<List<Mensalidade>> request(String q,String cursor) { return RetrofitInstance.api(this).getMensalidades(); }
    protected String searchable(Mensalidade m) { return m.getMes()+" "+m.getAno()+" "+m.getStatus()+" "+m.getMinisterio(); }
    protected RecyclerView.Adapter<?> adapter(List<Mensalidade> items) { return new MensalidadeAdapter(this,new ArrayList<>(items)); }
}

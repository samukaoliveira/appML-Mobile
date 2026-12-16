package com.example.appml.views;
import android.content.Intent;
import androidx.recyclerview.widget.RecyclerView;
import com.example.appml.models.musica.Musica;
import com.example.appml.services.RetrofitInstance;
import java.util.List;
import retrofit2.Call;

public class MusicasActivity extends SearchListActivity<Musica> implements MusicasAdapter.OnMusicaClickListener {
    protected String title() { return "Músicas"; }
    protected Call<List<Musica>> request(String q, String cursor) { return RetrofitInstance.api(this).getMusicas(q, cursor); }
    protected String searchable(Musica m) { return m.getNome()+" "+m.getInterprete(); }
    protected RecyclerView.Adapter<?> adapter(List<Musica> items) { return new MusicasAdapter(items, this); }
    public void onMusicaClick(int id) { startActivity(new Intent(this, MusicaDetalheActivity.class).putExtra("musica_id", id)); }
}

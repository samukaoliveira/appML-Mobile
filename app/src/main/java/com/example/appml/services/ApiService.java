package com.example.appml.services;

import com.example.appml.models.LoginResponse;
import com.example.appml.models.UsuarioLoginRequest;
import com.example.appml.models.escala.EscalaDetalhada;
import com.example.appml.models.escala.EscalaNotificacao;
import com.example.appml.models.escala.EscalaSimples;
import com.example.appml.models.mensalidade.Mensalidade;
import com.example.appml.models.musica.Musica;
import com.example.appml.models.musica.MusicaDetalhada;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.List;
import okhttp3.MultipartBody;
import okhttp3.RequestBody;
import retrofit2.Call;
import retrofit2.http.*;

public interface ApiService {
    @POST("login/") Call<LoginResponse> login(@Body UsuarioLoginRequest usuario);
    @DELETE("logout/") Call<Void> logout(@Header("Authorization") String authorization);
    @GET("escalas/") Call<List<EscalaSimples>> getListaEscalas(@Query("nome") String nome, @Query("cursor") String cursor);
    @GET("minhas_escalas/") Call<List<EscalaSimples>> getMinhasEscalas(@Query("nome") String nome, @Query("cursor") String cursor);
    @GET("musicas/") Call<List<Musica>> getMusicas(@Query("nome") String nome, @Query("cursor") String cursor);
    @GET("musicas/{id}") Call<MusicaDetalhada> getDetalheMusica(@Path("id") int id);
    @GET("escalas/{id}") Call<EscalaDetalhada> getDetalheEscala(@Path("id") int id);
    @GET("mensalidades") Call<List<Mensalidade>> getMensalidades();
    @GET("app_update") Call<JsonObject> getUpdate();

    // New versioned server contracts. Paths are constructed locally by the app.
    @GET Call<JsonElement> read(@Url String path, @Query("nome") String query,
                                @Query("cursor") String cursor);
    @POST Call<JsonElement> create(@Url String path, @Body JsonObject body);
    @PATCH Call<JsonElement> update(@Url String path, @Body JsonObject body);
    @DELETE Call<JsonElement> delete(@Url String path);
    @Multipart @POST Call<JsonElement> upload(@Url String path, @Part("dados") RequestBody data,
                                              @Part MultipartBody.Part audio);
    @Multipart @PATCH Call<JsonElement> updateUpload(@Url String path, @Part("dados") RequestBody data,
                                                     @Part MultipartBody.Part audio);
}

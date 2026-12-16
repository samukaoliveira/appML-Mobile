package com.example.appml.services;

import android.content.Context;
import com.example.appml.BuildConfig;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public final class RetrofitInstance {
    public static final String BASE_URL = BuildConfig.API_BASE_URL;
    private static Retrofit retrofit;
    private RetrofitInstance() {}
    public static synchronized Retrofit getRetrofitInstance(Context context) {
        if (retrofit == null) {
            Context app = context.getApplicationContext();
            OkHttpClient client = new OkHttpClient.Builder().addInterceptor(chain -> {
                Request original = chain.request();
                boolean login = original.url().encodedPath().endsWith("/login/");
                String token = login ? null : SessionStore.get(app);
                Request.Builder builder = original.newBuilder();
                if (token != null && original.header("Authorization") == null)
                    builder.header("Authorization", "Bearer " + token);
                okhttp3.Response response = chain.proceed(builder.build());
                if (response.code() == 401 && token != null) SessionStore.invalidate(app, token);
                return response;
            }).build();
            retrofit = new Retrofit.Builder().baseUrl(BASE_URL).client(client)
                    .addConverterFactory(GsonConverterFactory.create()).build();
        }
        return retrofit;
    }
    public static ApiService api(Context c) { return getRetrofitInstance(c).create(ApiService.class); }
}

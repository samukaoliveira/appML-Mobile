package com.example.appml;

import android.content.Intent;
import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;
import com.example.appml.services.SessionStore;

public class LoadActivity extends AppCompatActivity {
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        startActivity(new Intent(this, SessionStore.get(this) == null ? LoginActivity.class : MainActivity.class));
        finish();
    }
}

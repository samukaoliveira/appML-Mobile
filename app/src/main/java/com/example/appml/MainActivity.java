package com.example.appml;

import android.content.Intent;
import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;
import com.example.appml.web.WebShellActivity;

/** Redirects legacy home intents to the Rails interface. */
public class MainActivity extends AppCompatActivity {
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        startActivity(new Intent(this, WebShellActivity.class));
        finish();
    }
}

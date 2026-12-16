package com.example.appml.views;

import android.app.Activity;
import android.view.View;
import android.widget.*;

public final class Screen {
    private final Activity activity;
    public final LinearLayout body;
    public Screen(Activity a, String title) {
        activity = a;
        ScrollView scroll = new ScrollView(a);
        body = new LinearLayout(a); body.setOrientation(LinearLayout.VERTICAL);
        int p = dp(16); body.setPadding(p,p,p,p);
        scroll.addView(body); a.setContentView(scroll);
        button("Voltar", v -> a.finish());
        heading(title);
    }
    public int dp(int n) { return Math.round(n * activity.getResources().getDisplayMetrics().density); }
    public TextView heading(String text) {
        TextView t = text(text); t.setTextSize(22); t.setTypeface(null, android.graphics.Typeface.BOLD); return t;
    }
    public TextView text(String text) {
        TextView t = new TextView(activity); t.setText(text); t.setTextSize(16);
        t.setPadding(0,dp(6),0,dp(6)); body.addView(t); return t;
    }
    public Button button(String label, View.OnClickListener click) {
        Button b = new Button(activity); b.setText(label); b.setOnClickListener(click); body.addView(b); return b;
    }
    public EditText input(String label, int type) {
        text(label);
        EditText e = new EditText(activity); e.setInputType(type); e.setHint(label); e.setContentDescription(label);
        body.addView(e); return e;
    }
}

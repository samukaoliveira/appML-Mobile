package com.example.appml.worker;
import android.content.Context;
import androidx.work.*;
import com.example.appml.services.SessionStore;
import java.util.concurrent.TimeUnit;

public final class WorkScheduler {
    private static final String NAME = "escala_poll";
    private WorkScheduler() {}
    public static void schedule(Context c) {
        if (SessionStore.get(c) == null) return;
        PeriodicWorkRequest work = new PeriodicWorkRequest.Builder(EscalaPollWorker.class, 15, TimeUnit.MINUTES)
                .setConstraints(new Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()).build();
        WorkManager.getInstance(c).enqueueUniquePeriodicWork(NAME, ExistingPeriodicWorkPolicy.KEEP, work);
    }
    public static void cancel(Context c) { WorkManager.getInstance(c).cancelUniqueWork(NAME); }
}

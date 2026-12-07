
package com.us.together;

import android.content.Context;

import androidx.work.Constraints;
import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.NetworkType;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import java.util.concurrent.TimeUnit;

public class WidgetSyncWorker extends Worker {

    public WidgetSyncWorker(
            Context context,
            WorkerParameters workerParams
    ) {
        super(context, workerParams);
    }

    @Override
    public Result doWork() {

        CountdownStorage storage =
                new CountdownStorage(getApplicationContext());

        boolean success = storage.syncWidgetSourceBlocking();

        if (success) {
            return Result.success();
        }

        return Result.retry();
    }

    // Schedule automatic background sync.
    public static void schedule(Context context) {

        Constraints constraints =
                new Constraints.Builder()
                        .setRequiredNetworkType(NetworkType.CONNECTED)
                        .build();

        PeriodicWorkRequest request =
                new PeriodicWorkRequest.Builder(
                        WidgetSyncWorker.class,
                        15,
                        TimeUnit.MINUTES
                )
                        .setConstraints(constraints)
                        .build();

        WorkManager.getInstance(context.getApplicationContext())
                .enqueueUniquePeriodicWork(
                        "counter_widget_background_sync",
                        ExistingPeriodicWorkPolicy.KEEP,
                        request
                );
    }
}

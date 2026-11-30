package dc.gtest.vortex.application;

import android.annotation.SuppressLint;
import android.app.Application;
import android.content.Context;

import java.io.File;

import dc.gtest.vortex.support.MyGlobals;

import lombok.Getter;

public class MyApplication extends Application {

    @SuppressLint("StaticFieldLeak")
    private static Context mContext;
    @Getter
    private static MyApplication instance;
    @Override
    public void onCreate() {
        super.onCreate();

        mContext = this;

        // order #71546: set on every process start, not only in LoginActivity; otherwise after a restart that skips
        // Login (e.g. after a crash) MyLogs writes to "/LOGS/..." and the diagnostics zip has no LOGS folder
        try {
            File externalFilesDir = getExternalFilesDir(null);
            if (externalFilesDir != null) {
                MyGlobals.globalExternalFileDir = externalFilesDir.toString();
            }
        } catch (Exception ignored) { }
    }

    public static Context getContext() {
        return mContext;
    }

}

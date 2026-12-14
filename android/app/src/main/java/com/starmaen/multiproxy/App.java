package com.starmaen.multiproxy;

import android.app.Application;
import android.util.Log;
import android.webkit.WebView;

/**
 * Gives every slot process its own WebView data directory.
 * Cookies and storage of one profile stay apart from the other profiles.
 */
public class App extends Application {

    private static final String TAG = "MPB";

    @Override
    public void onCreate() {
        super.onCreate();
        int slot = Slots.slotOfProcess(processName());
        if (slot < 0) {
            return; // The main process does not use a WebView.
        }
        try {
            WebView.setDataDirectorySuffix(Slots.dataSuffix(slot));
        } catch (Throwable t) {
            Log.w(TAG, "Could not set the data directory suffix: " + t);
        }
    }

    private String processName() {
        try {
            return Application.getProcessName();
        } catch (Throwable t) {
            return null;
        }
    }
}

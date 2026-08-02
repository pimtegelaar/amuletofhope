package com.amuletofhope.app;

import android.app.Activity;
import android.content.SharedPreferences;
import android.os.Bundle;

public final class MainActivity extends Activity {
    private static final String PREFS_NAME = "amulet_preferences";
    private static final String KEY_HUE_DEGREES = "hue_degrees";

    private AmuletView amuletView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        SharedPreferences preferences = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        float savedHue = preferences.getFloat(KEY_HUE_DEGREES, 0f);

        amuletView = new AmuletView(this, savedHue);
        setContentView(amuletView);
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (amuletView != null) {
            getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
                    .edit()
                    .putFloat(KEY_HUE_DEGREES, amuletView.getHueDegrees())
                    .apply();
        }
    }
}

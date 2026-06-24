package com.example.ghosttracker;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.media.AudioManager;
import android.os.Bundle;
import android.os.Handler;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.biometric.BiometricPrompt;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.FragmentActivity;

import java.util.concurrent.Executor;

// : Activity ko "FragmentActivity" mein badla taaki BiometricPrompt support kare
public class FakeShutdownActivity extends FragmentActivity {

    private LinearLayout layoutPowerMenu;
    private LinearLayout layoutFakeAnimation;
    private View viewSecretDoor;
    private SharedPreferences sharedPreferences;

    // MULTI-TAP SECRET DOOR VARIABLES
    private int requiredClicks = 5;
    private int currentClickCount = 0;
    private long lastClickTime = 0;
    private static final long MAX_TAP_GAP_MS = 1500;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Status Bar aur Notification panel ko hide karna
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        getWindow().setFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN,
                WindowManager.LayoutParams.FLAG_FULLSCREEN);

        setContentView(R.layout.activity_fake_shutdown);

        sharedPreferences = getSharedPreferences("AntiTheftPrefs", Context.MODE_PRIVATE);
        requiredClicks = sharedPreferences.getInt("custom_secret_clicks", 5);

        // UI Components Initialize
        layoutPowerMenu = findViewById(R.id.layout_power_menu);
        layoutFakeAnimation = findViewById(R.id.layout_fake_animation);
        viewSecretDoor = findViewById(R.id.view_secret_door);

        LinearLayout btnPowerOff = findViewById(R.id.btn_fake_poweroff);
        LinearLayout btnRestart = findViewById(R.id.btn_fake_restart);

        // CHOR FLOW: Power Off / Restart button triggers
        btnPowerOff.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                triggerFakeShutdownFlow();
            }
        });

        btnRestart.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                triggerFakeShutdownFlow();
            }
        });

        // 🛡️ OWNER FLOW: Invisible Box par multi-tap check
        viewSecretDoor.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                long currentTime = System.currentTimeMillis();

                if (currentTime - lastClickTime > MAX_TAP_GAP_MS) {
                    currentClickCount = 0;
                }

                lastClickTime = currentTime;
                currentClickCount++;

                if (currentClickCount == requiredClicks) {
                    currentClickCount = 0; // Reset Counter

                    // Jaise hi clicks match hue, hum asli user ko confirm karne ke liye
                    // Fingerprint Validation Prompt trigger kar denge!
                    showBiometricPromptForUser();
                }
            }
        });
    }

    // 🔒 SYSTEM BIOMETRIC GUARD LOGIC
    private void showBiometricPromptForUser() {
        Executor executor = ContextCompat.getMainExecutor(this);

        BiometricPrompt biometricPrompt = new BiometricPrompt(FakeShutdownActivity.this,
                executor, new BiometricPrompt.AuthenticationCallback() {
            @Override
            public void onAuthenticationError(int errorCode, @NonNull CharSequence errString) {
                super.onAuthenticationError(errorCode, errString);
                Toast.makeText(FakeShutdownActivity.this, "Authentication Error: " + errString, Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onAuthenticationSucceeded(@NonNull BiometricPrompt.AuthenticationResult result) {
                super.onAuthenticationSucceeded(result);

                // USER CONFIRMED! Flag 'false' hi rahega
                Toast.makeText(FakeShutdownActivity.this, "Owner Confirmed! Device Closing Safely.", Toast.LENGTH_SHORT).show();

                // Yahan se ab real power-off execute karne ke liye activity finish ho jayegi
                // Aur hamara accessibility chaukidar asli menu ko release kar dega.
                finish();
            }

            @Override
            public void onAuthenticationFailed() {
                super.onAuthenticationFailed();
                // Agar koi unknown banda tapping jaan bhi gaya, toh fingerprint fail ho jayega
                Toast.makeText(FakeShutdownActivity.this, "Fingerprint Match Failed! Access Denied.", Toast.LENGTH_SHORT).show();
            }
        });

        // Prompt ka Interface Setup (Jo UI User ko dikhega)
        BiometricPrompt.PromptInfo promptInfo = new BiometricPrompt.PromptInfo.Builder()
                .setTitle("Security Verification")
                .setSubtitle("Confirm Fingerprint to Power-Off/Restart Device")
                .setNegativeButtonText("Cancel")
                .build();

        biometricPrompt.authenticate(promptInfo);
    }

    private void triggerFakeShutdownFlow() {
        // MASTER FLAG SETTING: Chor mode activated!
        SharedPreferences.Editor editor = sharedPreferences.edit();
        editor.putBoolean("is_thief_mode", true);
        editor.apply();

        layoutPowerMenu.setVisibility(View.GONE);
        layoutFakeAnimation.setVisibility(View.VISIBLE);

        new Handler().postDelayed(new Runnable() {
            @Override
            public void run() {
                goPitchBlackAndSilent();
            }
        }, 4000);
    }

    private void goPitchBlackAndSilent() {
        layoutFakeAnimation.setVisibility(View.GONE);

        AudioManager audioManager = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
        if (audioManager != null) {
            audioManager.setRingerMode(AudioManager.RINGER_MODE_SILENT);
        }

        WindowManager.LayoutParams lp = getWindow().getAttributes();
        lp.screenBrightness = 0.0f;
        getWindow().setAttributes(lp);

        Intent serviceIntent = new Intent(FakeShutdownActivity.this, TrackingService.class);
        startService(serviceIntent);
    }

    @Override
    public void onBackPressed() {
        // Back button block
    }
}
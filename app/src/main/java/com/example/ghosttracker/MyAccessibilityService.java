package com.example.ghosttracker;
import android.accessibilityservice.AccessibilityService;
import android.content.Intent;
import android.util.Log;
import android.view.accessibility.AccessibilityEvent;
public class MyAccessibilityService extends AccessibilityService {
        private static final String TAG = "GhostTracker_AS";
        @Override
        public void onAccessibilityEvent(AccessibilityEvent event) {
            if (event == null) return;

            String packageName = event.getPackageName() != null ? event.getPackageName().toString() : "";
            String className = event.getClassName() != null ? event.getClassName().toString() : "";

            // 1: POWER MENU INTERCEPTION
            // Jab bhi asli global actions/power dialog khulne ki koshish karega
            if (className.contains("GlobalActionsDialog") || packageName.contains("android.systemui") && className.contains("Power"))
            {
                Log.d(TAG, "🚨 Asli Power Menu detected! Isko block kar rahe hain.");

                // Asli power window ko turant band karne ke liye BACK action fire kiya
                performGlobalAction(GLOBAL_ACTION_BACK);

                // Apni Custom Fake Shutdown Screen ko launch kiya
                Intent intent = new Intent(this, FakeShutdownActivity.class);
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
                startActivity(intent);
                return;
            }
            // 2: LOCK SCREEN STATUS BAR LOCK (ANTI-FLIGHT MODE)
            // Agar chor lock screen par se notification panel niche khinchne ki koshish karega,
            // toh hum use turant collapse (band) kar denge.
            if (packageName.equals("com.android.systemui"))
            {
                if (className.contains("NotificationShade") || className.contains("StatusBar"))
                {
                    Log.d(TAG, "🛡️ Notification Panel kholne ki koshish! Isko collapse kar rahe hain.");

                    // Yeh system command shade ko wapas upar khinch degi
                    performGlobalAction(GLOBAL_ACTION_DISMISS_NOTIFICATION_SHADE);
                }
            }
        }
        @Override
        public void onInterrupt() {
            Log.e(TAG, "Accessibility Service Interrupted!");
        }
        @Override
        protected void onServiceConnected() {
            super.onServiceConnected();
            Log.d(TAG, "Ghost Tracker Accessibility Service Connected successfully!");
        }
    }
}

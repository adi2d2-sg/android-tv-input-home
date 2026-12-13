package com.gathin.tvhome;
import android.accessibilityservice.AccessibilityService;
import android.content.Intent;
import android.media.AudioManager;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.InputDevice;
import android.view.KeyEvent;
import android.view.accessibility.AccessibilityEvent;
/** Opens Input Home for the Input key, disables two app keys and preserves volume holds. */
public final class AppButtonService extends AccessibilityService {
    private final Handler handler = new Handler(Looper.getMainLooper());
    private int volumeKey;
    private long volumeStarted;
    private final Runnable repeatVolume = new Runnable() {
        public void run() {
            if(volumeKey==0 || SystemClock.uptimeMillis()-volumeStarted>10000) { stopVolume(); return; }
            AudioManager audio=(AudioManager)getSystemService(AUDIO_SERVICE);
            if(audio!=null) audio.adjustSuggestedStreamVolume(
                volumeKey==KeyEvent.KEYCODE_VOLUME_UP?AudioManager.ADJUST_RAISE:AudioManager.ADJUST_LOWER,
                AudioManager.USE_DEFAULT_STREAM_TYPE,AudioManager.FLAG_SHOW_UI);
            handler.postDelayed(this,100);
        }
    };
    private void stopVolume() { volumeKey=0; handler.removeCallbacks(repeatVolume); }
    @Override public void onDestroy() { stopVolume(); super.onDestroy(); }
    @Override public boolean onUnbind(Intent intent) { stopVolume(); return super.onUnbind(intent); }
    @Override public void onAccessibilityEvent(AccessibilityEvent event) { }
    @Override public void onInterrupt() { stopVolume(); }
    @Override protected boolean onKeyEvent(KeyEvent event) {
        int key=event.getKeyCode();
        if (key == KeyEvent.KEYCODE_TV_INPUT) {
            stopVolume();
            if (event.getAction() == KeyEvent.ACTION_DOWN && event.getRepeatCount() == 0) {
                Intent inputs = new Intent(this, MainActivity.class)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
                try { startActivity(inputs); android.util.Log.i("InputHomeKeys", "Input key opened custom input screen"); }
                catch (RuntimeException e) { android.util.Log.w("InputHomeKeys", "Input screen unavailable", e); return false; }
            }
            return true;
        }
        InputDevice device=event.getDevice();
        if(device==null) return false;
        String name=device.getName();
        if(!name.startsWith("Xiaomi RC") && !name.equals("MStar Smart TV IR Receiver")) return false;
        if(key==KeyEvent.KEYCODE_VOLUME_UP || key==KeyEvent.KEYCODE_VOLUME_DOWN) {
            if(event.getAction()==KeyEvent.ACTION_UP) stopVolume();
            else if(event.getAction()==KeyEvent.ACTION_DOWN) {
                if(event.getRepeatCount()>0) stopVolume(); // Prefer hardware repeats if firmware supplies them.
                else {
                    stopVolume(); volumeKey=key; volumeStarted=SystemClock.uptimeMillis();
                    handler.postDelayed(repeatVolume,450);
                }
            }
            return false; // The TV still handles the first press and release.
        }
        if(event.getAction()==KeyEvent.ACTION_DOWN) stopVolume();
        if(key!=193 && key!=194) return false;
        // Consume Netflix and Prime Video without launching anything.
        return true;
    }
}

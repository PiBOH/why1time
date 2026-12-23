package com.piboh.why1time.helper;

import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.InputChannel;
import android.view.InputEvent;
import android.view.InputEventReceiver;
import android.view.MotionEvent;

import java.lang.reflect.Method;

/**
 * Watches the bottom-right navigation zone only. A short tap passes through
 * to the system (Recents opens as usual); a long press pilfers the pointers
 * and reports the trigger instead.
 */
final class TouchWatcher extends InputEventReceiver {
    private static final long LONG_PRESS_MS = 400L;
    private final Method pilfer;
    private final Object monitor;
    private final int width;
    private final int height;
    private final Handler handler;
    private final Runnable onLongPress;
    private boolean downInZone;
    private boolean pilfered;
    private long downAt;

    private final Runnable longPress = new Runnable() {
        @Override
        public void run() {
            if (downInZone && !pilfered) {
                try {
                    pilfer.invoke(monitor);
                    pilfered = true;
                    Logs.i("RECENTS_LONG_PRESS ms=" + (SystemClock.uptimeMillis() - downAt));
                } catch (Throwable t) {
                    Logs.i("PILFER_ERR " + t);
                }
                if (onLongPress != null) {
                    onLongPress.run();
                }
            }
        }
    };

    TouchWatcher(InputChannel channel, Looper looper, Object monitor, Method pilfer,
                 int width, int height, Runnable onLongPress) {
        super(channel, looper);
        this.monitor = monitor;
        this.pilfer = pilfer;
        this.width = width;
        this.height = height;
        this.onLongPress = onLongPress;
        this.handler = new Handler(looper);
    }

    @Override
    public void onInputEvent(InputEvent event) {
        try {
            if (!(event instanceof MotionEvent)) {
                return;
            }
            MotionEvent me = (MotionEvent) event;
            int action = me.getActionMasked();
            float x = me.getRawX();
            float y = me.getRawY();
            if (action == MotionEvent.ACTION_DOWN) {
                downAt = me.getEventTime();
                long zoneTop = height - Math.max(160, height / 12);
                downInZone = x >= width * 2 / 3 && y >= zoneTop;
                pilfered = false;
                if (downInZone) {
                    handler.postDelayed(longPress, LONG_PRESS_MS);
                }
            } else if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
                handler.removeCallbacks(longPress);
                downInZone = false;
                pilfered = false;
            }
        } finally {
            finishInputEvent(event, false);
        }
    }
}

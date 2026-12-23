package android.view;

import android.os.Looper;

// Compile-time stub for a hidden framework class. Never packaged in the helper dex.
public abstract class InputEventReceiver {
    public InputEventReceiver(InputChannel inputChannel, Looper looper) {
    }

    public void onInputEvent(InputEvent event) {
    }

    public final void finishInputEvent(InputEvent event, boolean handled) {
    }

    public void dispose() {
    }
}

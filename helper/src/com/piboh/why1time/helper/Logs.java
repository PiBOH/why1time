package com.piboh.why1time.helper;

final class Logs {
    private Logs() {
    }

    static void i(String message) {
        System.out.println(message);
        System.out.flush();
        try {
            android.util.Log.i("Why1Time", message);
        } catch (Throwable ignored) {
            // Logcat is best effort; stdout is the primary channel.
        }
    }
}

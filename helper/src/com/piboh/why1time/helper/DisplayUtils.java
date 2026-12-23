package com.piboh.why1time.helper;

import android.content.Context;
import android.content.ContextWrapper;
import android.graphics.Bitmap;
import android.graphics.PixelFormat;
import android.hardware.display.VirtualDisplay;
import android.media.Image;
import android.media.ImageReader;
import android.os.SystemClock;
import android.view.Surface;

import java.io.ByteArrayOutputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.ByteBuffer;

/** Display detection, secure virtual display creation and PNG screenshots. */
final class DisplayUtils {
    static final class Spec {
        final int width;
        final int height;
        final int dpi;

        Spec(int width, int height, int dpi) {
            this.width = width;
            this.height = height;
            this.dpi = dpi;
        }
    }

    // UID 1000 must use the package name "android" for validatePackageName().
    private static final class PkgContext extends ContextWrapper {
        PkgContext() {
            super(null);
        }

        @Override
        public String getPackageName() {
            return "android";
        }

        @Override
        public String getOpPackageName() {
            return "android";
        }
    }

    private DisplayUtils() {
    }

    static Spec detectDisplay() {
        int width = 1080;
        int height = 2400;
        int dpi = 420;
        try {
            Class<?> dmgClass = Class.forName("android.hardware.display.DisplayManagerGlobal");
            Object dmg = dmgClass.getMethod("getInstance").invoke(null);
            Object info = dmgClass.getMethod("getDisplayInfo", int.class).invoke(dmg, 0);
            if (info != null) {
                int w = readInt(info, "logicalWidth", width);
                int h = readInt(info, "logicalHeight", height);
                int d = readInt(info, "logicalDensityDpi", dpi);
                if (w > 0 && h > 0) {
                    width = w;
                    height = h;
                }
                if (d > 0) {
                    dpi = d;
                }
            }
        } catch (Throwable t) {
            Logs.i("DISPLAY_DETECT_ERR " + t);
        }
        return new Spec(width, height, dpi);
    }

    private static int readInt(Object obj, String name, int fallback) {
        try {
            Field field;
            try {
                field = obj.getClass().getField(name);
            } catch (NoSuchFieldException e) {
                field = obj.getClass().getDeclaredField(name);
                field.setAccessible(true);
            }
            return field.getInt(obj);
        } catch (Throwable t) {
            return fallback;
        }
    }

    static VirtualDisplay createSecureDisplay(Surface surface, int width, int height, int dpi, String name)
            throws Exception {
        Class<?> dmgClass = Class.forName("android.hardware.display.DisplayManagerGlobal");
        Object dmg = dmgClass.getMethod("getInstance").invoke(null);
        Class<?> builderClass = Class.forName("android.hardware.display.VirtualDisplayConfig$Builder");
        Object builder = builderClass
                .getConstructor(String.class, int.class, int.class, int.class)
                .newInstance(name, width, height, dpi);
        // VIRTUAL_DISPLAY_FLAG_PUBLIC | VIRTUAL_DISPLAY_FLAG_SECURE
        int flags = 1 | 4;
        builderClass.getMethod("setFlags", int.class).invoke(builder, flags);
        builderClass.getMethod("setSurface", Surface.class).invoke(builder, surface);
        Object config = builderClass.getMethod("build").invoke(builder);
        Method create = null;
        for (Method m : dmgClass.getMethods()) {
            if ("createVirtualDisplay".equals(m.getName()) && m.getParameterCount() == 5) {
                create = m;
                break;
            }
        }
        if (create == null) {
            throw new NoSuchMethodException("DisplayManagerGlobal.createVirtualDisplay");
        }
        Object vd = create.invoke(dmg, new PkgContext(), null, config, null, null);
        return (VirtualDisplay) vd;
    }

    static byte[] capturePng(Spec spec) throws Exception {
        ImageReader reader = ImageReader.newInstance(spec.width, spec.height, PixelFormat.RGBA_8888, 3);
        VirtualDisplay vd = null;
        Image image = null;
        try {
            vd = createSecureDisplay(reader.getSurface(), spec.width, spec.height, spec.dpi, "why1time-shot");
            if (vd == null) {
                throw new IllegalStateException("no virtual display");
            }
            long deadline = SystemClock.uptimeMillis() + 8000L;
            while (SystemClock.uptimeMillis() < deadline) {
                image = reader.acquireLatestImage();
                if (image != null) {
                    break;
                }
                Thread.sleep(25L);
            }
            if (image == null) {
                throw new IllegalStateException("no frame");
            }
            Bitmap bitmap = imageToBitmap(image);
            try {
                ByteArrayOutputStream out = new ByteArrayOutputStream(spec.width * spec.height / 2);
                if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)) {
                    throw new IllegalStateException("png compress failed");
                }
                return out.toByteArray();
            } finally {
                bitmap.recycle();
            }
        } finally {
            if (image != null) {
                image.close();
            }
            if (vd != null) {
                try {
                    vd.release();
                } catch (Throwable t) {
                    Logs.i("VD_RELEASE_ERR " + t);
                }
            }
            reader.close();
        }
    }

    private static Bitmap imageToBitmap(Image image) {
        Image.Plane plane = image.getPlanes()[0];
        ByteBuffer buffer = plane.getBuffer();
        int pixelStride = plane.getPixelStride();
        int rowStride = plane.getRowStride();
        int width = image.getWidth();
        int height = image.getHeight();
        Bitmap bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        int[] row = new int[width];
        for (int y = 0; y < height; y++) {
            int base = y * rowStride;
            for (int x = 0; x < width; x++) {
                int offset = base + x * pixelStride;
                int r = buffer.get(offset) & 0xFF;
                int g = buffer.get(offset + 1) & 0xFF;
                int b = buffer.get(offset + 2) & 0xFF;
                int a = buffer.get(offset + 3) & 0xFF;
                row[x] = (a << 24) | (r << 16) | (g << 8) | b;
            }
            bitmap.setPixels(row, 0, width, 0, y, width, 1);
        }
        return bitmap;
    }
}

package com.android.server;

/* loaded from: classes.dex */
public final class VivoIoUtils {
    private VivoIoUtils() {
    }

    public static void closeQuietly(AutoCloseable closeable) throws Exception {
        if (closeable != null) {
            try {
                closeable.close();
            } catch (RuntimeException rethrown) {
                throw rethrown;
            } catch (Exception e) {
            }
        }
    }
}

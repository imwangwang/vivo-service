package com.vivo.services.rms.sdk;

import android.util.LongSparseArray;
import java.util.ArrayList;

/* loaded from: classes.dex */
public class RmsSceneType {
    private static final int INDEX_RMS_ANIMATION = 8;
    private static final int INDEX_RMS_APP_START = 7;
    private static final int INDEX_RMS_AUDIO = 1;
    private static final int INDEX_RMS_CAMERA = 14;
    private static final int INDEX_RMS_CONTINOUS_START_STATE = 12;
    private static final int INDEX_RMS_DOWNLOAD = 5;
    private static final int INDEX_RMS_EASY_SHARE = 4;
    private static final int INDEX_RMS_FLING = 10;
    private static final int INDEX_RMS_FLOAT_WINDOW = 13;
    private static final int INDEX_RMS_GPS = 2;
    private static final int INDEX_RMS_MAX = 15;
    private static final int INDEX_RMS_RECORD = 3;
    private static final int INDEX_RMS_SCAN = 9;
    private static final int INDEX_RMS_SCROLL = 6;
    private static final int INDEX_RMS_SMART_WINDOW = 11;
    public static final String KEY_RMS_GC_ALLOC = "allocate";
    public static final String KEY_RMS_GC_HEAP = "max_heap";
    public static final String KEY_RMS_GC_PKG = "pkg";
    public static final String KEY_RMS_GC_TIME = "time";
    public static final String KEY_RMS_GC_UID = "uid";
    private static final String NAME_ANIMATION = "animation";
    private static final String NAME_APP_START = "app_start";
    private static final String NAME_AUDIO = "audio";
    private static final String NAME_CAMERA = "camera";
    private static final String NAME_DOWNLOAD = "download";
    private static final String NAME_EASY_SHARE = "easy_share";
    private static final String NAME_FLING = "fling";
    private static final String NAME_FLOAT_WINDOW = "float_window";
    private static final String NAME_GPS = "navigation";
    private static final String NAME_NONE = "none";
    private static final String NAME_RECORD = "record";
    private static final String NAME_SCAN = "scan";
    private static final String NAME_SCROLL = "scroll";
    private static final String NAME_SMART_WINDOW = "smart_window";
    private static final String NAME_TYPE_RMS_CONTINOUS_START_STATE = "continous_start";
    public static final LongSparseArray<String> TYPE_NAMES = new LongSparseArray<>();
    public static final long TYPE_RMS_ANIMATION = 256;
    public static final long TYPE_RMS_APP_START = 128;
    public static final long TYPE_RMS_AUDIO = 2;
    public static final long TYPE_RMS_CAMERA = 16384;
    public static final long TYPE_RMS_CONTINOUS_START_STATE = 4096;
    public static final long TYPE_RMS_DOWNLOAD = 32;
    public static final long TYPE_RMS_EASY_SHARE = 16;
    public static final long TYPE_RMS_FLING = 1024;
    public static final long TYPE_RMS_FLOAT_WINDOW = 8192;
    public static final long TYPE_RMS_GPS = 4;
    public static final long TYPE_RMS_NONE = 0;
    public static final long TYPE_RMS_RECORD = 8;
    public static final long TYPE_RMS_SCAN = 512;
    public static final long TYPE_RMS_SCROLL = 64;
    public static final long TYPE_RMS_SMART_WINDOW = 2048;

    static {
        TYPE_NAMES.put(0L, "none");
        TYPE_NAMES.put(2L, "audio");
        TYPE_NAMES.put(4L, "navigation");
        TYPE_NAMES.put(8L, "record");
        TYPE_NAMES.put(16L, NAME_EASY_SHARE);
        TYPE_NAMES.put(32L, "download");
        TYPE_NAMES.put(64L, NAME_SCROLL);
        TYPE_NAMES.put(128L, NAME_APP_START);
        TYPE_NAMES.put(256L, NAME_ANIMATION);
        TYPE_NAMES.put(512L, NAME_SCAN);
        TYPE_NAMES.put(TYPE_RMS_FLING, NAME_FLING);
        TYPE_NAMES.put(2048L, NAME_SMART_WINDOW);
        TYPE_NAMES.put(4096L, NAME_TYPE_RMS_CONTINOUS_START_STATE);
        TYPE_NAMES.put(TYPE_RMS_FLOAT_WINDOW, NAME_FLOAT_WINDOW);
        TYPE_NAMES.put(16384L, NAME_CAMERA);
    }

    public static ArrayList<Long> getMixTypes(long typeMix) {
        ArrayList<Long> results = new ArrayList<>();
        for (int i = 0; i < 15; i++) {
            if (((1 << i) & typeMix) > 0) {
                results.add(Long.valueOf(1 << i));
            }
        }
        return results;
    }

    public static String getName(long type) {
        if (type == 0) {
            return "";
        }
        StringBuilder builder = new StringBuilder(24);
        for (int i = 0; i < TYPE_NAMES.size(); i++) {
            if ((TYPE_NAMES.keyAt(i) & type) != 0) {
                builder.append(TYPE_NAMES.valueAt(i));
                builder.append(" ");
            }
        }
        if (builder.length() <= 1) {
            return "unknown";
        }
        return builder.substring(0, builder.length() - 1);
    }
}

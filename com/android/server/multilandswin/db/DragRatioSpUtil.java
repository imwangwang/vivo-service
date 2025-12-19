package com.android.server.multilandswin.db;

import android.content.Context;
import android.content.SharedPreferences;
import java.io.File;
import java.util.List;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class DragRatioSpUtil {
    private Context mContext;
    private boolean mNeedReload = false;
    private SharedPreferences mSharedPreferences;
    public static String TAG = "DragRatioSpUtil";
    public static String SAVE_DIR = "/data/data/com.vivo.smartmultiwindow/multilands";

    public DragRatioSpUtil(Context context) {
        this.mContext = context;
    }

    public void reloadOnNextInit(boolean reload) {
        this.mNeedReload = reload;
    }

    public void init() {
        if (this.mSharedPreferences == null || this.mNeedReload) {
            File multiLands = new File(SAVE_DIR);
            this.mSharedPreferences = this.mContext.getSharedPreferences(new File(multiLands, "freeDragRatio.xml"), this.mNeedReload ? 4 : 0);
            this.mNeedReload = false;
        }
    }

    public void saveOrUpdateRatioRecord(String key, float ratio) {
        try {
            init();
            SharedPreferences.Editor editor = this.mSharedPreferences.edit();
            editor.putFloat(key, ratio);
            editor.apply();
        } catch (Exception e) {
            VSlog.e(TAG, "saveRatioRecord failed e = " + e);
        }
    }

    public void removeRatioRecord(String key) {
        try {
            init();
            SharedPreferences.Editor editor = this.mSharedPreferences.edit();
            editor.remove(key);
            editor.apply();
        } catch (Exception e) {
            VSlog.e(TAG, "saveRatioRecord failed e = " + e);
        }
    }

    public void removeRatioRecords(List<String> keys) {
        if (keys == null || keys.isEmpty()) {
            return;
        }
        try {
            init();
            SharedPreferences.Editor editor = this.mSharedPreferences.edit();
            for (String key : keys) {
                editor.remove(key);
            }
            editor.apply();
        } catch (Exception e) {
            VSlog.e(TAG, "saveRatioRecord failed e = " + e);
        }
    }

    public static void removeRatioRecords(Context context, List<String> keys) {
        if (keys == null || keys.isEmpty()) {
            return;
        }
        try {
            File multiLands = new File(SAVE_DIR);
            SharedPreferences.Editor editor = context.getSharedPreferences(new File(multiLands, "freeDragRatio.xml"), 0).edit();
            for (String key : keys) {
                editor.remove(key);
            }
            editor.apply();
        } catch (Exception e) {
            VSlog.e(TAG, "saveRatioRecord failed e = " + e);
        }
    }

    public float getRecordRatio(String key) {
        try {
            init();
            return this.mSharedPreferences.getFloat(key, 0.0f);
        } catch (Exception e) {
            VSlog.e(TAG, "getRecordRatio failed e = " + e);
            return 0.0f;
        }
    }
}

package com.android.server.audio.earpiecehintdialog;

import android.content.Context;
import android.util.DisplayMetrics;
import android.util.FtDeviceInfo;
import android.view.WindowManager;
import java.util.Locale;

/* loaded from: classes.dex */
public class DeviceInfoUtils {
    private static final String DEVICE_TYPE_FOLD = "foldable";
    private static final String DEVICE_TYPE_PAD = "tablet";
    private static final String DEVICE_TYPE_PHONE = "phone";
    private static final float FOLD_RATIO = 1.8f;
    private static final String TAG = "DeviceInfoUtils";
    private static String mDeviceType = null;
    private static Boolean mIsDeviceTypeFold;
    private static Boolean mIsDeviceTypePad;
    private static Boolean mIsDeviceTypePhone;

    public static String getDeviceType() {
        if (mDeviceType != null) {
            return mDeviceType;
        }
        mDeviceType = DEVICE_TYPE_PHONE;
        try {
            mDeviceType = FtDeviceInfo.getDeviceType();
        } catch (NoClassDefFoundError | NoSuchMethodError e) {
        }
        mIsDeviceTypePhone = Boolean.valueOf(DEVICE_TYPE_PHONE.equals(mDeviceType));
        mIsDeviceTypePad = Boolean.valueOf(DEVICE_TYPE_PAD.equals(mDeviceType));
        mIsDeviceTypeFold = Boolean.valueOf(DEVICE_TYPE_FOLD.equals(mDeviceType));
        return mDeviceType;
    }

    public static int getRealWindowWidth(Context con) {
        DisplayMetrics outMetrics = new DisplayMetrics();
        ((WindowManager) con.getSystemService("window")).getDefaultDisplay().getRealMetrics(outMetrics);
        return outMetrics.widthPixels;
    }

    public static int getRealWindowHeight(Context con) {
        DisplayMetrics outMetrics = new DisplayMetrics();
        ((WindowManager) con.getSystemService("window")).getDefaultDisplay().getRealMetrics(outMetrics);
        return outMetrics.heightPixels;
    }

    public static boolean isDeviceTypePhone() {
        if (mIsDeviceTypePhone != null) {
            return mIsDeviceTypePhone.booleanValue();
        }
        mIsDeviceTypePhone = Boolean.valueOf(DEVICE_TYPE_PHONE.equals(getDeviceType()));
        return mIsDeviceTypePhone.booleanValue();
    }

    public static boolean isDeviceTypePad() {
        if (mIsDeviceTypePad != null) {
            return mIsDeviceTypePad.booleanValue();
        }
        mIsDeviceTypePad = Boolean.valueOf(DEVICE_TYPE_PAD.equals(getDeviceType()));
        return mIsDeviceTypePad.booleanValue();
    }

    public static boolean isDeviceTypeFold() {
        if (mIsDeviceTypeFold != null) {
            return mIsDeviceTypeFold.booleanValue();
        }
        mIsDeviceTypeFold = Boolean.valueOf(DEVICE_TYPE_FOLD.equals(getDeviceType()));
        return mIsDeviceTypeFold.booleanValue();
    }

    public static boolean isDeviceFoldAndScreenAsPad(Context con) {
        if (!isDeviceTypeFold()) {
            return false;
        }
        float realScreenHeight = getRealWindowHeight(con);
        float realScreenWidth = getRealWindowWidth(con);
        float ratio = realScreenHeight > realScreenWidth ? realScreenHeight / realScreenWidth : realScreenWidth / realScreenHeight;
        return ratio < FOLD_RATIO;
    }

    public static boolean isDeviceFoldAndScreenAsPhone(Context con) {
        if (!isDeviceTypeFold()) {
            return false;
        }
        float realScreenHeight = getRealWindowHeight(con);
        float realScreenWidth = getRealWindowWidth(con);
        float ratio = realScreenHeight > realScreenWidth ? realScreenHeight / realScreenWidth : realScreenWidth / realScreenHeight;
        return ratio >= FOLD_RATIO;
    }

    public static boolean isDeviceShowAsPad(Context con) {
        return isDeviceTypePad() || isDeviceFoldAndScreenAsPad(con);
    }

    public static boolean isDeviceShowAsPhone(Context con) {
        return isDeviceTypePhone() || isDeviceFoldAndScreenAsPhone(con);
    }

    public static boolean isZh() {
        String language = Locale.getDefault().getLanguage();
        return language.endsWith("zh");
    }

    public static boolean isEn() {
        String language = Locale.getDefault().getLanguage();
        return language.endsWith("en");
    }
}

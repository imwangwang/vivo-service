package com.vivo.services.vpivot.utils;

import android.os.Bundle;

/* loaded from: classes.dex */
public class PivotData {
    private Bundle mBudle = new Bundle();

    public int getInt(String key) {
        return this.mBudle.getInt(key);
    }

    public void putInt(String key, int value) {
        this.mBudle.putInt(key, value);
    }

    public float getFloat(String key) {
        return this.mBudle.getFloat(key);
    }

    public void putFloat(String key, float value) {
        this.mBudle.putFloat(key, value);
    }

    public Long getLong(String key) {
        return Long.valueOf(this.mBudle.getLong(key));
    }

    public void putLong(String key, long value) {
        this.mBudle.putLong(key, value);
    }

    public String getString(String key) {
        return this.mBudle.getString(key);
    }

    public void putString(String key, String value) {
        this.mBudle.putString(key, value);
    }

    public String toString() {
        return this.mBudle.toString();
    }
}

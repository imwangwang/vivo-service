package com.android.server.display.brightness.sre;

import vivo.util.VSlog;

/* loaded from: classes.dex */
public class SrePackageInfo {
    static final String TAG = "SrePackageInfo";
    private int mElecSreLimit;
    private int mHbmLimit;
    private int mLtmLimit;
    private String mName;
    private int mOreLimit;
    private int mSreLevelLimit;
    private int mTimeoutLimit;

    public SrePackageInfo() {
        new SrePackageInfo("null", -1, -1, -1, -1, -1, -1);
    }

    public SrePackageInfo(String name, int hbm_limit, int ore_limit, int sre_level_limit, int elec_sre_limit, int ltm_limit, int timeout_limit) {
        this.mName = name;
        this.mHbmLimit = hbm_limit;
        this.mOreLimit = ore_limit;
        this.mSreLevelLimit = sre_level_limit;
        this.mElecSreLimit = elec_sre_limit;
        this.mLtmLimit = ltm_limit;
        this.mTimeoutLimit = timeout_limit;
    }

    public int getHbmLimit() {
        return this.mHbmLimit;
    }

    public void setHbmLimit(int hbm_limit) {
        this.mHbmLimit = hbm_limit;
    }

    public int getOreLimit() {
        return this.mOreLimit;
    }

    public void setOreLimit(int ore_limit) {
        this.mOreLimit = ore_limit;
    }

    public int getSreLevelLimit() {
        return this.mSreLevelLimit;
    }

    public void setSreLevelLimit(int sre_level_limit) {
        this.mSreLevelLimit = sre_level_limit;
    }

    public int getElecSreLimit() {
        return this.mElecSreLimit;
    }

    public void setElecSreLimit(int elec_sre_limit) {
        this.mElecSreLimit = elec_sre_limit;
    }

    public int getLtmLimit() {
        return this.mLtmLimit;
    }

    public void setLtmLimit(int ltm_limit) {
        this.mLtmLimit = ltm_limit;
    }

    public int getTimeoutLimit() {
        return this.mTimeoutLimit;
    }

    public void setTimeoutLimit(int timeout_limit) {
        this.mTimeoutLimit = timeout_limit;
    }

    public String getName() {
        return this.mName;
    }

    public void setName(String name) {
        this.mName = name;
    }

    public void dump() {
        VSlog.d(TAG, "name=" + this.mName + " hbmLimit=" + this.mHbmLimit + " oreLimit=" + this.mOreLimit + " sreLevelLimit=" + this.mSreLevelLimit + " elecSreLimit=" + this.mElecSreLimit + " ltmLimit=" + this.mLtmLimit + " timeoutLimit=" + this.mTimeoutLimit);
    }
}

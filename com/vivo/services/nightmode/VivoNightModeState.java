package com.vivo.services.nightmode;

/* loaded from: classes.dex */
class VivoNightModeState {
    static final int FLAG_DEFAULT = 0;
    static final int FLAG_OVERLAY = 2;
    static final int FLAG_USER_SET = 1;
    private boolean disabled;
    private int flag;
    private String packageName;

    VivoNightModeState(String packageName, boolean disabled, int flag) {
        this.disabled = true;
        this.packageName = packageName;
        this.disabled = disabled;
        this.flag = flag;
    }

    VivoNightModeState(String packageName) {
        this(packageName, true, 0);
    }

    void setStates(boolean disabled, int flag) {
        this.disabled = disabled;
        this.flag = flag;
    }

    boolean isDisabled() {
        return this.disabled;
    }

    boolean isUserSet() {
        return this.flag == 1;
    }

    String getPkgName() {
        return this.packageName;
    }

    int getFlag() {
        return this.flag;
    }

    void copyFrom(VivoNightModeState vns) {
        this.packageName = vns.packageName;
        this.disabled = vns.disabled;
        this.flag = vns.flag;
    }
}

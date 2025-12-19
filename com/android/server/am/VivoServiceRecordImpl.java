package com.android.server.am;

/* loaded from: classes.dex */
public class VivoServiceRecordImpl implements IVivoServiceRecord {
    ProcessRecord callerApp;

    public void setCallerApp(ProcessRecord caller) {
        this.callerApp = caller;
    }

    public ProcessRecord getCallerApp() {
        return this.callerApp;
    }
}

package com.vivo.services.adaptiveui;

import java.util.Calendar;

/* loaded from: classes.dex */
public class AppCrashInfo {
    private int count = 0;
    private Calendar last = null;
    private boolean crashed = false;
    private String reason = null;

    public int getCount() {
        return this.count;
    }

    public void increaseCount() {
        if (!this.crashed) {
            if (this.last == null) {
                this.last = Calendar.getInstance();
                this.count++;
                return;
            }
            Calendar current = Calendar.getInstance();
            long diff = (current.getTimeInMillis() - this.last.getTimeInMillis()) / 1000;
            if (diff <= 2 || diff >= 60) {
                if (diff >= 60) {
                    this.last = current;
                    this.count = 1;
                    return;
                }
                return;
            }
            this.count++;
            this.last = current;
            if (this.count >= 3) {
                this.crashed = true;
                this.reason = "appSelfError";
            }
        }
    }

    public boolean isCrashed() {
        return this.crashed;
    }

    public void setCrashed(boolean crashed) {
        this.crashed = crashed;
    }

    public String getReason() {
        return this.reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }
}

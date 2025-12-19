package com.android.server.display.common.callback;

/* loaded from: classes.dex */
public interface PackageActivityListener {
    void onForegroundActivityChanged(String str, int i);

    void onForegroundPackageChanged(String str);

    void onSplitModeChanged(boolean z);
}

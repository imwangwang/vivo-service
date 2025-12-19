package com.android.server.am.anr;

import android.content.pm.ApplicationInfo;
import android.os.Bundle;
import com.android.internal.os.TransferPipe;
import com.android.server.am.ProcessRecord;
import java.io.File;

/* loaded from: classes.dex */
public interface ANRManagerInternal {
    void appendANRMonitorLogs(ProcessRecord processRecord, TransferPipe transferPipe);

    void clearAllMessages(int i);

    int getBinderTransactionPid(int i);

    void onPackageAdd(String str, int i, Bundle bundle);

    void reportAnrConsumed(int i);

    void reportAnrConsuming(int i);

    File reportBlockedAndDumpIfNeed(String str, int i, boolean z);

    int resolveMonitorLevelForApp(ApplicationInfo applicationInfo);
}

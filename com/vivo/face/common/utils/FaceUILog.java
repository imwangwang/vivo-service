package com.vivo.face.common.utils;

import java.util.ArrayList;
import java.util.List;

/* loaded from: classes.dex */
public final class FaceUILog {
    private static final int FROM_INDEX_TO_REMOVE = 0;
    private static final int MAX_LINES = 2000;
    private static final String TAG = "FaceUILog";
    private static final int TO_INDEX_TO_REMOVE = 200;
    private List<String> mAppLog = new ArrayList();

    public List<String> getAppBackupLog() {
        return this.mAppLog;
    }

    public void cacheAppLog(List<String> logList) {
        if (this.mAppLog.size() >= 2000) {
            List<String> subList = this.mAppLog.subList(0, 200);
            this.mAppLog.removeAll(subList);
        }
        List<String> subList2 = this.mAppLog;
        subList2.addAll(logList);
    }
}

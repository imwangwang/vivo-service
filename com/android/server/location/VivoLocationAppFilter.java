package com.android.server.location;

import com.android.server.location.VivoLocConf;
import com.android.server.net.watchlist.vivonetevolve.careermode.CareerModeConfig;
import com.android.server.wm.VivoDragDropReport;
import com.vivo.common.utils.VLog;
import java.util.HashSet;
import vivo.app.configuration.ContentValuesList;

/* loaded from: classes.dex */
public class VivoLocationAppFilter {
    private static final String TAG = "VivoLocationAppFilter";
    private static VivoLocationAppFilter sInstance;
    private final String PACK_NAME = CareerModeConfig.CONFIG_KEY_PACK_NAME;
    private final String ID = VivoDragDropReport.REPORT_ID_KEY;
    private final String VB = "bl--";
    private final Object mLock = new Object();
    private HashSet<String> mBlackSet = new HashSet<>();

    public static synchronized VivoLocationAppFilter getInstance() {
        if (sInstance == null) {
            sInstance = new VivoLocationAppFilter();
        }
        return sInstance;
    }

    private VivoLocationAppFilter() {
        VivoLocConf config = VivoLocConf.getInstance();
        config.registerListener(VivoLocConf.APP_FILTER, new VivoLocConf.ContentValuesListChangedListener() { // from class: com.android.server.location.VivoLocationAppFilter$$ExternalSyntheticLambda0
            @Override // com.android.server.location.VivoLocConf.ContentValuesListChangedListener
            public final void onConfigChanged(ContentValuesList contentValuesList) {
                this.f$0.updateSetByJson(contentValuesList);
            }
        });
    }

    public boolean isInBlacklist(String packName) {
        boolean zContains;
        synchronized (this.mLock) {
            zContains = this.mBlackSet.contains(packName);
        }
        return zContains;
    }

    public boolean addToBlacklist(String packName) {
        boolean zAdd;
        synchronized (this.mLock) {
            zAdd = this.mBlackSet.add(packName);
        }
        return zAdd;
    }

    public boolean removeFromBlacklist(String packName) {
        boolean zRemove;
        synchronized (this.mLock) {
            zRemove = this.mBlackSet.remove(packName);
        }
        return zRemove;
    }

    public int size() {
        int size;
        synchronized (this.mLock) {
            size = this.mBlackSet.size();
        }
        return size;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateSetByJson(ContentValuesList list) {
        synchronized (this.mLock) {
            this.mBlackSet.clear();
            int index = 1;
            while (true) {
                int index2 = index + 1;
                String packageName = list.getValue("pkg" + index);
                if (packageName != null) {
                    this.mBlackSet.add(packageName);
                }
                if (packageName != null) {
                    index = index2;
                } else {
                    VLog.d(TAG, "bl--Update configuration done. size:" + String.valueOf(size()));
                }
            }
        }
    }
}

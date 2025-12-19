package com.android.server.am.firewall;

import android.content.Context;
import android.database.ContentObserver;
import android.net.Uri;
import android.os.Handler;
import android.provider.Settings;
import android.text.TextUtils;
import com.android.server.gamemodeIndicator.AnimationUtils;
import com.android.server.wm.VivoWmsFoldUiUtil;
import java.util.ArrayList;
import java.util.Iterator;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoXspaceBgStartController {
    public static final String SETTINGS_XSPACE_LAUNCHER_KEY = "xspace_launcher_status";
    public static final String SETTINGS_XSPACE_PKGS_KEY = "xspace_process_keep_list";
    public static final String TAG = "VivoXspaceBgStartController";
    private Context mContext;
    private Handler mHandler;
    private ArrayList<AppUidInfo> mXspacePkgList = new ArrayList<>();
    private boolean mXspaceLauncher = false;

    public VivoXspaceBgStartController(Context context, Handler handler) {
        this.mContext = context;
        this.mHandler = handler;
    }

    public boolean isAllowXSpaceAppBgStart(String pkg, int uid) {
        if (this.mXspaceLauncher) {
            return true;
        }
        Iterator<AppUidInfo> it = this.mXspacePkgList.iterator();
        while (it.hasNext()) {
            AppUidInfo info = it.next();
            if (uid == info.mUid && TextUtils.equals(pkg, info.mPkgName)) {
                log("isAllowXSpaceAppBgStart return false, pkg:" + pkg + ", uid:" + uid);
                return false;
            }
        }
        return true;
    }

    public void registerObserver() {
        this.mHandler.postDelayed(new Runnable() { // from class: com.android.server.am.firewall.VivoXspaceBgStartController.1
            @Override // java.lang.Runnable
            public void run() {
                try {
                    VivoXspaceBgStartController.this.log("start registerObserver");
                    VivoXspaceBgStartController.this.mContext.getContentResolver().registerContentObserver(Settings.Secure.getUriFor("xspace_launcher_status"), true, VivoXspaceBgStartController.this.new SettingsDBObserver(VivoXspaceBgStartController.this.mHandler));
                    VivoXspaceBgStartController.this.mContext.getContentResolver().registerContentObserver(Settings.Secure.getUriFor(VivoXspaceBgStartController.SETTINGS_XSPACE_PKGS_KEY), true, VivoXspaceBgStartController.this.new SettingsDBObserver(VivoXspaceBgStartController.this.mHandler));
                    VivoXspaceBgStartController.this.getXSpaceAppList();
                } catch (Exception e) {
                    VivoXspaceBgStartController.this.log("registerObserver exp " + e.toString());
                }
            }
        }, AnimationUtils.DURATION_AUTO_SHALLOW);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void getXSpaceAppList() {
        try {
            this.mXspacePkgList.clear();
            this.mXspaceLauncher = Settings.Secure.getInt(this.mContext.getContentResolver(), "xspace_launcher_status", 0) == 1;
            String appsInfo = Settings.Secure.getString(this.mContext.getContentResolver(), SETTINGS_XSPACE_PKGS_KEY);
            log("getXSpaceAppList: " + appsInfo + ", mXspaceLauncher:" + this.mXspaceLauncher);
            if (TextUtils.isEmpty(appsInfo)) {
                return;
            }
            String[] pkgUids = appsInfo.split(";");
            for (String temp : pkgUids) {
                String[] pkgUid = temp.split(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
                this.mXspacePkgList.add(new AppUidInfo(pkgUid[0], Integer.valueOf(pkgUid[1]).intValue()));
            }
        } catch (Exception e) {
            log("getXSpaceAppList e: " + e);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void log(String info) {
        VSlog.d(TAG, info);
    }

    class SettingsDBObserver extends ContentObserver {
        public SettingsDBObserver(Handler handler) {
            super(handler);
        }

        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange, Uri uri) {
            VivoXspaceBgStartController.this.log("settings changed uid: " + uri);
            VivoXspaceBgStartController.this.mHandler.postDelayed(new Runnable() { // from class: com.android.server.am.firewall.VivoXspaceBgStartController.SettingsDBObserver.1
                @Override // java.lang.Runnable
                public void run() {
                    VivoXspaceBgStartController.this.getXSpaceAppList();
                }
            }, 500L);
        }
    }

    class AppUidInfo {
        String mPkgName;
        int mUid;

        public AppUidInfo(String pkgName, int uid) {
            this.mPkgName = pkgName;
            this.mUid = uid;
        }
    }
}

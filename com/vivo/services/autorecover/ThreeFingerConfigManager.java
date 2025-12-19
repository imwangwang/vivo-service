package com.vivo.services.autorecover;

import android.content.BroadcastReceiver;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.database.Cursor;
import android.net.Uri;
import android.text.TextUtils;
import android.util.FtFeature;
import com.android.server.UnifiedConfigThread;
import com.android.server.policy.VivoPolicyUtil;
import com.android.server.wm.VivoDragDropReport;
import com.android.server.wm.WindowState;
import com.vivo.common.utils.VLog;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.Iterator;
import org.xmlpull.v1.XmlPullParser;
import org.xmlpull.v1.XmlPullParserException;
import org.xmlpull.v1.XmlPullParserFactory;

/* loaded from: classes.dex */
public class ThreeFingerConfigManager {
    private static final String ATTR_PACKAGE_NAME = "packagename";
    private static final String ATTR_TITLE = "title";
    private static final String CONFIG_IDENTIFIER_THREE_FINGER = "three_finger_config";
    private static final String CONFIG_MODULE_NAME_THREE_FINGER = "ThreeFingerGestureConfg";
    private static final String CONFIG_TYPE = "1";
    private static final String CONFIG_UPDATE_ACTION = "com.vivo.daemonService.unifiedconfig.update_finish_broadcast_ThreeFingerGestureConfg";
    private static final String CONFIG_URI = "content://com.vivo.abe.unifiedconfig.provider/configs";
    private static final String CONFIG_VERSION = "1.0";
    private static boolean FEATURE_ENABLE = true;
    private static final String TAG = "ThreeFingerConfigManager";
    private static final String TAG_DISABLE_DURING_GAME = "disableduringgame";
    private static final String TAG_ITEM = "item";
    private final SystemAutoRecoverService mService;
    private final ArrayList<WindowInfo> mNotInterceptApps = new ArrayList<>();
    private boolean mDisableInterceptDuringGame = true;
    private final BroadcastReceiver mReceiver = new BroadcastReceiver() { // from class: com.vivo.services.autorecover.ThreeFingerConfigManager.1
        @Override // android.content.BroadcastReceiver
        public void onReceive(Context context, Intent intent) {
            if (ThreeFingerConfigManager.CONFIG_UPDATE_ACTION.equals(intent.getAction())) {
                VLog.d(ThreeFingerConfigManager.TAG, "onReceive CONFIG_UPDATE_ACTION");
                UnifiedConfigThread.getHandler().post(ThreeFingerConfigManager.this.mReadConfigRunnable);
            }
        }
    };
    private final Runnable mReadConfigRunnable = new Runnable() { // from class: com.vivo.services.autorecover.ThreeFingerConfigManager.2
        @Override // java.lang.Runnable
        public void run() {
            ThreeFingerConfigManager.this.readConfig("content://com.vivo.abe.unifiedconfig.provider/configs", ThreeFingerConfigManager.CONFIG_MODULE_NAME_THREE_FINGER, "1");
        }
    };

    public ThreeFingerConfigManager(SystemAutoRecoverService service) {
        this.mService = service;
    }

    public void systemReady() {
        FEATURE_ENABLE = FtFeature.isFeatureSupport("vivo.opt.input.threefinger");
        registerBroadcast();
        UnifiedConfigThread.getHandler().postDelayed(this.mReadConfigRunnable, 60000L);
    }

    public boolean shouldDisablePilferPointers(String callingPackage, WindowState focusWindow) {
        if (!FEATURE_ENABLE) {
            VLog.d(TAG, "Three finger gesture opt feature disabled!");
            return false;
        }
        if (VivoPolicyUtil.IS_LOG_OPEN) {
            VLog.d(TAG, "shouldDisablePilferPointers mIsGameMode = " + this.mService.isGameMode() + ", mDisableInterceptDuringGame = " + this.mDisableInterceptDuringGame + ", callingPackage = " + callingPackage + ", focusWindow = " + focusWindow);
        }
        if (TextUtils.isEmpty(callingPackage) || "com.vivo.smartmultiwindow".equals(callingPackage)) {
            return shouldDisablePilferPointers(focusWindow);
        }
        return false;
    }

    public boolean shouldDisablePilferPointers(WindowState focusWindow) {
        if (focusWindow == null) {
            return false;
        }
        String focusPackage = focusWindow.getOwningPackage();
        String focusWindowTitle = focusWindow.getAttrs().getTitle().toString();
        if (this.mService.isGameMode() && this.mDisableInterceptDuringGame) {
            return true;
        }
        synchronized (this.mNotInterceptApps) {
            Iterator<WindowInfo> it = this.mNotInterceptApps.iterator();
            while (it.hasNext()) {
                WindowInfo windowInfo = it.next();
                if (windowInfo.mWindowTitle == null) {
                    if (windowInfo.mPackageName.equals(focusPackage)) {
                        return true;
                    }
                } else if (windowInfo.mPackageName.equals(focusPackage) && focusWindowTitle.contains(windowInfo.mWindowTitle)) {
                    return true;
                }
            }
            return false;
        }
    }

    private void registerBroadcast() {
        IntentFilter filter = new IntentFilter();
        filter.addAction(CONFIG_UPDATE_ACTION);
        this.mService.getContext().registerReceiver(this.mReceiver, filter, 4);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void readConfig(String uri, String moduleName, String type) {
        VLog.d(TAG, "readConfig");
        ContentResolver resolver = this.mService.getContext().getContentResolver();
        String[] selectionArgs = {moduleName, type, "1.0"};
        Cursor cursor = null;
        try {
            try {
                cursor = resolver.query(Uri.parse(uri), null, null, selectionArgs, null);
                if (cursor != null && cursor.moveToFirst()) {
                    while (!cursor.isAfterLast()) {
                        String fileId = cursor.getString(cursor.getColumnIndex(VivoDragDropReport.REPORT_ID_KEY));
                        String targetIdentifier = cursor.getString(cursor.getColumnIndex("identifier"));
                        String fileVersion = cursor.getString(cursor.getColumnIndex("fileversion"));
                        byte[] fileContent = cursor.getBlob(cursor.getColumnIndex("filecontent"));
                        String contents = new String(fileContent, "UTF-8");
                        VLog.d(TAG, "init Config  fileId:" + fileId + " identified:" + targetIdentifier + " fileVersion:" + fileVersion + " \n" + contents);
                        if (CONFIG_IDENTIFIER_THREE_FINGER.equals(targetIdentifier) && !TextUtils.isEmpty(contents)) {
                            parseConfig(contents);
                        }
                        cursor.moveToNext();
                    }
                }
                if (cursor == null) {
                    return;
                }
            } catch (Exception e) {
                VLog.e(TAG, "OPEN DB!!! e=" + e);
                if (cursor == null) {
                    return;
                }
            }
            cursor.close();
        } catch (Throwable th) {
            if (cursor != null) {
                cursor.close();
            }
            throw th;
        }
    }

    private void parseConfig(String contents) throws IOException {
        if (TextUtils.isEmpty(contents)) {
            VLog.w(TAG, "parse config, content is empty. " + contents);
            return;
        }
        VLog.d(TAG, "parse config from str\n " + contents);
        ByteArrayInputStream inputStream = new ByteArrayInputStream(contents.getBytes());
        try {
            try {
                try {
                    XmlPullParserFactory pullFactory = XmlPullParserFactory.newInstance();
                    XmlPullParser parser = pullFactory.newPullParser();
                    parser.setInput(inputStream, "utf-8");
                    ArrayList<WindowInfo> notInterceptApps = new ArrayList<>();
                    for (int eventCode = parser.getEventType(); eventCode != 1; eventCode = parser.next()) {
                        switch (eventCode) {
                            case 2:
                                String name = parser.getName();
                                if (TAG_ITEM.equals(name)) {
                                    String packageName = parser.getAttributeValue(null, ATTR_PACKAGE_NAME);
                                    String windowTitle = parser.getAttributeValue(null, ATTR_TITLE);
                                    WindowInfo windowInfo = new WindowInfo(packageName, windowTitle);
                                    VLog.d(TAG, "not intercept touch app = " + windowInfo);
                                    notInterceptApps.add(windowInfo);
                                    break;
                                } else if (TAG_DISABLE_DURING_GAME.equals(name)) {
                                    parser.next();
                                    this.mDisableInterceptDuringGame = safeBoolean(parser.getText(), true);
                                    VLog.d(TAG, "mDisableInterceptDuringGame = " + this.mDisableInterceptDuringGame);
                                    break;
                                } else {
                                    break;
                                }
                        }
                    }
                    synchronized (this.mNotInterceptApps) {
                        this.mNotInterceptApps.clear();
                        this.mNotInterceptApps.addAll(notInterceptApps);
                    }
                    inputStream.close();
                } catch (IOException | XmlPullParserException e) {
                    e.printStackTrace();
                    inputStream.close();
                }
            } catch (Throwable th) {
                try {
                    inputStream.close();
                } catch (Exception e2) {
                    e2.printStackTrace();
                }
                throw th;
            }
        } catch (Exception e3) {
            e3.printStackTrace();
        }
    }

    private static boolean safeBoolean(String val, boolean defValue) {
        return TextUtils.isEmpty(val) ? defValue : Boolean.parseBoolean(val);
    }

    class WindowInfo {
        String mPackageName;
        String mWindowTitle;

        public WindowInfo(String packageName, String windowTitle) {
            this.mPackageName = packageName;
            this.mWindowTitle = windowTitle;
        }

        public String toString() {
            return "WindowInfo{ packageName = " + this.mPackageName + ",  title = " + this.mWindowTitle + "}";
        }
    }

    public void dump(String prefix, PrintWriter pw) {
        pw.println(prefix + TAG);
        String prefix2 = prefix + "  ";
        pw.println(prefix2 + "FEATURE_ENABLE = " + FEATURE_ENABLE);
        pw.println(prefix2 + "mDisableInterceptDuringGame = " + this.mDisableInterceptDuringGame);
        String prefix3 = prefix2 + "  ";
        synchronized (this.mNotInterceptApps) {
            Iterator<WindowInfo> it = this.mNotInterceptApps.iterator();
            while (it.hasNext()) {
                WindowInfo windowInfo = it.next();
                pw.println(prefix3 + windowInfo);
            }
        }
    }
}

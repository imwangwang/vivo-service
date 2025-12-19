package com.android.server.pm;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Handler;
import android.util.Xml;
import com.android.server.display.common.config.LcmContext;
import com.android.server.multilandswin.VivoMultiLandsConstants;
import java.io.File;
import java.io.FileReader;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import libcore.io.IoUtils;
import org.xmlpull.v1.XmlPullParser;
import org.xmlpull.v1.XmlPullParserException;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class App32CompatibleHelper {
    private static final String CONFIG_BBKCORE_FILE_PATH = "/data/bbkcore/zygote_hbt_bbk_1.0.xml";
    public static final int CONFIG_CHANGED_REASON_INIT = 1;
    public static final int CONFIG_CHANGED_REASON_PUSH = 2;
    private static final String CONFIG_DEFAULT_FILE_PATH = "/system/etc/app32_hbt_default_config.xml";
    private static final String TAG = "App32CompatibleHelper";
    private static final Object mLock = new Object();
    private static final HashSet<String> mPkgWhiteList = new HashSet<>();
    private static boolean mIsWhitlistOff = false;

    App32CompatibleHelper(Context context, Handler handler) throws XmlPullParserException {
        loadList(1);
        context.registerReceiver(new AnonymousClass1(handler), new IntentFilter("com.vivo.daemonService.unifiedconfig.update_finish_broadcast_zygote_hbt"), 2);
    }

    /* renamed from: com.android.server.pm.App32CompatibleHelper$1, reason: invalid class name */
    class AnonymousClass1 extends BroadcastReceiver {
        final /* synthetic */ Handler val$handler;

        AnonymousClass1(Handler handler) {
            this.val$handler = handler;
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onReceive$0() throws XmlPullParserException {
            App32CompatibleHelper.this.loadList(2);
        }

        @Override // android.content.BroadcastReceiver
        public void onReceive(Context context, Intent intent) {
            this.val$handler.post(new Runnable() { // from class: com.android.server.pm.App32CompatibleHelper$1$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() throws XmlPullParserException {
                    this.f$0.lambda$onReceive$0();
                }
            });
        }
    }

    private static class XmlPath extends ArrayList<String> {
        private XmlPath() {
        }

        public void backward() {
            remove(size() - 1);
        }

        public void forward(String tagName) {
            add(tagName);
        }

        @Override // java.util.AbstractCollection
        public String toString() {
            String prefix = "";
            StringBuilder builder = new StringBuilder();
            Iterator<String> it = iterator();
            while (it.hasNext()) {
                String tag = it.next();
                builder.append(prefix);
                prefix = LcmContext.LCM_JSON_DELIMITER_OBJ;
                builder.append(tag);
            }
            return builder.toString();
        }
    }

    private int parseVersion(String filename) throws XmlPullParserException {
        File listFile = new File(filename);
        if (!listFile.exists()) {
            return -1;
        }
        XmlPullParser parser = Xml.newPullParser();
        FileReader inFile = null;
        try {
            inFile = new FileReader(listFile);
            parser.setInput(inFile);
            while (parser.getEventType() != 1) {
                try {
                    if (parser.getEventType() == 2 && VivoMultiLandsConstants.CLIENT_CONFIG.equals(parser.getName())) {
                        return Integer.parseInt(parser.getAttributeValue(null, "version"));
                    }
                    parser.next();
                } catch (Exception e) {
                    VSlog.e(TAG, "Parse config failed.", e);
                    return -1;
                } finally {
                    IoUtils.closeQuietly(inFile);
                }
            }
            return -1;
        } catch (Exception e2) {
            VSlog.e(TAG, "Setup input stream failed.", e2);
            return -1;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void loadList(int reason) throws XmlPullParserException {
        VSlog.d(TAG, "loadlist:" + reason);
        String fileToUse = CONFIG_DEFAULT_FILE_PATH;
        int defConfVersion = parseVersion(CONFIG_DEFAULT_FILE_PATH);
        int bbkConfVersion = parseVersion(CONFIG_BBKCORE_FILE_PATH);
        if (defConfVersion == -1 && bbkConfVersion == -1) {
            VSlog.e(TAG, "ERROR: def=" + defConfVersion + " bbkV=" + bbkConfVersion);
            return;
        }
        if (defConfVersion < bbkConfVersion) {
            fileToUse = CONFIG_BBKCORE_FILE_PATH;
            VSlog.d(TAG, "def=" + defConfVersion + " bbkV=" + bbkConfVersion + " use bbk config");
        }
        if (bbkConfVersion == 99999) {
            mIsWhitlistOff = true;
            return;
        }
        mIsWhitlistOff = false;
        XmlPullParser parser = Xml.newPullParser();
        FileReader inFile = null;
        try {
            inFile = new FileReader(new File(fileToUse));
            parser.setInput(inFile);
            HashSet<String> groupConfigs = new HashSet<>();
            try {
                XmlPath path = new XmlPath();
                while (parser.getEventType() != 1) {
                    if (parser.getEventType() == 2) {
                        path.forward(parser.getName());
                        if ("config.app32_white_list.package".equals(path.toString())) {
                            String pkg_name = parser.getAttributeValue(null, "name");
                            groupConfigs.add(pkg_name);
                            if (PackageManagerService.DEBUG_FOR_ALL) {
                                VSlog.d(TAG, "white app32:" + pkg_name);
                            }
                        }
                    } else if (parser.getEventType() == 3) {
                        path.backward();
                    }
                    parser.next();
                }
                IoUtils.closeQuietly(inFile);
                synchronized (mLock) {
                    mPkgWhiteList.clear();
                    mPkgWhiteList.addAll(groupConfigs);
                }
            } catch (Exception e) {
                VSlog.e(TAG, "Parse config failed.", e);
            } finally {
                IoUtils.closeQuietly(inFile);
            }
        } catch (Exception e2) {
            VSlog.e(TAG, "Setup input stream failed.", e2);
        }
    }

    public boolean checkPackageName(String packageName) {
        boolean z;
        synchronized (mLock) {
            z = mIsWhitlistOff || mPkgWhiteList.contains(packageName);
        }
        return z;
    }
}

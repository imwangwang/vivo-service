package com.android.server.wm;

import android.content.BroadcastReceiver;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.os.FtBuild;
import android.os.Handler;
import android.text.TextUtils;
import android.util.FtFeature;
import com.android.server.UnifiedConfigThread;
import com.android.server.notification.NotificationBadBehaviorManager;
import com.android.server.notification.NotificationManagerService;
import com.vivo.services.backup.util.VivoBackupCommonUtil;
import com.vivo.services.vpivot.utils.PivotConstant;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.SAXException;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class AlertWindowNotificationController {
    private static final String ACTION_UPDATE_CONFIG_CENTER = "com.vivo.daemonService.unifiedconfig.update_finish_broadcast_PermissionManager";
    private static final String IDENTIFY = "bgstart_floatwindow";
    private static final String TAG = "AlertWindowNotificationController";
    private static final String TAG_ALLOWED_APPS = "allowed_apps";
    private static final String TAG_FLOATING_WINDOW_APPS = "floatwindow-apps";
    private static final String TAG_ITEM = "item";
    private static final String TAG_NOT_SHOWING_APPS = "not_showing_apps";
    private static final int UPDATE_WHITE_LIST_WHEN_BOOT_DELAY = 30000;
    private Context mContext;
    private Handler mIoHandler;
    private static final Uri UNIFIED_CONFIG_CENTER_URI = Uri.parse(NotificationBadBehaviorManager.CONFIGSYSTEM_URI);
    private static final boolean FEATURE_ENABLED = FtFeature.isFeatureSupport("vivo.opt.notification.alertwindow");
    private ArrayList<String> mWhiteList = new ArrayList<>();
    private Runnable mUpdateWhiteListRunnable = new Runnable() { // from class: com.android.server.wm.AlertWindowNotificationController.1
        @Override // java.lang.Runnable
        public void run() throws ParserConfigurationException, SAXException, IOException {
            if (NotificationManagerService.DBG) {
                VSlog.d(AlertWindowNotificationController.TAG, "run update white list");
            }
            AlertWindowNotificationController.this.updateWhiteList();
        }
    };

    public AlertWindowNotificationController(Context context) {
        this.mContext = context;
        registerBroadcast();
        this.mIoHandler = UnifiedConfigThread.getHandler();
        if (!FtBuild.isOverSeas()) {
            String[] mDefaultList = {"com.tencent.mm", "com.letv.android.client", "com.xunlei.kankan", "com.sds.android.ttpod", "com.tencent.qqmusic", "com.netease.cloudmusic", "com.ting.mp3.android", "cn.kuwo.player", "com.kugou.android", "com.baidu.BaiduMap", "cmb.pb", "my.maya.android", "com.feiliao.flipchat.android", "com.xunmeng.merchant", "com.xunmeng.pinduoduo", PivotConstant.PKG_AI_COPILOT};
            this.mWhiteList.addAll(Arrays.asList(mDefaultList));
        }
    }

    public void systemReady() {
        this.mIoHandler.postDelayed(this.mUpdateWhiteListRunnable, VivoBackupCommonUtil.TIMEOUT_MONITOR_INTERVAL);
    }

    public boolean shouldShowNotification(String pkg) {
        if (FEATURE_ENABLED) {
            synchronized (this) {
                return !this.mWhiteList.contains(pkg);
            }
        }
        return true;
    }

    private void registerBroadcast() {
        IntentFilter filter = new IntentFilter();
        filter.addAction(ACTION_UPDATE_CONFIG_CENTER);
        this.mContext.registerReceiver(new BroadcastReceiver() { // from class: com.android.server.wm.AlertWindowNotificationController.2
            @Override // android.content.BroadcastReceiver
            public void onReceive(Context context, Intent intent) {
                if (AlertWindowNotificationController.ACTION_UPDATE_CONFIG_CENTER.equals(intent.getAction())) {
                    if (NotificationManagerService.DBG) {
                        VSlog.d(AlertWindowNotificationController.TAG, "receive ACTION_UPDATE_CONFIG_CENTER");
                    }
                    Bundle extra = intent.getExtras();
                    String[] identifiers = (String[]) extra.get("identifiers");
                    if (identifiers != null && identifiers.length > 0) {
                        for (String identify : identifiers) {
                            if (AlertWindowNotificationController.IDENTIFY.equals(identify)) {
                                AlertWindowNotificationController.this.mIoHandler.removeCallbacks(AlertWindowNotificationController.this.mUpdateWhiteListRunnable);
                                AlertWindowNotificationController.this.mIoHandler.post(AlertWindowNotificationController.this.mUpdateWhiteListRunnable);
                                return;
                            }
                        }
                    }
                }
            }
        }, filter, 2);
    }

    private String getContentFromConfigCenter() {
        StringBuffer content = new StringBuffer();
        ContentResolver resolver = this.mContext.getContentResolver();
        String[] selectionArgs = {"PermissionManager", "1", "201609231546", IDENTIFY};
        Cursor cursor = null;
        int id = 0;
        String targetIdentifier = "";
        String fileVersion = "";
        try {
            try {
                cursor = resolver.query(UNIFIED_CONFIG_CENTER_URI, null, null, selectionArgs, null);
                if (cursor != null) {
                    while (cursor.moveToNext()) {
                        id = cursor.getInt(0);
                        targetIdentifier = cursor.getString(1);
                        fileVersion = cursor.getString(2);
                        byte[] filecontent = cursor.getBlob(3);
                        content.append(new String(filecontent));
                    }
                } else {
                    VSlog.i(TAG, "cursor is null, lock failed, continue checking for update!");
                }
            } catch (Exception e) {
                VSlog.i(TAG, "open database error!");
                e.printStackTrace();
                if (0 != 0) {
                }
            }
            if (NotificationManagerService.DBG) {
                VSlog.d(TAG, "id is : " + id + " ; targetIdentifier is : " + targetIdentifier + " ; fileVersion is : " + fileVersion + " ; content is : " + content.toString());
            }
            return content.toString();
        } finally {
            if (0 != 0) {
                cursor.close();
            }
        }
    }

    public void updateWhiteList() throws ParserConfigurationException, SAXException, IOException {
        ArrayList<String> resultNotDecrypt = new ArrayList<>();
        NodeList allowedNodeList = getNodeList(TAG_ALLOWED_APPS);
        NodeList notShowNodeList = getNodeList(TAG_NOT_SHOWING_APPS);
        addNodeListToArray(allowedNodeList, resultNotDecrypt);
        addNodeListToArray(notShowNodeList, resultNotDecrypt);
        ArrayList<String> result = new ArrayList<>();
        Iterator<String> it = resultNotDecrypt.iterator();
        while (it.hasNext()) {
            String string = it.next();
            result.add(AlertWindowWhiteListCryUtils.decrypt(string));
        }
        if (NotificationManagerService.DBG) {
            VSlog.d(TAG, "get config file content is : " + result.toString());
        }
        synchronized (this) {
            if (!result.isEmpty()) {
                this.mWhiteList.clear();
                this.mWhiteList.addAll(result);
                this.mWhiteList.add(PivotConstant.PKG_AI_COPILOT);
            }
        }
    }

    private void addNodeListToArray(NodeList nodeList, ArrayList<String> outArrayList) {
        if (nodeList != null) {
            int len = nodeList.getLength();
            for (int i = 0; i < len; i++) {
                Node n = nodeList.item(i);
                try {
                    if (n.getNodeName().equals(TAG_ITEM)) {
                        outArrayList.add(n.getFirstChild().getNodeValue());
                    }
                } catch (Exception e) {
                    VSlog.e(TAG, "getConfigList error please check config file " + e.getMessage());
                }
            }
        }
    }

    private NodeList getNodeList(String queryNode) throws ParserConfigurationException, SAXException, IOException {
        int index = 0;
        String content = getContentFromConfigCenter();
        if (TextUtils.isEmpty(content)) {
            return null;
        }
        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            DocumentBuilder builder = factory.newDocumentBuilder();
            Document doc = builder.parse(new ByteArrayInputStream(content.getBytes()));
            Element rootElement = doc.getDocumentElement();
            NodeList firstItems = rootElement.getElementsByTagName(queryNode);
            int lenSt = firstItems.getLength();
            while (index < lenSt && !firstItems.item(index).getParentNode().getNodeName().equals(TAG_FLOATING_WINDOW_APPS)) {
                index++;
            }
            if (index == lenSt) {
                return null;
            }
            NodeList nl = firstItems.item(index).getChildNodes();
            return nl;
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }
}

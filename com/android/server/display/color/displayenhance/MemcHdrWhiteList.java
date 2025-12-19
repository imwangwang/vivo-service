package com.android.server.display.color.displayenhance;

import android.content.Context;
import android.content.res.Resources;
import android.os.FtBuild;
import android.os.SystemProperties;
import android.util.Xml;
import com.android.server.am.firewall.VivoFirewall;
import com.android.server.display.common.config.LcmProperty;
import com.android.server.display.common.utils.VivoLcmUtils;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import org.xmlpull.v1.XmlPullParser;
import org.xmlpull.v1.XmlPullParserException;
import vivo.app.VivoFrameworkFactory;
import vivo.app.configuration.AbsConfigurationManager;
import vivo.app.configuration.ConfigurationObserver;
import vivo.app.configuration.RawFileContent;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class MemcHdrWhiteList {
    static final String TAG = "MemcHdrWhiteList";
    public static final String WHITE_LIST_FILE_PATH = "/data/bbkcore/displayenhance_white_list_2.0.xml";
    private static volatile MemcHdrWhiteList sMemcHdrWhiteList = null;
    private Context mContext;
    private boolean DBG = SystemProperties.getBoolean(LcmProperty.DISPLAY_ENHANCE_DEBUG, false);
    private HashMap<String, HashMap<String, String>> mPackageWhiteListMap = new HashMap<>();
    private ArrayList<WhiteListUpdataeListener> mWhiteListUpdataeListeners = new ArrayList<>();
    private AbsConfigurationManager mCMSmanager = null;
    private RawFileContent mRawFileContent = null;
    private String mFileContent = null;
    private boolean mAppInfoPasered = false;

    public interface WhiteListUpdataeListener {
        void updateWhiteList(HashMap<String, HashMap<String, String>> map);
    }

    private MemcHdrWhiteList(Context context) {
        this.mContext = context;
        initCMSmanager();
        getFileContent();
    }

    private void initCMSmanager() {
        this.mCMSmanager = VivoFrameworkFactory.getFrameworkFactoryImpl().getConfigurationManager();
        if (this.mCMSmanager != null) {
            this.mRawFileContent = this.mCMSmanager.getRawFileContent(WHITE_LIST_FILE_PATH);
            this.mCMSmanager.registerObserver(this.mRawFileContent, new ConfigurationObserver() { // from class: com.android.server.display.color.displayenhance.MemcHdrWhiteList.1
                public void onConfigChange(String file, String name) {
                    MemcHdrWhiteList.this.mAppInfoPasered = false;
                    MemcHdrWhiteList.this.getFileContent();
                    MemcHdrWhiteList.this.mPackageWhiteListMap = new HashMap();
                    MemcHdrWhiteList.this.parserAppInfo();
                    for (int i = 0; i < MemcHdrWhiteList.this.mWhiteListUpdataeListeners.size(); i++) {
                        WhiteListUpdataeListener listener = (WhiteListUpdataeListener) MemcHdrWhiteList.this.mWhiteListUpdataeListeners.get(i);
                        listener.updateWhiteList(MemcHdrWhiteList.this.mPackageWhiteListMap);
                    }
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void getFileContent() {
        if (this.mCMSmanager != null) {
            try {
                this.mRawFileContent = this.mCMSmanager.getRawFileContent(WHITE_LIST_FILE_PATH);
                if (this.mRawFileContent != null) {
                    this.mFileContent = this.mRawFileContent.getFileContent();
                }
            } catch (Exception e) {
                VivoLcmUtils.printStackTrace(e);
            }
        }
    }

    public static MemcHdrWhiteList getInstance(Context context) {
        if (sMemcHdrWhiteList == null) {
            synchronized (MemcHdrWhiteList.class) {
                if (sMemcHdrWhiteList == null) {
                    sMemcHdrWhiteList = new MemcHdrWhiteList(context);
                }
            }
        }
        return sMemcHdrWhiteList;
    }

    public synchronized HashMap<String, HashMap<String, String>> parserAppInfo() {
        if (this.mAppInfoPasered) {
            return this.mPackageWhiteListMap;
        }
        try {
            XmlPullParser xmlParser = getWhiteList();
            if (xmlParser != null) {
                try {
                    HashMap<String, String> activityWhiteListMap = null;
                    if (this.DBG) {
                        VSlog.d(TAG, "loadFrcCtrlInfo start");
                    }
                    for (int event = xmlParser.getEventType(); event != 1; event = xmlParser.next()) {
                        switch (event) {
                            case 2:
                                if ("package".equals(xmlParser.getName())) {
                                    String pkg = xmlParser.getAttributeValue(0);
                                    if (this.DBG) {
                                        VSlog.i(TAG, "<<<== package : " + pkg + " ==>>>");
                                    }
                                    activityWhiteListMap = new HashMap<>();
                                    this.mPackageWhiteListMap.put(pkg, activityWhiteListMap);
                                    break;
                                } else if (VivoFirewall.TYPE_ACTIVITY.equals(xmlParser.getName())) {
                                    String activity = xmlParser.getAttributeValue(0);
                                    String memcChannel = xmlParser.nextText();
                                    if (this.DBG) {
                                        VSlog.i(TAG, "activity : " + activity + ", memcChannel: " + memcChannel);
                                    }
                                    if (activityWhiteListMap != null) {
                                        activityWhiteListMap.put(activity, memcChannel);
                                    }
                                    break;
                                } else {
                                    break;
                                }
                        }
                    }
                    if (this.DBG) {
                        VSlog.d(TAG, "loadFrcCtrlInfo end");
                    }
                    this.mAppInfoPasered = true;
                } catch (XmlPullParserException e) {
                    VivoLcmUtils.printStackTrace(e);
                }
            }
        } catch (Resources.NotFoundException e2) {
            VivoLcmUtils.printStackTrace(e2);
        } catch (IOException e3) {
            VivoLcmUtils.printStackTrace(e3);
        }
        return this.mPackageWhiteListMap;
    }

    private XmlPullParser getWhiteList() throws XmlPullParserException, Resources.NotFoundException {
        XmlPullParser xmlParser = null;
        if (this.mFileContent != null) {
            InputStream targetStream = new ByteArrayInputStream(this.mFileContent.getBytes());
            xmlParser = Xml.newPullParser();
            try {
                xmlParser.setInput(targetStream, "utf-8");
            } catch (XmlPullParserException e) {
                VivoLcmUtils.printStackTrace(e);
            }
        }
        if (xmlParser == null) {
            VSlog.d(TAG, "getWhiteList from CMS failed");
            Resources res = this.mContext.getResources();
            if (res != null) {
                if ("vos".equals(FtBuild.getOsName())) {
                    XmlPullParser xmlParser2 = res.getXml(51576851);
                    return xmlParser2;
                }
                XmlPullParser xmlParser3 = res.getXml(51576835);
                return xmlParser3;
            }
            return xmlParser;
        }
        return xmlParser;
    }

    public void setWhiteListUpdataeListener(WhiteListUpdataeListener listener) {
        if (this.mWhiteListUpdataeListeners != null) {
            this.mWhiteListUpdataeListeners.add(listener);
        }
    }
}

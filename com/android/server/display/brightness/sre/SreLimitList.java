package com.android.server.display.brightness.sre;

import android.content.Context;
import android.content.res.Resources;
import android.util.Xml;
import com.android.server.display.common.config.LcmContext;
import com.android.server.display.common.utils.VivoLcmUtils;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import org.xmlpull.v1.XmlPullParser;
import org.xmlpull.v1.XmlPullParserException;
import vivo.app.VivoFrameworkFactory;
import vivo.app.configuration.AbsConfigurationManager;
import vivo.app.configuration.ConfigurationObserver;
import vivo.app.configuration.RawFileContent;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class SreLimitList {
    private static final int DEFAULT_TIMEOUT_ELEC_SRE = 5;
    private static final String HBM_CONFIG_APP = "app";
    private static final String HBM_CONFIG_ELEC_SRE_NODE = "elec_sre_config";
    private static final String HBM_CONFIG_ELEC_SRE_THRESOLD = "lux_thresold";
    private static final String HBM_CONFIG_ELEC_SRE_TIMEOUT = "timeout";
    private static final String HBM_CONFIG_VERSION = "version";
    private static final String HBM_CONFIG_WHITE_LIST = "white_list";
    static final String TAG = "SreLimitList";
    private static volatile SreLimitList mSreLimitList = null;
    private Context mContext;
    private HashMap<String, SrePackageInfo> mPackageMap = new HashMap<>();
    private ArrayList<SreLimitListUpdateListener> mUpdateListeners = new ArrayList<>();
    private AbsConfigurationManager mCMSmanager = null;
    private RawFileContent mRawFileContent = null;
    private String mFileContent = null;
    private boolean mAppInfoPasered = false;
    private HbmConfigInfo mElecSreInfo = null;

    public interface SreLimitListUpdateListener {
        void updateSreLimitList();
    }

    class HbmConfigInfo {
        private int mTimeout = 5;
        private int mThresold = 10000;
        private ArrayList<String> mWhiteList = new ArrayList<>();

        HbmConfigInfo() {
        }

        public void addWhiteListElement(String element) {
            this.mWhiteList.add(element);
        }

        public boolean whiteListContains(String element) {
            return this.mWhiteList.contains(element);
        }

        public void setTimoutValue(int value) {
            this.mTimeout = value;
        }

        public int getTimoutValue() {
            return this.mTimeout;
        }

        public void setThresold(int value) {
            this.mThresold = value;
        }

        public int getThresold() {
            return this.mThresold;
        }
    }

    private SreLimitList(Context context) {
        VSlog.d(TAG, "Create SreLimitList");
        this.mContext = context;
        initCMSmanager();
        getFileContent();
    }

    private void initCMSmanager() {
        this.mCMSmanager = VivoFrameworkFactory.getFrameworkFactoryImpl().getConfigurationManager();
        if (this.mCMSmanager != null) {
            this.mRawFileContent = this.mCMSmanager.getRawFileContent(LcmContext.SRE_LIMIT_LIST_FILE_PATH);
            this.mCMSmanager.registerObserver(this.mRawFileContent, new ConfigurationObserver() { // from class: com.android.server.display.brightness.sre.SreLimitList.1
                public synchronized void onConfigChange(String file, String name) {
                    SreLimitList.this.mAppInfoPasered = false;
                    SreLimitList.this.getFileContent();
                    SreLimitList.this.parserAppInfo();
                    Iterator it = SreLimitList.this.mUpdateListeners.iterator();
                    while (it.hasNext()) {
                        SreLimitListUpdateListener listener = (SreLimitListUpdateListener) it.next();
                        listener.updateSreLimitList();
                    }
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void getFileContent() {
        if (this.mCMSmanager != null) {
            try {
                this.mRawFileContent = this.mCMSmanager.getRawFileContent(LcmContext.SRE_LIMIT_LIST_FILE_PATH);
                if (this.mRawFileContent != null) {
                    this.mFileContent = this.mRawFileContent.getFileContent();
                }
            } catch (Exception e) {
                VSlog.e(TAG, "get file content ERROR, exception: " + e);
                VivoLcmUtils.printStackTrace(e);
            }
        }
    }

    public static SreLimitList getInstance(Context context) {
        if (mSreLimitList == null) {
            synchronized (SreLimitList.class) {
                if (mSreLimitList == null) {
                    mSreLimitList = new SreLimitList(context);
                }
            }
        }
        return mSreLimitList;
    }

    public synchronized void parserAppInfo() {
        VSlog.d(TAG, "parserAppInfo");
        if (this.mAppInfoPasered) {
            return;
        }
        try {
            XmlPullParser xmlParser = getSreLimitList();
            if (xmlParser != null) {
                String text = "0";
                try {
                    VSlog.d(TAG, "loadSreLimitlInfo start");
                    for (int event = xmlParser.getEventType(); event != 1; event = xmlParser.next()) {
                        String tagName = xmlParser.getName();
                        switch (event) {
                            case 2:
                                if (HBM_CONFIG_ELEC_SRE_NODE.equals(tagName)) {
                                    VSlog.i(TAG, "Start to parse node elec_sre_config");
                                    this.mElecSreInfo = new HbmConfigInfo();
                                    break;
                                } else {
                                    break;
                                }
                            case 3:
                                if ("version".equals(tagName)) {
                                    VSlog.i(TAG, "SRE config version " + text);
                                }
                                try {
                                    if (this.mElecSreInfo == null) {
                                        break;
                                    } else if ("timeout".equals(tagName)) {
                                        VSlog.d(TAG, "Node timeout, value " + text);
                                        this.mElecSreInfo.setTimoutValue(Integer.parseInt(text));
                                        break;
                                    } else if (HBM_CONFIG_WHITE_LIST.equals(tagName)) {
                                        VSlog.d(TAG, "Node white_list");
                                        break;
                                    } else if (HBM_CONFIG_APP.equals(tagName)) {
                                        VSlog.d(TAG, "Node app, value " + text);
                                        this.mElecSreInfo.addWhiteListElement(text);
                                        break;
                                    } else if (HBM_CONFIG_ELEC_SRE_THRESOLD.equals(tagName)) {
                                        VSlog.d(TAG, "Node lux_thresold, value " + text);
                                        this.mElecSreInfo.setThresold(Integer.parseInt(text));
                                        break;
                                    } else {
                                        break;
                                    }
                                } catch (Exception e) {
                                    VSlog.e(TAG, "parserAppInfo error, exception: " + e);
                                    VivoLcmUtils.printStackTrace(e);
                                    break;
                                }
                            case 4:
                                text = xmlParser.getText();
                                break;
                        }
                    }
                    VSlog.d(TAG, "loadSreLimitlInfo end");
                    this.mAppInfoPasered = true;
                } catch (XmlPullParserException e2) {
                    VSlog.e(TAG, "parse sre limit info failed, exception: " + e2);
                    VivoLcmUtils.printStackTrace(e2);
                }
            }
        } catch (Resources.NotFoundException e3) {
            VSlog.e(TAG, "parse sre limit info failed, exception: " + e3);
            VivoLcmUtils.printStackTrace(e3);
        } catch (IOException e4) {
            VSlog.e(TAG, "parse sre limit xml failed, exception: " + e4);
            VivoLcmUtils.printStackTrace(e4);
        }
    }

    public boolean getElecSreWhiteListContains(String element) {
        if (this.mElecSreInfo == null) {
            return false;
        }
        boolean status = this.mElecSreInfo.whiteListContains(element);
        return status;
    }

    public int getTimeoutValue() {
        int value = 5;
        if (this.mElecSreInfo != null) {
            value = this.mElecSreInfo.getTimoutValue();
        }
        VSlog.d(TAG, "get timeout value " + value);
        return value;
    }

    public int getThresold() {
        int value = 10000;
        if (this.mElecSreInfo != null) {
            value = this.mElecSreInfo.getThresold();
        }
        VSlog.d(TAG, "get thresold lux value " + value);
        return value;
    }

    private XmlPullParser getSreLimitList() throws XmlPullParserException, Resources.NotFoundException {
        XmlPullParser xmlParser = null;
        if (this.mFileContent != null) {
            VSlog.d(TAG, "mFileContent branch");
            InputStream targetStream = new ByteArrayInputStream(this.mFileContent.getBytes());
            xmlParser = Xml.newPullParser();
            try {
                xmlParser.setInput(targetStream, "utf-8");
            } catch (XmlPullParserException e) {
                VSlog.e(TAG, "parse sre limit xml failed, exception: " + e);
                VivoLcmUtils.printStackTrace(e);
            }
        }
        if (xmlParser == null) {
            VSlog.d(TAG, "getSreLimitList from CMS failed");
            Resources res = this.mContext.getResources();
            if (res != null) {
                XmlPullParser xmlParser2 = res.getXml(51576842);
                VSlog.d(TAG, "get HBM config file");
                return xmlParser2;
            }
            return xmlParser;
        }
        return xmlParser;
    }

    public void setSreLimitListUpdateListener(SreLimitListUpdateListener listener) {
        VSlog.d(TAG, "setSreLimitListUpdateListener");
        if (this.mUpdateListeners != null) {
            this.mUpdateListeners.add(listener);
        }
    }
}

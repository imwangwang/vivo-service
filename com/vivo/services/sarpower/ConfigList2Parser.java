package com.vivo.services.sarpower;

import android.os.Handler;
import android.os.Looper;
import android.os.SystemProperties;
import com.android.server.display.common.config.LcmProperty;
import com.vivo.sensor.common.SElog;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileReader;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import org.xmlpull.v1.XmlPullParser;
import org.xmlpull.v1.XmlPullParserException;
import org.xmlpull.v1.XmlPullParserFactory;

/* loaded from: classes.dex */
public class ConfigList2Parser {
    private static final String ATTR_CONF_NAME = "confName";
    private static final String ATTR_COUNTRY_CODE = "countryCode";
    private static final String ATTR_COUNTRY_CODE_MATCH = "countryCodeMatch";
    private static final String ATTR_PROJECT = "project";
    private static final String ATTR_PROJECT_MATCH = "projectMatch";
    private static final String ATTR_PURPOSE = "purpose";
    private static final String ATTR_USE_EXIST_CONF = "useExistConf";
    private static final String ATTR_VERSION = "version";
    private static final int CONFIG_ATTR_COUNT = 5;
    private static final String CONFIG_LIST_VERSION_1 = "1";
    private static final String COUNTRY_CODE_SEPRATOR = ",";
    private static final String DEFAULT_COUNTRY_CODE = "N";
    private static final String TAG = "ConfigList2Parser";
    private static final String TAG_CMD = "CMD";
    private static final String TAG_CONFIG = "Config";
    private static final String TAG_CONFIG_LIST = "ConfigList";
    private static final String VAL_COUNTRY_ALL = "all";
    private static final String VAL_COUNTRY_EQUAL = "equal";
    private static final String VAL_COUNTRY_EXCLUDE = "exclude";
    private static final String VAL_PROJECT_EQUAL = "equal";
    private static final String VAL_PROJECT_START = "start";
    private static final String VAL_PURPOSE_ALL = "all";
    private static final String VAL_PURPOSE_CAMERA = "camera";
    private static final String VAL_PURPOSE_FACTORY = "factory";
    private static final String VAL_PURPOSE_NORMAL = "normal";
    private ArrayList<ConfigList2> mConfigArrayList = new ArrayList<>();
    private Handler mHandler;
    private ParseListener mListener;
    private final String mXmlPath;
    private static boolean DEBUG_BBK_LOG = "yes".equals(SystemProperties.get("persist.sys.log.ctrl", LcmProperty.DEFAULT_SYS_LOG_CTRL));
    private static final String TAG_HEAD = "Head";
    private static final String TAG_BODY = "Body";
    private static final String TAG_C2K = "C2K";
    private static final String TAG_WHITE_HEAD = "WhiteHead";
    private static final String TAG_WHITE_BODY = "WhiteBody";
    private static final String TAG_WHITE_C2K = "WhiteC2K";
    private static final String TAG_RESET_GSM = "ResetGSM";
    private static final String TAG_RESET_C2K = "ResetC2K";
    private static final String[] COMMAND_TYPE_TAGS = {TAG_HEAD, TAG_BODY, TAG_C2K, TAG_WHITE_HEAD, TAG_WHITE_BODY, TAG_WHITE_C2K, TAG_RESET_GSM, TAG_RESET_C2K};

    public interface ParseListener {
        void onParseFinished();
    }

    public ConfigList2Parser(String path, Looper looper, ParseListener listener) {
        this.mListener = null;
        this.mXmlPath = path;
        this.mListener = listener;
        this.mHandler = new Handler(looper);
    }

    public void startParse() {
        this.mHandler.post(new Runnable() { // from class: com.vivo.services.sarpower.ConfigList2Parser$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() throws XmlPullParserException, IOException {
                this.f$0.lambda$startParse$0();
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* renamed from: handleParseXml, reason: merged with bridge method [inline-methods] */
    public void lambda$startParse$0() throws XmlPullParserException, IOException {
        parseXml();
        if (this.mListener != null) {
            this.mListener.onParseFinished();
        }
    }

    private void parseXml() throws XmlPullParserException, IOException {
        try {
            XmlPullParserFactory factory = XmlPullParserFactory.newInstance();
            XmlPullParser parser = factory.newPullParser();
            try {
                FileInputStream fis = new FileInputStream(this.mXmlPath);
                try {
                    try {
                        try {
                            FileReader fr = new FileReader(new File(this.mXmlPath));
                            parser.setInput(fr);
                            int eventType = parser.getEventType();
                            if (eventType != 0) {
                                log("parseXml wrong doc type: first eventType:" + eventType);
                                throw new XmlPullParserException("wrong doc type: first eventType:" + eventType);
                            }
                            log("parseXml next() 1");
                            int outerDepth = parser.getDepth();
                            int next = parser.next();
                            while (true) {
                                int eventType2 = next;
                                if (eventType2 != 1 && parser.getDepth() > outerDepth) {
                                    switch (eventType2) {
                                        case 2:
                                            String name = parser.getName();
                                            if (TAG_CONFIG_LIST.equals(name)) {
                                                log("parseXml START_TAG parse:" + name);
                                                String version = parser.getAttributeValue(null, "version");
                                                if ("1".equals(version)) {
                                                    handleVersion1(parser);
                                                }
                                                break;
                                            }
                                            break;
                                        case 3:
                                            if (TAG_CONFIG_LIST.equals(parser.getName())) {
                                                log("parseXml end of: ConfigList");
                                                break;
                                            }
                                            break;
                                        default:
                                            log("parseXml unknown eventType:" + eventType2);
                                            break;
                                    }
                                    next = parser.next();
                                }
                            }
                            fis.close();
                        } catch (IOException e) {
                            e.printStackTrace();
                            fis.close();
                        } catch (XmlPullParserException e2) {
                            log("parseXml perser exception:" + e2.getMessage());
                            fis.close();
                        }
                    } catch (Throwable th) {
                        fis.close();
                        throw th;
                    }
                } catch (Exception e3) {
                }
            } catch (FileNotFoundException e4) {
                log("parseXml file exception: file not found.");
            } catch (SecurityException e5) {
                log("parseXml file exception: security.");
            }
        } catch (XmlPullParserException e6) {
            log("parseXml xml exception:" + e6.getMessage());
        }
    }

    private void handleVersion1(XmlPullParser parser) throws XmlPullParserException, IOException {
        log("handleVersion1");
        parser.getDepth();
        try {
            int eventType = parser.next();
            while (eventType != 1 && eventType != 3) {
                switch (eventType) {
                    case 2:
                        if (TAG_CONFIG.equals(parser.getName())) {
                            handleVersion1Config(parser);
                            break;
                        }
                        break;
                }
                eventType = parser.next();
            }
        } catch (IOException | XmlPullParserException e) {
            e.printStackTrace();
        }
    }

    /* JADX WARN: Removed duplicated region for block: B:214:0x04be A[EXC_TOP_SPLITTER, SYNTHETIC] */
    /* JADX WARN: Removed duplicated region for block: B:218:0x04a6 A[SYNTHETIC] */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    private void handleVersion1Config(org.xmlpull.v1.XmlPullParser r28) throws org.xmlpull.v1.XmlPullParserException, java.io.IOException {
        /*
            Method dump skipped, instructions count: 1302
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.vivo.services.sarpower.ConfigList2Parser.handleVersion1Config(org.xmlpull.v1.XmlPullParser):void");
    }

    public void dump(PrintWriter pw) {
        Iterator<ConfigList2> it = this.mConfigArrayList.iterator();
        while (it.hasNext()) {
            ConfigList2 conf = it.next();
            pw.println(conf.toString());
        }
    }

    public ConfigList getConfigList(String model, String countryCode, int purpose) {
        if (model == null || "".equals(model)) {
            log("getConfigList invalid model:" + model);
            return null;
        }
        Iterator<ConfigList2> it = this.mConfigArrayList.iterator();
        while (it.hasNext()) {
            ConfigList2 conf = it.next();
            log("getConfigList search: model" + conf.model + " projMatch:" + conf.mProjectMatch + " purpose:" + conf.mPurpose + " coutry:" + Arrays.toString(conf.mCountryCodeList) + " countryMatch:" + conf.mCountryCodeMatch);
            if (purpose == 0 || (conf.mPurpose & purpose) != purpose) {
                log("getConfigList purpose not macth, continue");
            } else {
                boolean projectMatched = false;
                if (conf.mProjectMatch == 1 && conf.model.equalsIgnoreCase(model)) {
                    projectMatched = true;
                } else if (conf.mProjectMatch == 2 && model.toLowerCase().startsWith(conf.model.toLowerCase())) {
                    projectMatched = true;
                }
                if (!projectMatched) {
                    log("getConfigList project not macth, continue");
                } else {
                    boolean countryMatched = false;
                    if (conf.mCountryCodeMatch == 3) {
                        countryMatched = true;
                    } else {
                        int i = 0;
                        if (conf.mCountryCodeMatch == 1) {
                            String[] strArr = conf.mCountryCodeList;
                            int length = strArr.length;
                            while (i < length) {
                                String country = strArr[i];
                                if (country.equals(countryCode)) {
                                    countryMatched = true;
                                }
                                i++;
                            }
                        } else if (conf.mCountryCodeMatch == 2) {
                            boolean eq = false;
                            String[] strArr2 = conf.mCountryCodeList;
                            int length2 = strArr2.length;
                            while (i < length2) {
                                String country2 = strArr2[i];
                                eq = country2.equals(countryCode);
                                if (eq) {
                                    break;
                                }
                                i++;
                            }
                            if (!eq) {
                                countryMatched = true;
                            }
                        }
                    }
                    if (!countryMatched) {
                        log("getConfigList country not macth");
                    } else {
                        return conf;
                    }
                }
            }
        }
        log("getConfigList no macth after loop search.");
        return null;
    }

    private void log(String msg) {
        if (DEBUG_BBK_LOG) {
            SElog.d(TAG, msg);
        }
    }
}

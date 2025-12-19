package com.vivo.services.sarpower;

import com.vivo.sensor.common.SElog;
import java.util.ArrayList;
import java.util.Arrays;

/* loaded from: classes.dex */
public class ConfigList2 extends ConfigList {
    public static final int COUNTRY_MATCH_ALL = 3;
    public static final int COUNTRY_MATCH_EQUAL = 1;
    public static final int COUNTRY_MATCH_EXCLUDE = 2;
    public static final int PROJECT_MATCH_EQUAL = 1;
    public static final int PROJECT_MATCH_START_WITH = 2;
    public static final int PURPOSE_ALL = 7;
    public static final int PURPOSE_CAMERA = 4;
    public static final int PURPOSE_FACTORY = 2;
    public static final int PURPOSE_NORMAL = 1;
    private static final String TAG = "ConfigList2";
    public ArrayList<String> mBodyList;
    public ArrayList<String> mC2KList;
    public String mConfigName;
    public String[] mCountryCodeList;
    public int mCountryCodeMatch;
    public ArrayList<String> mHeadList;
    public int mProjectMatch;
    public int mPurpose;
    public ArrayList<String> mWhiteBodyList;
    public ArrayList<String> mWhiteC2KList;
    public ArrayList<String> mWhiteHeadList;

    public ConfigList2(String model) {
        super(model);
        this.mConfigName = null;
        this.mProjectMatch = 1;
        this.mCountryCodeMatch = 1;
        this.mPurpose = 0;
        this.mCountryCodeList = new String[0];
        this.mHeadList = new ArrayList<>();
        this.mBodyList = new ArrayList<>();
        this.mC2KList = new ArrayList<>();
        this.mWhiteHeadList = new ArrayList<>();
        this.mWhiteBodyList = new ArrayList<>();
        this.mWhiteC2KList = new ArrayList<>();
    }

    public void toArray() {
        if (this.mHeadList.size() > 0) {
            this.commandsHead = (String[]) this.mHeadList.toArray(new String[this.mHeadList.size()]);
        } else {
            this.commandsHead = new String[]{""};
        }
        if (this.mBodyList.size() > 0) {
            this.commandsBody = (String[]) this.mBodyList.toArray(new String[this.mBodyList.size()]);
        } else {
            this.commandsBody = new String[]{""};
        }
        if (this.mC2KList.size() > 0) {
            this.commandsOnC2K = (String[]) this.mC2KList.toArray(new String[this.mC2KList.size()]);
        } else {
            this.commandsOnC2K = new String[]{""};
        }
        if (this.mWhiteHeadList.size() > 0) {
            this.wcommandsHead = (String[]) this.mWhiteHeadList.toArray(new String[this.mWhiteHeadList.size()]);
        } else {
            this.wcommandsHead = new String[]{""};
        }
        if (this.mWhiteBodyList.size() > 0) {
            this.wcommandsBody = (String[]) this.mWhiteBodyList.toArray(new String[this.mWhiteBodyList.size()]);
        } else {
            this.wcommandsBody = new String[]{""};
        }
        if (this.mWhiteC2KList.size() > 0) {
            this.wcommandsOnC2K = (String[]) this.mWhiteC2KList.toArray(new String[this.mWhiteC2KList.size()]);
        } else {
            this.wcommandsOnC2K = new String[]{""};
        }
    }

    public void copyFrom(ConfigList2 other) {
        if (other == null) {
            SElog.d(TAG, "copyFrom other=null.");
            return;
        }
        this.mHeadList = new ArrayList<>(other.mHeadList);
        this.mBodyList = new ArrayList<>(other.mBodyList);
        this.mC2KList = new ArrayList<>(other.mC2KList);
        this.mWhiteHeadList = new ArrayList<>(other.mWhiteHeadList);
        this.mWhiteBodyList = new ArrayList<>(other.mWhiteBodyList);
        this.mWhiteC2KList = new ArrayList<>(other.mWhiteC2KList);
    }

    @Override // com.vivo.services.sarpower.ConfigList
    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append("model:" + this.model).append(" projectMatch:" + this.mProjectMatch).append(" purpose:" + this.mPurpose).append(" country:" + Arrays.toString(this.mCountryCodeList)).append(" countryMatch:" + this.mCountryCodeMatch).append("\nHead:" + Arrays.toString(this.commandsHead)).append("\nBody:" + Arrays.toString(this.commandsBody)).append("\nC2K:" + Arrays.toString(this.commandsOnC2K)).append("\nwHead:" + Arrays.toString(this.wcommandsHead)).append("\nwBody:" + Arrays.toString(this.wcommandsBody)).append("\nwC2K:" + Arrays.toString(this.wcommandsOnC2K)).append("\nwResetGSM:" + this.resetGSM).append("\nwResetC2K:" + this.resetC2K);
        return sb.toString();
    }
}

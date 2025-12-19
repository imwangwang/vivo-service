package com.vivo.services.mediametrics.audio;

import android.os.SystemProperties;
import android.text.TextUtils;
import com.android.server.wm.VivoWmsFoldUiUtil;
import com.vivo.common.utils.VLog;

/* loaded from: classes.dex */
public class VivoMediaMetricsDataBlock {
    private static final int INITIAL_DATA_SIZE_IN_JSON = 193;
    private static final int MAX_DATA_SIZE_LIMIT = 2048;
    private static final String TAG = VivoMediaMetricsDataBlock.class.getSimpleName();
    private static final int THE_MAX_SIZE_IN_ONE_REPORT = 267;
    public static final String VIVO_AUDIO_MEDIAMETRICS_CACHESIZE_BYTE = "persist.vivo.audio.feature.mediametrics.report.cachesize.byte";
    private String mCacheSuminfo;
    private int mDataCount = 0;
    private int mDataSize = 193;
    private int mExtype = -1;

    public VivoMediaMetricsDataBlock() {
        this.mCacheSuminfo = null;
        this.mCacheSuminfo = new String("");
    }

    public String getCacheSuminfo() {
        return this.mCacheSuminfo;
    }

    public int getDataCount() {
        return this.mDataCount;
    }

    public int getDataSize() {
        return this.mDataSize;
    }

    public int getExtype() {
        return this.mExtype;
    }

    public void setCacheSuminfo(String cachesuminfo) {
        this.mCacheSuminfo = cachesuminfo;
    }

    public void setDataCount(int datacount) {
        this.mDataCount = datacount;
    }

    public void setDataSize() {
        this.mDataSize = 193;
    }

    public void setExtype(int extype) {
        this.mExtype = extype;
    }

    public void initDataBlock() {
        this.mCacheSuminfo = "";
        this.mDataCount = 0;
        this.mDataSize = 193;
        this.mExtype = -1;
    }

    public void addBrackets() {
        this.mCacheSuminfo = "{" + this.mCacheSuminfo + "}";
        this.mDataSize += 2;
    }

    public void appendDataHead() {
        this.mCacheSuminfo += "{";
        this.mDataSize++;
        this.mDataCount++;
    }

    public void appendDataTail() {
        this.mCacheSuminfo = this.mCacheSuminfo.substring(0, this.mCacheSuminfo.length() - 1);
        this.mCacheSuminfo += "};";
        this.mDataSize += 2;
    }

    public Boolean isCacheFull() {
        int tempvalue = SystemProperties.getInt(VIVO_AUDIO_MEDIAMETRICS_CACHESIZE_BYTE, 2048);
        if (this.mDataSize + 267 >= tempvalue) {
            VLog.d(TAG, "isCacheFull() mDataSize:" + this.mDataSize);
            return true;
        }
        return false;
    }

    public void assembleData(String anchorInfo) {
    }

    public void assembleOneNode(String nodename, String nodedata) {
        if (TextUtils.isEmpty(nodedata)) {
            nodedata = "null";
        }
        if (nodename != "") {
            this.mDataSize += nodedata.length() + nodename.length() + 2;
            this.mCacheSuminfo += nodename + VivoWmsFoldUiUtil.COLON_SEPARATOR + nodedata + ";";
        }
    }
}

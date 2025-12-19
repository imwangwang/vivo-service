package com.vivo.services.autorecover;

import android.content.Context;
import android.text.TextUtils;
import com.vivo.common.VivoCloudData;
import com.vivo.common.VivoCloudFile;
import com.vivo.common.utils.VLog;
import com.vivo.services.nps.statistics.FwNpsMetricsInfo;
import com.vivo.services.nps.statistics.FwNpsStatsInfo;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.io.PrintWriter;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.Locale;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class NpsStatsCache {
    private static final String EVENT_ID_VALUE = "00077|012";
    private static final int MAX_EXCEPTION_SIZE = 200;
    private static final int MODULE_ID_VALUE = 5300;
    private static final int REPORT_BATCH_SIZE = 20;
    public static final String SYSTEM_STACK_TRACE_HEADER = "--system stack trace--\n";
    private static final String TAG = "NpsStatsCache";
    private final LinkedList<FwNpsStatsInfo> mFwNpsStatsInfos = new LinkedList<>();
    private long mLastReportTime = -1;
    private final VivoCloudData mVCD;

    public NpsStatsCache(Context context) {
        this.mVCD = VivoCloudData.getInstance(context);
    }

    public void mergeException(FwNpsStatsInfo fwNpsStatsInfo) {
        synchronized (this.mFwNpsStatsInfos) {
            boolean shouldMerge = false;
            Iterator<FwNpsStatsInfo> it = this.mFwNpsStatsInfos.iterator();
            while (true) {
                if (!it.hasNext()) {
                    break;
                }
                FwNpsStatsInfo info = it.next();
                if (info.isSameException(fwNpsStatsInfo)) {
                    shouldMerge = true;
                    info.addTimes();
                    info.updateOccurredTime();
                    break;
                }
            }
            if (!shouldMerge) {
                if (this.mFwNpsStatsInfos.size() >= 200) {
                    this.mFwNpsStatsInfos.remove(0);
                }
                this.mFwNpsStatsInfos.add(fwNpsStatsInfo);
            }
        }
    }

    public void mergeException(ArrayList<FwNpsMetricsInfo> fwNpsStatsInfos) {
        synchronized (this.mFwNpsStatsInfos) {
            Iterator<FwNpsMetricsInfo> it = fwNpsStatsInfos.iterator();
            while (it.hasNext()) {
                FwNpsStatsInfo fwNpsStatsInfo = it.next();
                if (this.mFwNpsStatsInfos.size() >= 200) {
                    VLog.d(TAG, "Cache too large, ignore it");
                    return;
                }
                this.mFwNpsStatsInfos.add(fwNpsStatsInfo);
            }
        }
    }

    public void reportException() {
        ArrayList<String> data = new ArrayList<>();
        synchronized (this.mFwNpsStatsInfos) {
            int batchSize = Math.min(20, this.mFwNpsStatsInfos.size());
            for (int i = 0; i < batchSize; i++) {
                try {
                    FwNpsStatsInfo fwNpsStatsInfo = this.mFwNpsStatsInfos.remove(0);
                    String extraInfo = getExtraMessage(fwNpsStatsInfo);
                    if (!TextUtils.isEmpty(extraInfo)) {
                        String filepath = VivoCloudFile.write(MODULE_ID_VALUE, fwNpsStatsInfo.getExceptionType(), fwNpsStatsInfo.getExceptionSubType(), extraInfo);
                        data.add(VivoCloudData.initOneData(EVENT_ID_VALUE, fwNpsStatsInfo.toJsonObject(), VivoCloudFile.computeStrHash(fwNpsStatsInfo.getHashString()), filepath));
                    } else {
                        data.add(VivoCloudData.initOneData(EVENT_ID_VALUE, fwNpsStatsInfo.toJsonObject()));
                    }
                } catch (Exception e) {
                    VLog.d(TAG, "report exception cause exception: ", e);
                }
            }
        }
        if (data.size() <= 0) {
            VLog.e(TAG, "Waring, invalid info!!!");
            return;
        }
        if (SystemAutoRecoverService.DEBUG) {
            VLog.d(TAG, "sd data = " + data);
        }
        this.mVCD.sendData(MODULE_ID_VALUE, data);
        this.mLastReportTime = System.currentTimeMillis();
    }

    private String getExtraMessage(FwNpsStatsInfo fwNpsStatsInfo) {
        String extraInfo = fwNpsStatsInfo.getExtraInfo();
        File extraFile = fwNpsStatsInfo.getExtraFile();
        String extraLogcat = fwNpsStatsInfo.getExtraLogcat();
        if (TextUtils.isEmpty(extraInfo) && extraFile == null && TextUtils.isEmpty(extraLogcat)) {
            return null;
        }
        if (!TextUtils.isEmpty(extraInfo) && extraFile == null && TextUtils.isEmpty(extraLogcat)) {
            return extraInfo;
        }
        StringBuilder sb = new StringBuilder();
        int remainSize = 1023995;
        if (!TextUtils.isEmpty(extraInfo)) {
            sb.append(extraInfo).append("\n");
            remainSize = 1023995 - sb.length();
        }
        if (extraFile != null) {
            try {
                sb.append(SYSTEM_STACK_TRACE_HEADER);
                remainSize -= SYSTEM_STACK_TRACE_HEADER.length();
                FileReader fis = new FileReader(extraFile);
                try {
                    BufferedReader br = new BufferedReader(fis);
                    boolean shouldIgnore = false;
                    while (true) {
                        String line = br.readLine();
                        if (line == null) {
                            break;
                        }
                        if (line.startsWith("----- Waiting Channels")) {
                            shouldIgnore = true;
                        } else if (shouldIgnore && line.startsWith("----- end")) {
                            shouldIgnore = false;
                        } else if (!shouldIgnore) {
                            if (remainSize < line.length() + 2) {
                                break;
                            }
                            sb.append(line).append("\n");
                            remainSize -= line.length();
                        }
                    }
                    br.close();
                    fis.close();
                } finally {
                }
            } catch (IOException e) {
                VSlog.e(TAG, "Failed to read file: " + extraFile);
            }
        }
        if (!TextUtils.isEmpty(extraLogcat) && remainSize > 0) {
            if (remainSize > extraLogcat.length()) {
                sb.append(extraLogcat);
            } else {
                sb.append((CharSequence) extraLogcat, 0, remainSize);
            }
        }
        return sb.toString();
    }

    public boolean isExceptionsEmpty() {
        boolean zIsEmpty;
        synchronized (this.mFwNpsStatsInfos) {
            zIsEmpty = this.mFwNpsStatsInfos.isEmpty();
        }
        return zIsEmpty;
    }

    public void dump(String prefix, PrintWriter pw) {
        pw.println(prefix + TAG);
        String prefix2 = prefix + "  ";
        synchronized (this.mFwNpsStatsInfos) {
            if (!this.mFwNpsStatsInfos.isEmpty()) {
                pw.println(prefix2 + "StatsCache(" + this.mFwNpsStatsInfos.size() + "):");
                String lastReportTime = "NEVER";
                SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US);
                if (this.mLastReportTime != -1) {
                    Date lastReportDate = new Date(this.mLastReportTime);
                    lastReportTime = sdf.format(lastReportDate);
                }
                pw.println(prefix2 + "  Last Report Time: " + lastReportTime);
                Date firstCachedExceptionDate = new Date(this.mFwNpsStatsInfos.getFirst().getOccurredTime());
                pw.println(prefix2 + "  First Cached Exception Time: " + sdf.format(firstCachedExceptionDate));
                Iterator<FwNpsStatsInfo> it = this.mFwNpsStatsInfos.iterator();
                while (it.hasNext()) {
                    FwNpsStatsInfo fwNpsStatsInfo = it.next();
                    pw.println(prefix2 + "  " + fwNpsStatsInfo);
                }
            }
        }
    }
}

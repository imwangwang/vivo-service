package com.vivo.services.mediametrics.audio.epm;

import android.content.ContentValues;
import com.vivo.common.utils.VLog;
import com.vivo.services.mediametrics.audio.VivoMediaMetricsBaseHWContent;
import com.vivo.services.mediametrics.audio.VivoMediaMetricsHWContent;
import com.vivo.services.mediametrics.audio.VivoMediaMetricsUtils;
import vivo.app.epm.ExceptionPolicyManager;

/* loaded from: classes.dex */
public class VivoEPMAnchor extends VivoMediaMetricsBaseHWContent {
    private static final int EPM_EVENT_TYPE_AUDIOROUTE = 31;
    private static final int EPM_EVENT_TYPE_NOT_REPORT = -1;
    private static final int EPM_EVENT_TYPE_PCM = 29;
    private static final int EPM_EVENT_TYPE_PLAYBACK = 28;
    private static final int EPM_EVENT_TYPE_RECORD = 30;
    private static final String TAG = VivoEPMAnchor.class.getSimpleName();
    private static final int VIVO_AUDIO_DATA_LENGTH = 256;
    public static final String VIVO_AUDIO_MM_EVENTLABEL = "00099|012";
    public static final int VIVO_AUDIO_MM_EVENTTYPE = 20000;
    private final int VIVO_AUDIO_SUBTYPE_LENGTH;
    private int mCurrentEPM_eventType;

    private static final class EPMLEVEL {
        public static final int EPM_LEVEL_ERROR = 1;
        public static final int EPM_LEVEL_FIXED_ISSUE = 2;
        public static final int EPM_LEVEL_OPTIMIZE_ISSUE = 4;
        public static final int EPM_LEVEL_POINT = 5;
        public static final int EPM_LEVEL_PREVENT_ISSUE = 3;

        private EPMLEVEL() {
        }
    }

    public VivoEPMAnchor(String eventLabel, int extType) {
        super(eventLabel, extType);
        this.VIVO_AUDIO_SUBTYPE_LENGTH = 6;
        this.mCurrentEPM_eventType = -1;
    }

    @Override // com.vivo.services.mediametrics.audio.VivoMediaMetricsBaseHWContent
    public void reportVivoMediaMetricsAnchorInfo(String anchorInfo) {
        VLog.d(TAG, "EpmUpdate = " + anchorInfo);
        String event_data = getEventDataString(anchorInfo);
        String subtype = VivoMediaMetricsUtils.getKeyValueString(event_data, VivoMediaMetricsHWContent.EPM_EventData.SUBTYPE);
        if (isSubtypeValid(subtype)) {
            String reason = VivoMediaMetricsUtils.getKeyValueString(event_data, "reason");
            if (isDataValid(reason)) {
                String expose = VivoMediaMetricsUtils.getKeyValueString(event_data, VivoMediaMetricsHWContent.EPM_EventData.EXPOSE);
                if (isDataValid(expose)) {
                    String data1 = VivoMediaMetricsUtils.getKeyValueString(event_data, VivoMediaMetricsHWContent.EPM_EventData.DATA1);
                    if (isDataValid(data1)) {
                        try {
                            ContentValues cv = new ContentValues();
                            cv.put(VivoMediaMetricsHWContent.EPM_EventData.SUBTYPE, subtype);
                            cv.put("reason", reason);
                            cv.put(VivoMediaMetricsHWContent.EPM_EventData.EXPOSE, expose);
                            cv.put(VivoMediaMetricsHWContent.EPM_EventData.DATA1, data1);
                            cv.put("level", String.valueOf(2));
                            ExceptionPolicyManager.getInstance().recordEvent(this.mCurrentEPM_eventType, System.currentTimeMillis(), cv);
                        } catch (Exception e) {
                            e.printStackTrace();
                        }
                    }
                }
            }
        }
    }

    @Override // com.vivo.services.mediametrics.audio.VivoMediaMetricsBaseHWContent
    public void processCacheVivoMediaMetricsAnchorInfo(String anchorInfo) {
    }

    private String getEventDataString(String anchorInfo) {
        if (anchorInfo == null) {
            return null;
        }
        int index = anchorInfo.indexOf(VivoMediaMetricsHWContent.EVENTDATA);
        return anchorInfo.substring(VivoMediaMetricsHWContent.EVENTDATA.length() + index + 2, anchorInfo.length() - 1);
    }

    private boolean isDataValid(String data) {
        if (data == null || data.equals("") || data.length() >= 256) {
            return false;
        }
        return true;
    }

    private boolean isSubtypeValid(String subtype) {
        int length;
        int preNum;
        if (!isDataValid(subtype) || (length = subtype.length()) < 6) {
            return false;
        }
        try {
            preNum = Integer.valueOf(subtype.substring(0, 2)).intValue();
        } catch (Exception e) {
        }
        if (preNum >= 28 && preNum <= 31) {
            this.mCurrentEPM_eventType = preNum;
            String dividedSymbols = subtype.substring(2, 3);
            if (!dividedSymbols.equals("_")) {
                return false;
            }
            try {
                int subNum = Integer.valueOf(subtype.substring(3, length)).intValue();
                return subNum >= 100 && subNum < 1000;
            } catch (Exception e2) {
                return true;
            }
        }
        return false;
    }
}

package com.vivo.services.mediametrics.audio;

import android.content.Context;
import android.text.TextUtils;
import com.android.server.am.firewall.VivoJumpPromptController;
import com.android.server.location.vcode.TaskGpsSession;
import com.android.server.wm.VivoWmsFoldUiUtil;
import com.vivo.common.utils.VLog;
import java.util.HashMap;

/* loaded from: classes.dex */
public class VivoMediaMetricsUtils {
    private static Context mContext;
    private static final HashMap<String, String> out_audio_id_brief_name_map;
    private static final String TAG = VivoMediaMetricsUtils.class.getSimpleName();
    private static volatile VivoMediaMetricsUtils mVivoMediaMetricsUtils = null;
    private static final HashMap<String, String> in_audio_id_brief_name_map = new HashMap<>(128);

    static {
        in_audio_id_brief_name_map.put("0x80000001", "COMMUNICATION");
        in_audio_id_brief_name_map.put("80000001", "COMMUNICATION");
        in_audio_id_brief_name_map.put("2147483649", "COMMUNICATION");
        in_audio_id_brief_name_map.put("AUDIO_DEVICE_IN_COMMUNICATION", "COMMUNICATION");
        in_audio_id_brief_name_map.put("0x80000002", "AMBIENT");
        in_audio_id_brief_name_map.put("80000002", "AMBIENT");
        in_audio_id_brief_name_map.put("2147483650", "AMBIENT");
        in_audio_id_brief_name_map.put("AUDIO_DEVICE_IN_AMBIENT", "AMBIENT");
        in_audio_id_brief_name_map.put("0x80000004", "BUILTIN_MIC");
        in_audio_id_brief_name_map.put("80000004", "BUILTIN_MIC");
        in_audio_id_brief_name_map.put("2147483652", "BUILTIN_MIC");
        in_audio_id_brief_name_map.put("AUDIO_DEVICE_IN_BUILTIN_MIC", "BUILTIN_MIC");
        in_audio_id_brief_name_map.put("0x80000008", "BLUETOOTH_SCO_HEADSET");
        in_audio_id_brief_name_map.put("80000008", "BLUETOOTH_SCO_HEADSET");
        in_audio_id_brief_name_map.put("2147483656", "BLUETOOTH_SCO_HEADSET");
        in_audio_id_brief_name_map.put("AUDIO_DEVICE_IN_BLUETOOTH_SCO_HEADSET", "BLUETOOTH_SCO_HEADSET");
        in_audio_id_brief_name_map.put("0x80000010", "WIRED_HEADSET");
        in_audio_id_brief_name_map.put("80000010", "WIRED_HEADSET");
        in_audio_id_brief_name_map.put("2147483664", "WIRED_HEADSET");
        in_audio_id_brief_name_map.put("AUDIO_DEVICE_IN_WIRED_HEADSET", "WIRED_HEADSET");
        in_audio_id_brief_name_map.put("0x80000020", "AUX_DIGITAL");
        in_audio_id_brief_name_map.put("80000020", "AUX_DIGITAL");
        in_audio_id_brief_name_map.put("2147483680", "AUX_DIGITAL");
        in_audio_id_brief_name_map.put("AUDIO_DEVICE_IN_AUX_DIGITAL", "AUX_DIGITAL");
        in_audio_id_brief_name_map.put("0x80000040", "VOICE_CALL");
        in_audio_id_brief_name_map.put("80000040", "VOICE_CALL");
        in_audio_id_brief_name_map.put("2147483712", "VOICE_CALL");
        in_audio_id_brief_name_map.put("AUDIO_DEVICE_IN_VOICE_CALL", "VOICE_CALL");
        in_audio_id_brief_name_map.put("0x80000080", "BACK_MIC");
        in_audio_id_brief_name_map.put("80000080", "BACK_MIC");
        in_audio_id_brief_name_map.put("2147483776", "BACK_MIC");
        in_audio_id_brief_name_map.put("AUDIO_DEVICE_IN_BACK_MIC", "BACK_MIC");
        in_audio_id_brief_name_map.put("0x80000100", "REMOTE_SUBMIX");
        in_audio_id_brief_name_map.put("80000100", "REMOTE_SUBMIX");
        in_audio_id_brief_name_map.put("2147483904", "REMOTE_SUBMIX");
        in_audio_id_brief_name_map.put("AUDIO_DEVICE_IN_REMOTE_SUBMIX", "REMOTE_SUBMIX");
        in_audio_id_brief_name_map.put("0x80000200", "ANLG_DOCK_HEADSET");
        in_audio_id_brief_name_map.put("80000200", "ANLG_DOCK_HEADSET");
        in_audio_id_brief_name_map.put("2147484160", "ANLG_DOCK_HEADSET");
        in_audio_id_brief_name_map.put("AUDIO_DEVICE_IN_ANLG_DOCK_HEADSET", "ANLG_DOCK_HEADSET");
        in_audio_id_brief_name_map.put("0x80000400", "DGTL_DOCK_HEADSET");
        in_audio_id_brief_name_map.put("80000400", "DGTL_DOCK_HEADSET");
        in_audio_id_brief_name_map.put("2147484672", "DGTL_DOCK_HEADSET");
        in_audio_id_brief_name_map.put("AUDIO_DEVICE_IN_DGTL_DOCK_HEADSET", "DGTL_DOCK_HEADSET");
        in_audio_id_brief_name_map.put("0x80000800", "USB_ACCESSORY");
        in_audio_id_brief_name_map.put("80000800", "USB_ACCESSORY");
        in_audio_id_brief_name_map.put("2147485696", "USB_ACCESSORY");
        in_audio_id_brief_name_map.put("AUDIO_DEVICE_IN_USB_ACCESSORY", "USB_ACCESSORY");
        in_audio_id_brief_name_map.put("0x80001000", "USB_DEVICE");
        in_audio_id_brief_name_map.put("80001000", "USB_DEVICE");
        in_audio_id_brief_name_map.put("2147487744", "USB_DEVICE");
        in_audio_id_brief_name_map.put("AUDIO_DEVICE_IN_USB_DEVICE", "USB_DEVICE");
        in_audio_id_brief_name_map.put("0x80002000", "FM_TUNE");
        in_audio_id_brief_name_map.put("80002000", "FM_TUNE");
        in_audio_id_brief_name_map.put("2147491840", "FM_TUNE");
        in_audio_id_brief_name_map.put("AUDIO_DEVICE_IN_FM_TUNE", "FM_TUNE");
        in_audio_id_brief_name_map.put("0x80004000", "TV_TUNER");
        in_audio_id_brief_name_map.put("80004000", "TV_TUNER");
        in_audio_id_brief_name_map.put("2147500032", "TV_TUNER");
        in_audio_id_brief_name_map.put("AUDIO_DEVICE_IN_TV_TUNER", "TV_TUNER");
        in_audio_id_brief_name_map.put("0x80008000", "LINE");
        in_audio_id_brief_name_map.put("80008000", "LINE");
        in_audio_id_brief_name_map.put("2147516416", "LINE");
        in_audio_id_brief_name_map.put("AUDIO_DEVICE_IN_LINE", "LINE");
        in_audio_id_brief_name_map.put("0x80010000", "SPDIF");
        in_audio_id_brief_name_map.put("80010000", "SPDIF");
        in_audio_id_brief_name_map.put("2147549184", "SPDIF");
        in_audio_id_brief_name_map.put("AUDIO_DEVICE_IN_SPDIF", "SPDIF");
        in_audio_id_brief_name_map.put("0x80020000", "BLUETOOTH_A2DP");
        in_audio_id_brief_name_map.put("80020000", "BLUETOOTH_A2DP");
        in_audio_id_brief_name_map.put("2147614720", "BLUETOOTH_A2DP");
        in_audio_id_brief_name_map.put("AUDIO_DEVICE_IN_BLUETOOTH_A2DP", "BLUETOOTH_A2DP");
        in_audio_id_brief_name_map.put("0x80040000", "LOOPBACK");
        in_audio_id_brief_name_map.put("80040000", "LOOPBACK");
        in_audio_id_brief_name_map.put("2147745792", "LOOPBACK");
        in_audio_id_brief_name_map.put("AUDIO_DEVICE_IN_LOOPBACK", "LOOPBACK");
        in_audio_id_brief_name_map.put("0x80080000", "IP");
        in_audio_id_brief_name_map.put("80080000", "IP");
        in_audio_id_brief_name_map.put("2148007936", "IP");
        in_audio_id_brief_name_map.put("AUDIO_DEVICE_IN_IP", "IP");
        in_audio_id_brief_name_map.put("0x80100000", "BUS");
        in_audio_id_brief_name_map.put("80100000", "BUS");
        in_audio_id_brief_name_map.put("2148532224", "BUS");
        in_audio_id_brief_name_map.put("AUDIO_DEVICE_IN_BUS", "BUS");
        in_audio_id_brief_name_map.put("0x81000000", "PROXY");
        in_audio_id_brief_name_map.put("81000000", "PROXY");
        in_audio_id_brief_name_map.put("2164260864", "PROXY");
        in_audio_id_brief_name_map.put("AUDIO_DEVICE_IN_PROXY", "PROXY");
        in_audio_id_brief_name_map.put("0x82000000", "USB_HEADSET");
        in_audio_id_brief_name_map.put("82000000", "USB_HEADSET");
        in_audio_id_brief_name_map.put("2181038080", "USB_HEADSET");
        in_audio_id_brief_name_map.put("AUDIO_DEVICE_IN_USB_HEADSET", "USB_HEADSET");
        in_audio_id_brief_name_map.put("0x84000000", "BLUETOOTH_BLE");
        in_audio_id_brief_name_map.put("84000000", "BLUETOOTH_BLE");
        in_audio_id_brief_name_map.put("2214592512", "BLUETOOTH_BLE");
        in_audio_id_brief_name_map.put("AUDIO_DEVICE_IN_BLUETOOTH_BLE", "BLUETOOTH_BLE");
        in_audio_id_brief_name_map.put("0x88000000", "HDMI_ARC");
        in_audio_id_brief_name_map.put("88000000", "HDMI_ARC");
        in_audio_id_brief_name_map.put("2281701376", "HDMI_ARC");
        in_audio_id_brief_name_map.put("AUDIO_DEVICE_IN_HDMI_ARC", "HDMI_ARC");
        in_audio_id_brief_name_map.put("0x90000000", "ECHO_REFERENCE");
        in_audio_id_brief_name_map.put("90000000", "ECHO_REFERENCE");
        in_audio_id_brief_name_map.put("2415919104", "ECHO_REFERENCE");
        in_audio_id_brief_name_map.put("AUDIO_DEVICE_IN_ECHO_REFERENCE", "ECHO_REFERENCE");
        in_audio_id_brief_name_map.put("0xC0000000", "DEFAULT");
        in_audio_id_brief_name_map.put("C0000000", "DEFAULT");
        in_audio_id_brief_name_map.put("3221225472", "DEFAULT");
        in_audio_id_brief_name_map.put("AUDIO_DEVICE_IN_DEFAULT", "DEFAULT");
        out_audio_id_brief_name_map = new HashMap<>(128);
        out_audio_id_brief_name_map.put("0x1", "EARPIECE");
        out_audio_id_brief_name_map.put("1", "EARPIECE");
        out_audio_id_brief_name_map.put("AUDIO_DEVICE_OUT_EARPIECE", "EARPIECE");
        out_audio_id_brief_name_map.put("0x2", "SPEAKER");
        out_audio_id_brief_name_map.put("2", "SPEAKER");
        out_audio_id_brief_name_map.put("AUDIO_DEVICE_OUT_SPEAKER", "SPEAKER");
        out_audio_id_brief_name_map.put("0x4", "WIRED_HEADSET");
        out_audio_id_brief_name_map.put("4", "WIRED_HEADSET");
        out_audio_id_brief_name_map.put("AUDIO_DEVICE_OUT_WIRED_HEADSET", "WIRED_HEADSET");
        out_audio_id_brief_name_map.put("0x8", "WIRED_HEADPHONE");
        out_audio_id_brief_name_map.put("8", "WIRED_HEADPHONE");
        out_audio_id_brief_name_map.put("AUDIO_DEVICE_OUT_WIRED_HEADPHONE", "WIRED_HEADPHONE");
        out_audio_id_brief_name_map.put("0x10", "BLUETOOTH_SCO");
        out_audio_id_brief_name_map.put(VivoJumpPromptController.DeepLinkCheckStatus.REASON_NO_CERT, "BLUETOOTH_SCO");
        out_audio_id_brief_name_map.put("16", "BLUETOOTH_SCO");
        out_audio_id_brief_name_map.put("AUDIO_DEVICE_OUT_BLUETOOTH_SCO", "BLUETOOTH_SCO");
        out_audio_id_brief_name_map.put("0x20", "BLUETOOTH_SCO_HEADSET");
        out_audio_id_brief_name_map.put(VivoJumpPromptController.DeepLinkCheckStatus.REASON_TIME_OUT, "BLUETOOTH_SCO_HEADSET");
        out_audio_id_brief_name_map.put("32", "BLUETOOTH_SCO_HEADSET");
        out_audio_id_brief_name_map.put("AUDIO_DEVICE_OUT_BLUETOOTH_SCO_HEADSET", "BLUETOOTH_SCO_HEADSET");
        out_audio_id_brief_name_map.put("0x40", "BLUETOOTH_SCO_CARKIT");
        out_audio_id_brief_name_map.put("40", "BLUETOOTH_SCO_CARKIT");
        out_audio_id_brief_name_map.put("64", "BLUETOOTH_SCO_CARKIT");
        out_audio_id_brief_name_map.put("AUDIO_DEVICE_OUT_BLUETOOTH_SCO_CARKIT", "BLUETOOTH_SCO_CARKIT");
        out_audio_id_brief_name_map.put("0x80", "BLUETOOTH_A2DP");
        out_audio_id_brief_name_map.put("80", "BLUETOOTH_A2DP");
        out_audio_id_brief_name_map.put("128", "BLUETOOTH_A2DP");
        out_audio_id_brief_name_map.put("AUDIO_DEVICE_OUT_BLUETOOTH_A2DP", "BLUETOOTH_A2DP");
        out_audio_id_brief_name_map.put("0x100", "BLUETOOTH_A2DP_HEADPHONES");
        out_audio_id_brief_name_map.put("100", "BLUETOOTH_A2DP_HEADPHONES");
        out_audio_id_brief_name_map.put("256", "BLUETOOTH_A2DP_HEADPHONES");
        out_audio_id_brief_name_map.put("AUDIO_DEVICE_OUT_BLUETOOTH_A2DP_HEADPHONES", "BLUETOOTH_A2DP_HEADPHONES");
        out_audio_id_brief_name_map.put("0x200", "BLUETOOTH_A2DP_SPEAKER");
        out_audio_id_brief_name_map.put("200", "BLUETOOTH_A2DP_SPEAKER");
        out_audio_id_brief_name_map.put("512", "BLUETOOTH_A2DP_SPEAKER");
        out_audio_id_brief_name_map.put("AUDIO_DEVICE_OUT_BLUETOOTH_A2DP_SPEAKER", "BLUETOOTH_A2DP_SPEAKER");
        out_audio_id_brief_name_map.put("0x400", "AUX_DIGITAL");
        out_audio_id_brief_name_map.put("400", "AUX_DIGITAL");
        out_audio_id_brief_name_map.put("1024", "AUX_DIGITAL");
        out_audio_id_brief_name_map.put("AUDIO_DEVICE_OUT_AUX_DIGITAL", "AUX_DIGITAL");
        out_audio_id_brief_name_map.put("0x800", "ANLG_DOCK_HEADSET");
        out_audio_id_brief_name_map.put("800", "ANLG_DOCK_HEADSET");
        out_audio_id_brief_name_map.put("2048", "ANLG_DOCK_HEADSET");
        out_audio_id_brief_name_map.put("AUDIO_DEVICE_OUT_ANLG_DOCK_HEADSET", "ANLG_DOCK_HEADSET");
        out_audio_id_brief_name_map.put("0x1000", "DGTL_DOCK_HEADSET");
        out_audio_id_brief_name_map.put("1000", "DGTL_DOCK_HEADSET");
        out_audio_id_brief_name_map.put("4096", "DGTL_DOCK_HEADSET");
        out_audio_id_brief_name_map.put("AUDIO_DEVICE_OUT_DGTL_DOCK_HEADSET", "DGTL_DOCK_HEADSET");
        out_audio_id_brief_name_map.put("0x2000", "USB_ACCESSORY");
        out_audio_id_brief_name_map.put("2000", "USB_ACCESSORY");
        out_audio_id_brief_name_map.put("8192", "USB_ACCESSORY");
        out_audio_id_brief_name_map.put("AUDIO_DEVICE_OUT_USB_ACCESSORY", "USB_ACCESSORY");
        out_audio_id_brief_name_map.put("0x4000", "USB_DEVICE");
        out_audio_id_brief_name_map.put("4000", "USB_DEVICE");
        out_audio_id_brief_name_map.put("16384", "USB_DEVICE");
        out_audio_id_brief_name_map.put("AUDIO_DEVICE_OUT_USB_DEVICE", "USB_DEVICE");
        out_audio_id_brief_name_map.put("0x8000", "REMOTE_SUBMIX");
        out_audio_id_brief_name_map.put("8000", "REMOTE_SUBMIX");
        out_audio_id_brief_name_map.put("32768", "REMOTE_SUBMIX");
        out_audio_id_brief_name_map.put("AUDIO_DEVICE_OUT_REMOTE_SUBMIX", "REMOTE_SUBMIX");
        out_audio_id_brief_name_map.put("0x10000", "TELEPHONY_TX");
        out_audio_id_brief_name_map.put(TaskGpsSession.OUTDOOR, "TELEPHONY_TX");
        out_audio_id_brief_name_map.put("65536", "TELEPHONY_TX");
        out_audio_id_brief_name_map.put("AUDIO_DEVICE_OUT_TELEPHONY_TX", "TELEPHONY_TX");
        out_audio_id_brief_name_map.put("0x20000", "LINE");
        out_audio_id_brief_name_map.put("20000", "LINE");
        out_audio_id_brief_name_map.put("131072", "LINE");
        out_audio_id_brief_name_map.put("AUDIO_DEVICE_OUT_LINE", "LINE");
        out_audio_id_brief_name_map.put("0x40000", "HDMI_ARC");
        out_audio_id_brief_name_map.put("40000", "HDMI_ARC");
        out_audio_id_brief_name_map.put("262144", "HDMI_ARC");
        out_audio_id_brief_name_map.put("AUDIO_DEVICE_OUT_HDMI_ARC", "HDMI_ARC");
        out_audio_id_brief_name_map.put("0x80000", "SPDIF");
        out_audio_id_brief_name_map.put("80000", "SPDIF");
        out_audio_id_brief_name_map.put("524288", "SPDIF");
        out_audio_id_brief_name_map.put("AUDIO_DEVICE_OUT_SPDIF", "SPDIF");
        out_audio_id_brief_name_map.put("0x100000", "FM");
        out_audio_id_brief_name_map.put("100000", "FM");
        out_audio_id_brief_name_map.put("1048576", "FM");
        out_audio_id_brief_name_map.put("AUDIO_DEVICE_OUT_FM", "FM");
        out_audio_id_brief_name_map.put("0x200000", "AUX_LINE");
        out_audio_id_brief_name_map.put("200000", "AUX_LINE");
        out_audio_id_brief_name_map.put("2097152", "AUX_LINE");
        out_audio_id_brief_name_map.put("AUDIO_DEVICE_OUT_AUX_LINE", "AUX_LINE");
        out_audio_id_brief_name_map.put("0x400000", "SPEAKER_SAFE");
        out_audio_id_brief_name_map.put("400000", "SPEAKER_SAFE");
        out_audio_id_brief_name_map.put("4194304", "SPEAKER_SAFE");
        out_audio_id_brief_name_map.put("AUDIO_DEVICE_OUT_SPEAKER_SAFE", "SPEAKER_SAFE");
        out_audio_id_brief_name_map.put("0x800000", "IP");
        out_audio_id_brief_name_map.put("800000", "IP");
        out_audio_id_brief_name_map.put("8388608", "IP");
        out_audio_id_brief_name_map.put("AUDIO_DEVICE_OUT_IP", "IP");
        out_audio_id_brief_name_map.put("0x1000000", "BUS");
        out_audio_id_brief_name_map.put("1000000", "BUS");
        out_audio_id_brief_name_map.put("16777216", "BUS");
        out_audio_id_brief_name_map.put("AUDIO_DEVICE_OUT_BUS", "BUS");
        out_audio_id_brief_name_map.put("0x2000000", "PROXY");
        out_audio_id_brief_name_map.put("2000000", "PROXY");
        out_audio_id_brief_name_map.put("33554432", "PROXY");
        out_audio_id_brief_name_map.put("AUDIO_DEVICE_OUT_PROXY", "PROXY");
        out_audio_id_brief_name_map.put("0x4000000", "USB_HEADSET");
        out_audio_id_brief_name_map.put("4000000", "USB_HEADSET");
        out_audio_id_brief_name_map.put("67108864", "USB_HEADSET");
        out_audio_id_brief_name_map.put("AUDIO_DEVICE_OUT_USB_HEADSET", "USB_HEADSET");
        out_audio_id_brief_name_map.put("0x8000000", "HEARING_AID");
        out_audio_id_brief_name_map.put("8000000", "HEARING_AID");
        out_audio_id_brief_name_map.put("134217728", "HEARING_AID");
        out_audio_id_brief_name_map.put("AUDIO_DEVICE_OUT_HEARING_AID", "HEARING_AID");
        out_audio_id_brief_name_map.put("0x10000000", "ECHO_CANCELLER");
        out_audio_id_brief_name_map.put("10000000", "ECHO_CANCELLER");
        out_audio_id_brief_name_map.put("268435456", "ECHO_CANCELLER");
        out_audio_id_brief_name_map.put("AUDIO_DEVICE_OUT_ECHO_CANCELLER", "ECHO_CANCELLER");
        out_audio_id_brief_name_map.put("0x40000000", "DEFAULT");
        out_audio_id_brief_name_map.put("40000000", "DEFAULT");
        out_audio_id_brief_name_map.put("1073741824", "DEFAULT");
        out_audio_id_brief_name_map.put("AUDIO_DEVICE_OUT_DEFAULT", "DEFAULT");
    }

    private VivoMediaMetricsUtils(Context context) {
        VLog.d(TAG, "VivoMediaMetricsUtils()");
        mContext = context;
    }

    public static VivoMediaMetricsUtils getInstance(Context context) {
        VLog.d(TAG, "VivoMediaMetricsUtils getInstance()");
        if (mVivoMediaMetricsUtils == null) {
            synchronized (VivoMediaMetricsUtils.class) {
                if (mVivoMediaMetricsUtils == null) {
                    mVivoMediaMetricsUtils = new VivoMediaMetricsUtils(context);
                }
            }
        }
        return mVivoMediaMetricsUtils;
    }

    public static int getKeyValueInt(String anchorInfo, String key) {
        if (TextUtils.isEmpty(anchorInfo) || TextUtils.isEmpty(key)) {
            return -1;
        }
        if (!key.contains(VivoWmsFoldUiUtil.COLON_SEPARATOR)) {
            key = key + VivoWmsFoldUiUtil.COLON_SEPARATOR;
        }
        if (!anchorInfo.contains(key)) {
            return -1;
        }
        String tempanchorInfo = anchorInfo.substring(anchorInfo.indexOf(key), anchorInfo.length());
        int pos = tempanchorInfo.indexOf(";");
        if (pos > tempanchorInfo.length() || pos < 0) {
            pos = tempanchorInfo.length();
        }
        try {
            int value = Integer.valueOf(tempanchorInfo.substring(tempanchorInfo.indexOf(key) + String.valueOf(key).length(), pos)).intValue();
            return value;
        } catch (NumberFormatException e) {
            VLog.e(TAG, "getKeyValueInt NumberFormat Error");
            return -1;
        }
    }

    public static String getKeyValueString(String anchorInfo, String key) {
        if (TextUtils.isEmpty(anchorInfo) || TextUtils.isEmpty(key)) {
            return "";
        }
        if (!key.contains(VivoWmsFoldUiUtil.COLON_SEPARATOR)) {
            key = key + VivoWmsFoldUiUtil.COLON_SEPARATOR;
        }
        if (!anchorInfo.contains(key)) {
            return "";
        }
        String tempanchorInfo = anchorInfo.substring(anchorInfo.indexOf(key), anchorInfo.length());
        int pos = tempanchorInfo.indexOf(";");
        if (pos > tempanchorInfo.length() || pos < 0) {
            pos = tempanchorInfo.length();
        }
        String value = tempanchorInfo.substring(tempanchorInfo.indexOf(key) + String.valueOf(key).length(), pos);
        return value;
    }

    public static long getKeyValueLong(String anchorInfo, String key) {
        if (TextUtils.isEmpty(anchorInfo) || TextUtils.isEmpty(key)) {
            return -1L;
        }
        if (!key.contains(VivoWmsFoldUiUtil.COLON_SEPARATOR)) {
            key = key + VivoWmsFoldUiUtil.COLON_SEPARATOR;
        }
        if (!anchorInfo.contains(key)) {
            return -1L;
        }
        String tempanchorInfo = anchorInfo.substring(anchorInfo.indexOf(key), anchorInfo.length());
        int pos = tempanchorInfo.indexOf(";");
        if (pos > tempanchorInfo.length() || pos < 0) {
            pos = tempanchorInfo.length();
        }
        long value = Long.valueOf(tempanchorInfo.substring(tempanchorInfo.indexOf(key) + String.valueOf(key).length(), pos)).longValue();
        return value;
    }

    public static String toStringBriefAudioId(String str) {
        if (in_audio_id_brief_name_map.get(str) != null) {
            return str + "IN_" + in_audio_id_brief_name_map.get(str);
        }
        if (out_audio_id_brief_name_map.get(str) != null) {
            return "OUT_" + out_audio_id_brief_name_map.get(str);
        }
        return str;
    }
}

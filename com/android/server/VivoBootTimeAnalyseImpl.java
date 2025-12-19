package com.android.server;

import android.os.SystemProperties;
import com.android.server.wm.VivoWmsFoldUiUtil;
import com.vivo.services.nps.statistics.VivoBootTimeInfo;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoBootTimeAnalyseImpl implements IVivoBootTimeAnalyse {
    private static final String TAG = "BootTimeAnalyse";
    private static VivoBootTimeAnalyseImpl mVivoBootTimeAnalyseImpl;
    long mStartTime;
    HashMap<String, BootEvent> recordMap = new LinkedHashMap();
    private List<String> mValueStrList = new ArrayList();
    private final Object mLock = new Object();
    int mScene = 0;

    class BootEvent {
        long elapsedTime;
        boolean isCollected;
        String shortTag;
        String tag;

        BootEvent() {
        }
    }

    public static VivoBootTimeAnalyseImpl getInstance() {
        if (mVivoBootTimeAnalyseImpl == null) {
            synchronized (VivoBootTimeAnalyseImpl.class) {
                if (mVivoBootTimeAnalyseImpl == null) {
                    mVivoBootTimeAnalyseImpl = new VivoBootTimeAnalyseImpl();
                }
            }
        }
        return mVivoBootTimeAnalyseImpl;
    }

    private VivoBootTimeAnalyseImpl() {
        this.mStartTime = 0L;
        String time = SystemProperties.get("persist.sys.runtimestart", "null;null;0");
        String[] strArray = time.split(";");
        if (strArray != null && strArray.length == 3) {
            try {
                this.mStartTime = Long.parseLong(strArray[2]);
                VSlog.d(TAG, "mStartTime = " + strArray[2] + " ," + strArray[0]);
            } catch (NumberFormatException e) {
                this.mStartTime = 0L;
            }
        }
        BootEvent bootStartEvent = new BootEvent();
        bootStartEvent.tag = "boot_progress_start";
        bootStartEvent.elapsedTime = this.mStartTime;
        bootStartEvent.isCollected = true;
        bootStartEvent.shortTag = "bs";
        this.recordMap.put("boot_progress_start", bootStartEvent);
        this.mValueStrList.add("scene");
        this.mValueStrList.add("total");
        this.mValueStrList.add("bs_ad");
        this.mValueStrList.add("bs_kd");
        this.mValueStrList.add("sm_hm");
        this.mValueStrList.add("k_bs");
        this.mValueStrList.add("bs_sr");
        this.mValueStrList.add("sr_ps");
        this.mValueStrList.add("ps_pss");
        this.mValueStrList.add("pss_pds");
        this.mValueStrList.add("pds_pse");
        this.mValueStrList.add("pse_pr");
        this.mValueStrList.add("pr_sm");
        this.mValueStrList.add("sm_ad");
        this.mValueStrList.add("ad_pup");
        this.mValueStrList.add("pup_ar");
        this.mValueStrList.add("ar_ai");
        this.mValueStrList.add("ai_es");
        this.mValueStrList.add("es_hm");
        this.mValueStrList.add("hm_bk");
        this.mValueStrList.add("bk_kd");
        this.mValueStrList.add("pr_pup");
        this.mValueStrList.add("es_bk");
        this.mValueStrList.add("kd_ad");
    }

    public void setScene(int scene) {
        this.mScene |= scene;
    }

    public boolean isBindKeyGuardFinish() {
        synchronized (this.mLock) {
            return !this.recordMap.containsKey("boot_progress_bind_keyguard") || this.recordMap.containsKey("boot_progress_keyguard_drawn");
        }
    }

    public void addVivoBootEvent(String tag, long elapsedTime, boolean isCollected) {
        VSlog.d(TAG, "Boot_event:" + tag + " ," + elapsedTime + " ," + isCollected);
        BootEvent bootEvent = new BootEvent();
        bootEvent.tag = tag;
        if ("boot_progress_system_run".equals(tag)) {
            bootEvent.shortTag = "sr";
            this.mStartTime = elapsedTime;
        } else if ("boot_progress_pms_start".equals(tag)) {
            bootEvent.shortTag = "ps";
        } else if ("boot_progress_pms_system_scan_start".equals(tag)) {
            bootEvent.shortTag = "pss";
        } else if ("boot_progress_pms_data_scan_start".equals(tag)) {
            bootEvent.shortTag = "pds";
        } else if ("boot_progress_pms_scan_end".equals(tag)) {
            bootEvent.shortTag = "pse";
        } else if ("boot_progress_pms_ready".equals(tag)) {
            bootEvent.shortTag = "pr";
        } else if ("boot_progress_pms_update_packages_end".equals(tag)) {
            bootEvent.shortTag = "pup";
        } else if ("boot_progress_ams_ready".equals(tag)) {
            bootEvent.shortTag = "ar";
        } else if ("boot_progress_activity_idle".equals(tag)) {
            bootEvent.shortTag = "ai";
        } else if ("boot_progress_enable_screen".equals(tag)) {
            bootEvent.shortTag = "es";
        } else if ("boot_progress_bind_keyguard".equals(tag)) {
            bootEvent.shortTag = "bk";
        } else if ("boot_progress_keyguard_drawn".equals(tag)) {
            bootEvent.shortTag = "kd";
        } else if ("wm_boot_animation_done".equals(tag)) {
            bootEvent.shortTag = "ad";
        } else if ("boot_progress_show_bootMessage".equals(tag)) {
            bootEvent.shortTag = "sm";
        } else if ("boot_progress_hide_bootMessage".equals(tag)) {
            bootEvent.shortTag = "hm";
        } else {
            VSlog.e(TAG, "Something ERROR unknown tag:" + tag);
        }
        bootEvent.elapsedTime = elapsedTime;
        bootEvent.isCollected = isCollected;
        synchronized (this.mLock) {
            if (!this.recordMap.containsKey("boot_progress_show_bootMessage") && "boot_progress_hide_bootMessage".equals(tag)) {
                VSlog.e(TAG, "no boot_progress_show_bootMessage ignore  boot_progress_hide_bootMessage");
                return;
            }
            if (!this.recordMap.containsKey(bootEvent.tag)) {
                this.recordMap.put(bootEvent.tag, bootEvent);
            } else {
                VSlog.e(TAG, "Something ERROR " + bootEvent.tag + " has exists");
            }
            if ((this.mScene & 1) == 0) {
                if ("wm_boot_animation_done".equals(tag)) {
                    reportData();
                }
            } else if ("boot_progress_keyguard_drawn".equals(tag)) {
                reportData();
            }
        }
    }

    public void reportData() {
        Set<Map.Entry<String, BootEvent>> set;
        Iterator<Map.Entry<String, BootEvent>> it;
        synchronized (this.mLock) {
            HashMap<String, String> mapData = new LinkedHashMap<>();
            mapData.put("scene", String.valueOf(this.mScene));
            Set<Map.Entry<String, BootEvent>> set2 = this.recordMap.entrySet();
            Iterator<Map.Entry<String, BootEvent>> it2 = set2.iterator();
            boolean valid = true;
            long showMessage = 0;
            long hideMessage = 0;
            long temp = 0;
            String tempShorTag = "k";
            while (it2.hasNext()) {
                Map.Entry<String, BootEvent> entry = it2.next();
                if ("sm".equals(entry.getValue().shortTag)) {
                    showMessage = entry.getValue().elapsedTime;
                }
                if ("hm".equals(entry.getValue().shortTag)) {
                    hideMessage = entry.getValue().elapsedTime;
                }
                String tag = tempShorTag + "_" + entry.getValue().shortTag;
                if (this.mValueStrList.contains(tag)) {
                    set = set2;
                    it = it2;
                } else {
                    set = set2;
                    it = it2;
                    VSlog.e(TAG, "ERROR, unknow tag:" + tag);
                    valid = false;
                }
                mapData.put(tempShorTag + "_" + entry.getValue().shortTag, String.valueOf(entry.getValue().elapsedTime - temp));
                VSlog.d(TAG, "key:" + entry.getKey() + " ,value:" + entry.getValue().elapsedTime + " ," + tempShorTag + "_" + entry.getValue().shortTag + VivoWmsFoldUiUtil.COLON_SEPARATOR + (entry.getValue().elapsedTime - temp));
                tempShorTag = entry.getValue().shortTag;
                temp = entry.getValue().elapsedTime;
                valid = valid;
                set2 = set;
                it2 = it;
                showMessage = showMessage;
            }
            if (showMessage != 0 && hideMessage != 0) {
                mapData.put("sm_hm", String.valueOf(hideMessage - showMessage));
            }
            VSlog.d(TAG, "total_time=" + (temp - this.mStartTime));
            mapData.put("total", String.valueOf(temp - this.mStartTime));
            if (valid) {
                mapData.put("valid", "1");
            } else {
                mapData.put("valid", "0");
            }
            VivoBootTimeInfo info = new VivoBootTimeInfo(mapData);
            VSlog.d(TAG, info.toString());
            info.report();
        }
    }

    public synchronized void dump(PrintWriter pw) {
        Set<Map.Entry<String, BootEvent>> set;
        synchronized (this.mLock) {
            set = this.recordMap.entrySet();
        }
        long temp = 0;
        if (pw != null) {
            pw.println("mStartTime:" + this.mStartTime);
        }
        if (pw != null) {
            pw.println("mScene:" + this.mScene);
        }
        if ((this.mScene & 1) != 0 && pw != null) {
            pw.println("mScene: SCENE_DEX");
        }
        if ((this.mScene & 2) != 0 && pw != null) {
            pw.println("mScene: SCENE_SETWIZARD");
        }
        String tempShorTag = "k";
        for (Map.Entry<String, BootEvent> entry : set) {
            if (pw != null) {
                pw.println("key:" + entry.getKey() + " ,value:" + entry.getValue().elapsedTime + " ," + tempShorTag + "_" + entry.getValue().shortTag + VivoWmsFoldUiUtil.COLON_SEPARATOR + (entry.getValue().elapsedTime - temp));
            }
            tempShorTag = entry.getValue().shortTag;
            temp = entry.getValue().elapsedTime;
        }
        if (pw != null) {
            pw.println("BOOT TIME:" + (temp - this.mStartTime) + "ms");
        }
    }
}

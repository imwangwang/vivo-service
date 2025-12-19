package com.vivo.services.rms.display.color;

import android.content.Context;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.IBinder;
import android.os.Looper;
import android.os.Message;
import android.util.ArrayMap;
import com.vivo.common.utils.VLog;
import com.vivo.services.rms.display.GlobalConfigs;
import com.vivo.services.rms.display.PhysicalDisplay;
import com.vivo.services.rms.display.PhysicalDisplayManager;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Iterator;

/* loaded from: classes.dex */
public class GrayTrackerManager {
    private static final int DEFAULT_GRAY_THRESHOLD_VALUE = 70;
    private static final PhysicalDisplayManager DISPLAY_MANAGER = PhysicalDisplayManager.getInstance();
    private static final ArrayList<GrayTracker> GRAY_TRACKER_LIST = new ArrayList<>();
    private static final ArrayMap<IBinder, GrayTracker> GRAY_TRACKER_MAP = new ArrayMap<>();
    private static final String LCM_ID_PATH = "/sys/lcm/lcm_id";
    private static final int MSG_UPDATE_SAMPLE_COLOR = 1;
    public static final String TAG = "GrayTrackerManager";
    private int DEFAULT_COLOR_SAMPLE_DURATION;
    private Context mContext;
    private int mDefaultGrayThreshold;
    private boolean mGrayEnable;
    private ColorTrackerHandler mHandler;
    private int mLogEnable;
    private int mSampleBrightHighThd;
    private int mSampleBrightLowThd;
    private HandlerThread thread;

    public void setGrayThreshold(int threshold) {
        this.mDefaultGrayThreshold = threshold;
        if (hasGrayTracker()) {
            Iterator<GrayTracker> it = GRAY_TRACKER_LIST.iterator();
            while (it.hasNext()) {
                GrayTracker grayTracker = it.next();
                grayTracker.setDefaultSampleGray(threshold);
            }
        }
    }

    public int getDefaultGrayThreshold() {
        return this.mDefaultGrayThreshold;
    }

    private static class Instance {
        private static final GrayTrackerManager INSTANCE = new GrayTrackerManager();

        private Instance() {
        }
    }

    public static GrayTrackerManager getInstance() {
        return Instance.INSTANCE;
    }

    private GrayTrackerManager() {
        this.mLogEnable = 0;
        this.mGrayEnable = false;
        this.DEFAULT_COLOR_SAMPLE_DURATION = 1000;
        this.mDefaultGrayThreshold = 70;
        this.mSampleBrightLowThd = 45;
    }

    public void initialize(Context context) {
        VLog.d(TAG, "GrayTrackerManager initialize：" + DISPLAY_MANAGER.getPhysicalDisplays().size());
        this.thread = new HandlerThread("ColorSampleTracker");
        this.thread.start();
        this.mHandler = new ColorTrackerHandler(this.thread.getLooper());
        this.mContext = context;
        initLowHeightNitThdValue(getLCMID());
        ArrayList<PhysicalDisplay> physicalDisplays = DISPLAY_MANAGER.getPhysicalDisplays();
        Iterator<PhysicalDisplay> it = physicalDisplays.iterator();
        while (it.hasNext()) {
            PhysicalDisplay display = it.next();
            GRAY_TRACKER_LIST.add(display.getGrayTracker());
            GRAY_TRACKER_MAP.put(display.getDisplayToken(), display.getGrayTracker());
        }
        requestGrayTracker();
    }

    private class ColorTrackerHandler extends Handler {
        private ColorTrackerHandler(Looper looper) {
            super(looper);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) {
            switch (msg.what) {
                case 1:
                    GrayTrackerManager.this.requestGrayTracker();
                    break;
            }
        }
    }

    public boolean hasGrayTracker() {
        return isGrayEnable() && GRAY_TRACKER_LIST.size() > 0;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void requestGrayTracker() {
        if (!isGrayEnable() || this.mHandler == null || this.mHandler.hasMessages(1)) {
            return;
        }
        for (int i = GRAY_TRACKER_LIST.size() - 1; i >= 0; i--) {
            GrayTracker grayTracker = GRAY_TRACKER_LIST.get(i);
            IBinder displayToken = grayTracker.getDisplayToken();
            if (displayToken != null) {
                boolean screenOn = DISPLAY_MANAGER.getPhysicalDisplay(displayToken).isScreenOn();
                if (screenOn && !GlobalConfigs.isNightMode()) {
                    grayTracker.startColorGrayTracker();
                }
            }
        }
        if (this.mHandler != null) {
            this.mHandler.sendMessageDelayed(this.mHandler.obtainMessage(1), this.DEFAULT_COLOR_SAMPLE_DURATION);
        }
    }

    public boolean isGrayEnable() {
        return this.mGrayEnable;
    }

    public void setGrayEnable(boolean grayEnable) {
        this.mGrayEnable = grayEnable;
        requestGrayTracker();
    }

    private void initLowHeightNitThdValue(String lcmId) {
        if (lcmId != null) {
            if ("2".equals(lcmId)) {
                this.mSampleBrightLowThd = 45;
            } else {
                this.mSampleBrightLowThd = 25;
            }
        }
        this.mSampleBrightHighThd = 120;
        this.mSampleBrightLowThd = BrightnessUtils.getBriByNit(this.mSampleBrightLowThd);
        this.mSampleBrightHighThd = BrightnessUtils.getBriByNit(this.mSampleBrightHighThd);
    }

    public int getSampleBrightHighThd() {
        return this.mSampleBrightHighThd;
    }

    public int getSampleBrightLowThd() {
        return this.mSampleBrightLowThd;
    }

    public void setSampleBrightHighThd(int sampleBrightHighThd) {
        this.mSampleBrightHighThd = sampleBrightHighThd;
    }

    public void setSampleBrightLowThd(int sampleBrightLowThd) {
        this.mSampleBrightLowThd = sampleBrightLowThd;
    }

    private String getLCMID() throws IOException {
        BufferedReader reader;
        String s;
        File file = new File(LCM_ID_PATH);
        if (!file.exists()) {
            VLog.d(TAG, "file:" + LCM_ID_PATH + " no exist.");
            return null;
        }
        try {
            reader = new BufferedReader(new FileReader(file));
            try {
                s = reader.readLine();
            } finally {
            }
        } catch (IOException e) {
            e.printStackTrace();
            VLog.d(TAG, "getLCMID error" + e.getMessage());
        }
        if (s != null && s.length() >= 10) {
            String lcmId = s.substring(8, 9);
            VLog.d(TAG, "getLCMID LCMID=" + lcmId);
            reader.close();
            return lcmId;
        }
        reader.close();
        return null;
    }
}

package com.android.server.display.color.graytracker;

import android.hardware.display.DisplayedContentSample;
import android.hardware.display.DisplayedContentSamplingAttributes;
import android.os.IBinder;
import android.view.SurfaceControl;
import com.android.server.display.common.utils.VivoWindowGrayState;
import com.android.server.multilandswin.VivoMultiLandsConstants;
import java.io.PrintWriter;
import java.util.ArrayList;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoGrayTrackerInfo {
    private static final int CHANNEL0 = 0;
    private static final int CHANNEL1 = 1;
    private static final int CHANNEL2 = 2;
    private static final int CHANNEL3 = 3;
    private static int COLOR_SAMPLE_COMPONENT_MASK = 4;
    private static final String TAG = "VivoGrayTrackerInfo";
    private int mCurrentFpsConfigId;
    private int mDisplayId;
    private IBinder mDisplayToken;
    private String mName;
    private long mPhysicalDisplayId;
    private VivoGrayTrackerManager mVivoGrayTrackerManager;
    private int DEFAULT_COLOR_SAMPLE_DURATION = 1000;
    public int mSampleFps = 10;
    private int mMaxFrames = 60;
    private int mSampleChannel = 2;
    private boolean mColorSamplingEnabled = false;
    private long mWaitContentDelayTime = 0;
    private final ArrayList<Float> mSupportedRefreshRates = new ArrayList<>();

    public VivoGrayTrackerInfo(VivoGrayTrackerManager m, IBinder token, long physicalDisplayId) {
        this.mDisplayId = 0;
        this.mCurrentFpsConfigId = -1;
        this.mPhysicalDisplayId = 0L;
        this.mName = null;
        this.mVivoGrayTrackerManager = null;
        this.mVivoGrayTrackerManager = m;
        this.mDisplayToken = token;
        this.mPhysicalDisplayId = physicalDisplayId;
        this.mDisplayId = this.mPhysicalDisplayId != SurfaceControl.getPrimaryPhysicalDisplayId() ? 1 : 0;
        this.mName = this.mDisplayId == 0 ? VivoMultiLandsConstants.LOCK_SIDE_PRIMARY : VivoMultiLandsConstants.LOCK_SIDE_SECONDARY;
        SurfaceControl.DynamicDisplayInfo dynamicInfo = SurfaceControl.getDynamicDisplayInfo(physicalDisplayId);
        SurfaceControl.DisplayMode[] configs = dynamicInfo.supportedDisplayModes;
        this.mCurrentFpsConfigId = dynamicInfo.activeDisplayModeId;
        for (SurfaceControl.DisplayMode displayMode : configs) {
            this.mSupportedRefreshRates.add(Float.valueOf(displayMode.vsyncRate));
        }
        VSlog.i(TAG, "VivoGrayTrackerInfo dynamicInfo = " + dynamicInfo.toString());
    }

    public void setCurrentFpsConfigId(int configId) {
        this.mCurrentFpsConfigId = configId;
    }

    public float getCurrentDisplayFps() {
        if (this.mCurrentFpsConfigId < 0 || this.mCurrentFpsConfigId > this.mSupportedRefreshRates.size() - 1) {
            return 0.0f;
        }
        return this.mSupportedRefreshRates.get(this.mCurrentFpsConfigId).floatValue();
    }

    public void setSampleFps(int fps) {
        this.mSampleFps = fps;
    }

    public int getSampleFps() {
        return this.mSampleFps;
    }

    public void setMaxTrackerFrames(int frames) {
        this.mMaxFrames = frames;
    }

    public void setSampleChannel(int channel) {
        this.mSampleChannel = channel;
    }

    public int getDisplayId() {
        return this.mDisplayId;
    }

    public long getPhysicalDisplayId() {
        return this.mPhysicalDisplayId;
    }

    public long getWaitContentDelayTime() {
        return this.mWaitContentDelayTime;
    }

    public void setWaitContentDelayTime(long time) {
        this.mWaitContentDelayTime = time;
    }

    public void addDelayTime(long time) {
        this.mWaitContentDelayTime += time;
    }

    public String getName() {
        return this.mName;
    }

    public IBinder getDisplayToken() {
        return this.mDisplayToken;
    }

    public void startColorGrayTracker() {
        onGetCurColorGray();
    }

    public void onGetCurColorGray() {
        if (this.mColorSamplingEnabled) {
            DisplayedContentSample sample = sampleColor(this.mSampleFps);
            if (sample != null && sample.getSampleComponent(getChannel(this.mSampleChannel)) != null) {
                long[] sampleComponent = sample.getSampleComponent(getChannel(this.mSampleChannel));
                if (this.mVivoGrayTrackerManager.isLogEnable()) {
                    float numMillis = (sample.getNumFrames() / this.mMaxFrames) * 1000.0f;
                    VSlog.d(TAG, "display:" + this.mName + " onSampleColor frames=" + sample.getNumFrames() + " numMillis=" + numMillis + " len=" + sampleComponent.length + " mSampleFps = " + this.mSampleFps + " mMaxFrames= " + this.mMaxFrames + " mWaitContentDelayTime = " + this.mWaitContentDelayTime + " allowModelTrack = " + this.mVivoGrayTrackerManager.allowModelTracking());
                }
                if (this.mVivoGrayTrackerManager.allowModelTracking()) {
                    VivoWindowGrayState.getInstance().notifySampleComponentChange(this.mDisplayId, sampleComponent);
                }
                this.mWaitContentDelayTime = 0L;
                return;
            }
            VSlog.e(TAG, "display:" + this.mName + " onSampleColor sample=" + sample);
            return;
        }
        VSlog.e(TAG, "display:" + this.mName + " mColorSamplingEnabled = " + this.mColorSamplingEnabled);
    }

    public long[] getGraySampleComponent() {
        DisplayedContentSample sample;
        if (this.mColorSamplingEnabled) {
            long waitVsyncTime = getCurrentDisplayFps() != 0.0f ? (long) (1000.0f / getCurrentDisplayFps()) : 1000 / this.mVivoGrayTrackerManager.getMaxVsyncRate();
            int waitVsyncTotalTime = 0;
            boolean sampleContentReady = isSampleContentReady();
            while (true) {
                if (sampleContentReady) {
                    break;
                }
                try {
                    Thread.sleep(waitVsyncTime);
                } catch (InterruptedException e) {
                }
                sampleContentReady = isSampleContentReady();
                waitVsyncTotalTime = (int) (waitVsyncTotalTime + waitVsyncTime);
                if (waitVsyncTotalTime > this.mVivoGrayTrackerManager.getGrayTrackerDeleayTime()) {
                    VSlog.e(TAG, "dumpsampleContent waitVsyncTime timeout = " + waitVsyncTotalTime + " ms  GrayTrackerDeleayTime = " + this.mVivoGrayTrackerManager.getGrayTrackerDeleayTime() + " displayId = " + this.mDisplayId + " sampleContentReady = " + sampleContentReady);
                    break;
                }
            }
            if (sampleContentReady && (sample = sampleColor(this.mSampleFps)) != null && sample.getSampleComponent(getChannel(this.mSampleChannel)) != null) {
                long[] sampleComponent = sample.getSampleComponent(getChannel(this.mSampleChannel));
                return sampleComponent;
            }
        }
        return null;
    }

    public void enableGrayTracker() {
        if (this.mColorSamplingEnabled) {
            return;
        }
        if (this.mMaxFrames <= 0) {
            VSlog.e(TAG, "Default display has a zero or negative framerate.");
            return;
        }
        DisplayedContentSamplingAttributes attributes = getSamplingAttributes();
        if (attributes != null) {
            VSlog.d(TAG, "Color sampling mask=0x" + Integer.toHexString(attributes.getComponentMask()) + " dataSpace=0x" + Integer.toHexString(attributes.getDataspace()) + " pixelFormat=0x" + Integer.toHexString(attributes.getPixelFormat()));
        } else {
            VSlog.d(TAG, "attributes is null");
        }
        if (attributes != null && attributes.getPixelFormat() == 55 && (attributes.getComponentMask() & COLOR_SAMPLE_COMPONENT_MASK) != 0) {
            this.mColorSamplingEnabled = enableGrayTracker(true, this.mMaxFrames);
            this.mWaitContentDelayTime = 0L;
            VSlog.d(TAG, "turning on color sampling for " + this.mMaxFrames + " frames, success=" + this.mColorSamplingEnabled);
            return;
        }
        VSlog.e(TAG, "enableGrayTracker fail please check attributes!!!");
    }

    public void disableGrayTracker() {
        if (!this.mColorSamplingEnabled) {
            return;
        }
        enableGrayTracker(false, 0);
        this.mColorSamplingEnabled = false;
        VSlog.d(TAG, "turning off color sampling");
    }

    public boolean isSampleContentReady() {
        DisplayedContentSample sample;
        long[] sampleComponent;
        if (this.mColorSamplingEnabled && (sample = sampleColor(this.mSampleFps)) != null && sample.getSampleComponent(getChannel(this.mSampleChannel)) != null && (sampleComponent = sample.getSampleComponent(getChannel(this.mSampleChannel))) != null && sampleComponent.length > 0) {
            long sum = 0;
            boolean success = false;
            int i = 0;
            while (true) {
                if (i >= sampleComponent.length) {
                    break;
                }
                sum += sampleComponent[i];
                if (sum <= 0) {
                    i++;
                } else {
                    success = true;
                    break;
                }
            }
            if (this.mVivoGrayTrackerManager.isLogEnable()) {
                VSlog.d(TAG, "mDisplayId: " + this.mDisplayId + " sampleContentIsReady = " + success + " sum = " + sum);
            }
            return success;
        }
        if (this.mVivoGrayTrackerManager.isLogEnable()) {
            VSlog.d(TAG, "mDisplayId: " + this.mDisplayId + " mColorSamplingEnabled = " + this.mColorSamplingEnabled + " sample is not ready!");
            return false;
        }
        return false;
    }

    public boolean isGrayTrackerEnabled() {
        return this.mColorSamplingEnabled;
    }

    public DisplayedContentSample sampleColor(int noFramesToSample) {
        return SurfaceControl.getDisplayedContentSample(this.mDisplayToken, noFramesToSample, 0L);
    }

    public DisplayedContentSamplingAttributes getSamplingAttributes() {
        return SurfaceControl.getDisplayedContentSamplingAttributes(this.mDisplayToken);
    }

    public boolean enableGrayTracker(boolean enable, int noFrames) {
        return SurfaceControl.setDisplayedContentSamplingEnabled(this.mDisplayToken, enable, COLOR_SAMPLE_COMPONENT_MASK, noFrames);
    }

    public DisplayedContentSample.ColorComponent getChannel(int channel_id) {
        DisplayedContentSample.ColorComponent channel = DisplayedContentSample.ColorComponent.CHANNEL2;
        switch (channel_id) {
            case 0:
                DisplayedContentSample.ColorComponent channel2 = DisplayedContentSample.ColorComponent.CHANNEL0;
                return channel2;
            case 1:
                DisplayedContentSample.ColorComponent channel3 = DisplayedContentSample.ColorComponent.CHANNEL1;
                return channel3;
            case 2:
                DisplayedContentSample.ColorComponent channel4 = DisplayedContentSample.ColorComponent.CHANNEL2;
                return channel4;
            case 3:
                DisplayedContentSample.ColorComponent channel5 = DisplayedContentSample.ColorComponent.CHANNEL3;
                return channel5;
            default:
                return channel;
        }
    }

    public void dump(PrintWriter pw) {
        pw.println("");
        pw.println(" ---------- VivoGrayTrackerInfo ----------- ");
        pw.println("");
        pw.println(" ----  Display name : " + this.mName);
        pw.println("");
        pw.println(" ----  Display screenStatus : " + (this.mVivoGrayTrackerManager.getCurrentPolicy().isScreenOn(this.mDisplayId) ? "On" : "Off"));
        pw.println("");
        pw.println(" ---- Gray Tracker Display mPhysicalDisplayId : " + this.mPhysicalDisplayId);
        pw.println("");
        pw.println(" ---- Gray Tracker Display mDisplayId : " + this.mDisplayId);
        pw.println("");
        pw.println(" ---- Gray Tracker Display mColorSamplingEnabled : " + this.mColorSamplingEnabled);
        pw.println("");
        pw.println(" ---- Gray Tracker Display mSampleFrames : " + this.mSampleFps);
        pw.println("");
        pw.println(" ---- Gray Tracker Display mMaxFrames : " + this.mMaxFrames);
        pw.println("");
        pw.println(" ---- Gray Tracker Display mSampleChannel : " + this.mSampleChannel);
        pw.println("");
        pw.println(" ---- Gray Tracker Display mCurrentFpsConfigId : " + this.mCurrentFpsConfigId);
        pw.println("");
        pw.println(" ---- Gray Tracker Display Current Fps : " + getCurrentDisplayFps());
        if (this.mColorSamplingEnabled && this.mVivoGrayTrackerManager.getCurrentPolicy().isScreenOn(this.mDisplayId)) {
            long[] sampleComponent = getGraySampleComponent();
            pw.println("");
            pw.println(" ---------- GraySampleComponent ----------- ");
            pw.println("");
            pw.println(" ----  Gray Tracker Display GraySampleComponent : " + sampleComponent);
            if (sampleComponent != null) {
                long sum = 0;
                for (long j : sampleComponent) {
                    sum += j;
                }
                pw.println("");
                pw.println("------ sum : " + sum);
                pw.println("");
                if (sum > 0) {
                    for (int i = 0; i < sampleComponent.length; i++) {
                        String sample = "----- from " + ((i / sampleComponent.length) * 255.0f) + " to " + (((i + 1) / sampleComponent.length) * 255.0f) + " : " + sampleComponent[i] + " / " + String.format("%.2f", Float.valueOf((sampleComponent[i] / sum) * 100.0f)) + "%";
                        pw.println(sample);
                        pw.println("");
                    }
                    return;
                }
                return;
            }
            pw.println("");
            pw.println("Dump Gray SampleComponent null");
            pw.println("");
        }
    }
}

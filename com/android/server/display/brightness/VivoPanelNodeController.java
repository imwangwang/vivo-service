package com.android.server.display.brightness;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.provider.Settings;
import com.android.internal.os.BackgroundThread;
import com.android.server.display.common.callback.IBrightnessCallback;
import com.android.server.display.common.callback.PackageActivityListener;
import com.android.server.display.common.config.LcmContext;
import com.android.server.display.common.config.LcmFeature;
import com.android.server.display.common.config.LcmProperty;
import com.android.server.display.common.utils.ApplicationPackageObserver;
import com.android.server.display.common.utils.LcmSensorManager;
import com.android.server.display.common.utils.VivoBrightness;
import com.android.server.display.common.utils.VivoLcmUtils;
import java.util.ArrayList;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoPanelNodeController implements PackageActivityListener, IBrightnessCallback {
    private static final int MSG_PANEL_NODE_ACTIVITY_CHANGE = 2;
    private static final int MSG_PANEL_NODE_APP_CHANGE = 3;
    private static final int MSG_PANEL_NODE_BRIGHTNESS_CHANGED = 1;
    private static final int MSG_PANEL_NODE_INIT = 0;
    private static final int PANEL_NODE_CONDITION_MAX_NUM = 10;
    private static final int PANEL_NODE_CONDITION_MIN_NUM = 1;
    private static final String PANEL_NODE_STRING_UNKNOWN = "unknown";
    private static final String TAG = "VivoPanelNodeController";
    private static JSONObject mConfigObject;
    private static Context mContext;
    private configConditions[] mConditions;
    private static volatile VivoPanelNodeController mVivoPanelNodeController = null;
    private static ApplicationPackageObserver mAppObserver = null;
    private static volatile boolean mPanelNodeEnableStatus = false;
    private static VivoPanelNodeControllerHandler mHandler = null;
    private static volatile String mCurrentApp = "unknown";
    private static volatile String mCurrentActivity = "unknown";
    private static volatile int mCurrentBrightnessNit = 0;
    private static volatile String mValueToPanelNode = "unknown";
    private String mPrimaryDisplayNodePath = LcmContext.LCM_PANEL_INFO_PATH;
    private boolean mWhiteListLimitStatus = false;
    private boolean mBrightnessLimitStatus = false;
    private String mSupportProduct = "unknown";
    private int mConfifConditionsLength = 0;

    public static synchronized VivoPanelNodeController getInstance(Context context) {
        if (mVivoPanelNodeController == null) {
            synchronized (VivoPanelNodeController.class) {
                if (mVivoPanelNodeController == null) {
                    mVivoPanelNodeController = new VivoPanelNodeController(context);
                }
            }
        }
        return mVivoPanelNodeController;
    }

    public static synchronized VivoPanelNodeController getExistInstance() {
        return mVivoPanelNodeController;
    }

    private VivoPanelNodeController(Context context) {
        mContext = context.getApplicationContext();
        startHandler();
        processMsg(0);
    }

    private void startHandler() {
        mHandler = new VivoPanelNodeControllerHandler(BackgroundThread.get().getLooper());
    }

    public void onDestroy() {
    }

    private String getMatchedValue() {
        for (int i = 0; i < this.mConfifConditionsLength; i++) {
            if (this.mConditions[i].getConditionMatchedStatus(mCurrentApp, mCurrentActivity, mCurrentBrightnessNit)) {
                String value = this.mConditions[i].getConditionValue();
                VSlog.d(TAG, "Get matched value " + value + ", name , condition index " + i);
                return value;
            }
        }
        return "unknown";
    }

    private void writeValueToPanelNode(String value) {
        if (value != mValueToPanelNode) {
            mValueToPanelNode = value;
            VSlog.d(TAG, "Write " + mValueToPanelNode + " to driver");
            VivoLcmUtils.writeKernelNode(this.mPrimaryDisplayNodePath, value);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleValueUpdated() {
        String value = getMatchedValue();
        if (value != "unknown") {
            writeValueToPanelNode(value);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void loadConfig() throws JSONException {
        try {
            if (!VivoLcmUtils.isFileExist(LcmContext.VIVO_LCM_PANEL_NODE_CONFIG_PATH)) {
                VSlog.e(TAG, "Config file doesn't exist ");
                return;
            }
            String fileContent = VivoLcmUtils.readJson(LcmContext.VIVO_LCM_PANEL_NODE_CONFIG_PATH);
            mConfigObject = new JSONObject(fileContent);
            this.mSupportProduct = mConfigObject.getString("product");
            if (!LcmProperty.mProductModel.equals(this.mSupportProduct)) {
                VSlog.e(TAG, "Unsupported product " + LcmProperty.mProductModel + ", config " + this.mSupportProduct);
                return;
            }
            this.mPrimaryDisplayNodePath = mConfigObject.getString("primaryNode");
            this.mWhiteListLimitStatus = "true".equals(mConfigObject.getString("whiteListLimit"));
            this.mBrightnessLimitStatus = "true".equals(mConfigObject.getString("brightnessLimit"));
            JSONArray conditionsArray = mConfigObject.getJSONArray("conditions");
            int arrayLenth = conditionsArray.length();
            if (arrayLenth >= 1 && arrayLenth <= 10) {
                this.mConfifConditionsLength = arrayLenth;
                this.mConditions = new configConditions[this.mConfifConditionsLength];
                for (int i = 0; i < this.mConfifConditionsLength; i++) {
                    JSONObject obj = conditionsArray.getJSONObject(i);
                    this.mConditions[i] = new configConditions(obj, this.mWhiteListLimitStatus, this.mBrightnessLimitStatus);
                }
                if (this.mBrightnessLimitStatus && LcmFeature.mSupportBrUnifiedMapping) {
                    float brightnessFloat = Settings.System.getFloatForUser(mContext.getContentResolver(), "screen_brightness_float", 0.5f, -2);
                    int brightnessLcm = LcmSensorManager.algo2Lcm(brightnessFloat);
                    mCurrentBrightnessNit = LcmSensorManager.lcm2nit(brightnessLcm);
                    VivoBrightness.registerBrightnessListener(this);
                }
                if (this.mWhiteListLimitStatus) {
                    mAppObserver = ApplicationPackageObserver.getInstance(mContext);
                    mAppObserver.registerListener(this);
                }
                mPanelNodeEnableStatus = true;
                VSlog.d(TAG, "config parameter product " + this.mSupportProduct + ", node path " + this.mPrimaryDisplayNodePath + ", white list limit " + this.mWhiteListLimitStatus + ", brightness limit status " + this.mBrightnessLimitStatus);
                return;
            }
            VSlog.e(TAG, "Invalid conditions length " + arrayLenth);
        } catch (JSONException e) {
            VSlog.e(TAG, "Failed to parse config file, exception: " + e);
            mPanelNodeEnableStatus = false;
        }
    }

    private class configConditions {
        private boolean mBrightnessLimitStatus;
        private int mNitLowerLimit;
        private int mNitUpperLimit;
        private String mValue;
        private List<String> mWhiteList = new ArrayList();
        private boolean mWhiteListStatus;

        public configConditions(JSONObject obj, boolean whiteListStatus, boolean brightnessLimitStatus) throws JSONException {
            this.mWhiteListStatus = false;
            this.mBrightnessLimitStatus = false;
            this.mNitLowerLimit = 0;
            this.mNitUpperLimit = 2000;
            this.mValue = "unknown";
            try {
                this.mWhiteListStatus = whiteListStatus;
                this.mBrightnessLimitStatus = brightnessLimitStatus;
                this.mNitLowerLimit = obj.getInt("nitLowerLimit");
                this.mNitUpperLimit = obj.getInt("nitUpperLimit");
                this.mValue = obj.getString(LcmContext.LCM_JSON_VALUE_OBJ);
                JSONArray appArray = obj.getJSONArray("appName");
                getConfigArray(appArray);
                JSONArray appArray2 = obj.getJSONArray("appActivity");
                getConfigArray(appArray2);
            } catch (JSONException e) {
                VSlog.e(VivoPanelNodeController.TAG, "Failed to get condition parameter, exception: " + e);
            }
        }

        public boolean getConditionMatchedStatus(String appName, String activityName, int brightnessNit) {
            if (this.mWhiteListStatus && !this.mWhiteList.contains("others") && !this.mWhiteList.contains(appName) && !this.mWhiteList.contains(activityName)) {
                return false;
            }
            if (this.mBrightnessLimitStatus) {
                return brightnessNit >= this.mNitLowerLimit && brightnessNit <= this.mNitUpperLimit;
            }
            return true;
        }

        public String getConditionValue() {
            return this.mValue;
        }

        private void getConfigArray(JSONArray nameArray) throws JSONException {
            for (int i = 0; i < nameArray.length(); i++) {
                try {
                    String name = nameArray.getString(i);
                    if (this.mWhiteList.contains(name)) {
                        VSlog.d(VivoPanelNodeController.TAG, "name " + name + " already exists.");
                    } else {
                        this.mWhiteList.add(name);
                        VSlog.d(VivoPanelNodeController.TAG, "Add " + name + " to white list");
                    }
                } catch (JSONException e) {
                    VSlog.e(VivoPanelNodeController.TAG, "Failed to get config array, exception: " + e);
                    return;
                }
            }
        }
    }

    private void processMsg(int what) {
        if (mHandler != null) {
            if (mHandler.hasMessages(what)) {
                mHandler.removeMessages(what);
            }
            mHandler.sendEmptyMessage(what);
        }
    }

    private void processMsg(int what, int delayTime) {
        if (mHandler != null) {
            if (mHandler.hasMessages(what)) {
                mHandler.removeMessages(what);
            }
            mHandler.sendEmptyMessageDelayed(what, delayTime);
        }
    }

    private class VivoPanelNodeControllerHandler extends Handler {
        public VivoPanelNodeControllerHandler(Looper looper) {
            super(looper, null, true);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) throws JSONException {
            switch (msg.what) {
                case 0:
                    VivoPanelNodeController.this.loadConfig();
                    break;
                case 1:
                case 2:
                case 3:
                    VivoPanelNodeController.this.handleValueUpdated();
                    break;
            }
        }
    }

    @Override // com.android.server.display.common.callback.PackageActivityListener
    public void onForegroundPackageChanged(String name) {
        if (name != null && mPanelNodeEnableStatus && !mCurrentApp.equals(name) && this.mWhiteListLimitStatus) {
            mCurrentApp = name;
            processMsg(3);
            VSlog.d(TAG, "onForegroundPackageChanged, switch to app " + name);
        }
    }

    @Override // com.android.server.display.common.callback.PackageActivityListener
    public void onForegroundActivityChanged(String name, int state) {
        if (name != null && mPanelNodeEnableStatus && this.mWhiteListLimitStatus && 1 == state) {
            mCurrentActivity = name;
            processMsg(2);
            VSlog.d(TAG, "onForegroundActivityChanged, switch to " + name);
        }
    }

    @Override // com.android.server.display.common.callback.PackageActivityListener
    public void onSplitModeChanged(boolean isSplitMode) {
    }

    @Override // com.android.server.display.common.callback.IBrightnessCallback
    public void onBrightnessChanged(int display, int brightness) {
    }

    @Override // com.android.server.display.common.callback.IBrightnessCallback
    public void onBrightnessNitChanged(int display, double nits) {
        if (mPanelNodeEnableStatus && this.mBrightnessLimitStatus) {
            mCurrentBrightnessNit = (int) nits;
            processMsg(1, 1000);
            VSlog.d(TAG, "Brightness nit is changed to " + nits);
        }
    }
}

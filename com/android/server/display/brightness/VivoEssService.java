package com.android.server.display.brightness;

import android.content.Context;
import com.android.server.display.common.VivoLtmController;
import com.android.server.display.common.callback.PackageActivityListener;
import com.android.server.display.common.config.LcmContext;
import com.android.server.display.common.config.LcmFeature;
import com.android.server.display.common.config.LcmProperty;
import com.android.server.display.common.utils.ApplicationPackageObserver;
import com.android.server.display.common.utils.VivoLcmUtils;
import java.util.ArrayList;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoEssService implements PackageActivityListener {
    static final String TAG = "VivoEssService";
    private ApplicationPackageObserver mAppObserver;
    private Context mContext;
    private VivoLtmController mVivoLtmController;
    private static volatile VivoEssService mVivoEssService = null;
    private static String mCurrentPackage = "unknown";
    private List<String> mESS2AppBlackList = new ArrayList();
    private volatile boolean mInESS2State = false;
    private boolean mInitState = false;
    private boolean mFactoryMode = LcmProperty.getBoolean(LcmProperty.FACTORY_MODE);
    private boolean mEssStateFunctionDisabled = false;

    private VivoEssService(Context context) throws JSONException {
        this.mAppObserver = null;
        this.mVivoLtmController = null;
        VSlog.d(TAG, "VivoEssService init.");
        this.mContext = context;
        this.mVivoLtmController = VivoLtmController.getInstance(context);
        this.mAppObserver = ApplicationPackageObserver.getInstance(context);
        this.mAppObserver.registerListener(this);
        loadDisplayEnhanceListConfig();
    }

    public static VivoEssService getInstance(Context context) {
        if (mVivoEssService == null) {
            synchronized (VivoEssService.class) {
                if (mVivoEssService == null) {
                    mVivoEssService = new VivoEssService(context);
                }
            }
        }
        return mVivoEssService;
    }

    @Override // com.android.server.display.common.callback.PackageActivityListener
    public void onForegroundPackageChanged(String name) {
        VSlog.d(TAG, "Application switch to " + name);
        mCurrentPackage = name;
        if (LcmFeature.mSupportESS2 && !this.mFactoryMode) {
            processEss2State(name);
        }
    }

    @Override // com.android.server.display.common.callback.PackageActivityListener
    public void onForegroundActivityChanged(String name, int state) {
    }

    @Override // com.android.server.display.common.callback.PackageActivityListener
    public void onSplitModeChanged(boolean isSplitMode) {
    }

    private void processEss2State(String appName) {
        if (this.mVivoLtmController == null || this.mEssStateFunctionDisabled) {
            VSlog.d(TAG, "Controller is not ready. Ess function disable state " + this.mEssStateFunctionDisabled);
        } else {
            boolean state = !this.mESS2AppBlackList.contains(appName);
            setEssState(state);
        }
    }

    private void setEssState(boolean state) {
        if (this.mInESS2State != state) {
            VSlog.d(TAG, "Set Ess state to " + state);
            this.mInESS2State = state;
            this.mVivoLtmController.setESS2State(this.mInESS2State);
        }
    }

    public void setEssFunctionState(boolean functionDisabled) {
        VSlog.d(TAG, "Set Ess Function disable state to " + functionDisabled);
        this.mEssStateFunctionDisabled = functionDisabled;
        boolean z = false;
        if (!functionDisabled && !this.mESS2AppBlackList.contains(mCurrentPackage)) {
            z = true;
        }
        setEssState(z);
    }

    private void loadDisplayEnhanceListConfig() throws JSONException {
        try {
            this.mInitState = true;
            String fileContent = VivoLcmUtils.readJson(LcmContext.VIVO_DISPLAY_ENHANCE_LIST_PATH);
            if (fileContent == null) {
                VSlog.d(TAG, "Failed to read config file");
                return;
            }
            JSONObject configObject = new JSONObject(fileContent);
            if (LcmFeature.mSupportESS2) {
                JSONArray stringArray = configObject.getJSONArray("ESS2BlackList");
                for (int i = 0; i < stringArray.length(); i++) {
                    this.mESS2AppBlackList.add(stringArray.getString(i));
                }
            }
        } catch (JSONException e) {
            VSlog.e(TAG, "Failed to parse config file, exception: " + e);
        }
    }
}

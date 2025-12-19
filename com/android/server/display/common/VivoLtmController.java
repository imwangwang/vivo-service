package com.android.server.display.common;

import android.content.Context;
import android.os.Binder;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.IBinder;
import android.os.Looper;
import android.os.Message;
import android.os.Parcel;
import android.os.RemoteException;
import android.os.ServiceManager;
import com.android.server.display.common.callback.IVivoDisplayStateCallback;
import com.android.server.display.common.config.LcmContext;
import com.android.server.display.common.config.LcmFeature;
import com.android.server.display.common.utils.VivoDisplayState;
import com.android.server.display.common.utils.VivoLcmUtils;
import com.vivo.server.adapter.ServiceAdapterFactory;
import com.vivo.server.adapter.lcm.AbsVivoDisplayLcmControlImpl;
import java.util.HashMap;
import java.util.Map;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoLtmController implements IVivoDisplayStateCallback {
    public static final int LTM_ON_LIGHT_LUX_THRESHOLD = 10000;
    public static final int LTM_USER_DEFAULT = 0;
    public static final int LTM_USER_GAME = 1;
    public static final int LTM_USER_HDR = 3;
    public static final int LTM_USER_ID_MAX = 5;
    public static final int LTM_USER_SLEEP_COMPORT = 4;
    public static final int LTM_USER_SRE = 0;
    public static final int LTM_USER_VIDEO = 2;
    private static final int MSG_DISABLE_LTM = 2;
    private static final int MSG_ENABLE_LTM = 1;
    private static final int MSG_SET_AUTO_REFRESH_STATUS = 4;
    private static final int MSG_SET_LUX = 3;
    private static final int SURFACE_FLINGER_TRANSACTION_SET_LTM_BINDER = 31046;
    static final String TAG = "VivoLtmController";
    private static final int TRANSACTION_LTM_AUTO_REFRESH_STATUS = 1000;
    private static final int mInitDreLevel = 0;
    private final Context mContext;
    private int[] mDreLevel;
    private LtmHandler mHandler;
    private HandlerThread mHandlerThread;
    private long mLtmStartTime;
    private int[] mLuxLevel;
    private AbsVivoDisplayLcmControlImpl mVivoDisplayLcmControlImpl;
    private VivoDisplayState mVivoDisplayStateManager;
    private ServiceAdapterFactory serviceAdapter;
    private static volatile VivoLtmController mVivoLtmController = null;
    public static Map<Integer, UserInfo> mUsrsInfoMap = new HashMap();
    public static int mUserId = 0;
    private boolean mLtmOn = false;
    private final Object mLock = new Object();
    private boolean mTest = false;
    private int mCurDreLevel = 0;
    private int mLtmStartLux = 10000;
    private HashMap<Integer, LtmDisplayState> mLtmDisplayStateMap = new HashMap<>();
    private Binder mLtmBinder = null;
    private boolean mAutoRefreshState = false;
    private final IBinder.DeathRecipient mLtmBinderDeathRecipient = new IBinder.DeathRecipient() { // from class: com.android.server.display.common.VivoLtmController.1
        @Override // android.os.IBinder.DeathRecipient
        public void binderDied() {
            if (VivoLtmController.this.mLtmBinder != null) {
                VivoLtmController.this.mLtmBinder.unlinkToDeath(this, 0);
                VivoLtmController.this.mLtmBinder = null;
            }
        }
    };

    private class UserInfo {
        boolean mEnable;
        String mName;
        int mUid;

        public UserInfo(int uid, String name, boolean enable) {
            this.mUid = uid;
            this.mName = name;
            this.mEnable = enable;
        }

        public void setLtmStatus(boolean enable) {
            if (this.mEnable != enable) {
                this.mEnable = enable;
            }
        }

        public boolean getLtmStatus() {
            return this.mEnable;
        }
    }

    private class LtmDisplayState {
        public int mDisplayId;
        public int mDisplayState;

        public LtmDisplayState(int displayId, int state) {
            this.mDisplayId = -1;
            this.mDisplayState = 0;
            this.mDisplayId = displayId;
            this.mDisplayState = state;
        }
    }

    public VivoLtmController(Context context) throws JSONException {
        this.mVivoDisplayLcmControlImpl = null;
        this.mVivoDisplayStateManager = null;
        if (isAvailable()) {
            if (LcmContext.mIsQcom || ((LcmContext.mIsMtk && LcmFeature.mMtkDreLimit) || LcmContext.mIsUnisoc)) {
                this.serviceAdapter = ServiceAdapterFactory.getServiceAdapterFactory();
                if (this.serviceAdapter != null) {
                    this.mVivoDisplayLcmControlImpl = this.serviceAdapter.getVivoDisplayLcmControlImpl();
                    if (this.mVivoDisplayLcmControlImpl == null) {
                        VSlog.e(TAG, "LTM:mVivoDisplayLcmControlImpl is null");
                    }
                    if (LcmContext.mIsQcom && LcmFeature.mEnableAutoRefresh) {
                        initLtmBinder();
                    }
                }
            }
            if (LcmFeature.mMtkDreLevel) {
                initDreConfig();
            }
            startLtmThread();
            this.mVivoDisplayStateManager = VivoDisplayState.getInstance();
            VivoDisplayState.registerDisplayStateListener(this);
        }
        this.mLtmStartTime = System.currentTimeMillis();
        this.mContext = context.getApplicationContext();
    }

    public static synchronized VivoLtmController getInstance(Context context) {
        if (mVivoLtmController == null) {
            mVivoLtmController = new VivoLtmController(context);
        }
        return mVivoLtmController;
    }

    @Override // com.android.server.display.common.callback.IVivoDisplayStateCallback
    public void onDisplayStateChanged(int displayId, int state) {
        synchronized (this.mLock) {
            if (this.mLtmDisplayStateMap.containsKey(Integer.valueOf(displayId))) {
                LtmDisplayState displayState = this.mLtmDisplayStateMap.get(Integer.valueOf(displayId));
                if (state == 1) {
                    for (Integer key : mUsrsInfoMap.keySet()) {
                        UserInfo info = mUsrsInfoMap.get(key);
                        info.setLtmStatus(false);
                    }
                    updateLtmStatus();
                }
                displayState.mDisplayState = state;
                displayState.mDisplayId = displayId;
            } else {
                this.mLtmDisplayStateMap.put(Integer.valueOf(displayId), new LtmDisplayState(displayId, state));
            }
        }
    }

    public boolean isAvailable() {
        return LcmFeature.mIsLtmAvailable;
    }

    public boolean registUserInfo(int id, String name) {
        return registUserInfo(id, name, false);
    }

    public boolean registUserInfo(int id, String name, boolean enable) {
        if (!isAvailable()) {
            VSlog.e(TAG, "FEATURE_LTM is not enable");
            return false;
        }
        synchronized (this.mLock) {
            if (mUsrsInfoMap.containsKey(Integer.valueOf(id))) {
                return false;
            }
            UserInfo info = new UserInfo(id, name, enable);
            mUsrsInfoMap.put(Integer.valueOf(id), info);
            VSlog.d(TAG, "registUserInfo: id=" + id + " name=" + name + " size=" + mUsrsInfoMap.size());
            return updateLtmStatus();
        }
    }

    public boolean unregistUserInfo(int id) {
        if (!isAvailable()) {
            VSlog.e(TAG, "FEATURE_LTM is not enable");
            return false;
        }
        synchronized (this.mLock) {
            if (!mUsrsInfoMap.containsKey(Integer.valueOf(id))) {
                return false;
            }
            UserInfo info = mUsrsInfoMap.get(Integer.valueOf(id));
            VSlog.d(TAG, "unregistUserInfo: id=" + id + " name=" + info.mName + " size=" + mUsrsInfoMap.size());
            mUsrsInfoMap.remove(Integer.valueOf(id));
            return updateLtmStatus();
        }
    }

    private boolean updateLtmStatus() {
        for (Integer key : mUsrsInfoMap.keySet()) {
            UserInfo info = mUsrsInfoMap.get(key);
            if (info.getLtmStatus()) {
                enableLtm();
                return true;
            }
        }
        disableLtm();
        return true;
    }

    public boolean setLtmStatus(int id, boolean enable) {
        if (!isAvailable()) {
            VSlog.e(TAG, "FEATURE_LTM is not enable");
            return false;
        }
        synchronized (this.mLock) {
            if (!mUsrsInfoMap.containsKey(Integer.valueOf(id))) {
                VSlog.e(TAG, "Please registUserInfo at first for id=" + id + " enable=" + enable);
                return false;
            }
            UserInfo info = mUsrsInfoMap.get(Integer.valueOf(id));
            info.setLtmStatus(enable);
            VSlog.d(TAG, "setLtmStatus: id=" + id + " name=" + info.mName + " enable=" + enable);
            return updateLtmStatus();
        }
    }

    public void setLuxOnTest(boolean on) {
        synchronized (this.mLock) {
            this.mTest = true;
            setLtmStatus(0, on);
        }
    }

    private void enableLtm() {
        if (!this.mLtmOn) {
            VSlog.d(TAG, "enableLtm");
            this.mLtmOn = true;
            if (this.mVivoDisplayLcmControlImpl != null) {
                for (LtmDisplayState displayState : this.mLtmDisplayStateMap.values()) {
                    if (displayState.mDisplayState == 2) {
                        Message msg = this.mHandler.obtainMessage();
                        msg.what = 1;
                        msg.arg1 = displayState.mDisplayId;
                        this.mHandler.sendMessage(msg);
                    }
                }
            }
            this.mLtmStartTime = System.currentTimeMillis();
            return;
        }
        if (this.mTest) {
            this.mLtmStartTime = System.currentTimeMillis();
            this.mTest = false;
        }
    }

    private void disableLtm() {
        if (this.mLtmOn) {
            VSlog.d(TAG, "disableLtm");
            this.mLtmOn = false;
            if (this.mVivoDisplayLcmControlImpl != null) {
                for (LtmDisplayState displayState : this.mLtmDisplayStateMap.values()) {
                    if (displayState.mDisplayState == 2) {
                        Message msg = this.mHandler.obtainMessage();
                        msg.what = 2;
                        msg.arg1 = displayState.mDisplayId;
                        this.mHandler.sendMessage(msg);
                    }
                }
                if (LcmFeature.mMtkDreLevel && this.mCurDreLevel != 0) {
                    this.mVivoDisplayLcmControlImpl.setReadabilityLevel(0);
                }
            }
        }
    }

    public void setLux(int lux) {
        if (!isAvailable()) {
            VSlog.e(TAG, "FEATURE_LTM is not enable");
            return;
        }
        synchronized (this.mLock) {
            setLtmStatus(0, lux >= this.mLtmStartLux);
            if (this.mVivoDisplayLcmControlImpl != null && LcmContext.mIsUnisoc) {
                Message msg = this.mHandler.obtainMessage();
                msg.what = 3;
                msg.arg1 = lux;
                this.mHandler.sendMessage(msg);
                return;
            }
            if (this.mVivoDisplayLcmControlImpl != null && LcmFeature.mMtkDreLevel) {
                int dreLevel = luxLevelToDreLevel(lux);
                VSlog.d(TAG, "setReadabilityLevel: mCurDreLevel  = " + this.mCurDreLevel + "   dreLevel = " + dreLevel + "  lux = " + lux);
                if (this.mCurDreLevel != dreLevel && this.mLtmOn) {
                    this.mVivoDisplayLcmControlImpl.setReadabilityLevel(dreLevel);
                    this.mCurDreLevel = dreLevel;
                } else if (!this.mLtmOn && this.mCurDreLevel != 0) {
                    this.mVivoDisplayLcmControlImpl.setReadabilityLevel(0);
                    this.mCurDreLevel = dreLevel;
                }
            }
        }
    }

    public void setLtmStartLux(int lux) {
        synchronized (this.mLock) {
            this.mLtmStartLux = lux;
        }
    }

    private void initReadabilityLevel() {
        if (this.mVivoDisplayLcmControlImpl != null) {
            this.mVivoDisplayLcmControlImpl.setReadabilityLevel(0);
        }
    }

    private void initDreConfig() throws JSONException {
        int dreArrayLength;
        int luxArrayLength;
        try {
            JSONObject configObject = VivoLcmUtils.getLcmConfigObject(LcmContext.LCM_DRE_CONFIG_PATH, true);
            if (configObject == null) {
                VSlog.e(TAG, "getLcmConfigObject found empty object");
                return;
            }
            JSONArray luxLevelArray = configObject.getJSONArray("LuxLevel");
            if (luxLevelArray != null && (luxArrayLength = luxLevelArray.length()) > 0) {
                this.mLuxLevel = new int[luxArrayLength];
                for (int i = 0; i < luxArrayLength; i++) {
                    this.mLuxLevel[i] = luxLevelArray.getInt(i);
                    VSlog.d(TAG, "mLuxLevel i=" + i + " value=" + this.mLuxLevel[i]);
                }
            }
            JSONArray dreLevelArray = configObject.getJSONArray("DreLevel");
            if (dreLevelArray != null && (dreArrayLength = dreLevelArray.length()) > 0) {
                this.mDreLevel = new int[dreArrayLength];
                for (int i2 = 0; i2 < dreArrayLength; i2++) {
                    this.mDreLevel[i2] = dreLevelArray.getInt(i2);
                    VSlog.d(TAG, "mDreLevel i=" + i2 + " value=" + this.mDreLevel[i2]);
                }
            }
            initReadabilityLevel();
        } catch (JSONException e) {
            VSlog.e(TAG, "Failed to parse dre config file, exception: " + e);
        }
    }

    private int luxLevelToDreLevel(int lux) {
        if (this.mLuxLevel == null || this.mDreLevel == null) {
            VSlog.e(TAG, "mLuxLevel or mDreLevel array is null");
            return 0;
        }
        int i = 0;
        while (i < this.mLuxLevel.length) {
            if (lux < this.mLuxLevel[i]) {
                return this.mDreLevel[i != 0 ? i - 1 : 0];
            }
            if (i != this.mLuxLevel.length - 1) {
                i++;
            } else {
                return this.mDreLevel[i];
            }
        }
        return this.mDreLevel[0];
    }

    public void setESS2State(boolean state) {
        if (!isAvailable()) {
            VSlog.e(TAG, "FEATURE_LTM is not enable");
            return;
        }
        if (this.mVivoDisplayLcmControlImpl == null) {
            VSlog.e(TAG, "Disaply LCM Controller is null");
            return;
        }
        VSlog.d(TAG, "Set ESS 2.0 state: " + state);
        synchronized (this.mLock) {
            if (state) {
                this.mVivoDisplayLcmControlImpl.setESSV2On();
            } else {
                this.mVivoDisplayLcmControlImpl.setESSV2Off();
            }
        }
    }

    private void startLtmThread() {
        this.mHandlerThread = new HandlerThread("ltm_thread");
        if (this.mHandlerThread != null) {
            this.mHandlerThread.start();
            this.mHandler = new LtmHandler(this.mHandlerThread.getLooper());
        }
    }

    private void stopLtmThread() {
        if (this.mHandlerThread != null) {
            this.mHandlerThread.quitSafely();
            try {
                this.mHandlerThread.join();
            } catch (InterruptedException e) {
                VSlog.e(TAG, "InterruptedException:", e);
            }
            this.mHandlerThread = null;
        }
    }

    class LtmBinder extends Binder {
        LtmBinder() {
        }

        @Override // android.os.Binder
        public boolean onTransact(int code, Parcel data, Parcel reply, int flags) throws RemoteException {
            switch (code) {
                case 1000:
                    synchronized (VivoLtmController.this.mLock) {
                        VivoLtmController.this.mAutoRefreshState = data.readBoolean();
                        for (LtmDisplayState displayState : VivoLtmController.this.mLtmDisplayStateMap.values()) {
                            Message msg = VivoLtmController.this.mHandler.obtainMessage();
                            msg.what = 4;
                            msg.arg1 = displayState.mDisplayId;
                            msg.obj = Boolean.valueOf(VivoLtmController.this.mAutoRefreshState);
                            VivoLtmController.this.mHandler.sendMessage(msg);
                        }
                    }
                    break;
                default:
                    VSlog.i(VivoLtmController.TAG, "error code = " + code);
                    break;
            }
            return super.onTransact(code, data, reply, flags);
        }
    }

    private void initLtmBinder() {
        this.mLtmBinder = new LtmBinder();
        if (this.mLtmBinder != null) {
            this.mLtmBinder.linkToDeath(this.mLtmBinderDeathRecipient, 0);
            IBinder flinger = ServiceManager.getService(LcmContext.SURFACE_FLINGER);
            if (flinger != null) {
                Parcel data = Parcel.obtain();
                Parcel reply = Parcel.obtain();
                data.writeInterfaceToken("android.ui.ISurfaceComposer");
                data.writeStrongBinder(this.mLtmBinder);
                try {
                    try {
                        flinger.transact(SURFACE_FLINGER_TRANSACTION_SET_LTM_BINDER, data, reply, 1);
                    } catch (RemoteException e) {
                        VSlog.e(TAG, "Failed to initAppHdrBinder");
                    }
                } finally {
                    data.recycle();
                }
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void setLTMOn(Message msg) {
        int displayId = msg.arg1;
        this.mVivoDisplayLcmControlImpl.setLTMOn(displayId);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void setLTMOff(Message msg) {
        int displayId = msg.arg1;
        this.mVivoDisplayLcmControlImpl.setLTMOff(displayId);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void setAmbientLux(Message msg) {
        int lux = msg.arg1;
        this.mVivoDisplayLcmControlImpl.setLux(lux);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void setLtmAutoRefreshStatus(Message msg) {
        int displayId = msg.arg1;
        boolean autoRefreshState = ((Boolean) msg.obj).booleanValue();
        this.mVivoDisplayLcmControlImpl.setLtmAutoRefreshStatus(displayId, autoRefreshState);
    }

    private class LtmHandler extends Handler {
        private LtmHandler(Looper looper) {
            super(looper);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) {
            switch (msg.what) {
                case 1:
                    VivoLtmController.this.setLTMOn(msg);
                    break;
                case 2:
                    VivoLtmController.this.setLTMOff(msg);
                    break;
                case 3:
                    VivoLtmController.this.setAmbientLux(msg);
                    break;
                case 4:
                    VivoLtmController.this.setLtmAutoRefreshStatus(msg);
                    break;
            }
        }
    }
}

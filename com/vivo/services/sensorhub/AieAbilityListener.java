package com.vivo.services.sensorhub;

import android.app.ActivityManager;
import android.content.BroadcastReceiver;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.database.ContentObserver;
import android.net.Uri;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.os.Message;
import android.provider.Settings;
import com.android.server.display.color.displayenhance.MTKMFRCController;
import com.android.server.display.common.config.LcmContext;
import com.vivo.aiengine.sdk.fw.AieAbilityManager;
import com.vivo.aiengine.sdk.fw.IAbilityCallback;
import com.vivo.aiengine.sdk.fw.IConnectionListener;
import com.vivo.aiengine.sdk.fw.bean.Request;
import com.vivo.aiengine.sdk.fw.bean.Response;
import com.vivo.sensor.common.SElog;
import com.vivo.sensor.implement.VivoSensorImpl;
import org.json.JSONException;
import org.json.JSONObject;

/* loaded from: classes.dex */
public class AieAbilityListener {
    private static final String ACTION_BOOT_COMPLETE = "android.intent.action.BOOT_COMPLETED";
    private static final String BUSINESSID = "108535799254915010";
    private static final String LISTENHOMEID = "0010-1_2_5_3";
    private static final int MSG_CHECK_AT_HOME = 3;
    private static final int MSG_INIT_ABILITY = 1;
    private static final int MSG_LISTEN_ENTER_HOME = 2;
    private static final int MSG_QUERY_AI_BRIGHTNESS_TAG = 5;
    private static final int MSG_TRY_CONNECT = 4;
    private static final String TAG = "AieAbilityListener";
    private static final String USER_EXPERIENCE_IMPROVE_PLAN = "user_experience_improve_plan";
    private static final String USER_EXPERIENCE_IMPROVE_PLAN_SECURE_STATUS = "user_experience_improve_plan_secure_status";
    private static final String VIVO_PERSONALIZED_RECOMMEND_STATUS = "vivo_personalized_recommend_status";
    private static Context mContext;
    private static AieAbilityHandler mHandler;
    private static HandlerThread mHandlerThread;
    private static ContentResolver mResolver;
    private static SettingsObserver mSettingObserver;
    private VivoSensorImpl mVivoSensorImpl;
    private AieAbilityManager mAieAbilityManager = null;
    int mPersonalizedRecommendStatus = 1;
    int mUserExperienceImporvePlan = 0;
    private IConnectionListener mConnectionListener = new IConnectionListener() { // from class: com.vivo.services.sensorhub.AieAbilityListener.1
        public void onConnected() {
            AieAbilityListener.mHandler.sendEmptyMessageDelayed(2, 3000L);
            AieAbilityListener.mHandler.sendEmptyMessageDelayed(3, 4000L);
        }

        public void onDisconnected(int code, String msg) {
            AieAbilityListener.this.mAieAbilityManager.unsubscribe(new Request(AieAbilityListener.LISTENHOMEID));
            AieAbilityListener.mHandler.sendEmptyMessageDelayed(4, 3000L);
        }
    };
    private final BroadcastReceiver mAieAbilityReceiver = new BroadcastReceiver() { // from class: com.vivo.services.sensorhub.AieAbilityListener.7
        @Override // android.content.BroadcastReceiver
        public void onReceive(Context context, Intent intent) {
            if (intent == null) {
                return;
            }
            String action = intent.getAction();
            SElog.d(AieAbilityListener.TAG, " action:" + action);
            if (AieAbilityListener.ACTION_BOOT_COMPLETE.equals(action)) {
                AieAbilityListener.mHandler.sendEmptyMessage(1);
            } else if ("android.intent.action.USER_SWITCHED".equals(action)) {
                SElog.i(AieAbilityListener.TAG, "userSwitch update AiBrightnessTag");
                AieAbilityListener.mHandler.removeMessages(5);
                AieAbilityListener.mHandler.sendEmptyMessage(5);
            }
        }
    };

    public AieAbilityListener(Context context) {
        this.mVivoSensorImpl = null;
        mContext = context;
        this.mVivoSensorImpl = VivoSensorImpl.getInstance(context);
        mHandlerThread = new HandlerThread(TAG);
        mHandlerThread.start();
        mHandler = new AieAbilityHandler(mHandlerThread.getLooper());
        IntentFilter intentFilter = new IntentFilter();
        intentFilter.addAction(ACTION_BOOT_COMPLETE);
        intentFilter.addAction("android.intent.action.USER_SWITCHED");
        mContext.registerReceiver(this.mAieAbilityReceiver, intentFilter, null, mHandler, 2);
        initSettingObserver();
    }

    private class AieAbilityHandler extends Handler {
        public AieAbilityHandler(Looper looper) {
            super(looper);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) throws JSONException {
            switch (msg.what) {
                case 1:
                    AieAbilityListener.this.mAieAbilityManager = AieAbilityManager.create(AieAbilityListener.BUSINESSID);
                    AieAbilityListener.this.mAieAbilityManager.init(AieAbilityListener.mContext, AieAbilityListener.mHandler);
                    AieAbilityListener.this.mAieAbilityManager.addConnectionListener(AieAbilityListener.this.mConnectionListener);
                    if (!AieAbilityListener.this.mAieAbilityManager.isConnected()) {
                        AieAbilityListener.this.mAieAbilityManager.tryConnect();
                        break;
                    }
                    break;
                case 2:
                    AieAbilityListener.this.registerAIEAbilityManager();
                    break;
                case 3:
                    AieAbilityListener.this.isAtHome();
                    break;
                case 4:
                    if (AieAbilityListener.this.mAieAbilityManager != null && !AieAbilityListener.this.mAieAbilityManager.isConnected()) {
                        AieAbilityListener.this.mAieAbilityManager.tryConnect();
                        break;
                    }
                    break;
                case 5:
                    AieAbilityListener.this.queryAiBrightnessTag();
                    break;
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void registerAIEAbilityManager() {
        this.mAieAbilityManager.subscribe(new Request(LISTENHOMEID), new IAbilityCallback() { // from class: com.vivo.services.sensorhub.AieAbilityListener.2
            public void onResult(Response response) throws JSONException {
                try {
                    String data = response.getResult().getString("data");
                    if (AieAbilityListener.isJson(data)) {
                        int scenarioStatus = -1;
                        JSONObject jsons = new JSONObject(data);
                        int eventType = jsons.optInt(MTKMFRCController.CALLBACK_TAG_EVENT_TYPE, -2);
                        int placeType = jsons.optInt("placeType", -2);
                        int precision = jsons.optInt("precision", -2);
                        SElog.e(AieAbilityListener.TAG, "home eventType = " + eventType + "  placeType = " + placeType + "  precision = " + precision);
                        if (placeType == 0) {
                            if (eventType == 0) {
                                scenarioStatus = 2;
                            } else if (eventType == 1) {
                                scenarioStatus = 1;
                            }
                        }
                        AieAbilityListener.this.mVivoSensorImpl.setAieScenarioStatus(scenarioStatus);
                    }
                } catch (Exception e) {
                    SElog.e(AieAbilityListener.TAG, "VivoAieAbilityManager enter Home excepiton" + e);
                }
            }
        });
        this.mAieAbilityManager.subscribe(new Request("0010-1_2_6_3"), new IAbilityCallback() { // from class: com.vivo.services.sensorhub.AieAbilityListener.3
            public void onResult(Response response) throws JSONException {
                try {
                    String data = response.getResult().getString("data");
                    if (AieAbilityListener.isJson(data)) {
                        int scenarioStatus = -1;
                        JSONObject jsons = new JSONObject(data);
                        int eventType = jsons.optInt(MTKMFRCController.CALLBACK_TAG_EVENT_TYPE, -2);
                        int placeType = jsons.optInt("placeType", -2);
                        int precision = jsons.optInt("precision", -2);
                        SElog.e(AieAbilityListener.TAG, "office eventType = " + eventType + "  placeType = " + placeType + "  precision = " + precision);
                        if (placeType == 1) {
                            if (eventType == 0) {
                                scenarioStatus = 5;
                            } else if (eventType == 1) {
                                scenarioStatus = 4;
                            }
                        }
                        AieAbilityListener.this.mVivoSensorImpl.setAieScenarioStatus(scenarioStatus);
                    }
                } catch (Exception e) {
                    SElog.e(AieAbilityListener.TAG, "VivoAieAbilityManager enter Office excepiton" + e);
                }
            }
        });
        this.mAieAbilityManager.subscribe(new Request("0010-1_4_3"), new IAbilityCallback() { // from class: com.vivo.services.sensorhub.AieAbilityListener.4
            public void onResult(Response response) throws JSONException {
                int scenarioStatus = -1;
                try {
                    boolean isAtHome = response.getResult().getBoolean("isAtHome");
                    if (isAtHome) {
                        scenarioStatus = 0;
                    }
                    AieAbilityListener.this.mVivoSensorImpl.setAieScenarioStatus(scenarioStatus);
                } catch (Exception e) {
                    SElog.e(AieAbilityListener.TAG, "VivoAieAbilityManager at Home excepiton" + e);
                }
            }
        });
        this.mAieAbilityManager.subscribe(new Request("0010-1_4_4"), new IAbilityCallback() { // from class: com.vivo.services.sensorhub.AieAbilityListener.5
            public void onResult(Response response) throws JSONException {
                int scenarioStatus = -1;
                try {
                    boolean isAtOffice = response.getResult().getBoolean("isAtOffice");
                    if (isAtOffice) {
                        scenarioStatus = 3;
                    }
                    AieAbilityListener.this.mVivoSensorImpl.setAieScenarioStatus(scenarioStatus);
                } catch (Exception e) {
                    SElog.e(AieAbilityListener.TAG, "VivoAieAbilityManager at Home excepiton" + e);
                }
            }
        });
        this.mAieAbilityManager.subscribe(new Request("0101-383525"), new IAbilityCallback() { // from class: com.vivo.services.sensorhub.AieAbilityListener.6
            public void onResult(Response response) {
                try {
                    AieAbilityListener.mHandler.removeMessages(5);
                    AieAbilityListener.mHandler.sendEmptyMessage(5);
                } catch (Exception e) {
                    SElog.e(AieAbilityListener.TAG, "subscribe BrightnessTag excepiton" + e);
                }
            }
        });
        mHandler.removeMessages(5);
        mHandler.sendEmptyMessage(5);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static boolean isJson(String json) {
        try {
            new JSONObject(json);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void isAtHome() throws JSONException {
        if (this.mAieAbilityManager == null) {
            this.mAieAbilityManager = AieAbilityManager.create(BUSINESSID);
        }
        Response response = this.mAieAbilityManager.querySync(new Request("0010-1_4_3"));
        if (response != null) {
            int code = response.getRespCode();
            response.getRespMsg();
            if (code == 200) {
                try {
                    boolean isAtHome = response.getResult().getBoolean("isAtHome");
                    int scenarioStatus = -1;
                    if (isAtHome) {
                        scenarioStatus = 0;
                    }
                    this.mVivoSensorImpl.setAieScenarioStatus(scenarioStatus);
                    return;
                } catch (Exception e) {
                    SElog.e(TAG, "VivoAieAbilityManager isAtHome excepiton " + e);
                    return;
                }
            }
            mHandler.sendEmptyMessageDelayed(3, 4000L);
        }
    }

    public void queryAiBrightnessTag() {
        try {
            String s = Settings.Secure.getStringForUser(mContext.getContentResolver(), VIVO_PERSONALIZED_RECOMMEND_STATUS, ActivityManager.getCurrentUser());
            if (s == null) {
                this.mPersonalizedRecommendStatus = 1;
            } else {
                this.mPersonalizedRecommendStatus = Integer.parseInt(s);
            }
            if (Settings.Secure.getIntForUser(mContext.getContentResolver(), USER_EXPERIENCE_IMPROVE_PLAN_SECURE_STATUS, 0, ActivityManager.getCurrentUser()) == 1) {
                this.mUserExperienceImporvePlan = Settings.Secure.getIntForUser(mContext.getContentResolver(), USER_EXPERIENCE_IMPROVE_PLAN, 0, ActivityManager.getCurrentUser());
            } else {
                this.mUserExperienceImporvePlan = Settings.System.getIntForUser(mContext.getContentResolver(), USER_EXPERIENCE_IMPROVE_PLAN, 0, ActivityManager.getCurrentUser());
            }
            SElog.d(TAG, "personalizedRecommendStatus = " + this.mPersonalizedRecommendStatus + ", userExperienceImporvePlan = " + this.mUserExperienceImporvePlan);
        } catch (Exception e) {
            SElog.e(TAG, "get personailzedRecommendStatus and UserExperienceImporvePlan failed ", e);
        }
        if (this.mPersonalizedRecommendStatus == 1 && this.mUserExperienceImporvePlan == 1) {
            try {
                Response response = this.mAieAbilityManager.querySync(new Request("0101-383525"));
                parseAiBrightnessTag(response);
            } catch (Exception e2) {
                SElog.e(TAG, "querySync BrightnessTag excepiton" + e2);
            }
        }
    }

    private void initSettingObserver() {
        mResolver = mContext.getContentResolver();
        mSettingObserver = new SettingsObserver(mHandler);
        mResolver.registerContentObserver(Settings.Secure.getUriFor(VIVO_PERSONALIZED_RECOMMEND_STATUS), true, mSettingObserver, -1);
        mResolver.registerContentObserver(Settings.System.getUriFor(USER_EXPERIENCE_IMPROVE_PLAN), true, mSettingObserver, -1);
        mResolver.registerContentObserver(Settings.Secure.getUriFor(USER_EXPERIENCE_IMPROVE_PLAN_SECURE_STATUS), true, mSettingObserver, -1);
    }

    private final class SettingsObserver extends ContentObserver {
        public SettingsObserver(Handler handler) {
            super(handler);
        }

        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange, Uri uri) {
            try {
                if (uri.equals(Settings.Secure.getUriFor(AieAbilityListener.VIVO_PERSONALIZED_RECOMMEND_STATUS)) || uri.equals(Settings.System.getUriFor(AieAbilityListener.USER_EXPERIENCE_IMPROVE_PLAN)) || uri.equals(Settings.Secure.getUriFor(AieAbilityListener.USER_EXPERIENCE_IMPROVE_PLAN_SECURE_STATUS))) {
                    AieAbilityListener.mHandler.removeMessages(5);
                    AieAbilityListener.mHandler.sendEmptyMessage(5);
                }
            } catch (Exception e) {
                SElog.e(AieAbilityListener.TAG, "SettingsObserver failed: " + e);
            }
        }
    }

    private void parseAiBrightnessTag(Response response) throws JSONException {
        try {
            int code = response.getRespCode();
            if (code != 200) {
                SElog.e(TAG, "querySync BrightnessTag faile" + code);
                return;
            }
            String data = response.getResult() != null ? response.getResult().toString() : null;
            SElog.i(TAG, "querySync BrightnessTag info" + data);
            if (isJson(data)) {
                JSONObject jsons = new JSONObject(data).getJSONArray("array").getJSONObject(0);
                int type = jsons.optInt("type", -1);
                int attribute = jsons.optInt("attribute", -1);
                String BrightnessTag = jsons.optString(LcmContext.LCM_JSON_VALUE_OBJ, null);
                SElog.e(TAG, "brightnessTag = " + BrightnessTag + ", type = " + type + ", attribute = " + attribute);
                if (data != null) {
                    String[] dataArray = BrightnessTag.split("#");
                    this.mVivoSensorImpl.setAiBrightnessTagStatus(Integer.parseInt(dataArray[0]));
                }
            }
        } catch (Exception e) {
            SElog.e(TAG, "parseAiBrightnessTag failed: " + e);
        }
    }
}

package com.vivo.services.proxcali;

import android.content.Context;
import com.vivo.common.utils.VLog;
import com.vivo.sensor.gyro.GameModeGyroEnhance;
import com.vivo.services.rms.GameOptManager;
import org.json.JSONException;
import org.json.JSONObject;

/* loaded from: classes.dex */
public class GameSdkInfoListener {
    public static final String GAME_PUBG_PKG = "com.tencent.tmgp.pubgmhd";
    private static final String TAG = "GameModeGyroEnhance_GameSdkInfoListener";
    private static GameSdkInfoListener sInstance = null;
    private Context mContext;
    private GameModeGyroEnhance mGameModeGyroEnhance;
    private GameOptManager.GameSdkInfoListener myGameSdkInfoListener = new GameOptManager.GameSdkInfoListener() { // from class: com.vivo.services.proxcali.GameSdkInfoListener.1
        @Override // com.vivo.services.rms.GameOptManager.GameSdkInfoListener
        public void onGameSdkInfoChange(String pkg, int pid, int event, String value) throws JSONException {
            VLog.i(GameSdkInfoListener.TAG, "onGameSdkInfoChange " + pkg + "_" + pid + " " + event + " " + value);
            if (pkg.contains(GameSdkInfoListener.GAME_PUBG_PKG) && event == 2) {
                try {
                    JSONObject obj = new JSONObject(value);
                    if (obj.has("59")) {
                        String str = obj.getString("59");
                        if ("0".equals(str)) {
                            GameSdkInfoListener.this.mGameModeGyroEnhance.SetGameSdkGyroInfo(0);
                        } else if ("1".equals(str)) {
                            GameSdkInfoListener.this.mGameModeGyroEnhance.SetGameSdkGyroInfo(1);
                        } else if ("2".equals(str)) {
                            GameSdkInfoListener.this.mGameModeGyroEnhance.SetGameSdkGyroInfo(2);
                        }
                    }
                } catch (JSONException e) {
                    VLog.e(GameSdkInfoListener.TAG, "gamewatch value json parse error:" + value);
                }
            }
        }
    };

    public static GameSdkInfoListener getInstance(Context context) {
        if (sInstance == null) {
            synchronized (GameSdkInfoListener.class) {
                if (sInstance == null) {
                    sInstance = new GameSdkInfoListener(context);
                }
            }
        }
        return sInstance;
    }

    private GameSdkInfoListener(Context context) {
        this.mContext = context;
        this.mGameModeGyroEnhance = GameModeGyroEnhance.getInstance(this.mContext);
        GameOptManager.addGameSdkInfoListener(this.myGameSdkInfoListener);
    }
}

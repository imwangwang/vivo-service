package com.vivo.services.vpivot.plugins;

import android.content.Context;
import android.database.ContentObserver;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.os.SystemProperties;
import android.provider.Settings;
import com.vivo.common.utils.VLog;
import com.vivo.services.vpivot.utils.PivotFile;

/* loaded from: classes.dex */
public class PivotZram extends PivotBase {
    private static PivotZram mInstance;
    private Context mContext;
    private Handler mHandler;
    private Looper mLooper;
    private PowerModeContentObserver mPowerModeObserver;
    private final String TAG = "VP_Zram";
    private boolean mZramPolicy = false;

    private PivotZram() {
    }

    public static final PivotZram getInstance() {
        if (mInstance == null) {
            synchronized (PivotZram.class) {
                if (mInstance == null) {
                    mInstance = new PivotZram();
                }
            }
        }
        return mInstance;
    }

    public void initialize(Context context, Looper looper) {
        this.mZramPolicy = SystemProperties.getBoolean("persist.vivo.policy.zram_mcomp", true);
        if (this.DEBUG) {
            VLog.d("VP_Zram", "getprop mZramPolicy=" + this.mZramPolicy);
        }
        if (!this.mZramPolicy) {
            if (this.DEBUG) {
                VLog.d("VP_Zram", "policy disabled, disable zram_mcomp");
            }
            PivotFile.writeFile("/sys/block/zram0/zram_mcomp/enable", String.valueOf(0));
        } else {
            this.mLooper = looper;
            this.mContext = context;
            this.mHandler = new Handler(this.mLooper) { // from class: com.vivo.services.vpivot.plugins.PivotZram.1
                @Override // android.os.Handler
                public void handleMessage(Message msg) {
                    int i = msg.what;
                }
            };
            this.mPowerModeObserver = new PowerModeContentObserver(this.mHandler);
            context.getContentResolver().registerContentObserver(Settings.System.getUriFor("power_save_type"), false, this.mPowerModeObserver, -1);
        }
    }

    class PowerModeContentObserver extends ContentObserver {
        public PowerModeContentObserver(Handler handler) {
            super(handler);
        }

        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange) {
            super.onChange(selfChange);
            try {
                int lowPowerLevel = Settings.System.getIntForUser(PivotZram.this.mContext.getContentResolver(), "power_save_type", 0, -2);
                if (lowPowerLevel == 2) {
                    if (PivotZram.this.DEBUG) {
                        VLog.d("VP_Zram", "enter lowPower, disable zram_mcomp");
                    }
                    PivotFile.writeFile("/sys/block/zram0/zram_mcomp/enable", String.valueOf(0));
                } else {
                    if (PivotZram.this.DEBUG) {
                        VLog.d("VP_Zram", "exit lowPower, enable zram_mcomp");
                    }
                    PivotFile.writeFile("/sys/block/zram0/zram_mcomp/enable", String.valueOf(1));
                }
            } catch (Exception e) {
                VLog.e("VP_Zram", "onChange Exception:" + e.getMessage());
            }
        }
    }

    public void processEvent(String strWhat) {
        if (!this.mZramPolicy) {
            return;
        }
        if (strWhat.equals("screen_on")) {
            if (this.DEBUG) {
                VLog.d("VP_Zram", "enable zram_mcomp");
            }
            PivotFile.writeFile("/sys/block/zram0/zram_mcomp/enable", String.valueOf(1));
        } else if (strWhat.equals("screen_off")) {
            if (this.DEBUG) {
                VLog.d("VP_Zram", "disable zram_mcomp");
            }
            PivotFile.writeFile("/sys/block/zram0/zram_mcomp/enable", String.valueOf(0));
        }
    }
}

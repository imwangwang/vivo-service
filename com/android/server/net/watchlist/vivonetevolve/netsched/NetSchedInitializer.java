package com.android.server.net.watchlist.vivonetevolve.netsched;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import com.android.server.net.watchlist.vivonetevolve.VivoNetEvolve;

/* loaded from: classes.dex */
public class NetSchedInitializer extends Handler {
    public static final String TAG = "VNE-NetSchedInitializer";
    private static volatile NetSchedInitializer sInstance;
    private final Context mContext;
    private final VivoNetEvolve mVivoNetEvolve;

    public static NetSchedInitializer create(Context context, Looper looper, VivoNetEvolve vivoNetEvolve) {
        synchronized (NetSchedInitializer.class) {
            if (sInstance == null) {
                sInstance = new NetSchedInitializer(context, looper, vivoNetEvolve);
            } else {
                loge("NetSchedInitializer already created!");
            }
        }
        return sInstance;
    }

    public static NetSchedInitializer getInstance() {
        if (sInstance == null) {
            synchronized (NetSchedInitializer.class) {
                if (sInstance == null) {
                    loge("NetSchedInitializer was not yet created.");
                }
            }
        }
        return sInstance;
    }

    private NetSchedInitializer(final Context context, final Looper looper, final VivoNetEvolve vivoNetEvolve) {
        super(looper);
        logd("NetSchedInitializer construct");
        this.mContext = context;
        this.mVivoNetEvolve = vivoNetEvolve;
        post(new Runnable() { // from class: com.android.server.net.watchlist.vivonetevolve.netsched.NetSchedInitializer.1
            @Override // java.lang.Runnable
            public void run() {
                NetSchedConfigurator.create(context, looper, vivoNetEvolve);
                NetSchedQdiscTracker.create(context, looper);
            }
        });
    }

    public VivoNetEvolve getVivoNetEvolve() {
        return this.mVivoNetEvolve;
    }

    private static void logd(String s) {
        NetSchedLog.d(TAG, s);
    }

    private static void logi(String s) {
        NetSchedLog.i(TAG, s);
    }

    private static void logw(String s) {
        NetSchedLog.w(TAG, s);
    }

    private static void loge(String s) {
        NetSchedLog.e(TAG, s);
    }
}

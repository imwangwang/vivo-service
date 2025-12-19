package com.vivo.services.vboost;

import android.os.Handler;
import android.os.HandlerThread;
import android.os.Process;
import com.vivo.services.vboost.function.lists.ThreadPriorityFunction;
import com.vivo.services.vboost.utils.VBoostFileUtils;
import java.io.File;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VBoostThread {
    private static final String TAG = "VBoost[VBoostThread]";
    private static volatile Handler sHandler;

    public static Handler getVBoostHandler() {
        if (sHandler == null) {
            synchronized (VBoostThread.class) {
                if (sHandler == null) {
                    HandlerThread handlerThread = new HandlerThread("VBoostThread");
                    handlerThread.start();
                    sHandler = new Handler(handlerThread.getLooper());
                    sHandler.post(new Runnable() { // from class: com.vivo.services.vboost.VBoostThread$$ExternalSyntheticLambda0
                        @Override // java.lang.Runnable
                        public final void run() {
                            VBoostThread.lambda$getVBoostHandler$0();
                        }
                    });
                }
            }
        }
        return sHandler;
    }

    static /* synthetic */ void lambda$getVBoostHandler$0() {
        try {
            if (new File(ThreadPriorityFunction.RSC_SVP_PATH).exists()) {
                int myTid = Process.myTid();
                VBoostFileUtils.writeNode(ThreadPriorityFunction.RSC_SVP_PATH, myTid + " 1 4");
                VSlog.i(TAG, "Set SVP tid:" + myTid + " TidName:VBoostThread");
            }
        } catch (Exception e) {
        }
    }
}

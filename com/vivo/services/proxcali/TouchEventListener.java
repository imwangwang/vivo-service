package com.vivo.services.proxcali;

import android.content.Context;
import android.os.ServiceManager;
import android.view.MotionEvent;
import android.view.WindowManagerPolicyConstants;
import com.android.server.wm.WindowManagerService;
import com.vivo.sensor.implement.VivoSensorImpl;

/* loaded from: classes.dex */
public class TouchEventListener {
    private static final String TAG = "TouchEventListener";
    private static TouchEventListener sInstance = null;
    private Context mContext;

    public static TouchEventListener getInstance(Context context) {
        if (sInstance == null) {
            synchronized (TouchEventListener.class) {
                if (sInstance == null) {
                    sInstance = new TouchEventListener(context);
                }
            }
        }
        return sInstance;
    }

    public TouchEventListener(Context context) {
        this.mContext = context;
        WindowManagerService wm = ServiceManager.getService("window");
        wm.registerPointerEventListener(new EventListener(), 0);
    }

    private class EventListener implements WindowManagerPolicyConstants.PointerEventListener {
        private EventListener() {
        }

        public void onPointerEvent(MotionEvent event) {
            int action = event.getAction();
            switch (action) {
                case 1:
                case 3:
                    VivoSensorImpl.getInstance(TouchEventListener.this.mContext).notifyTouchHappened();
                    break;
            }
        }
    }
}

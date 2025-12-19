package com.android.server.audio;

import android.content.Context;
import android.media.IAudioService;
import android.os.IBinder;
import android.os.ServiceManager;
import com.vivo.media.FeatureService;
import com.vivo.vivoaudiopolicy.VivoAudioPolicyManager;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoMediaFocusControlImpl implements IVivoMediaFocusControl {
    static final String TAG = "VivoMediaFocusControlImpl";
    protected Context mContext;
    protected MediaFocusControl mMFC;
    private IAudioService mService = null;
    private VivoAudioPolicyManager mVApm;
    private VivoMediaFocusImpCallback mVivoMediaFocusImpCallback;

    public VivoMediaFocusControlImpl(MediaFocusControl mfc, Context context) {
        this.mMFC = null;
        if (mfc == null) {
            VSlog.e(TAG, "MediaFocusControl is null ,return here!!");
            return;
        }
        VSlog.v(TAG, "VivoMediaFocusControlImpl construct!  mfc:  " + mfc);
        this.mMFC = mfc;
        this.mContext = context;
        this.mVivoMediaFocusImpCallback = new VivoMediaFocusImpCallback();
    }

    public FeatureService getFeatureService() throws NoSuchMethodException, SecurityException {
        if (this.mService == null) {
            IBinder b = ServiceManager.getService("audio");
            this.mService = IAudioService.Stub.asInterface(b);
        }
        if (this.mService == null) {
            return null;
        }
        try {
            Method method = this.mService.getClass().getMethod("getFeatureService", new Class[0]);
            FeatureService mFeatureService = (FeatureService) method.invoke(this.mService, new Object[0]);
            return mFeatureService;
        } catch (IllegalAccessException e) {
            e.printStackTrace();
            return null;
        } catch (NoSuchMethodException e2) {
            e2.printStackTrace();
            return null;
        } catch (InvocationTargetException e3) {
            e3.printStackTrace();
            return null;
        } catch (Exception e4) {
            e4.printStackTrace();
            return null;
        }
    }

    public int getMode() throws NoSuchMethodException, SecurityException {
        if (this.mService == null) {
            IBinder b = ServiceManager.getService("audio");
            this.mService = IAudioService.Stub.asInterface(b);
        }
        if (this.mService == null) {
            return -1;
        }
        try {
            Method method = this.mService.getClass().getMethod("getMode", new Class[0]);
            int mode = ((Integer) method.invoke(this.mService, new Object[0])).intValue();
            return mode;
        } catch (IllegalAccessException e) {
            e.printStackTrace();
            return -1;
        } catch (NoSuchMethodException e2) {
            e2.printStackTrace();
            return -1;
        } catch (InvocationTargetException e3) {
            e3.printStackTrace();
            return -1;
        } catch (Exception e4) {
            e4.printStackTrace();
            return -1;
        }
    }

    public boolean isDialingOrInCall(String callingPackage) {
        return false;
    }

    public int requestAudioFocusEvent(int focusGain, String clientId, int uid, int pid, String pkgName, boolean forceDuck, IBinder cb) {
        if (this.mVApm == null) {
            this.mVApm = VivoAudioPolicyManager.getInstance();
            this.mVApm.setVivoMediaFocusImplListener(this.mVivoMediaFocusImpCallback);
        }
        if (this.mVApm != null) {
            int ret = this.mVApm.requestAudioFocusEvent(focusGain, clientId, uid, pid, pkgName, forceDuck, cb);
            return ret;
        }
        VSlog.i(TAG, "mVivoAudioPolicyManager is null !");
        return 0;
    }

    public int abandonAudioFocusEvent(String clientId, int uid, int pid, String pkgName) {
        if (this.mVApm != null) {
            int ret = this.mVApm.abandonAudioFocusEvent(clientId, uid, pid, pkgName);
            return ret;
        }
        VSlog.i(TAG, "mVivoAudioPolicyManager is null !");
        return 0;
    }

    public class VivoMediaFocusImpCallback implements VivoAudioPolicyManager.VivoMediaFocusImplListener {
        public VivoMediaFocusImpCallback() {
        }

        public void propagateFocusLossFromGain_syncAf(int focusGain, String clientId, boolean forceDuck) {
            if (VivoMediaFocusControlImpl.this.mMFC != null) {
                VivoMediaFocusControlImpl.this.mMFC.vivoPropagateFocusLossFromGain(focusGain, clientId, forceDuck);
            } else {
                VSlog.i(VivoMediaFocusControlImpl.TAG, "propagateFocusLossFromGain_syncAf() mMediaFocusControl is null !");
            }
        }

        public void notifyFocusGained(String clientId, boolean isRemove) {
            if (VivoMediaFocusControlImpl.this.mMFC != null) {
                VivoMediaFocusControlImpl.this.mMFC.notifyFocusGained(clientId, isRemove);
            } else {
                VSlog.i(VivoMediaFocusControlImpl.TAG, "notifyFocusGained() mMediaFocusControl is null !");
            }
        }

        public void removeFocusStackEntryByPolicy(String clientId, boolean signal, boolean notifyFocusFollowers) {
            if (VivoMediaFocusControlImpl.this.mMFC != null) {
                VivoMediaFocusControlImpl.this.mMFC.removeFocusStackEntryByPolicy(clientId, signal, notifyFocusFollowers);
            } else {
                VSlog.i(VivoMediaFocusControlImpl.TAG, "removeFocusStackEntryByPolicy() mMediaFocusControl is null !");
            }
        }
    }
}

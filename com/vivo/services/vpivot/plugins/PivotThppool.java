package com.vivo.services.vpivot.plugins;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.os.SystemProperties;
import android.system.ErrnoException;
import android.system.Os;
import android.text.TextUtils;
import com.vivo.common.utils.VLog;
import com.vivo.services.vpivot.utils.PivotConstant;
import com.vivo.services.vpivot.utils.PivotData;
import com.vivo.services.vpivot.utils.PivotShell;
import java.util.regex.Pattern;

/* loaded from: classes.dex */
public class PivotThppool extends PivotBase {
    private static final int MSG_ACTIVITY_STATE_CHANGE = 1;
    private static volatile PivotThppool sInstance = null;
    private static int VIVO_THP_POLICY = -1;
    private final String TAG = "VP_Thp";
    private boolean mIsBenchAppChangeHugePageAlways = false;
    private boolean mIsLastPkgAntutu = false;
    private Handler mHandler = null;
    private int mVmetVersion = -1;

    public static PivotThppool getInstance() {
        if (sInstance == null) {
            synchronized (PivotThppool.class) {
                if (sInstance == null) {
                    sInstance = new PivotThppool();
                }
            }
        }
        return sInstance;
    }

    private PivotThppool() {
    }

    public void processThpPoolEvent(String strWhat) {
        if (strWhat.equals("open")) {
            if (this.DEBUG) {
                VLog.d("VP_Thp", "receive MSG_OPEN_THP_POOL");
            }
            PivotData mData = new PivotData();
            sendVivoCheckEvent((short) 7, mData, null, null);
        }
    }

    public boolean isInteger(String str) {
        Pattern pattern = Pattern.compile("^[-\\+]?[\\d]*$");
        return pattern.matcher(str).matches();
    }

    public void processThpPoolKernelCmd(String strThpsz) {
        if (this.DEBUG) {
            VLog.d("VP_Thp", "strThpsz=" + strThpsz);
        }
        if (isInteger(strThpsz)) {
            if (this.DEBUG) {
                VLog.d("VP_Thp", "receive MSG_OPEN_THP_POOL");
            }
            PivotData mData = new PivotData();
            sendVivoCheckEvent((short) 7, mData, strThpsz, null);
        }
    }

    public void initialize(Context context, Looper looper) {
        if (checkIfUseVmet()) {
            this.mIsBenchAppChangeHugePageAlways = true;
            if (this.DEBUG) {
                VLog.d("VP_Thp", "hugePage enable true");
            }
        }
        VIVO_THP_POLICY = SystemProperties.getInt("vendor.vivo.thp.policy", -1);
        VLog.d("VP_Thp", "delay_initialize() VIVO_THP_POLICY=" + VIVO_THP_POLICY);
        processThpPoolEvent("open");
        this.mHandler = new Handler(looper) { // from class: com.vivo.services.vpivot.plugins.PivotThppool.1
            @Override // android.os.Handler
            public void handleMessage(Message msg) {
                super.handleMessage(msg);
                switch (msg.what) {
                    case 1:
                        String processName = (String) msg.obj;
                        PivotThppool.this.handleActivityStateChange(processName);
                        break;
                }
            }
        };
    }

    private boolean checkIfUseVmet() throws ErrnoException {
        if (PivotConstant.isSupportVmetV2()) {
            this.mVmetVersion = 2;
            return true;
        }
        try {
            int retVmet = Os.prctl(74565, 0L, 0L, 1L, 0L);
            this.mVmetVersion = 1;
            if (this.DEBUG) {
                VLog.d("VP_Thp", "checkIfUseVmet retVmet = " + retVmet);
            }
            return true;
        } catch (Exception e) {
            VLog.e("VP_Thp", "checkIfUseVmet prclt error");
            return false;
        }
    }

    public void onActivityChanged(int pid, boolean foreground, String processName) {
        if (!foreground || TextUtils.isEmpty(processName) || this.mHandler == null) {
            return;
        }
        Message message = this.mHandler.obtainMessage();
        message.what = 1;
        message.obj = processName;
        this.mHandler.removeMessages(1);
        this.mHandler.sendMessage(message);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleActivityStateChange(String processName) {
        if ((!this.mIsBenchAppChangeHugePageAlways && VIVO_THP_POLICY != 1) || processName.equals("com.android.permissioncontroller") || processName.equals("com.android.intentresolver") || processName.equals("com.vivo.appstore") || processName.equals(".fisheye") || processName.equals("com.google.android.permissioncontroller")) {
            return;
        }
        for (String benchPkg : PivotConstant.BENCH_APP_LIST) {
            if (processName.contains(benchPkg)) {
                PivotShell.setHugePageAlways();
                this.mIsLastPkgAntutu = true;
                if (this.DEBUG) {
                    VLog.d("VP_Thp", "processEventAntutu setHugePageAlways");
                    return;
                }
                return;
            }
        }
        if (this.DEBUG) {
            VLog.d("VP_Thp", " pkg=" + processName + " , mVmetVersion = " + this.mVmetVersion + ", VIVO_THP_POLICY = " + VIVO_THP_POLICY);
        }
        if (VIVO_THP_POLICY == 1 || this.mVmetVersion == 2) {
            PivotShell.setHugePageNever();
        } else {
            PivotShell.setHugePageDefault();
        }
        this.mIsLastPkgAntutu = false;
    }
}

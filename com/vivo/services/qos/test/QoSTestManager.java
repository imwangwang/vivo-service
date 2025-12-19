package com.vivo.services.qos.test;

import android.content.Context;
import android.os.Handler;
import com.vivo.services.qos.QoSCoreThread;
import com.vivo.services.qos.test.list.AppLaunchTimeTest;
import com.vivo.services.qos.test.list.QoSTest;
import com.vivo.services.qos.util.DeviceUtils;
import java.io.FileDescriptor;
import java.io.PrintWriter;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class QoSTestManager {
    private static final String TAG = "PerfQoS[QoSTestManager]";
    private static boolean TEST = DeviceUtils.canQoSTest();
    private AppLaunchTimeTest mAppLaunchTimeTest;
    private Context mContext;
    private final Handler mHandler;
    private QoSTest mQoSTest;

    private QoSTestManager() {
        this.mHandler = QoSCoreThread.getInstance().getHandler();
    }

    public static QoSTestManager getInstance() {
        return QoSTestManagerInstance.INSTANCE;
    }

    public void initialize(Context context) {
        this.mContext = context;
        initializeAllTest(TEST);
    }

    public void setQoSTestEnable(boolean enable) {
        if (!DeviceUtils.canQoSTest()) {
            TEST = enable;
        } else if (enable) {
            TEST = true;
        }
        this.mHandler.post(new Runnable() { // from class: com.vivo.services.qos.test.QoSTestManager$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$setQoSTestEnable$0();
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setQoSTestEnable$0() {
        initializeAllTest(TEST);
    }

    private synchronized void initializeAllTest(boolean enable) {
        if (enable) {
            if (this.mQoSTest == null) {
                this.mQoSTest = new QoSTest(this.mContext);
                this.mQoSTest.makeActive();
            }
            if (this.mAppLaunchTimeTest == null) {
                this.mAppLaunchTimeTest = new AppLaunchTimeTest(this.mContext);
                this.mAppLaunchTimeTest.makeActive();
            }
        } else {
            if (this.mQoSTest != null) {
                this.mQoSTest.makeInactive();
                this.mQoSTest = null;
            }
            if (this.mAppLaunchTimeTest != null) {
                this.mAppLaunchTimeTest.makeInactive();
                this.mAppLaunchTimeTest = null;
            }
        }
    }

    public void notifyAppStart(String packageName) {
        if (TEST && this.mAppLaunchTimeTest != null) {
            this.mAppLaunchTimeTest.notifyAppStart(packageName);
        }
    }

    public void notifyAppFirstFrameEnd() {
        if (TEST && this.mAppLaunchTimeTest != null) {
            this.mAppLaunchTimeTest.notifyAppFirstFrameEnd();
        }
    }

    public void notifyAppStartP0End() {
        if (TEST && this.mAppLaunchTimeTest != null) {
            this.mAppLaunchTimeTest.notifyAppStartP0End();
        }
    }

    public void notifyAppStartP0Start() {
        if (TEST && this.mAppLaunchTimeTest != null) {
            this.mAppLaunchTimeTest.notifyAppStartP0Start();
        }
    }

    public void dump(int testId, FileDescriptor fd, PrintWriter pw, String[] args) {
        if (testId == 0) {
            try {
                boolean enable = Boolean.parseBoolean(args[0]);
                setQoSTestEnable(enable);
                pw.println("setQoSTestEnable:" + enable);
                return;
            } catch (Exception e) {
                return;
            }
        }
        BaseTest baseTest = null;
        if (testId == 1) {
            baseTest = this.mQoSTest;
        } else if (testId == 2) {
            baseTest = this.mAppLaunchTimeTest;
        }
        if (baseTest != null && baseTest.isActive()) {
            baseTest.dump(fd, pw, args);
            return;
        }
        String description = "dump failed!!!This test case is not definition or inactive!!!TestId:" + testId;
        VSlog.w(TAG, description);
        if (pw != null) {
            try {
                pw.println(description);
            } catch (Exception e2) {
            }
        }
    }

    private static class QoSTestManagerInstance {
        private static final QoSTestManager INSTANCE = new QoSTestManager();

        private QoSTestManagerInstance() {
        }
    }
}

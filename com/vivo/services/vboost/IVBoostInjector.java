package com.vivo.services.vboost;

import android.os.Bundle;
import com.vivo.services.rms.ProcessInfo;
import java.io.FileDescriptor;
import java.io.PrintWriter;

/* loaded from: classes.dex */
public interface IVBoostInjector {
    void dump(FileDescriptor fileDescriptor, PrintWriter printWriter, String[] strArr);

    Bundle getBundle(int i, int i2, int i3, int i4, Bundle bundle);

    void notifyProcessCreated(ProcessInfo processInfo);

    void notifyProcessDied(ProcessInfo processInfo);

    void notifySceneState(int i, Bundle bundle);

    int setBundle(int i, int i2, int i3, int i4, Bundle bundle);
}

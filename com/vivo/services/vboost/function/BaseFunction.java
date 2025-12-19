package com.vivo.services.vboost.function;

import android.os.Bundle;
import java.io.FileDescriptor;
import java.io.PrintWriter;

/* loaded from: classes.dex */
public abstract class BaseFunction {
    private final int mFunctionId;

    public abstract void dump(FileDescriptor fileDescriptor, PrintWriter printWriter, String[] strArr);

    public abstract Bundle getBundle(int i, int i2, int i3, Bundle bundle);

    public abstract String getFunctionName();

    public abstract int setBundle(int i, int i2, int i3, Bundle bundle);

    public BaseFunction(int functionId) {
        this.mFunctionId = functionId;
    }

    public int getFunctionId() {
        return this.mFunctionId;
    }
}

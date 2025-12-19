package com.vivo.services.vboost.sdk;

import android.os.Bundle;
import android.os.IInterface;
import android.os.RemoteException;

/* loaded from: classes.dex */
public interface IVBoost extends IInterface {
    public static final String DESCRIPTOR = "com.vivo.vboost.IVBoost";
    public static final int GET_BUNDLE = 2;
    public static final int SET_BUNDLE = 1;

    Bundle getBundle(int i, int i2, int i3, Bundle bundle) throws RemoteException;

    int setBundle(int i, int i2, int i3, Bundle bundle) throws RemoteException;
}

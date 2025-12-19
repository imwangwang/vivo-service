package com.vivo.services.rms.sdk;

import android.os.Binder;
import android.os.Bundle;
import android.os.Debug;
import android.os.IBinder;
import android.os.Parcel;
import android.os.RemoteException;
import com.vivo.statistics.sdk.ArgPack;
import java.util.ArrayList;

/* loaded from: classes.dex */
public abstract class RMNative extends Binder implements IRM {
    public static final String SERVICE_NAME = "rms";
    public static final String VERSION = "1.0";

    public RMNative() {
        attachInterface(this, IRM.DESCRIPTOR);
    }

    public static IRM asInterface(IBinder obj) {
        if (obj == null) {
            return null;
        }
        IRM in = (IRM) obj.queryLocalInterface(IRM.DESCRIPTOR);
        if (in != null) {
            return in;
        }
        return new RMProxy(obj);
    }

    @Override // android.os.IInterface
    public IBinder asBinder() {
        return this;
    }

    @Override // android.os.Binder
    public boolean onTransact(int i, Parcel parcel, Parcel parcel2, int i2) throws RemoteException {
        switch (i) {
            case 1:
                setAppList(parcel.readString(), parcel.createStringArrayList());
                parcel2.writeNoException();
                return true;
            case 2:
                killProcess(parcel.createIntArray(), parcel.createIntArray(), parcel.readString(), parcel.readInt() == 1);
                parcel2.writeNoException();
                return true;
            case 3:
                stopPackage(parcel.readString(), parcel.readInt(), parcel.readString());
                parcel2.writeNoException();
                return true;
            case 4:
                parcel2.writeInt(getPss(parcel.readInt()));
                parcel2.writeNoException();
                return true;
            case 5:
                parcel2.writeInt(writeSysFs(parcel.createStringArrayList(), parcel.createStringArrayList()) ? 1 : 0);
                parcel2.writeNoException();
                return true;
            case 6:
                String string = parcel.readString();
                Bundle bundle = new Bundle();
                bundle.readFromParcel(parcel);
                parcel2.writeInt(setBundle(string, bundle) ? 1 : 0);
                parcel2.writeNoException();
                return true;
            case 7:
                Bundle bundle2 = getBundle(parcel.readString());
                if (bundle2 == null) {
                    bundle2 = new Bundle();
                }
                bundle2.writeToParcel(parcel2, 0);
                parcel2.writeNoException();
                return true;
            case 8:
                parcel2.writeInt(restoreSysFs(parcel.createStringArrayList()) ? 1 : 0);
                parcel2.writeNoException();
                return true;
            case 9:
                if (Binder.getCallingUid() != 1000) {
                    throw new SecurityException("Only system permission, callingUid: " + Binder.getCallingUid());
                }
                String string2 = parcel.readString();
                int[] iArrCreateIntArray = parcel.createIntArray();
                String[] strArrCreateStringArray = parcel.createStringArray();
                long[] jArrCreateLongArray = parcel.createLongArray();
                float[] fArrCreateFloatArray = parcel.createFloatArray();
                parcel2.writeInt(readProcFile(string2, iArrCreateIntArray, strArrCreateStringArray, jArrCreateLongArray, fArrCreateFloatArray) ? 1 : 0);
                if (strArrCreateStringArray != null && strArrCreateStringArray.length > 0) {
                    parcel2.writeStringArray(strArrCreateStringArray);
                }
                if (jArrCreateLongArray != null && jArrCreateLongArray.length > 0) {
                    parcel2.writeLongArray(jArrCreateLongArray);
                }
                if (fArrCreateFloatArray != null && fArrCreateFloatArray.length > 0) {
                    parcel2.writeFloatArray(fArrCreateFloatArray);
                }
                parcel2.writeNoException();
                return true;
            case 10:
                parcel2.writeInt(writePath(parcel.readString(), parcel.readString()) ? 1 : 0);
                parcel2.writeNoException();
                return true;
            case 11:
                parcel2.writeStringList(readPath(parcel.readString(), parcel.readInt()));
                parcel2.writeNoException();
                return true;
            case 12:
                parcel2.writeInt(startProcess(parcel.readInt(), parcel.readString(), parcel.readString(), parcel.readString(), parcel.readInt() == 1, parcel.readLong()));
                parcel2.writeNoException();
                return true;
            case 13:
                parcel2.writeInt(needKeepQuiet(parcel.readInt(), parcel.readInt(), parcel.readInt()) ? 1 : 0);
                parcel2.writeNoException();
                return true;
            case 14:
                parcel2.writeInt(needKeepQuiet(parcel.readString(), parcel.readInt(), parcel.readInt(), parcel.readInt()) ? 1 : 0);
                parcel2.writeNoException();
                return true;
            case 15:
                setNeedKeepQuiet(parcel.readInt(), parcel.readInt(), parcel.readInt() == 1);
                parcel2.writeNoException();
                return true;
            case 16:
                setNeedKeepQuiet(parcel.readString(), parcel.readInt(), parcel.readInt(), parcel.readInt() == 1);
                parcel2.writeNoException();
                return true;
            case 17:
                proxyApp(parcel.createStringArrayList(), parcel.readInt(), parcel.readInt(), parcel.readInt() == 1, parcel.readString());
                return true;
            case 18:
                getRunningAppProcesses(parcel.readInt()).writeToParcel(parcel2, 0);
                parcel2.writeNoException();
                return true;
            case 19:
                parcel2.writeInt(isBroadcastRegistered(parcel.readString(), parcel.readInt(), parcel.readString(), parcel.readInt()) ? 1 : 0);
                parcel2.writeNoException();
                return true;
            case 20:
                ArgPack argPackExeAppCmd = exeAppCmd(parcel.readInt(), parcel.readInt(), (ArgPack) ArgPack.CREATOR.createFromParcel(parcel));
                if (argPackExeAppCmd == null) {
                    argPackExeAppCmd = new ArgPack(new Object[0]);
                }
                argPackExeAppCmd.writeToParcel(parcel2, 0);
                return true;
            case 21:
                Debug.MemoryInfo[] processMemoryInfo = getProcessMemoryInfo(parcel.createIntArray(), parcel.readInt() == 1);
                parcel2.writeNoException();
                parcel2.writeTypedArray(processMemoryInfo, 1);
                return true;
            case 22:
                notifyWorkingState(parcel.readString(), parcel.readInt(), parcel.readInt(), parcel.readInt() == 1);
                parcel2.writeNoException();
                return true;
            case 23:
                acquireRefreshRate(parcel.readLong(), parcel.readString(), parcel.readString(), parcel.readInt(), parcel.readInt(), parcel.readInt(), parcel.readInt(), parcel.readInt(), parcel.readInt(), parcel.readInt() == 1, parcel.readInt());
                return true;
            case 24:
                releaseRefreshRate(parcel.readInt(), parcel.readLong());
                return true;
            case 25:
                boolean zCreateRefreshRateScene = createRefreshRateScene(parcel.readString(), parcel.readInt(), parcel.readInt() == 1);
                parcel2.writeNoException();
                parcel2.writeInt(zCreateRefreshRateScene ? 1 : 0);
                return true;
            case 26:
                float activeRefreshRate = getActiveRefreshRate();
                parcel2.writeNoException();
                parcel2.writeFloat(activeRefreshRate);
                return true;
            case 27:
                boolean zFreeze = freeze(parcel.createIntArray(), parcel.createStringArray(), parcel.readString());
                parcel2.writeNoException();
                parcel2.writeInt(zFreeze ? 1 : 0);
                return true;
            case 28:
                boolean zThaw = thaw(parcel.createIntArray(), parcel.createStringArray(), parcel.readString());
                parcel2.writeNoException();
                parcel2.writeInt(zThaw ? 1 : 0);
                return true;
            case 29:
                int iCheckFrozenOwner = checkFrozenOwner(parcel.readInt(), parcel.readString());
                parcel2.writeNoException();
                parcel2.writeInt(iCheckFrozenOwner);
                return true;
            case 30:
                registerRmsSceneType(parcel.readLong());
                parcel2.writeNoException();
                return true;
            case 31:
                acquireRefreshRate(parcel.readLong(), parcel.readString(), parcel.readString(), parcel.readInt(), parcel.readInt(), parcel.readInt(), parcel.readInt(), parcel.readInt(), parcel.readInt(), parcel.readInt(), parcel.readInt(), parcel.readInt(), parcel.readInt(), parcel.readInt(), parcel.readInt(), parcel.readInt());
                return true;
            case 32:
                int fixedRefreshRateConfigBits = getFixedRefreshRateConfigBits(parcel.readInt(), parcel.readInt());
                parcel2.writeNoException();
                parcel2.writeInt(fixedRefreshRateConfigBits);
                return true;
            case 33:
                int vivoFrameRate = setVivoFrameRate(parcel.readInt(), parcel.readInt(), parcel.readString(), parcel.readInt());
                parcel2.writeNoException();
                parcel2.writeInt(vivoFrameRate);
                return true;
            case 34:
                int[] iArrCreateIntArray2 = parcel.createIntArray();
                int i3 = parcel.readInt();
                ArrayList<ArrayList<String>> arrayList = new ArrayList<>(i3);
                for (int i4 = 0; i4 < i3; i4++) {
                    ArrayList<String> arrayList2 = new ArrayList<>();
                    parcel.readStringList(arrayList2);
                    arrayList.add(arrayList2);
                }
                updateAmsPolicySKipPackages(iArrCreateIntArray2, arrayList);
                parcel2.writeNoException();
                return true;
            case 35:
                Bundle dexFilterInfo = getDexFilterInfo(parcel.createStringArray());
                if (dexFilterInfo == null) {
                    dexFilterInfo = new Bundle();
                }
                dexFilterInfo.writeToParcel(parcel2, 0);
                parcel2.writeNoException();
                return true;
            default:
                return super.onTransact(i, parcel, parcel2, i2);
        }
    }
}

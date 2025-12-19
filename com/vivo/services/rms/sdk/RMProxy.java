package com.vivo.services.rms.sdk;

import android.app.ActivityManager;
import android.os.Bundle;
import android.os.Debug;
import android.os.IBinder;
import android.os.Parcel;
import android.os.RemoteException;
import com.vivo.statistics.sdk.ArgPack;
import java.util.ArrayList;
import java.util.List;

/* loaded from: classes.dex */
public class RMProxy implements IRM {
    private IBinder mRemote;

    public RMProxy(IBinder remote) {
        this.mRemote = remote;
    }

    @Override // android.os.IInterface
    public IBinder asBinder() {
        return this.mRemote;
    }

    public String getInterfaceDescriptor() {
        return IRM.DESCRIPTOR;
    }

    @Override // com.vivo.services.rms.sdk.IRM
    public void setAppList(String typeName, ArrayList<String> appList) throws RemoteException {
        Parcel data = Parcel.obtain();
        Parcel reply = Parcel.obtain();
        data.writeString(typeName);
        data.writeStringList(appList);
        try {
            this.mRemote.transact(1, data, reply, 0);
            reply.readException();
        } finally {
            reply.recycle();
            data.recycle();
        }
    }

    @Override // com.vivo.services.rms.sdk.IRM
    public void killProcess(int[] iArr, int[] iArr2, String str, boolean z) throws RemoteException {
        Parcel parcelObtain = Parcel.obtain();
        Parcel parcelObtain2 = Parcel.obtain();
        parcelObtain.writeIntArray(iArr);
        parcelObtain.writeIntArray(iArr2);
        parcelObtain.writeString(str);
        parcelObtain.writeInt(z ? 1 : 0);
        try {
            this.mRemote.transact(2, parcelObtain, parcelObtain2, 0);
            parcelObtain2.readException();
        } finally {
            parcelObtain2.recycle();
            parcelObtain.recycle();
        }
    }

    @Override // com.vivo.services.rms.sdk.IRM
    public void stopPackage(String pkg, int userId, String reason) throws RemoteException {
        Parcel data = Parcel.obtain();
        Parcel reply = Parcel.obtain();
        data.writeString(pkg);
        data.writeInt(userId);
        data.writeString(reason);
        try {
            this.mRemote.transact(3, data, reply, 0);
            reply.readException();
        } finally {
            reply.recycle();
            data.recycle();
        }
    }

    @Override // com.vivo.services.rms.sdk.IRM
    public int getPss(int pid) throws RemoteException {
        Parcel data = Parcel.obtain();
        Parcel reply = Parcel.obtain();
        data.writeInt(pid);
        try {
            this.mRemote.transact(4, data, reply, 0);
            int pss = reply.readInt();
            reply.readException();
            return pss;
        } finally {
            reply.recycle();
            data.recycle();
        }
    }

    @Override // com.vivo.services.rms.sdk.IRM
    public boolean writeSysFs(ArrayList<String> fileNames, ArrayList<String> values) throws RemoteException {
        Parcel data = Parcel.obtain();
        Parcel reply = Parcel.obtain();
        data.writeStringList(fileNames);
        data.writeStringList(values);
        try {
            this.mRemote.transact(5, data, reply, 0);
            int result = reply.readInt();
            reply.readException();
            reply.recycle();
            data.recycle();
            return result == 1;
        } catch (Throwable th) {
            reply.recycle();
            data.recycle();
            throw th;
        }
    }

    @Override // com.vivo.services.rms.sdk.IRM
    public boolean setBundle(String name, Bundle bundle) throws RemoteException {
        Parcel data = Parcel.obtain();
        Parcel reply = Parcel.obtain();
        data.writeString(name);
        if (bundle == null) {
            bundle = new Bundle();
        }
        bundle.writeToParcel(data, 0);
        try {
            this.mRemote.transact(6, data, reply, 0);
            int result = reply.readInt();
            reply.readException();
            reply.recycle();
            data.recycle();
            if (result != 1) {
                return false;
            }
            return true;
        } catch (Throwable th) {
            reply.recycle();
            data.recycle();
            throw th;
        }
    }

    @Override // com.vivo.services.rms.sdk.IRM
    public Bundle getBundle(String name) throws RemoteException {
        Parcel data = Parcel.obtain();
        Parcel reply = Parcel.obtain();
        data.writeString(name);
        Bundle bundle = new Bundle();
        try {
            this.mRemote.transact(7, data, reply, 0);
            bundle.readFromParcel(reply);
            reply.readException();
            return bundle;
        } finally {
            reply.recycle();
            data.recycle();
        }
    }

    @Override // com.vivo.services.rms.sdk.IRM
    public boolean restoreSysFs(ArrayList<String> fileNames) throws RemoteException {
        Parcel data = Parcel.obtain();
        Parcel reply = Parcel.obtain();
        data.writeStringList(fileNames);
        try {
            this.mRemote.transact(8, data, reply, 0);
            int result = reply.readInt();
            reply.readException();
            reply.recycle();
            data.recycle();
            return result == 1;
        } catch (Throwable th) {
            reply.recycle();
            data.recycle();
            throw th;
        }
    }

    @Override // com.vivo.services.rms.sdk.IRM
    public boolean readProcFile(String file, int[] format, String[] outStrings, long[] outLongs, float[] outFloats) throws RemoteException {
        Parcel data = Parcel.obtain();
        Parcel reply = Parcel.obtain();
        data.writeString(file);
        data.writeIntArray(format);
        data.writeStringArray(outStrings);
        data.writeLongArray(outLongs);
        data.writeFloatArray(outFloats);
        try {
            this.mRemote.transact(9, data, reply, 0);
            int result = reply.readInt();
            if (outStrings != null && outStrings.length > 0) {
                reply.readStringArray(outStrings);
            }
            if (outLongs != null && outLongs.length > 0) {
                reply.readLongArray(outLongs);
            }
            if (outFloats != null && outFloats.length > 0) {
                reply.readFloatArray(outFloats);
            }
            reply.readException();
            reply.recycle();
            data.recycle();
            return result == 1;
        } catch (Throwable th) {
            reply.recycle();
            data.recycle();
            throw th;
        }
    }

    @Override // com.vivo.services.rms.sdk.IRM
    public boolean writePath(String path, String value) throws RemoteException {
        Parcel data = Parcel.obtain();
        Parcel reply = Parcel.obtain();
        data.writeString(path);
        data.writeString(value);
        try {
            this.mRemote.transact(10, data, reply, 0);
            int result = reply.readInt();
            reply.readException();
            reply.recycle();
            data.recycle();
            return result == 1;
        } catch (Throwable th) {
            reply.recycle();
            data.recycle();
            throw th;
        }
    }

    @Override // com.vivo.services.rms.sdk.IRM
    public ArrayList<String> readPath(String path, int bufferSize) throws RemoteException {
        Parcel data = Parcel.obtain();
        Parcel reply = Parcel.obtain();
        data.writeString(path);
        data.writeInt(bufferSize);
        try {
            this.mRemote.transact(11, data, reply, 0);
            ArrayList<String> result = reply.createStringArrayList();
            reply.readException();
            return result;
        } finally {
            reply.recycle();
            data.recycle();
        }
    }

    @Override // com.vivo.services.rms.sdk.IRM
    public int startProcess(int i, String str, String str2, String str3, boolean z, long j) throws RemoteException {
        Parcel parcelObtain = Parcel.obtain();
        Parcel parcelObtain2 = Parcel.obtain();
        parcelObtain.writeInt(i);
        parcelObtain.writeString(str);
        parcelObtain.writeString(str2);
        parcelObtain.writeString(str3);
        parcelObtain.writeInt(z ? 1 : 0);
        parcelObtain.writeLong(j);
        try {
            this.mRemote.transact(12, parcelObtain, parcelObtain2, 0);
            int i2 = parcelObtain2.readInt();
            parcelObtain2.readException();
            return i2;
        } finally {
            parcelObtain2.recycle();
            parcelObtain.recycle();
        }
    }

    @Override // com.vivo.services.rms.sdk.IRM
    public boolean needKeepQuiet(int pid, int uid, int flag) throws RemoteException {
        Parcel data = Parcel.obtain();
        Parcel reply = Parcel.obtain();
        data.writeInt(pid);
        data.writeInt(uid);
        data.writeInt(flag);
        try {
            this.mRemote.transact(13, data, reply, 0);
            int result = reply.readInt();
            reply.readException();
            reply.recycle();
            data.recycle();
            return result == 1;
        } catch (Throwable th) {
            reply.recycle();
            data.recycle();
            throw th;
        }
    }

    @Override // com.vivo.services.rms.sdk.IRM
    public boolean needKeepQuiet(String pkgName, int userId, int uid, int flag) throws RemoteException {
        Parcel data = Parcel.obtain();
        Parcel reply = Parcel.obtain();
        data.writeString(pkgName);
        data.writeInt(userId);
        data.writeInt(uid);
        data.writeInt(flag);
        try {
            this.mRemote.transact(14, data, reply, 0);
            int result = reply.readInt();
            reply.readException();
            reply.recycle();
            data.recycle();
            return result == 1;
        } catch (Throwable th) {
            reply.recycle();
            data.recycle();
            throw th;
        }
    }

    @Override // com.vivo.services.rms.sdk.IRM
    public void setNeedKeepQuiet(int i, int i2, boolean z) throws RemoteException {
        Parcel parcelObtain = Parcel.obtain();
        Parcel parcelObtain2 = Parcel.obtain();
        parcelObtain.writeInt(i);
        parcelObtain.writeInt(i2);
        parcelObtain.writeInt(z ? 1 : 0);
        try {
            this.mRemote.transact(15, parcelObtain, parcelObtain2, 0);
            parcelObtain2.readException();
        } finally {
            parcelObtain2.recycle();
            parcelObtain.recycle();
        }
    }

    @Override // com.vivo.services.rms.sdk.IRM
    public void setNeedKeepQuiet(String str, int i, int i2, boolean z) throws RemoteException {
        Parcel parcelObtain = Parcel.obtain();
        Parcel parcelObtain2 = Parcel.obtain();
        parcelObtain.writeString(str);
        parcelObtain.writeInt(i);
        parcelObtain.writeInt(i2);
        parcelObtain.writeInt(z ? 1 : 0);
        try {
            this.mRemote.transact(16, parcelObtain, parcelObtain2, 0);
            parcelObtain2.readException();
        } finally {
            parcelObtain2.recycle();
            parcelObtain.recycle();
        }
    }

    @Override // com.vivo.services.rms.sdk.IRM
    public void proxyApp(List<String> list, int i, int i2, boolean z, String str) throws RemoteException {
        Parcel parcelObtain = Parcel.obtain();
        Parcel parcelObtain2 = Parcel.obtain();
        parcelObtain.writeStringList(list);
        parcelObtain.writeInt(i);
        parcelObtain.writeInt(i2);
        parcelObtain.writeInt(z ? 1 : 0);
        parcelObtain.writeString(str);
        this.mRemote.transact(17, parcelObtain, parcelObtain2, 0);
        parcelObtain2.readException();
        parcelObtain2.recycle();
        parcelObtain.recycle();
    }

    @Override // com.vivo.services.rms.sdk.IRM
    public ActivityManager.RunningAppProcessInfo getRunningAppProcesses(int pid) throws RemoteException {
        Parcel data = Parcel.obtain();
        Parcel reply = Parcel.obtain();
        data.writeInt(pid);
        this.mRemote.transact(18, data, reply, 0);
        ActivityManager.RunningAppProcessInfo app = new ActivityManager.RunningAppProcessInfo();
        try {
            app.readFromParcel(reply);
            reply.readException();
            return app;
        } finally {
            reply.recycle();
            data.recycle();
        }
    }

    @Override // com.vivo.services.rms.sdk.IRM
    public boolean isBroadcastRegistered(String pkgName, int userId, String action, int flags) throws RemoteException {
        Parcel data = Parcel.obtain();
        Parcel reply = Parcel.obtain();
        data.writeString(pkgName);
        data.writeInt(userId);
        data.writeString(action);
        data.writeInt(flags);
        try {
            this.mRemote.transact(19, data, reply, 0);
            boolean registered = reply.readInt() != 0;
            reply.readException();
            return registered;
        } finally {
            reply.recycle();
            data.recycle();
        }
    }

    @Override // com.vivo.services.rms.sdk.IRM
    public ArgPack exeAppCmd(int pid, int cmd, ArgPack argPack) throws RemoteException {
        Parcel data = Parcel.obtain();
        Parcel reply = Parcel.obtain();
        try {
            data.writeInt(pid);
            data.writeInt(cmd);
            argPack.writeToParcel(data, 0);
            this.mRemote.transact(20, data, reply, 0);
            return ArgPack.createFromParcel(reply);
        } finally {
            data.recycle();
            reply.recycle();
        }
    }

    @Override // com.vivo.services.rms.sdk.IRM
    public Debug.MemoryInfo[] getProcessMemoryInfo(int[] pids, boolean cached) {
        Parcel data = Parcel.obtain();
        Parcel reply = Parcel.obtain();
        try {
            try {
                data.writeIntArray(pids);
                data.writeInt(cached ? 1 : 0);
                this.mRemote.transact(21, data, reply, 0);
                reply.readException();
                return (Debug.MemoryInfo[]) reply.createTypedArray(Debug.MemoryInfo.CREATOR);
            } catch (RemoteException e) {
                e.printStackTrace();
                data.recycle();
                reply.recycle();
                return null;
            }
        } finally {
            data.recycle();
            reply.recycle();
        }
    }

    @Override // com.vivo.services.rms.sdk.IRM
    public void notifyWorkingState(String pkgName, int uid, int mask, boolean state) throws RemoteException {
        Parcel data = Parcel.obtain();
        Parcel reply = Parcel.obtain();
        try {
            data.writeString(pkgName);
            data.writeInt(uid);
            data.writeInt(mask);
            data.writeInt(state ? 1 : 0);
            this.mRemote.transact(22, data, reply, 1);
            reply.readException();
        } finally {
            data.recycle();
            reply.recycle();
        }
    }

    @Override // com.vivo.services.rms.sdk.IRM
    public void acquireRefreshRate(long handle, String sceneName, String reason, int fps, int priority, int duration, int caller, int client, int states, boolean dfps, int extra) throws Throwable {
        Parcel data = Parcel.obtain();
        try {
            data.writeLong(handle);
        } catch (Throwable th) {
            th = th;
        }
        try {
            data.writeString(sceneName);
            try {
                data.writeString(reason);
            } catch (Throwable th2) {
                th = th2;
                data.recycle();
                throw th;
            }
            try {
                data.writeInt(fps);
            } catch (Throwable th3) {
                th = th3;
                data.recycle();
                throw th;
            }
            try {
                data.writeInt(priority);
            } catch (Throwable th4) {
                th = th4;
                data.recycle();
                throw th;
            }
        } catch (Throwable th5) {
            th = th5;
            data.recycle();
            throw th;
        }
        try {
            data.writeInt(duration);
            try {
                data.writeInt(caller);
            } catch (Throwable th6) {
                th = th6;
                data.recycle();
                throw th;
            }
            try {
                data.writeInt(client);
            } catch (Throwable th7) {
                th = th7;
                data.recycle();
                throw th;
            }
            try {
                data.writeInt(states);
                data.writeInt(dfps ? 1 : 0);
                try {
                    data.writeInt(extra);
                    try {
                        this.mRemote.transact(23, data, null, 1);
                        data.recycle();
                    } catch (Throwable th8) {
                        th = th8;
                        data.recycle();
                        throw th;
                    }
                } catch (Throwable th9) {
                    th = th9;
                }
            } catch (Throwable th10) {
                th = th10;
                data.recycle();
                throw th;
            }
        } catch (Throwable th11) {
            th = th11;
            data.recycle();
            throw th;
        }
    }

    @Override // com.vivo.services.rms.sdk.IRM
    public void acquireRefreshRate(long handle, String sceneName, String reason, int reqDisplay, int reqResolution, int reqFps, int reqDFps, int reqConfigBits, int reqStates, int priority, int duration, int caller, int client, int flags, int arg1, int arg2) throws Throwable {
        Parcel data = Parcel.obtain();
        try {
            data.writeLong(handle);
            data.writeString(sceneName);
        } catch (Throwable th) {
            th = th;
        }
        try {
            data.writeString(reason);
        } catch (Throwable th2) {
            th = th2;
            data.recycle();
            throw th;
        }
        try {
            data.writeInt(reqDisplay);
        } catch (Throwable th3) {
            th = th3;
            data.recycle();
            throw th;
        }
        try {
            data.writeInt(reqResolution);
        } catch (Throwable th4) {
            th = th4;
            data.recycle();
            throw th;
        }
        try {
            data.writeInt(reqFps);
        } catch (Throwable th5) {
            th = th5;
            data.recycle();
            throw th;
        }
        try {
            data.writeInt(reqDFps);
            try {
                data.writeInt(reqConfigBits);
            } catch (Throwable th6) {
                th = th6;
                data.recycle();
                throw th;
            }
            try {
                data.writeInt(reqStates);
            } catch (Throwable th7) {
                th = th7;
                data.recycle();
                throw th;
            }
            try {
                data.writeInt(priority);
            } catch (Throwable th8) {
                th = th8;
                data.recycle();
                throw th;
            }
            try {
                data.writeInt(duration);
            } catch (Throwable th9) {
                th = th9;
                data.recycle();
                throw th;
            }
            try {
                data.writeInt(caller);
            } catch (Throwable th10) {
                th = th10;
                data.recycle();
                throw th;
            }
            try {
                data.writeInt(client);
                data.writeInt(flags);
                data.writeInt(arg1);
                data.writeInt(arg2);
                this.mRemote.transact(31, data, null, 1);
                data.recycle();
            } catch (Throwable th11) {
                th = th11;
                data.recycle();
                throw th;
            }
        } catch (Throwable th12) {
            th = th12;
            data.recycle();
            throw th;
        }
    }

    @Override // com.vivo.services.rms.sdk.IRM
    public void releaseRefreshRate(int caller, long handle) throws RemoteException {
        Parcel data = Parcel.obtain();
        try {
            data.writeInt(caller);
            data.writeLong(handle);
            this.mRemote.transact(24, data, null, 1);
        } finally {
            data.recycle();
        }
    }

    @Override // com.vivo.services.rms.sdk.IRM
    public boolean createRefreshRateScene(String name, int priority, boolean powerFirst) throws RemoteException {
        Parcel data = Parcel.obtain();
        Parcel reply = Parcel.obtain();
        try {
            data.writeString(name);
            data.writeInt(priority);
            data.writeInt(powerFirst ? 1 : 0);
            this.mRemote.transact(25, data, reply, 0);
            reply.readException();
            return reply.readInt() == 1;
        } finally {
            data.recycle();
            reply.recycle();
        }
    }

    @Override // com.vivo.services.rms.sdk.IRM
    public float getActiveRefreshRate() throws RemoteException {
        Parcel data = Parcel.obtain();
        Parcel reply = Parcel.obtain();
        try {
            this.mRemote.transact(26, data, reply, 0);
            reply.readException();
            return reply.readFloat();
        } finally {
            data.recycle();
            reply.recycle();
        }
    }

    @Override // com.vivo.services.rms.sdk.IRM
    public boolean freeze(int[] uids, String[] pkgNames, String reason) throws RemoteException {
        Parcel data = Parcel.obtain();
        Parcel reply = Parcel.obtain();
        try {
            data.writeIntArray(uids);
            data.writeStringArray(pkgNames);
            data.writeString(reason);
            this.mRemote.transact(27, data, reply, 0);
            reply.readException();
            boolean ret = reply.readInt() == 1;
            return ret;
        } finally {
            data.recycle();
            reply.recycle();
        }
    }

    @Override // com.vivo.services.rms.sdk.IRM
    public boolean thaw(int[] uids, String[] pkgNames, String reason) throws RemoteException {
        Parcel data = Parcel.obtain();
        Parcel reply = Parcel.obtain();
        try {
            data.writeIntArray(uids);
            data.writeStringArray(pkgNames);
            data.writeString(reason);
            this.mRemote.transact(28, data, reply, 0);
            reply.readException();
            boolean ret = reply.readInt() == 1;
            return ret;
        } finally {
            data.recycle();
            reply.recycle();
        }
    }

    @Override // com.vivo.services.rms.sdk.IRM
    public int checkFrozenOwner(int uid, String pkgName) throws RemoteException {
        Parcel data = Parcel.obtain();
        Parcel reply = Parcel.obtain();
        try {
            data.writeInt(uid);
            data.writeString(pkgName);
            this.mRemote.transact(29, data, reply, 0);
            reply.readException();
            int ret = reply.readInt();
            return ret;
        } finally {
            data.recycle();
            reply.recycle();
        }
    }

    @Override // com.vivo.services.rms.sdk.IRM
    public int getFixedRefreshRateConfigBits(int fps, int hop) throws RemoteException {
        Parcel data = Parcel.obtain();
        Parcel reply = Parcel.obtain();
        try {
            data.writeInt(fps);
            data.writeInt(hop);
            this.mRemote.transact(32, data, reply, 0);
            reply.readException();
            int ret = reply.readInt();
            return ret;
        } finally {
            data.recycle();
            reply.recycle();
        }
    }

    @Override // com.vivo.services.rms.sdk.IRM
    public void registerRmsSceneType(long typeMix) throws RemoteException {
        Parcel data = Parcel.obtain();
        Parcel reply = Parcel.obtain();
        try {
            data.writeLong(typeMix);
            this.mRemote.transact(30, data, reply, 1);
            reply.readException();
        } finally {
            data.recycle();
            reply.recycle();
        }
    }

    @Override // com.vivo.services.rms.sdk.IRM
    public void updateAmsPolicySKipPackages(int[] policies, ArrayList<ArrayList<String>> packages) throws RemoteException {
        Parcel data = Parcel.obtain();
        Parcel reply = Parcel.obtain();
        try {
            data.writeIntArray(policies);
            int N = packages.size();
            data.writeInt(N);
            for (int i = 0; i < N; i++) {
                data.writeStringList(packages.get(i));
            }
            this.mRemote.transact(34, data, reply, 1);
        } finally {
            data.recycle();
            reply.recycle();
        }
    }

    @Override // com.vivo.services.rms.sdk.IRM
    public Bundle getDexFilterInfo(String[] pkgNames) throws RemoteException {
        Parcel data = Parcel.obtain();
        Parcel reply = Parcel.obtain();
        Bundle result = new Bundle();
        try {
            data.writeStringArray(pkgNames);
            this.mRemote.transact(35, data, reply, 0);
            reply.readException();
            result.readFromParcel(reply);
            return result;
        } finally {
            data.recycle();
            reply.recycle();
        }
    }

    @Override // com.vivo.services.rms.sdk.IRM
    public int setVivoFrameRate(int pid, int frameRate, String reason, int frameRateFlags) throws RemoteException {
        Parcel data = Parcel.obtain();
        Parcel reply = Parcel.obtain();
        try {
            data.writeInt(pid);
            data.writeInt(frameRate);
            data.writeString(reason);
            data.writeInt(frameRateFlags);
            this.mRemote.transact(33, data, reply, 1);
            int result = reply.readInt();
            return result;
        } finally {
            data.recycle();
            reply.recycle();
        }
    }
}

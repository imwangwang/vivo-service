package com.android.server.wallpaper;

import android.content.ComponentName;
import android.content.Context;
import android.os.Binder;
import android.os.Bundle;
import android.os.Debug;
import android.os.IRemoteCallback;
import android.os.RemoteException;
import android.provider.Settings;
import android.util.FtDeviceInfo;
import android.util.Slog;
import android.util.SparseArray;
import com.android.modules.utils.TypedXmlSerializer;
import com.android.server.LocalServices;
import com.android.server.wallpaper.MultiWallpaperController;
import com.android.server.wallpaper.WallpaperManagerService;
import com.android.server.wm.WindowManagerInternal;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class MultiWallpaperController {
    private static final int FOLDER_USER_MASK = 1073741824;
    private static final int FOLDER_USER_SHIFT = 30;
    private static final int STATE_INVALIDATE = 0;
    private static final int STATE_W01W02W11W12 = 4;
    private static final int STATE_W01W02W11_W12 = 6;
    private static final int STATE_W01W02W12_W11 = 7;
    private static final int STATE_W01W02_W11W12 = 5;
    private static final int STATE_W01W02_W11_W12 = 8;
    private static final int STATE_W01W11W12_W02 = 1;
    private static final int STATE_W01W11_W02W12 = 9;
    private static final int STATE_W01W11_W02_W12 = 10;
    private static final int STATE_W01W12_W02W11 = 13;
    private static final int STATE_W01W12_W02_W11 = 14;
    private static final int STATE_W01_W02W11W12 = 2;
    private static final int STATE_W01_W02W11_W12 = 12;
    private static final int STATE_W01_W02W12_W11 = 11;
    private static final int STATE_W01_W02_W11W12 = 3;
    private static final int STATE_W01_W02_W11_W12 = 15;
    private static final int WALLPAPER_TYPE_LOCK_JINGSHEN = 32;
    private static final boolean XFLIP = "flip".equals(FtDeviceInfo.getDeviceType());
    private Context mContext;
    private MultiWallpaperData mCurrentMultiWallpaper;
    protected WallpaperData mLastSecondLockWallpaper;
    protected WallpaperData mLastSecondWallpaper;
    private int mLastSystemWallpaperId;
    private WallpaperManagerService mService;
    private int mWhich;
    private final String TAG = "MultiWallpaperController";
    final SparseArray<MultiWallpaperData> mMultiWallpaperMap = new SparseArray<>();
    final ArrayList<MultiWallpaperData> mDetachWallpapers = new ArrayList<>();
    private boolean mShouldNotifyColors = false;
    private boolean mIsJingShenWallpaper = false;
    private CopyOnWriteArrayList<ComponentName> mSpecialWallpapers = new CopyOnWriteArrayList<>();
    private final WindowManagerInternal mWindowManagerInternal = (WindowManagerInternal) LocalServices.getService(WindowManagerInternal.class);
    private int mCurrentState = 0;

    interface Consumer<T, R> {
        void accept(T t, R r);
    }

    public MultiWallpaperController(WallpaperManagerService wallpaperMgrService, Context context) {
        this.mService = wallpaperMgrService;
        this.mContext = context;
        this.mCurrentMultiWallpaper = new MultiWallpaperData(this.mService.mCurrentUserId);
        this.mMultiWallpaperMap.put(this.mService.mCurrentUserId, this.mCurrentMultiWallpaper);
    }

    public void setMultiWallpaper(ComponentName name, int which, int userId, boolean isFromForegroundApp, boolean fromImageWallpaper, IRemoteCallback reply) {
        WallpaperData newWallpaper;
        synchronized (this.mService.mLock) {
            VSlog.d("MultiWallpaperController", "setMultiWallpaper mCurrentState:" + this.mCurrentState + " name =" + name + " which =" + which);
            if (which == -1) {
                which = 3;
            }
            this.mCurrentMultiWallpaper.switchUserId(userId);
            migrateStaticSystemToLockAndUpdateWhich(which, userId);
            if (!this.mService.mImageWallpaper.equals(name)) {
                migrateStaticSystemToLockAndUpdateWhichForLiveWallpaper(which, userId);
            }
            long ident = Binder.clearCallingIdentity();
            try {
                newWallpaper = this.mService.getWallpaperSafeLocked(userId, getWhichForCompatic(which));
                newWallpaper.imageWallpaperPending = false;
                this.mIsJingShenWallpaper = (which & 32) != 0;
                int which2 = which & (-33);
                this.mWhich = which2;
                newWallpaper.usingDefault = false;
                newWallpaper.fromForegroundApp = isFromForegroundApp;
                this.mShouldNotifyColors = false;
                switch (this.mCurrentState) {
                    case 1:
                        setMultiWallpaperFromW01W11W12_W02(name, which2, fromImageWallpaper, reply);
                        break;
                    case 2:
                        setMultiWallpaperFromW01_W02W11W12(name, which2, fromImageWallpaper, reply);
                        break;
                    case 3:
                        setMultiWallpaperFromW01_W02_W11W12(name, which2, fromImageWallpaper, reply);
                        break;
                    case 4:
                        setMultiWallpaperFromW01W02W11W12(name, which2, fromImageWallpaper, reply);
                        break;
                    case 5:
                        setMultiWallpaperFromW01W02_W11W12(name, which2, fromImageWallpaper, reply);
                        break;
                    case 6:
                        setMultiWallpaperFromW01W02W11_W12(name, which2, fromImageWallpaper, reply);
                        break;
                    case 7:
                        setMultiWallpaperFromW01W02W12_W11(name, which2, fromImageWallpaper, reply);
                        break;
                    case 8:
                        setMultiWallpaperFromW01W02_W11_W12(name, which2, fromImageWallpaper, reply);
                        break;
                    case 9:
                        setMultiWallpaperFromW01W11_W02W12(name, which2, fromImageWallpaper, reply);
                        break;
                    case 10:
                        setMultiWallpaperFromW01W11_W02_W12(name, which2, fromImageWallpaper, reply);
                        break;
                    case 11:
                        setMultiWallpaperFromW01_W02W12_W11(name, which2, fromImageWallpaper, reply);
                        break;
                    case 12:
                        setMultiWallpaperFromW01_W02W11_W12(name, which2, fromImageWallpaper, reply);
                        break;
                    case 13:
                        break;
                    case 14:
                        setMultiWallpaperFromW01W12_W02_W11(name, which2, fromImageWallpaper, reply);
                        break;
                    case 15:
                        setMultiWallpaperFromW01_W02_W11_W12(name, which2, fromImageWallpaper, reply);
                        break;
                    default:
                        bindWallpaperComponentForAllScreen(name, reply);
                        break;
                }
            } finally {
                Binder.restoreCallingIdentity(ident);
            }
        }
        if (!fromImageWallpaper && this.mShouldNotifyColors) {
            this.mService.notifyWallpaperColorsChanged(newWallpaper);
        }
    }

    public void setMultiWallpaperFromW01W11W12_W02(final ComponentName name, int which, boolean fromImageWallpaper, final IRemoteCallback reply) {
        WallpaperData newWallpaper;
        boolean success = false;
        switch (which) {
            case -2147483647:
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W11W12_W02:7 start");
                newWallpaper = this.mCurrentMultiWallpaper.getSecondWallpaperDataOrCreate(true);
                IRemoteCallback.Stub callback = updateMultiWallpaperData(this.mCurrentMultiWallpaper, new Consumer() { // from class: com.android.server.wallpaper.MultiWallpaperController$$ExternalSyntheticLambda92
                    @Override // com.android.server.wallpaper.MultiWallpaperController.Consumer
                    public final void accept(Object obj, Object obj2) {
                        this.f$0.lambda$setMultiWallpaperFromW01W11W12_W02$5(name, reply, (MultiWallpaperController.MultiWallpaperData) obj, (Bundle) obj2);
                    }
                });
                newWallpaper.mShowFlags = 4;
                newWallpaper.mWhich = -2147483647;
                success = this.mService.bindWallpaperComponentLocked(name, true, false, newWallpaper, callback);
                break;
            case -2147483646:
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W11W12_W02:8 start");
                newWallpaper = this.mCurrentMultiWallpaper.getSecondLockWallpaperDataOrCreate(true);
                IRemoteCallback.Stub callback2 = updateMultiWallpaperData(this.mCurrentMultiWallpaper, new Consumer() { // from class: com.android.server.wallpaper.MultiWallpaperController$$ExternalSyntheticLambda93
                    @Override // com.android.server.wallpaper.MultiWallpaperController.Consumer
                    public final void accept(Object obj, Object obj2) {
                        this.f$0.lambda$setMultiWallpaperFromW01W11W12_W02$6(name, reply, (MultiWallpaperController.MultiWallpaperData) obj, (Bundle) obj2);
                    }
                });
                newWallpaper.mShowFlags = 8;
                newWallpaper.mWhich = -2147483646;
                success = this.mService.bindWallpaperComponentLocked(name, true, false, newWallpaper, callback2);
                break;
            case -2147483645:
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W11W12_W02:9 start");
                new WallpaperData(this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true));
                newWallpaper = this.mCurrentMultiWallpaper.getSecondWallpaperDataOrCreate(true);
                IRemoteCallback.Stub callback3 = updateMultiWallpaperData(this.mCurrentMultiWallpaper, new Consumer() { // from class: com.android.server.wallpaper.MultiWallpaperController$$ExternalSyntheticLambda94
                    @Override // com.android.server.wallpaper.MultiWallpaperController.Consumer
                    public final void accept(Object obj, Object obj2) {
                        this.f$0.lambda$setMultiWallpaperFromW01W11W12_W02$7(name, reply, (MultiWallpaperController.MultiWallpaperData) obj, (Bundle) obj2);
                    }
                });
                newWallpaper.mShowFlags = 12;
                newWallpaper.mWhich = -2147483633;
                success = this.mService.bindWallpaperComponentLocked(name, true, false, newWallpaper, callback3);
                break;
            case 1:
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W11W12_W02:1 start");
                final WallpaperData originalWallpaperData = new WallpaperData(this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true));
                newWallpaper = this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true);
                IRemoteCallback.Stub callback4 = updateMultiWallpaperData(this.mCurrentMultiWallpaper, new Consumer() { // from class: com.android.server.wallpaper.MultiWallpaperController$$ExternalSyntheticLambda87
                    @Override // com.android.server.wallpaper.MultiWallpaperController.Consumer
                    public final void accept(Object obj, Object obj2) {
                        this.f$0.lambda$setMultiWallpaperFromW01W11W12_W02$0(originalWallpaperData, name, reply, (MultiWallpaperController.MultiWallpaperData) obj, (Bundle) obj2);
                    }
                });
                newWallpaper.mShowFlags = 5;
                newWallpaper.mWhich = 1;
                success = this.mService.bindWallpaperComponentLocked(name, true, false, newWallpaper, callback4);
                break;
            case 2:
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W11W12_W02:2 start");
                newWallpaper = this.mCurrentMultiWallpaper.getLockWallpaperDataOrCreate(true);
                IRemoteCallback.Stub callback5 = updateMultiWallpaperData(this.mCurrentMultiWallpaper, new Consumer() { // from class: com.android.server.wallpaper.MultiWallpaperController$$ExternalSyntheticLambda88
                    @Override // com.android.server.wallpaper.MultiWallpaperController.Consumer
                    public final void accept(Object obj, Object obj2) {
                        this.f$0.lambda$setMultiWallpaperFromW01W11W12_W02$1(name, reply, (MultiWallpaperController.MultiWallpaperData) obj, (Bundle) obj2);
                    }
                });
                newWallpaper.mShowFlags = 10;
                newWallpaper.mWhich = 2;
                success = this.mService.bindWallpaperComponentLocked(name, true, false, newWallpaper, callback5);
                break;
            case 3:
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W11W12_W02:3 start");
                WallpaperData newWallpaper2 = this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true);
                success = bindWallpaperComponentForAllScreen(name, reply);
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W11W12_W02:3 end");
                newWallpaper = newWallpaper2;
                break;
            case 1073741825:
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W11W12_W02:4 start");
                final WallpaperData originalWallpaperData2 = new WallpaperData(this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true));
                newWallpaper = this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true);
                IRemoteCallback.Stub callback6 = updateMultiWallpaperData(this.mCurrentMultiWallpaper, new Consumer() { // from class: com.android.server.wallpaper.MultiWallpaperController$$ExternalSyntheticLambda89
                    @Override // com.android.server.wallpaper.MultiWallpaperController.Consumer
                    public final void accept(Object obj, Object obj2) {
                        this.f$0.lambda$setMultiWallpaperFromW01W11W12_W02$2(originalWallpaperData2, name, reply, (MultiWallpaperController.MultiWallpaperData) obj, (Bundle) obj2);
                    }
                });
                newWallpaper.mShowFlags = 1;
                newWallpaper.mWhich = 1073741825;
                success = this.mService.bindWallpaperComponentLocked(name, true, false, newWallpaper, callback6);
                break;
            case 1073741826:
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W11W12_W02:5 start");
                newWallpaper = this.mCurrentMultiWallpaper.getLockWallpaperDataOrCreate(true);
                IRemoteCallback.Stub callback7 = updateMultiWallpaperData(this.mCurrentMultiWallpaper, new Consumer() { // from class: com.android.server.wallpaper.MultiWallpaperController$$ExternalSyntheticLambda90
                    @Override // com.android.server.wallpaper.MultiWallpaperController.Consumer
                    public final void accept(Object obj, Object obj2) {
                        this.f$0.lambda$setMultiWallpaperFromW01W11W12_W02$3(name, reply, (MultiWallpaperController.MultiWallpaperData) obj, (Bundle) obj2);
                    }
                });
                newWallpaper.mShowFlags = 2;
                newWallpaper.mWhich = 1073741826;
                success = this.mService.bindWallpaperComponentLocked(name, true, false, newWallpaper, callback7);
                break;
            case 1073741827:
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W11W12_W02:6 start");
                final WallpaperData originalWallpaperData3 = new WallpaperData(this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true));
                newWallpaper = this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true);
                IRemoteCallback.Stub callback8 = updateMultiWallpaperData(this.mCurrentMultiWallpaper, new Consumer() { // from class: com.android.server.wallpaper.MultiWallpaperController$$ExternalSyntheticLambda91
                    @Override // com.android.server.wallpaper.MultiWallpaperController.Consumer
                    public final void accept(Object obj, Object obj2) {
                        this.f$0.lambda$setMultiWallpaperFromW01W11W12_W02$4(originalWallpaperData3, name, reply, (MultiWallpaperController.MultiWallpaperData) obj, (Bundle) obj2);
                    }
                });
                newWallpaper.mShowFlags = 3;
                newWallpaper.mWhich = 1073741827;
                success = this.mService.bindWallpaperComponentLocked(name, true, false, newWallpaper, callback8);
                break;
            default:
                WallpaperData newWallpaper3 = this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true);
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W11W12_W02 error.");
                newWallpaper = newWallpaper3;
                break;
        }
        if (success && !fromImageWallpaper) {
            finishBindWallpaperComponent(newWallpaper, name);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setMultiWallpaperFromW01W11W12_W02$0(WallpaperData originalWallpaperData, ComponentName name, IRemoteCallback reply, MultiWallpaperData wallpaper, Bundle data) {
        WallpaperData secondLockWallpaperData = this.mCurrentMultiWallpaper.getSecondLockWallpaperDataOrCreate(true);
        if (data != null && data.getBoolean("isUpdatingState", false)) {
            secondLockWallpaperData.mShowFlags = 8;
            secondLockWallpaperData.mWhich = -2147483638;
            secondLockWallpaperData.wallpaperComponent = originalWallpaperData.wallpaperComponent;
            secondLockWallpaperData.connection = originalWallpaperData.connection;
            secondLockWallpaperData.connection.mWallpaper = secondLockWallpaperData;
            updateCurrentWallpapers(secondLockWallpaperData);
            this.mCurrentMultiWallpaper.mSecondLockWallpaperName = this.mCurrentMultiWallpaper.mWallpaperName;
            this.mCurrentMultiWallpaper.mWallpaperName = name;
            this.mCurrentMultiWallpaper.mSecondWallpaperName = name;
            this.mCurrentState = 10;
            updateHostWallpaperInfo();
            VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W11W12_W02:1 end mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
            return;
        }
        if (data != null && data.getBoolean("isUpdatingFlags", false)) {
            updateEngineForMultiWallpaper(secondLockWallpaperData);
            return;
        }
        if (reply != null) {
            try {
                reply.sendResult((Bundle) null);
            } catch (RemoteException e) {
                Slog.w("MultiWallpaperController", "Error sending reply to wallpaper before disconnect", e);
            }
        }
        VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W11W12_W02:1 end engine show mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setMultiWallpaperFromW01W11W12_W02$1(ComponentName name, IRemoteCallback reply, MultiWallpaperData wallpaper, Bundle data) {
        WallpaperData wallpaperData = this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true);
        if (data != null && data.getBoolean("isUpdatingState", false)) {
            wallpaperData.mShowFlags = 5;
            wallpaperData.mWhich = 1;
            updateCurrentWallpapers(wallpaperData);
            this.mCurrentMultiWallpaper.mLockWallpaperName = name;
            this.mCurrentMultiWallpaper.mSecondLockWallpaperName = name;
            this.mCurrentState = 9;
            updateHostWallpaperInfo();
            VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W11W12_W02:2 end mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
            return;
        }
        if (data != null && data.getBoolean("isUpdatingFlags", false)) {
            updateEngineForMultiWallpaper(wallpaperData);
            return;
        }
        if (reply != null) {
            try {
                reply.sendResult((Bundle) null);
            } catch (RemoteException e) {
                Slog.w("MultiWallpaperController", "Error sending reply to wallpaper before disconnect", e);
            }
        }
        VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W11W12_W02:2 end engine show mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setMultiWallpaperFromW01W11W12_W02$2(WallpaperData originalWallpaperData, ComponentName name, IRemoteCallback reply, MultiWallpaperData wallpaper, Bundle data) {
        WallpaperData secondWallpaperData = this.mCurrentMultiWallpaper.getSecondWallpaperDataOrCreate(true);
        if (data != null && data.getBoolean("isUpdatingState", false)) {
            secondWallpaperData.mShowFlags = 12;
            secondWallpaperData.mWhich = -2147483633;
            secondWallpaperData.wallpaperComponent = originalWallpaperData.wallpaperComponent;
            secondWallpaperData.connection = originalWallpaperData.connection;
            secondWallpaperData.connection.mWallpaper = secondWallpaperData;
            updateCurrentWallpapers(secondWallpaperData);
            this.mCurrentMultiWallpaper.mSecondWallpaperName = this.mCurrentMultiWallpaper.mWallpaperName;
            this.mCurrentMultiWallpaper.mSecondLockWallpaperName = this.mCurrentMultiWallpaper.mWallpaperName;
            this.mCurrentMultiWallpaper.mWallpaperName = name;
            this.mCurrentState = 3;
            updateHostWallpaperInfo();
            VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W11W12_W02:4 end mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
            return;
        }
        if (data != null && data.getBoolean("isUpdatingFlags", false)) {
            updateEngineForMultiWallpaper(secondWallpaperData);
            return;
        }
        if (reply != null) {
            try {
                reply.sendResult((Bundle) null);
            } catch (RemoteException e) {
                Slog.w("MultiWallpaperController", "Error sending reply to wallpaper before disconnect", e);
            }
        }
        VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W11W12_W02:4 end engine show mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setMultiWallpaperFromW01W11W12_W02$3(ComponentName name, IRemoteCallback reply, MultiWallpaperData wallpaper, Bundle data) {
        if (data != null && data.getBoolean("isUpdatingState", false)) {
            this.mCurrentMultiWallpaper.mLockWallpaperName = name;
            this.mCurrentState = 1;
            updateHostWallpaperInfo();
            VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W11W12_W02:5 end mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
            return;
        }
        if ((data == null || !data.getBoolean("isUpdatingFlags", false)) && reply != null) {
            try {
                reply.sendResult((Bundle) null);
            } catch (RemoteException e) {
                Slog.w("MultiWallpaperController", "Error sending reply to wallpaper before disconnect", e);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setMultiWallpaperFromW01W11W12_W02$4(WallpaperData originalWallpaperData, ComponentName name, IRemoteCallback reply, MultiWallpaperData wallpaper, Bundle data) {
        WallpaperData secondWallpaperData = this.mCurrentMultiWallpaper.getSecondWallpaperDataOrCreate(true);
        if (data != null && data.getBoolean("isUpdatingState", false)) {
            secondWallpaperData.mShowFlags = 12;
            secondWallpaperData.mWhich = -2147483633;
            secondWallpaperData.wallpaperComponent = originalWallpaperData.wallpaperComponent;
            secondWallpaperData.connection = originalWallpaperData.connection;
            secondWallpaperData.connection.mWallpaper = secondWallpaperData;
            updateCurrentWallpapers(secondWallpaperData);
            this.mCurrentMultiWallpaper.mSecondWallpaperName = this.mCurrentMultiWallpaper.mWallpaperName;
            this.mCurrentMultiWallpaper.mSecondLockWallpaperName = this.mCurrentMultiWallpaper.mWallpaperName;
            this.mCurrentMultiWallpaper.mWallpaperName = name;
            this.mCurrentMultiWallpaper.mLockWallpaperName = name;
            this.mCurrentMultiWallpaper.removeWallpaperData(1073741826);
            this.mCurrentMultiWallpaper.removeWallpaperData(-2147483646);
            this.mCurrentState = 5;
            updateHostWallpaperInfo();
            VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W11W12_W02:6 end mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
            return;
        }
        if (data != null && data.getBoolean("isUpdatingFlags", false)) {
            updateEngineForMultiWallpaper(secondWallpaperData);
            return;
        }
        if (reply != null) {
            try {
                reply.sendResult((Bundle) null);
            } catch (RemoteException e) {
                Slog.w("MultiWallpaperController", "Error sending reply to wallpaper before disconnect", e);
            }
        }
        VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W11W12_W02:6 end engine show mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setMultiWallpaperFromW01W11W12_W02$5(ComponentName name, IRemoteCallback reply, MultiWallpaperData wallpaper, Bundle data) {
        WallpaperData wallpaperData = this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true);
        if (data != null && data.getBoolean("isUpdatingState", false)) {
            wallpaperData.mShowFlags = 9;
            wallpaperData.mWhich = 1073741833;
            updateCurrentWallpapers(wallpaperData);
            this.mCurrentMultiWallpaper.mSecondWallpaperName = name;
            this.mCurrentState = 14;
            updateHostWallpaperInfo();
            VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W11W12_W02:7 end mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
            return;
        }
        if (data != null && data.getBoolean("isUpdatingFlags", false)) {
            updateEngineForMultiWallpaper(wallpaperData);
            return;
        }
        if (reply != null) {
            try {
                reply.sendResult((Bundle) null);
            } catch (RemoteException e) {
                Slog.w("MultiWallpaperController", "Error sending reply to wallpaper before disconnect", e);
            }
        }
        VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W11W12_W02:7 end engine show mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setMultiWallpaperFromW01W11W12_W02$6(ComponentName name, IRemoteCallback reply, MultiWallpaperData wallpaper, Bundle data) {
        WallpaperData wallpaperData = this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true);
        if (data != null && data.getBoolean("isUpdatingState", false)) {
            wallpaperData.mShowFlags = 5;
            wallpaperData.mWhich = 1;
            updateCurrentWallpapers(wallpaperData);
            this.mCurrentMultiWallpaper.mSecondLockWallpaperName = name;
            updateHostWallpaperInfo();
            this.mCurrentState = 10;
            VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W11W12_W02:8 end mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
            return;
        }
        if (data != null && data.getBoolean("isUpdatingFlags", false)) {
            updateEngineForMultiWallpaper(wallpaperData);
            return;
        }
        if (reply != null) {
            try {
                reply.sendResult((Bundle) null);
            } catch (RemoteException e) {
                Slog.w("MultiWallpaperController", "Error sending reply to wallpaper before disconnect", e);
            }
        }
        VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W11W12_W02:8 end engin show mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setMultiWallpaperFromW01W11W12_W02$7(ComponentName name, IRemoteCallback reply, MultiWallpaperData wallpaper, Bundle data) {
        WallpaperData wallpaperData = this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true);
        if (data != null && data.getBoolean("isUpdatingState", false)) {
            wallpaperData.mShowFlags = 1;
            wallpaperData.mWhich = 1073741825;
            updateCurrentWallpapers(wallpaperData);
            this.mCurrentMultiWallpaper.mSecondWallpaperName = name;
            this.mCurrentMultiWallpaper.mSecondLockWallpaperName = name;
            this.mCurrentState = 3;
            updateHostWallpaperInfo();
            VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W11W12_W02:6 end mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
            return;
        }
        if (data != null && data.getBoolean("isUpdatingFlags", false)) {
            updateEngineForMultiWallpaper(wallpaperData);
            return;
        }
        if (reply != null) {
            try {
                reply.sendResult((Bundle) null);
            } catch (RemoteException e) {
                Slog.w("MultiWallpaperController", "Error sending reply to wallpaper before disconnect", e);
            }
        }
        VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W11W12_W02:6 end  engine show mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
    }

    public void setMultiWallpaperFromW01_W02W11W12(final ComponentName name, int which, boolean fromImageWallpaper, final IRemoteCallback reply) {
        WallpaperData newWallpaper;
        boolean success = false;
        switch (which) {
            case -2147483647:
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01_W02W11W12:7 start");
                newWallpaper = this.mCurrentMultiWallpaper.getSecondWallpaperDataOrCreate(true);
                IRemoteCallback.Stub callback = updateMultiWallpaperData(this.mCurrentMultiWallpaper, new Consumer() { // from class: com.android.server.wallpaper.MultiWallpaperController$$ExternalSyntheticLambda53
                    @Override // com.android.server.wallpaper.MultiWallpaperController.Consumer
                    public final void accept(Object obj, Object obj2) {
                        this.f$0.lambda$setMultiWallpaperFromW01_W02W11W12$13(name, reply, (MultiWallpaperController.MultiWallpaperData) obj, (Bundle) obj2);
                    }
                });
                newWallpaper.mShowFlags = 4;
                newWallpaper.mWhich = -2147483647;
                success = this.mService.bindWallpaperComponentLocked(name, true, false, newWallpaper, callback);
                break;
            case -2147483646:
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01_W02W11W12:8 start");
                newWallpaper = this.mCurrentMultiWallpaper.getSecondLockWallpaperDataOrCreate(true);
                IRemoteCallback.Stub callback2 = updateMultiWallpaperData(this.mCurrentMultiWallpaper, new Consumer() { // from class: com.android.server.wallpaper.MultiWallpaperController$$ExternalSyntheticLambda54
                    @Override // com.android.server.wallpaper.MultiWallpaperController.Consumer
                    public final void accept(Object obj, Object obj2) {
                        this.f$0.lambda$setMultiWallpaperFromW01_W02W11W12$14(name, reply, (MultiWallpaperController.MultiWallpaperData) obj, (Bundle) obj2);
                    }
                });
                newWallpaper.mShowFlags = 8;
                newWallpaper.mWhich = -2147483646;
                success = this.mService.bindWallpaperComponentLocked(name, true, false, newWallpaper, callback2);
                break;
            case -2147483645:
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01_W02W11W12:9 start");
                newWallpaper = this.mCurrentMultiWallpaper.getSecondWallpaperDataOrCreate(true);
                IRemoteCallback.Stub callback3 = updateMultiWallpaperData(this.mCurrentMultiWallpaper, new Consumer() { // from class: com.android.server.wallpaper.MultiWallpaperController$$ExternalSyntheticLambda55
                    @Override // com.android.server.wallpaper.MultiWallpaperController.Consumer
                    public final void accept(Object obj, Object obj2) {
                        this.f$0.lambda$setMultiWallpaperFromW01_W02W11W12$15(name, reply, (MultiWallpaperController.MultiWallpaperData) obj, (Bundle) obj2);
                    }
                });
                newWallpaper.mShowFlags = 12;
                newWallpaper.mWhich = -2147483633;
                success = this.mService.bindWallpaperComponentLocked(name, true, false, newWallpaper, callback3);
                break;
            case 1:
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01_W02W11W12:1 start");
                newWallpaper = this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true);
                IRemoteCallback.Stub callback4 = updateMultiWallpaperData(this.mCurrentMultiWallpaper, new Consumer() { // from class: com.android.server.wallpaper.MultiWallpaperController$$ExternalSyntheticLambda48
                    @Override // com.android.server.wallpaper.MultiWallpaperController.Consumer
                    public final void accept(Object obj, Object obj2) {
                        this.f$0.lambda$setMultiWallpaperFromW01_W02W11W12$8(name, reply, (MultiWallpaperController.MultiWallpaperData) obj, (Bundle) obj2);
                    }
                });
                newWallpaper.mShowFlags = 5;
                newWallpaper.mWhich = 1;
                success = this.mService.bindWallpaperComponentLocked(name, true, false, newWallpaper, callback4);
                break;
            case 2:
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01_W02W11W12:2 start");
                final WallpaperData originalLockWallpaperData = new WallpaperData(this.mCurrentMultiWallpaper.getLockWallpaperDataOrCreate(true));
                newWallpaper = this.mCurrentMultiWallpaper.getLockWallpaperDataOrCreate(true);
                IRemoteCallback.Stub callback5 = updateMultiWallpaperData(this.mCurrentMultiWallpaper, new Consumer() { // from class: com.android.server.wallpaper.MultiWallpaperController$$ExternalSyntheticLambda49
                    @Override // com.android.server.wallpaper.MultiWallpaperController.Consumer
                    public final void accept(Object obj, Object obj2) {
                        this.f$0.lambda$setMultiWallpaperFromW01_W02W11W12$9(originalLockWallpaperData, name, reply, (MultiWallpaperController.MultiWallpaperData) obj, (Bundle) obj2);
                    }
                });
                newWallpaper.mShowFlags = 10;
                newWallpaper.mWhich = 2;
                success = this.mService.bindWallpaperComponentLocked(name, true, false, newWallpaper, callback5);
                break;
            case 3:
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01_W02W11W12:3 start");
                newWallpaper = this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true);
                success = bindWallpaperComponentForAllScreen(name, reply);
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01_W02W11W12:3 end");
                break;
            case 1073741825:
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01_W02W11W12:4 start");
                newWallpaper = this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true);
                IRemoteCallback.Stub callback6 = updateMultiWallpaperData(this.mCurrentMultiWallpaper, new Consumer() { // from class: com.android.server.wallpaper.MultiWallpaperController$$ExternalSyntheticLambda50
                    @Override // com.android.server.wallpaper.MultiWallpaperController.Consumer
                    public final void accept(Object obj, Object obj2) {
                        this.f$0.lambda$setMultiWallpaperFromW01_W02W11W12$10(name, reply, (MultiWallpaperController.MultiWallpaperData) obj, (Bundle) obj2);
                    }
                });
                newWallpaper.mShowFlags = 1;
                newWallpaper.mWhich = 1073741825;
                success = this.mService.bindWallpaperComponentLocked(name, true, false, newWallpaper, callback6);
                break;
            case 1073741826:
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01_W02W11W12:5 start");
                final WallpaperData originalLockWallpaperData2 = new WallpaperData(this.mCurrentMultiWallpaper.getLockWallpaperDataOrCreate(true));
                newWallpaper = this.mCurrentMultiWallpaper.getLockWallpaperDataOrCreate(true);
                IRemoteCallback.Stub callback7 = updateMultiWallpaperData(this.mCurrentMultiWallpaper, new Consumer() { // from class: com.android.server.wallpaper.MultiWallpaperController$$ExternalSyntheticLambda51
                    @Override // com.android.server.wallpaper.MultiWallpaperController.Consumer
                    public final void accept(Object obj, Object obj2) {
                        this.f$0.lambda$setMultiWallpaperFromW01_W02W11W12$11(originalLockWallpaperData2, name, reply, (MultiWallpaperController.MultiWallpaperData) obj, (Bundle) obj2);
                    }
                });
                newWallpaper.mShowFlags = 2;
                newWallpaper.mWhich = 1073741826;
                success = this.mService.bindWallpaperComponentLocked(name, true, false, newWallpaper, callback7);
                break;
            case 1073741827:
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01_W02W11W12:6 start");
                final WallpaperData originalLockWallpaperData3 = new WallpaperData(this.mCurrentMultiWallpaper.getLockWallpaperDataOrCreate(true));
                newWallpaper = this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true);
                IRemoteCallback.Stub callback8 = updateMultiWallpaperData(this.mCurrentMultiWallpaper, new Consumer() { // from class: com.android.server.wallpaper.MultiWallpaperController$$ExternalSyntheticLambda52
                    @Override // com.android.server.wallpaper.MultiWallpaperController.Consumer
                    public final void accept(Object obj, Object obj2) {
                        this.f$0.lambda$setMultiWallpaperFromW01_W02W11W12$12(originalLockWallpaperData3, name, reply, (MultiWallpaperController.MultiWallpaperData) obj, (Bundle) obj2);
                    }
                });
                newWallpaper.mShowFlags = 3;
                newWallpaper.mWhich = 1073741827;
                success = this.mService.bindWallpaperComponentLocked(name, true, false, newWallpaper, callback8);
                break;
            default:
                newWallpaper = this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true);
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W11W12_W02 error.");
                break;
        }
        if (success && !fromImageWallpaper) {
            finishBindWallpaperComponent(newWallpaper, name);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setMultiWallpaperFromW01_W02W11W12$8(ComponentName name, IRemoteCallback reply, MultiWallpaperData wallpaper, Bundle data) {
        WallpaperData lockWallpaperData = this.mCurrentMultiWallpaper.getLockWallpaperDataOrCreate(true);
        if (data != null && data.getBoolean("isUpdatingState", false)) {
            lockWallpaperData.mShowFlags = 1073741834;
            lockWallpaperData.mWhich = 10;
            updateCurrentWallpapers(lockWallpaperData);
            this.mCurrentMultiWallpaper.removeWallpaperData(-2147483647);
            this.mCurrentMultiWallpaper.removeWallpaperData(-2147483646);
            this.mCurrentMultiWallpaper.mWallpaperName = name;
            this.mCurrentMultiWallpaper.mSecondWallpaperName = name;
            this.mCurrentState = 9;
            updateHostWallpaperInfo();
            VSlog.d("MultiWallpaperController", "setMultiWallpaper W01_W02W11W12:1 end mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
            return;
        }
        if (data != null && data.getBoolean("isUpdatingFlags", false)) {
            updateEngineForMultiWallpaper(lockWallpaperData);
            return;
        }
        if (reply != null) {
            try {
                reply.sendResult((Bundle) null);
            } catch (RemoteException e) {
                Slog.w("MultiWallpaperController", "Error sending reply to wallpaper before disconnect", e);
            }
        }
        VSlog.d("MultiWallpaperController", "setMultiWallpaper W01_W02W11W12:1 end engine show mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setMultiWallpaperFromW01_W02W11W12$9(WallpaperData originalLockWallpaperData, ComponentName name, IRemoteCallback reply, MultiWallpaperData wallpaper, Bundle data) {
        WallpaperData secondWallpaperData = this.mCurrentMultiWallpaper.getSecondWallpaperDataOrCreate(true);
        if (data != null && data.getBoolean("isUpdatingState", false)) {
            secondWallpaperData.mShowFlags = 4;
            secondWallpaperData.mWhich = -2147483647;
            secondWallpaperData.wallpaperComponent = originalLockWallpaperData.wallpaperComponent;
            secondWallpaperData.connection = originalLockWallpaperData.connection;
            secondWallpaperData.connection.mWallpaper = secondWallpaperData;
            updateCurrentWallpapers(secondWallpaperData);
            this.mCurrentMultiWallpaper.mLockWallpaperName = name;
            this.mCurrentMultiWallpaper.mSecondLockWallpaperName = name;
            this.mCurrentState = 11;
            updateHostWallpaperInfo();
            VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W11W12_W02:2 end mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
            return;
        }
        if (data != null && data.getBoolean("isUpdatingFlags", false)) {
            updateEngineForMultiWallpaper(secondWallpaperData);
            return;
        }
        if (reply != null) {
            try {
                reply.sendResult((Bundle) null);
            } catch (RemoteException e) {
                Slog.w("MultiWallpaperController", "Error sending reply to wallpaper before disconnect", e);
            }
        }
        VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W11W12_W02:2 end engine show mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setMultiWallpaperFromW01_W02W11W12$10(ComponentName name, IRemoteCallback reply, MultiWallpaperData wallpaper, Bundle data) {
        if (data != null && data.getBoolean("isUpdatingState", false)) {
            this.mCurrentMultiWallpaper.mWallpaperName = name;
            this.mCurrentState = 2;
            updateHostWallpaperInfo();
            VSlog.d("MultiWallpaperController", "setMultiWallpaper W01_W02W11W12:4 end mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
            return;
        }
        if ((data == null || !data.getBoolean("isUpdatingFlags", false)) && reply != null) {
            try {
                reply.sendResult((Bundle) null);
            } catch (RemoteException e) {
                Slog.w("MultiWallpaperController", "Error sending reply to wallpaper before disconnect", e);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setMultiWallpaperFromW01_W02W11W12$11(WallpaperData originalLockWallpaperData, ComponentName name, IRemoteCallback reply, MultiWallpaperData wallpaper, Bundle data) {
        WallpaperData secondWallpaperData = this.mCurrentMultiWallpaper.getSecondWallpaperDataOrCreate(true);
        if (data != null && data.getBoolean("isUpdatingState", false)) {
            secondWallpaperData.mShowFlags = 12;
            secondWallpaperData.mWhich = -2147483633;
            secondWallpaperData.wallpaperComponent = originalLockWallpaperData.wallpaperComponent;
            secondWallpaperData.connection = originalLockWallpaperData.connection;
            secondWallpaperData.connection.mWallpaper = secondWallpaperData;
            updateCurrentWallpapers(secondWallpaperData);
            this.mCurrentMultiWallpaper.mLockWallpaperName = name;
            this.mCurrentState = 3;
            updateHostWallpaperInfo();
            VSlog.d("MultiWallpaperController", "setMultiWallpaper W01_W02W11W12:5 end mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
            return;
        }
        if (data != null && data.getBoolean("isUpdatingFlags", false)) {
            updateEngineForMultiWallpaper(secondWallpaperData);
            return;
        }
        if (reply != null) {
            try {
                reply.sendResult((Bundle) null);
            } catch (RemoteException e) {
                Slog.w("MultiWallpaperController", "Error sending reply to wallpaper before disconnect", e);
            }
        }
        VSlog.d("MultiWallpaperController", "setMultiWallpaper W01_W02W11W12:5 end engine show mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setMultiWallpaperFromW01_W02W11W12$12(WallpaperData originalLockWallpaperData, ComponentName name, IRemoteCallback reply, MultiWallpaperData wallpaper, Bundle data) {
        WallpaperData secondWallpaperData = this.mCurrentMultiWallpaper.getSecondWallpaperDataOrCreate(true);
        if (data != null && data.getBoolean("isUpdatingState", false)) {
            secondWallpaperData.mShowFlags = 12;
            secondWallpaperData.mWhich = -2147483633;
            secondWallpaperData.wallpaperComponent = originalLockWallpaperData.wallpaperComponent;
            secondWallpaperData.connection = originalLockWallpaperData.connection;
            secondWallpaperData.connection.mWallpaper = secondWallpaperData;
            updateCurrentWallpapers(secondWallpaperData);
            this.mCurrentMultiWallpaper.mWallpaperName = name;
            this.mCurrentMultiWallpaper.mLockWallpaperName = name;
            this.mCurrentMultiWallpaper.removeWallpaperData(1073741826);
            this.mCurrentMultiWallpaper.removeWallpaperData(-2147483646);
            this.mCurrentState = 5;
            updateHostWallpaperInfo();
            VSlog.d("MultiWallpaperController", "setMultiWallpaper W01_W02W11W12:6 end mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
            return;
        }
        if (data != null && data.getBoolean("isUpdatingFlags", false)) {
            updateEngineForMultiWallpaper(secondWallpaperData);
            return;
        }
        if (reply != null) {
            try {
                reply.sendResult((Bundle) null);
            } catch (RemoteException e) {
                Slog.w("MultiWallpaperController", "Error sending reply to wallpaper before disconnect", e);
            }
        }
        VSlog.d("MultiWallpaperController", "setMultiWallpaper W01_W02W11W12:6 end engine show mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setMultiWallpaperFromW01_W02W11W12$13(ComponentName name, IRemoteCallback reply, MultiWallpaperData wallpaper, Bundle data) {
        WallpaperData lockWallpaperData = this.mCurrentMultiWallpaper.getLockWallpaperDataOrCreate(true);
        if (data != null && data.getBoolean("isUpdatingState", false)) {
            lockWallpaperData.mShowFlags = 10;
            lockWallpaperData.mWhich = 2;
            updateCurrentWallpapers(lockWallpaperData);
            this.mCurrentMultiWallpaper.mSecondWallpaperName = name;
            this.mCurrentMultiWallpaper.removeWallpaperData(-2147483646);
            this.mCurrentState = 11;
            updateHostWallpaperInfo();
            VSlog.d("MultiWallpaperController", "setMultiWallpaper W01_W02W11W12:7 end mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
            return;
        }
        if (data != null && data.getBoolean("isUpdatingFlags", false)) {
            updateEngineForMultiWallpaper(lockWallpaperData);
            return;
        }
        if (reply != null) {
            try {
                reply.sendResult((Bundle) null);
            } catch (RemoteException e) {
                Slog.w("MultiWallpaperController", "Error sending reply to wallpaper before disconnect", e);
            }
        }
        VSlog.d("MultiWallpaperController", "setMultiWallpaper W01_W02W11W12:7 end engine show mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setMultiWallpaperFromW01_W02W11W12$14(ComponentName name, IRemoteCallback reply, MultiWallpaperData wallpaper, Bundle data) {
        WallpaperData lockWallpaperData = this.mCurrentMultiWallpaper.getLockWallpaperDataOrCreate(true);
        if (data != null && data.getBoolean("isUpdatingState", false)) {
            lockWallpaperData.mShowFlags = 6;
            lockWallpaperData.mWhich = 1073741830;
            updateCurrentWallpapers(lockWallpaperData);
            this.mCurrentMultiWallpaper.mSecondLockWallpaperName = name;
            this.mCurrentMultiWallpaper.removeWallpaperData(-2147483647);
            this.mCurrentState = 12;
            updateHostWallpaperInfo();
            VSlog.d("MultiWallpaperController", "setMultiWallpaper W01_W02W11W12:8 end mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
            return;
        }
        if (data != null && data.getBoolean("isUpdatingFlags", false)) {
            updateEngineForMultiWallpaper(lockWallpaperData);
            return;
        }
        if (reply != null) {
            try {
                reply.sendResult((Bundle) null);
            } catch (RemoteException e) {
                Slog.w("MultiWallpaperController", "Error sending reply to wallpaper before disconnect", e);
            }
        }
        VSlog.d("MultiWallpaperController", "setMultiWallpaper W01_W02W11W12:8 end engine show mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setMultiWallpaperFromW01_W02W11W12$15(ComponentName name, IRemoteCallback reply, MultiWallpaperData wallpaper, Bundle data) {
        WallpaperData lockWallpaperData = this.mCurrentMultiWallpaper.getLockWallpaperDataOrCreate(true);
        if (data != null && data.getBoolean("isUpdatingState", false)) {
            lockWallpaperData.mShowFlags = 2;
            lockWallpaperData.mWhich = 1073741826;
            updateCurrentWallpapers(lockWallpaperData);
            this.mCurrentMultiWallpaper.mSecondWallpaperName = name;
            this.mCurrentMultiWallpaper.mSecondLockWallpaperName = name;
            this.mCurrentState = 3;
            updateHostWallpaperInfo();
            VSlog.d("MultiWallpaperController", "setMultiWallpaper W01_W02W11W12:9 end mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
            return;
        }
        if (data != null && data.getBoolean("isUpdatingFlags", false)) {
            updateEngineForMultiWallpaper(lockWallpaperData);
            return;
        }
        if (reply != null) {
            try {
                reply.sendResult((Bundle) null);
            } catch (RemoteException e) {
                Slog.w("MultiWallpaperController", "Error sending reply to wallpaper before disconnect", e);
            }
        }
        VSlog.d("MultiWallpaperController", "setMultiWallpaper W01_W02W11W12:9 end engine show mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
    }

    public void setMultiWallpaperFromW01_W02_W11W12(final ComponentName name, int which, boolean fromImageWallpaper, final IRemoteCallback reply) {
        WallpaperData originalSecondWallpaperData;
        boolean success = false;
        switch (which) {
            case -2147483647:
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01_W02_W11W12:7 start");
                final WallpaperData originalSecondWallpaperData2 = new WallpaperData(this.mCurrentMultiWallpaper.getSecondWallpaperDataOrCreate(true));
                WallpaperData newWallpaper = this.mCurrentMultiWallpaper.getSecondWallpaperDataOrCreate(true);
                IRemoteCallback.Stub callback = updateMultiWallpaperData(this.mCurrentMultiWallpaper, new Consumer() { // from class: com.android.server.wallpaper.MultiWallpaperController$$ExternalSyntheticLambda45
                    @Override // com.android.server.wallpaper.MultiWallpaperController.Consumer
                    public final void accept(Object obj, Object obj2) {
                        this.f$0.lambda$setMultiWallpaperFromW01_W02_W11W12$21(originalSecondWallpaperData2, name, reply, (MultiWallpaperController.MultiWallpaperData) obj, (Bundle) obj2);
                    }
                });
                newWallpaper.mShowFlags = 4;
                newWallpaper.mWhich = -2147483647;
                success = this.mService.bindWallpaperComponentLocked(name, true, false, newWallpaper, callback);
                originalSecondWallpaperData = newWallpaper;
                break;
            case -2147483646:
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01_W02_W11W12:8 start");
                originalSecondWallpaperData = this.mCurrentMultiWallpaper.getSecondLockWallpaperDataOrCreate(true);
                IRemoteCallback.Stub callback2 = updateMultiWallpaperData(this.mCurrentMultiWallpaper, new Consumer() { // from class: com.android.server.wallpaper.MultiWallpaperController$$ExternalSyntheticLambda46
                    @Override // com.android.server.wallpaper.MultiWallpaperController.Consumer
                    public final void accept(Object obj, Object obj2) {
                        this.f$0.lambda$setMultiWallpaperFromW01_W02_W11W12$22(name, reply, (MultiWallpaperController.MultiWallpaperData) obj, (Bundle) obj2);
                    }
                });
                originalSecondWallpaperData.mShowFlags = 8;
                originalSecondWallpaperData.mWhich = -2147483646;
                success = this.mService.bindWallpaperComponentLocked(name, true, false, originalSecondWallpaperData, callback2);
                break;
            case -2147483645:
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01_W02_W11W12:9 start");
                originalSecondWallpaperData = this.mCurrentMultiWallpaper.getSecondWallpaperDataOrCreate(true);
                IRemoteCallback.Stub callback3 = updateMultiWallpaperData(this.mCurrentMultiWallpaper, new Consumer() { // from class: com.android.server.wallpaper.MultiWallpaperController$$ExternalSyntheticLambda47
                    @Override // com.android.server.wallpaper.MultiWallpaperController.Consumer
                    public final void accept(Object obj, Object obj2) {
                        this.f$0.lambda$setMultiWallpaperFromW01_W02_W11W12$23(name, reply, (MultiWallpaperController.MultiWallpaperData) obj, (Bundle) obj2);
                    }
                });
                originalSecondWallpaperData.mShowFlags = 12;
                originalSecondWallpaperData.mWhich = -2147483633;
                success = this.mService.bindWallpaperComponentLocked(name, true, false, originalSecondWallpaperData, callback3);
                break;
            case 1:
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01_W02_W11W12:1 start");
                final WallpaperData originalSecondWallpaperData3 = new WallpaperData(this.mCurrentMultiWallpaper.getSecondWallpaperDataOrCreate(true));
                WallpaperData newWallpaper2 = this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true);
                IRemoteCallback.Stub callback4 = updateMultiWallpaperData(this.mCurrentMultiWallpaper, new Consumer() { // from class: com.android.server.wallpaper.MultiWallpaperController$$ExternalSyntheticLambda40
                    @Override // com.android.server.wallpaper.MultiWallpaperController.Consumer
                    public final void accept(Object obj, Object obj2) {
                        this.f$0.lambda$setMultiWallpaperFromW01_W02_W11W12$16(originalSecondWallpaperData3, name, reply, (MultiWallpaperController.MultiWallpaperData) obj, (Bundle) obj2);
                    }
                });
                newWallpaper2.mShowFlags = 5;
                newWallpaper2.mWhich = 1;
                success = this.mService.bindWallpaperComponentLocked(name, true, false, newWallpaper2, callback4);
                originalSecondWallpaperData = newWallpaper2;
                break;
            case 2:
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01_W02_W11W12:2 start");
                WallpaperData newWallpaper3 = this.mCurrentMultiWallpaper.getLockWallpaperDataOrCreate(true);
                IRemoteCallback.Stub callback5 = updateMultiWallpaperData(this.mCurrentMultiWallpaper, new Consumer() { // from class: com.android.server.wallpaper.MultiWallpaperController$$ExternalSyntheticLambda41
                    @Override // com.android.server.wallpaper.MultiWallpaperController.Consumer
                    public final void accept(Object obj, Object obj2) {
                        this.f$0.lambda$setMultiWallpaperFromW01_W02_W11W12$17(name, reply, (MultiWallpaperController.MultiWallpaperData) obj, (Bundle) obj2);
                    }
                });
                newWallpaper3.mShowFlags = 10;
                newWallpaper3.mWhich = 2;
                success = this.mService.bindWallpaperComponentLocked(name, true, false, newWallpaper3, callback5);
                originalSecondWallpaperData = newWallpaper3;
                break;
            case 3:
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01_W02_W11W12:3 start");
                originalSecondWallpaperData = this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true);
                success = bindWallpaperComponentForAllScreen(name, reply);
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01_W02_W11W12:3 end");
                break;
            case 1073741825:
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01_W02_W11W12:4 start");
                originalSecondWallpaperData = this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true);
                IRemoteCallback.Stub callback6 = updateMultiWallpaperData(this.mCurrentMultiWallpaper, new Consumer() { // from class: com.android.server.wallpaper.MultiWallpaperController$$ExternalSyntheticLambda42
                    @Override // com.android.server.wallpaper.MultiWallpaperController.Consumer
                    public final void accept(Object obj, Object obj2) {
                        this.f$0.lambda$setMultiWallpaperFromW01_W02_W11W12$18(name, reply, (MultiWallpaperController.MultiWallpaperData) obj, (Bundle) obj2);
                    }
                });
                originalSecondWallpaperData.mShowFlags = 1;
                originalSecondWallpaperData.mWhich = 1073741825;
                success = this.mService.bindWallpaperComponentLocked(name, true, false, originalSecondWallpaperData, callback6);
                break;
            case 1073741826:
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01_W02_W11W12:5 start");
                WallpaperData newWallpaper4 = this.mCurrentMultiWallpaper.getLockWallpaperDataOrCreate(true);
                IRemoteCallback.Stub callback7 = updateMultiWallpaperData(this.mCurrentMultiWallpaper, new Consumer() { // from class: com.android.server.wallpaper.MultiWallpaperController$$ExternalSyntheticLambda43
                    @Override // com.android.server.wallpaper.MultiWallpaperController.Consumer
                    public final void accept(Object obj, Object obj2) {
                        this.f$0.lambda$setMultiWallpaperFromW01_W02_W11W12$19(name, reply, (MultiWallpaperController.MultiWallpaperData) obj, (Bundle) obj2);
                    }
                });
                newWallpaper4.mShowFlags = 2;
                newWallpaper4.mWhich = 1073741826;
                success = this.mService.bindWallpaperComponentLocked(name, true, false, newWallpaper4, callback7);
                originalSecondWallpaperData = newWallpaper4;
                break;
            case 1073741827:
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01_W02_W11W12:6 start");
                originalSecondWallpaperData = this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true);
                IRemoteCallback.Stub callback8 = updateMultiWallpaperData(this.mCurrentMultiWallpaper, new Consumer() { // from class: com.android.server.wallpaper.MultiWallpaperController$$ExternalSyntheticLambda44
                    @Override // com.android.server.wallpaper.MultiWallpaperController.Consumer
                    public final void accept(Object obj, Object obj2) {
                        this.f$0.lambda$setMultiWallpaperFromW01_W02_W11W12$20(name, reply, (MultiWallpaperController.MultiWallpaperData) obj, (Bundle) obj2);
                    }
                });
                originalSecondWallpaperData.mShowFlags = 3;
                originalSecondWallpaperData.mWhich = 1073741827;
                success = this.mService.bindWallpaperComponentLocked(name, true, false, originalSecondWallpaperData, callback8);
                break;
            default:
                originalSecondWallpaperData = this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true);
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W11W12_W02 error.");
                break;
        }
        if (success && !fromImageWallpaper) {
            finishBindWallpaperComponent(originalSecondWallpaperData, name);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setMultiWallpaperFromW01_W02_W11W12$16(WallpaperData originalSecondWallpaperData, ComponentName name, IRemoteCallback reply, MultiWallpaperData wallpaper, Bundle data) {
        WallpaperData secondLockWallpaperData = this.mCurrentMultiWallpaper.getSecondLockWallpaperDataOrCreate(true);
        if (data != null && data.getBoolean("isUpdatingState", false)) {
            secondLockWallpaperData.mShowFlags = 8;
            secondLockWallpaperData.mWhich = -2147483646;
            secondLockWallpaperData.wallpaperComponent = originalSecondWallpaperData.wallpaperComponent;
            secondLockWallpaperData.connection = originalSecondWallpaperData.connection;
            secondLockWallpaperData.connection.mWallpaper = secondLockWallpaperData;
            updateCurrentWallpapers(secondLockWallpaperData);
            this.mCurrentMultiWallpaper.mSecondLockWallpaperName = this.mCurrentMultiWallpaper.mSecondWallpaperName;
            this.mCurrentMultiWallpaper.mWallpaperName = name;
            this.mCurrentMultiWallpaper.mSecondWallpaperName = name;
            this.mCurrentMultiWallpaper.removeWallpaperData(-2147483647);
            this.mCurrentState = 10;
            updateHostWallpaperInfo();
            VSlog.d("MultiWallpaperController", "setMultiWallpaper W01_W02_W11W12:1 end mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
            return;
        }
        if (data != null && data.getBoolean("isUpdatingFlags", false)) {
            updateEngineForMultiWallpaper(secondLockWallpaperData);
            return;
        }
        if (reply != null) {
            try {
                reply.sendResult((Bundle) null);
            } catch (RemoteException e) {
                Slog.w("MultiWallpaperController", "Error sending reply to wallpaper before disconnect", e);
            }
        }
        VSlog.d("MultiWallpaperController", "setMultiWallpaper W01_W02_W11W12:1 end engine show mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setMultiWallpaperFromW01_W02_W11W12$17(ComponentName name, IRemoteCallback reply, MultiWallpaperData wallpaper, Bundle data) {
        WallpaperData secondWallpaperData = this.mCurrentMultiWallpaper.getSecondWallpaperDataOrCreate(true);
        if (data != null && data.getBoolean("isUpdatingState", false)) {
            secondWallpaperData.mShowFlags = 4;
            secondWallpaperData.mWhich = -2147483647;
            updateCurrentWallpapers(secondWallpaperData);
            this.mCurrentMultiWallpaper.mLockWallpaperName = name;
            this.mCurrentMultiWallpaper.mSecondLockWallpaperName = name;
            this.mCurrentMultiWallpaper.removeWallpaperData(-2147483646);
            this.mCurrentState = 11;
            updateHostWallpaperInfo();
            VSlog.d("MultiWallpaperController", "setMultiWallpaper W01_W02_W11W12:2 end mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
            return;
        }
        if (data != null && data.getBoolean("isUpdatingFlags", false)) {
            updateEngineForMultiWallpaper(secondWallpaperData);
            return;
        }
        if (reply != null) {
            try {
                reply.sendResult((Bundle) null);
            } catch (RemoteException e) {
                Slog.w("MultiWallpaperController", "Error sending reply to wallpaper before disconnect", e);
            }
        }
        VSlog.d("MultiWallpaperController", "setMultiWallpaper W01_W02_W11W12:2 end engine show mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setMultiWallpaperFromW01_W02_W11W12$18(ComponentName name, IRemoteCallback reply, MultiWallpaperData wallpaper, Bundle data) {
        if (data != null && data.getBoolean("isUpdatingState", false)) {
            this.mCurrentMultiWallpaper.mWallpaperName = name;
            this.mCurrentState = 3;
            updateHostWallpaperInfo();
            VSlog.d("MultiWallpaperController", "setMultiWallpaper W01_W02_W11W12:4 end mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
            return;
        }
        if ((data == null || !data.getBoolean("isUpdatingFlags", false)) && reply != null) {
            try {
                reply.sendResult((Bundle) null);
            } catch (RemoteException e) {
                Slog.w("MultiWallpaperController", "Error sending reply to wallpaper before disconnect", e);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setMultiWallpaperFromW01_W02_W11W12$19(ComponentName name, IRemoteCallback reply, MultiWallpaperData wallpaper, Bundle data) {
        if (data != null && data.getBoolean("isUpdatingState", false)) {
            this.mCurrentMultiWallpaper.mLockWallpaperName = name;
            this.mCurrentState = 3;
            updateHostWallpaperInfo();
            VSlog.d("MultiWallpaperController", "setMultiWallpaper W01_W02_W11W12:5 end mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
            return;
        }
        if ((data == null || !data.getBoolean("isUpdatingFlags", false)) && reply != null) {
            try {
                reply.sendResult((Bundle) null);
            } catch (RemoteException e) {
                Slog.w("MultiWallpaperController", "Error sending reply to wallpaper before disconnect", e);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setMultiWallpaperFromW01_W02_W11W12$20(ComponentName name, IRemoteCallback reply, MultiWallpaperData wallpaper, Bundle data) {
        if (data != null && data.getBoolean("isUpdatingState", false)) {
            this.mCurrentMultiWallpaper.removeWallpaperData(1073741826);
            this.mCurrentMultiWallpaper.mWallpaperName = name;
            this.mCurrentMultiWallpaper.mLockWallpaperName = name;
            this.mCurrentState = 5;
            updateHostWallpaperInfo();
            VSlog.d("MultiWallpaperController", "setMultiWallpaper W01_W02_W11W12:6 end mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
            return;
        }
        if ((data == null || !data.getBoolean("isUpdatingFlags", false)) && reply != null) {
            try {
                reply.sendResult((Bundle) null);
            } catch (RemoteException e) {
                Slog.w("MultiWallpaperController", "Error sending reply to wallpaper before disconnect", e);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setMultiWallpaperFromW01_W02_W11W12$21(WallpaperData originalSecondWallpaperData, ComponentName name, IRemoteCallback reply, MultiWallpaperData wallpaper, Bundle data) {
        WallpaperData secondLockWallpaperData = this.mCurrentMultiWallpaper.getSecondLockWallpaperDataOrCreate(true);
        if (data != null && data.getBoolean("isUpdatingState", false)) {
            secondLockWallpaperData.mShowFlags = 8;
            secondLockWallpaperData.mWhich = -2147483646;
            secondLockWallpaperData.wallpaperComponent = originalSecondWallpaperData.wallpaperComponent;
            secondLockWallpaperData.connection = originalSecondWallpaperData.connection;
            secondLockWallpaperData.connection.mWallpaper = secondLockWallpaperData;
            updateCurrentWallpapers(secondLockWallpaperData);
            this.mCurrentMultiWallpaper.mSecondLockWallpaperName = this.mCurrentMultiWallpaper.mSecondWallpaperName;
            this.mCurrentMultiWallpaper.mSecondWallpaperName = name;
            this.mCurrentState = 15;
            updateHostWallpaperInfo();
            VSlog.d("MultiWallpaperController", "setMultiWallpaper W01_W02_W11W12:7 end mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
            return;
        }
        if (data != null && data.getBoolean("isUpdatingFlags", false)) {
            updateEngineForMultiWallpaper(secondLockWallpaperData);
            return;
        }
        if (reply != null) {
            try {
                reply.sendResult((Bundle) null);
            } catch (RemoteException e) {
                Slog.w("MultiWallpaperController", "Error sending reply to wallpaper before disconnect", e);
            }
        }
        VSlog.d("MultiWallpaperController", "setMultiWallpaper W01_W02_W11W12:7 end engine show mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setMultiWallpaperFromW01_W02_W11W12$22(ComponentName name, IRemoteCallback reply, MultiWallpaperData wallpaper, Bundle data) {
        WallpaperData secondWallpaperData = this.mCurrentMultiWallpaper.getSecondWallpaperDataOrCreate(true);
        if (data != null && data.getBoolean("isUpdatingState", false)) {
            secondWallpaperData.mShowFlags = 4;
            secondWallpaperData.mWhich = -2147483647;
            updateCurrentWallpapers(secondWallpaperData);
            this.mCurrentMultiWallpaper.mSecondLockWallpaperName = name;
            this.mCurrentState = 15;
            updateHostWallpaperInfo();
            VSlog.d("MultiWallpaperController", "setMultiWallpaper W01_W02_W11W12:8 end mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
            return;
        }
        if (data != null && data.getBoolean("isUpdatingFlags", false)) {
            updateEngineForMultiWallpaper(secondWallpaperData);
            return;
        }
        if (reply != null) {
            try {
                reply.sendResult((Bundle) null);
            } catch (RemoteException e) {
                Slog.w("MultiWallpaperController", "Error sending reply to wallpaper before disconnect", e);
            }
        }
        VSlog.d("MultiWallpaperController", "setMultiWallpaper W01_W02_W11W12:8 end engine show mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setMultiWallpaperFromW01_W02_W11W12$23(ComponentName name, IRemoteCallback reply, MultiWallpaperData wallpaper, Bundle data) {
        if (data != null && data.getBoolean("isUpdatingState", false)) {
            this.mCurrentMultiWallpaper.mSecondWallpaperName = name;
            this.mCurrentMultiWallpaper.mSecondLockWallpaperName = name;
            this.mCurrentMultiWallpaper.removeWallpaperData(-2147483646);
            this.mCurrentState = 3;
            updateHostWallpaperInfo();
            VSlog.d("MultiWallpaperController", "setMultiWallpaper W01_W02_W11W12:9 end mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
            return;
        }
        if ((data == null || !data.getBoolean("isUpdatingFlags", false)) && reply != null) {
            try {
                reply.sendResult((Bundle) null);
            } catch (RemoteException e) {
                Slog.w("MultiWallpaperController", "Error sending reply to wallpaper before disconnect", e);
            }
        }
    }

    public void setMultiWallpaperFromW01W02W11W12(final ComponentName name, int which, boolean fromImageWallpaper, final IRemoteCallback reply) {
        WallpaperData newWallpaper;
        boolean success = false;
        switch (which) {
            case -2147483647:
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W02W11W12:7 start");
                newWallpaper = this.mCurrentMultiWallpaper.getSecondWallpaperDataOrCreate(true);
                IRemoteCallback.Stub callback = updateMultiWallpaperData(this.mCurrentMultiWallpaper, new Consumer() { // from class: com.android.server.wallpaper.MultiWallpaperController$$ExternalSyntheticLambda108
                    @Override // com.android.server.wallpaper.MultiWallpaperController.Consumer
                    public final void accept(Object obj, Object obj2) {
                        this.f$0.lambda$setMultiWallpaperFromW01W02W11W12$29(name, reply, (MultiWallpaperController.MultiWallpaperData) obj, (Bundle) obj2);
                    }
                });
                newWallpaper.mShowFlags = 4;
                newWallpaper.mWhich = -2147483647;
                success = this.mService.bindWallpaperComponentLocked(name, true, false, newWallpaper, callback);
                break;
            case -2147483646:
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W02W11W12:8 start");
                newWallpaper = this.mCurrentMultiWallpaper.getSecondLockWallpaperDataOrCreate(true);
                IRemoteCallback.Stub callback2 = updateMultiWallpaperData(this.mCurrentMultiWallpaper, new Consumer() { // from class: com.android.server.wallpaper.MultiWallpaperController$$ExternalSyntheticLambda109
                    @Override // com.android.server.wallpaper.MultiWallpaperController.Consumer
                    public final void accept(Object obj, Object obj2) {
                        this.f$0.lambda$setMultiWallpaperFromW01W02W11W12$30(name, reply, (MultiWallpaperController.MultiWallpaperData) obj, (Bundle) obj2);
                    }
                });
                newWallpaper.mShowFlags = 8;
                newWallpaper.mWhich = -2147483646;
                success = this.mService.bindWallpaperComponentLocked(name, true, false, newWallpaper, callback2);
                break;
            case -2147483645:
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W02W11W12:9 start");
                newWallpaper = this.mCurrentMultiWallpaper.getSecondWallpaperDataOrCreate(true);
                IRemoteCallback.Stub callback3 = updateMultiWallpaperData(this.mCurrentMultiWallpaper, new Consumer() { // from class: com.android.server.wallpaper.MultiWallpaperController$$ExternalSyntheticLambda110
                    @Override // com.android.server.wallpaper.MultiWallpaperController.Consumer
                    public final void accept(Object obj, Object obj2) {
                        this.f$0.lambda$setMultiWallpaperFromW01W02W11W12$31(name, reply, (MultiWallpaperController.MultiWallpaperData) obj, (Bundle) obj2);
                    }
                });
                newWallpaper.mShowFlags = 12;
                newWallpaper.mWhich = -2147483633;
                success = this.mService.bindWallpaperComponentLocked(name, true, false, newWallpaper, callback3);
                break;
            case 1:
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W02W11W12:1 start");
                final WallpaperData originalWallpaperData = new WallpaperData(this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true));
                newWallpaper = this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true);
                IRemoteCallback.Stub callback4 = updateMultiWallpaperData(this.mCurrentMultiWallpaper, new Consumer() { // from class: com.android.server.wallpaper.MultiWallpaperController$$ExternalSyntheticLambda103
                    @Override // com.android.server.wallpaper.MultiWallpaperController.Consumer
                    public final void accept(Object obj, Object obj2) {
                        this.f$0.lambda$setMultiWallpaperFromW01W02W11W12$24(name, originalWallpaperData, reply, (MultiWallpaperController.MultiWallpaperData) obj, (Bundle) obj2);
                    }
                });
                newWallpaper.mShowFlags = 5;
                newWallpaper.mWhich = 1;
                success = this.mService.bindWallpaperComponentLocked(name, true, false, newWallpaper, callback4);
                break;
            case 2:
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W02W11W12:2 start");
                newWallpaper = this.mCurrentMultiWallpaper.getLockWallpaperDataOrCreate(true);
                IRemoteCallback.Stub callback5 = updateMultiWallpaperData(this.mCurrentMultiWallpaper, new Consumer() { // from class: com.android.server.wallpaper.MultiWallpaperController$$ExternalSyntheticLambda104
                    @Override // com.android.server.wallpaper.MultiWallpaperController.Consumer
                    public final void accept(Object obj, Object obj2) {
                        this.f$0.lambda$setMultiWallpaperFromW01W02W11W12$25(name, reply, (MultiWallpaperController.MultiWallpaperData) obj, (Bundle) obj2);
                    }
                });
                newWallpaper.mShowFlags = 10;
                newWallpaper.mWhich = 2;
                success = this.mService.bindWallpaperComponentLocked(name, true, false, newWallpaper, callback5);
                break;
            case 3:
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W02W11W12:3 start");
                WallpaperData newWallpaper2 = this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true);
                success = bindWallpaperComponentForAllScreen(name, reply);
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W02W11W12:3 end mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
                newWallpaper = newWallpaper2;
                break;
            case 1073741825:
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W02W11W12:4 start");
                final WallpaperData originalWallpaperData2 = new WallpaperData(this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true));
                newWallpaper = this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true);
                IRemoteCallback.Stub callback6 = updateMultiWallpaperData(this.mCurrentMultiWallpaper, new Consumer() { // from class: com.android.server.wallpaper.MultiWallpaperController$$ExternalSyntheticLambda105
                    @Override // com.android.server.wallpaper.MultiWallpaperController.Consumer
                    public final void accept(Object obj, Object obj2) {
                        this.f$0.lambda$setMultiWallpaperFromW01W02W11W12$26(name, originalWallpaperData2, reply, (MultiWallpaperController.MultiWallpaperData) obj, (Bundle) obj2);
                    }
                });
                newWallpaper.mShowFlags = 1;
                newWallpaper.mWhich = 1073741825;
                success = this.mService.bindWallpaperComponentLocked(name, true, false, newWallpaper, callback6);
                break;
            case 1073741826:
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W02W11W12:5 start");
                newWallpaper = this.mCurrentMultiWallpaper.getLockWallpaperDataOrCreate(true);
                IRemoteCallback.Stub callback7 = updateMultiWallpaperData(this.mCurrentMultiWallpaper, new Consumer() { // from class: com.android.server.wallpaper.MultiWallpaperController$$ExternalSyntheticLambda106
                    @Override // com.android.server.wallpaper.MultiWallpaperController.Consumer
                    public final void accept(Object obj, Object obj2) {
                        this.f$0.lambda$setMultiWallpaperFromW01W02W11W12$27(name, reply, (MultiWallpaperController.MultiWallpaperData) obj, (Bundle) obj2);
                    }
                });
                newWallpaper.mShowFlags = 2;
                newWallpaper.mWhich = 1073741826;
                success = this.mService.bindWallpaperComponentLocked(name, true, false, newWallpaper, callback7);
                break;
            case 1073741827:
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W02W11W12:6 start");
                final WallpaperData originalWallpaperData3 = new WallpaperData(this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true));
                newWallpaper = this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true);
                IRemoteCallback.Stub callback8 = updateMultiWallpaperData(this.mCurrentMultiWallpaper, new Consumer() { // from class: com.android.server.wallpaper.MultiWallpaperController$$ExternalSyntheticLambda107
                    @Override // com.android.server.wallpaper.MultiWallpaperController.Consumer
                    public final void accept(Object obj, Object obj2) {
                        this.f$0.lambda$setMultiWallpaperFromW01W02W11W12$28(originalWallpaperData3, name, reply, (MultiWallpaperController.MultiWallpaperData) obj, (Bundle) obj2);
                    }
                });
                newWallpaper.mShowFlags = 3;
                newWallpaper.mWhich = 1073741827;
                success = this.mService.bindWallpaperComponentLocked(name, true, false, newWallpaper, callback8);
                break;
            default:
                WallpaperData newWallpaper3 = this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true);
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W11W12_W02 error.");
                newWallpaper = newWallpaper3;
                break;
        }
        if (success && !fromImageWallpaper) {
            finishBindWallpaperComponent(newWallpaper, name);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setMultiWallpaperFromW01W02W11W12$24(ComponentName name, WallpaperData originalWallpaperData, IRemoteCallback reply, MultiWallpaperData wallpaper, Bundle data) {
        WallpaperData lockWallpaperData = this.mCurrentMultiWallpaper.getLockWallpaperDataOrCreate(true);
        if (data != null && data.getBoolean("isUpdatingState", false)) {
            lockWallpaperData.mShowFlags = 10;
            lockWallpaperData.mWhich = 2;
            lockWallpaperData.wallpaperId = isImageWallpaper(name) ? this.mLastSystemWallpaperId : originalWallpaperData.wallpaperId;
            lockWallpaperData.wallpaperComponent = originalWallpaperData.wallpaperComponent;
            lockWallpaperData.connection = originalWallpaperData.connection;
            lockWallpaperData.connection.mWallpaper = lockWallpaperData;
            updateCurrentWallpapers(lockWallpaperData);
            this.mCurrentMultiWallpaper.mLockWallpaperName = this.mCurrentMultiWallpaper.mWallpaperName;
            this.mCurrentMultiWallpaper.mSecondLockWallpaperName = this.mCurrentMultiWallpaper.mWallpaperName;
            this.mCurrentMultiWallpaper.mWallpaperName = name;
            this.mCurrentMultiWallpaper.mSecondWallpaperName = name;
            this.mCurrentMultiWallpaper.removeWallpaperData(-2147483646);
            this.mCurrentMultiWallpaper.removeWallpaperData(-2147483647);
            this.mCurrentState = 9;
            updateHostWallpaperInfo();
            VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W02W11W12:1 end mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
            return;
        }
        if (data != null && data.getBoolean("isUpdatingFlags", false)) {
            updateEngineForMultiWallpaper(lockWallpaperData);
            return;
        }
        if (reply != null) {
            try {
                reply.sendResult((Bundle) null);
            } catch (RemoteException e) {
                Slog.w("MultiWallpaperController", "Error sending reply to wallpaper before disconnect", e);
            }
        }
        VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W02W11W12:2 end engine show mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setMultiWallpaperFromW01W02W11W12$25(ComponentName name, IRemoteCallback reply, MultiWallpaperData wallpaper, Bundle data) {
        WallpaperData sysWallpaperData = this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true);
        if (data != null && data.getBoolean("isUpdatingState", false)) {
            sysWallpaperData.mShowFlags = 5;
            sysWallpaperData.mWhich = 1;
            updateCurrentWallpapers(sysWallpaperData);
            this.mCurrentMultiWallpaper.mSecondWallpaperName = this.mCurrentMultiWallpaper.mWallpaperName;
            this.mCurrentMultiWallpaper.mSecondLockWallpaperName = name;
            this.mCurrentMultiWallpaper.mLockWallpaperName = name;
            this.mCurrentMultiWallpaper.removeWallpaperData(-2147483646);
            this.mCurrentMultiWallpaper.removeWallpaperData(-2147483647);
            this.mCurrentState = 9;
            updateHostWallpaperInfo();
            VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W02W11W12:2 end mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
            return;
        }
        if (data != null && data.getBoolean("isUpdatingFlags", false)) {
            updateEngineForMultiWallpaper(sysWallpaperData);
            return;
        }
        if (reply != null) {
            try {
                reply.sendResult((Bundle) null);
            } catch (RemoteException e) {
                Slog.w("MultiWallpaperController", "Error sending reply to wallpaper before disconnect", e);
            }
        }
        VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W02W11W12:2 end engine show mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setMultiWallpaperFromW01W02W11W12$26(ComponentName name, WallpaperData originalWallpaperData, IRemoteCallback reply, MultiWallpaperData wallpaper, Bundle data) {
        WallpaperData lockWallpaperData = this.mCurrentMultiWallpaper.getLockWallpaperDataOrCreate(true);
        if (data != null && data.getBoolean("isUpdatingState", false)) {
            lockWallpaperData.wallpaperId = isImageWallpaper(name) ? this.mLastSystemWallpaperId : originalWallpaperData.wallpaperId;
            lockWallpaperData.mShowFlags = 14;
            lockWallpaperData.wallpaperComponent = originalWallpaperData.wallpaperComponent;
            lockWallpaperData.connection = originalWallpaperData.connection;
            lockWallpaperData.connection.mWallpaper = lockWallpaperData;
            lockWallpaperData.mWhich = 1073741838;
            updateCurrentWallpapers(lockWallpaperData);
            this.mCurrentMultiWallpaper.mSecondWallpaperName = this.mCurrentMultiWallpaper.mWallpaperName;
            this.mCurrentMultiWallpaper.mSecondLockWallpaperName = this.mCurrentMultiWallpaper.mWallpaperName;
            this.mCurrentMultiWallpaper.mWallpaperName = name;
            this.mCurrentMultiWallpaper.mLockWallpaperName = this.mCurrentMultiWallpaper.mSecondWallpaperName;
            this.mCurrentMultiWallpaper.removeWallpaperData(-2147483647);
            this.mCurrentMultiWallpaper.removeWallpaperData(-2147483646);
            this.mCurrentState = 2;
            updateHostWallpaperInfo();
            VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W02W11W12:4 isUpdatingState end mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
            return;
        }
        if (data != null && data.getBoolean("isUpdatingFlags", false)) {
            updateEngineForMultiWallpaper(lockWallpaperData);
            return;
        }
        if (reply != null) {
            try {
                reply.sendResult((Bundle) null);
            } catch (RemoteException e) {
                Slog.w("MultiWallpaperController", "Error sending reply to wallpaper before disconnect", e);
            }
        }
        VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W02W11W12:4 end engine show mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setMultiWallpaperFromW01W02W11W12$27(ComponentName name, IRemoteCallback reply, MultiWallpaperData wallpaper, Bundle data) {
        WallpaperData sysWallpaperData = this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true);
        if (data != null && data.getBoolean("isUpdatingState", false)) {
            sysWallpaperData.mShowFlags = 13;
            sysWallpaperData.mWhich = 1073741837;
            updateCurrentWallpapers(sysWallpaperData);
            this.mCurrentMultiWallpaper.mSecondWallpaperName = this.mCurrentMultiWallpaper.mWallpaperName;
            this.mCurrentMultiWallpaper.mSecondLockWallpaperName = this.mCurrentMultiWallpaper.mSecondWallpaperName;
            this.mCurrentMultiWallpaper.mLockWallpaperName = name;
            this.mCurrentMultiWallpaper.removeWallpaperData(-2147483646);
            this.mCurrentMultiWallpaper.removeWallpaperData(-2147483647);
            this.mCurrentState = 1;
            updateHostWallpaperInfo();
            VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W02W11W12:5 end mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
            return;
        }
        if (data != null && data.getBoolean("isUpdatingFlags", false)) {
            updateEngineForMultiWallpaper(sysWallpaperData);
            return;
        }
        if (reply != null) {
            try {
                reply.sendResult((Bundle) null);
            } catch (RemoteException e) {
                Slog.w("MultiWallpaperController", "Error sending reply to wallpaper before disconnect", e);
            }
        }
        VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W02W11W12:5 end engine show mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setMultiWallpaperFromW01W02W11W12$28(WallpaperData originalWallpaperData, ComponentName name, IRemoteCallback reply, MultiWallpaperData wallpaper, Bundle data) {
        WallpaperData secondWallpaperData = this.mCurrentMultiWallpaper.getSecondWallpaperDataOrCreate(true);
        if (data != null && data.getBoolean("isUpdatingState", false)) {
            secondWallpaperData.mShowFlags = 12;
            secondWallpaperData.wallpaperComponent = originalWallpaperData.wallpaperComponent;
            secondWallpaperData.connection = originalWallpaperData.connection;
            secondWallpaperData.connection.mWallpaper = secondWallpaperData;
            secondWallpaperData.mWhich = -2147483633;
            updateCurrentWallpapers(secondWallpaperData);
            this.mCurrentMultiWallpaper.mSecondWallpaperName = this.mCurrentMultiWallpaper.mWallpaperName;
            this.mCurrentMultiWallpaper.mSecondLockWallpaperName = this.mCurrentMultiWallpaper.mSecondWallpaperName;
            this.mCurrentMultiWallpaper.mWallpaperName = name;
            this.mCurrentMultiWallpaper.mLockWallpaperName = this.mCurrentMultiWallpaper.mWallpaperName;
            this.mCurrentMultiWallpaper.removeWallpaperData(-2147483646);
            this.mCurrentMultiWallpaper.removeWallpaperData(1073741826);
            this.mCurrentState = 5;
            updateHostWallpaperInfo();
            VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W02W11W12:6 end mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
            return;
        }
        if (data != null && data.getBoolean("isUpdatingFlags", false)) {
            updateEngineForMultiWallpaper(secondWallpaperData);
            return;
        }
        if (reply != null) {
            try {
                reply.sendResult((Bundle) null);
            } catch (RemoteException e) {
                Slog.w("MultiWallpaperController", "Error sending reply to wallpaper before disconnect", e);
            }
        }
        VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W02W11W12:6 end engine show mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setMultiWallpaperFromW01W02W11W12$29(ComponentName name, IRemoteCallback reply, MultiWallpaperData wallpaper, Bundle data) {
        WallpaperData sysWallpaperData = this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true);
        if (data != null && data.getBoolean("isUpdatingState", false)) {
            sysWallpaperData.mShowFlags = 11;
            sysWallpaperData.mWhich = -2147483637;
            updateCurrentWallpapers(sysWallpaperData);
            this.mCurrentMultiWallpaper.mLockWallpaperName = this.mCurrentMultiWallpaper.mWallpaperName;
            this.mCurrentMultiWallpaper.mSecondLockWallpaperName = this.mCurrentMultiWallpaper.mWallpaperName;
            this.mCurrentMultiWallpaper.mSecondWallpaperName = name;
            this.mCurrentMultiWallpaper.removeWallpaperData(-2147483646);
            this.mCurrentMultiWallpaper.removeWallpaperData(1073741826);
            this.mCurrentState = 7;
            updateHostWallpaperInfo();
            VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W02W11W12:7 end mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
            return;
        }
        if (data != null && data.getBoolean("isUpdatingFlags", false)) {
            updateEngineForMultiWallpaper(sysWallpaperData);
            return;
        }
        if (reply != null) {
            try {
                reply.sendResult((Bundle) null);
            } catch (RemoteException e) {
                Slog.w("MultiWallpaperController", "Error sending reply to wallpaper before disconnect", e);
            }
        }
        VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W02W11W12:7 end engine show mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setMultiWallpaperFromW01W02W11W12$30(ComponentName name, IRemoteCallback reply, MultiWallpaperData wallpaper, Bundle data) {
        WallpaperData sysWallpaperData = this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true);
        if (data != null && data.getBoolean("isUpdatingState", false)) {
            sysWallpaperData.mShowFlags = 7;
            sysWallpaperData.mWhich = 1073741831;
            updateCurrentWallpapers(sysWallpaperData);
            this.mCurrentMultiWallpaper.mSecondLockWallpaperName = name;
            this.mCurrentMultiWallpaper.removeWallpaperData(1073741826);
            this.mCurrentMultiWallpaper.removeWallpaperData(-2147483647);
            this.mCurrentState = 6;
            updateHostWallpaperInfo();
            VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W02W11W12:8 end mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
            return;
        }
        if (data != null && data.getBoolean("isUpdatingFlags", false)) {
            updateEngineForMultiWallpaper(sysWallpaperData);
            return;
        }
        if (reply != null) {
            try {
                reply.sendResult((Bundle) null);
            } catch (RemoteException e) {
                Slog.w("MultiWallpaperController", "Error sending reply to wallpaper before disconnect", e);
            }
        }
        VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W02W11W12:8 end engine show mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setMultiWallpaperFromW01W02W11W12$31(ComponentName name, IRemoteCallback reply, MultiWallpaperData wallpaper, Bundle data) {
        WallpaperData sysWallpaperData = this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true);
        if (data != null && data.getBoolean("isUpdatingState", false)) {
            sysWallpaperData.mShowFlags = 3;
            sysWallpaperData.mWhich = 3;
            updateCurrentWallpapers(sysWallpaperData);
            this.mCurrentMultiWallpaper.mLockWallpaperName = this.mCurrentMultiWallpaper.mWallpaperName;
            this.mCurrentMultiWallpaper.mSecondLockWallpaperName = name;
            this.mCurrentMultiWallpaper.mSecondWallpaperName = name;
            this.mCurrentMultiWallpaper.removeWallpaperData(-2147483646);
            this.mCurrentMultiWallpaper.removeWallpaperData(1073741826);
            this.mCurrentState = 5;
            updateHostWallpaperInfo();
            VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W02W11W12:9 end mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
            return;
        }
        if (data != null && data.getBoolean("isUpdatingFlags", false)) {
            updateEngineForMultiWallpaper(sysWallpaperData);
            return;
        }
        if (reply != null) {
            try {
                reply.sendResult((Bundle) null);
            } catch (RemoteException e) {
                Slog.w("MultiWallpaperController", "Error sending reply to wallpaper before disconnect", e);
            }
        }
        VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W02W11W12:9 end engine show mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
    }

    public void setMultiWallpaperFromW01W02_W11W12(final ComponentName name, int which, boolean fromImageWallpaper, final IRemoteCallback reply) {
        WallpaperData newWallpaper;
        boolean success = false;
        switch (which) {
            case -2147483647:
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W02_W11W12:7 start");
                final WallpaperData originalSecondWallpaperData = new WallpaperData(this.mCurrentMultiWallpaper.getSecondWallpaperDataOrCreate(true));
                newWallpaper = this.mCurrentMultiWallpaper.getSecondWallpaperDataOrCreate(true);
                IRemoteCallback.Stub callback = updateMultiWallpaperData(this.mCurrentMultiWallpaper, new Consumer() { // from class: com.android.server.wallpaper.MultiWallpaperController$$ExternalSyntheticLambda84
                    @Override // com.android.server.wallpaper.MultiWallpaperController.Consumer
                    public final void accept(Object obj, Object obj2) {
                        this.f$0.lambda$setMultiWallpaperFromW01W02_W11W12$37(originalSecondWallpaperData, name, reply, (MultiWallpaperController.MultiWallpaperData) obj, (Bundle) obj2);
                    }
                });
                newWallpaper.mShowFlags = 4;
                newWallpaper.mWhich = -2147483647;
                success = this.mService.bindWallpaperComponentLocked(name, true, false, newWallpaper, callback);
                break;
            case -2147483646:
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W02_W11W12:8 start");
                newWallpaper = this.mCurrentMultiWallpaper.getSecondLockWallpaperDataOrCreate(true);
                IRemoteCallback.Stub callback2 = updateMultiWallpaperData(this.mCurrentMultiWallpaper, new Consumer() { // from class: com.android.server.wallpaper.MultiWallpaperController$$ExternalSyntheticLambda85
                    @Override // com.android.server.wallpaper.MultiWallpaperController.Consumer
                    public final void accept(Object obj, Object obj2) {
                        this.f$0.lambda$setMultiWallpaperFromW01W02_W11W12$38(name, reply, (MultiWallpaperController.MultiWallpaperData) obj, (Bundle) obj2);
                    }
                });
                newWallpaper.mShowFlags = 8;
                newWallpaper.mWhich = -2147483646;
                success = this.mService.bindWallpaperComponentLocked(name, true, false, newWallpaper, callback2);
                break;
            case -2147483645:
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W02_W11W12:9 start");
                newWallpaper = this.mCurrentMultiWallpaper.getSecondWallpaperDataOrCreate(true);
                IRemoteCallback.Stub callback3 = updateMultiWallpaperData(this.mCurrentMultiWallpaper, new Consumer() { // from class: com.android.server.wallpaper.MultiWallpaperController$$ExternalSyntheticLambda86
                    @Override // com.android.server.wallpaper.MultiWallpaperController.Consumer
                    public final void accept(Object obj, Object obj2) {
                        this.f$0.lambda$setMultiWallpaperFromW01W02_W11W12$39(name, reply, (MultiWallpaperController.MultiWallpaperData) obj, (Bundle) obj2);
                    }
                });
                newWallpaper.mShowFlags = 12;
                newWallpaper.mWhich = -2147483633;
                success = this.mService.bindWallpaperComponentLocked(name, true, false, newWallpaper, callback3);
                break;
            case 1:
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W02_W11W12:1 start");
                final WallpaperData originalWallpaperData = new WallpaperData(this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true));
                final WallpaperData originalSecondWallpaperData2 = new WallpaperData(this.mCurrentMultiWallpaper.getSecondWallpaperDataOrCreate(true));
                WallpaperData newWallpaper2 = this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true);
                IRemoteCallback.Stub callback4 = updateMultiWallpaperData(this.mCurrentMultiWallpaper, new Consumer() { // from class: com.android.server.wallpaper.MultiWallpaperController$$ExternalSyntheticLambda79
                    @Override // com.android.server.wallpaper.MultiWallpaperController.Consumer
                    public final void accept(Object obj, Object obj2) {
                        this.f$0.lambda$setMultiWallpaperFromW01W02_W11W12$32(originalWallpaperData, originalSecondWallpaperData2, name, reply, (MultiWallpaperController.MultiWallpaperData) obj, (Bundle) obj2);
                    }
                });
                newWallpaper2.mShowFlags = 5;
                newWallpaper2.mWhich = 1;
                success = this.mService.bindWallpaperComponentLocked(name, true, false, newWallpaper2, callback4);
                newWallpaper = newWallpaper2;
                break;
            case 2:
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W02_W11W12:2 start");
                newWallpaper = this.mCurrentMultiWallpaper.getLockWallpaperDataOrCreate(true);
                IRemoteCallback.Stub callback5 = updateMultiWallpaperData(this.mCurrentMultiWallpaper, new Consumer() { // from class: com.android.server.wallpaper.MultiWallpaperController$$ExternalSyntheticLambda80
                    @Override // com.android.server.wallpaper.MultiWallpaperController.Consumer
                    public final void accept(Object obj, Object obj2) {
                        this.f$0.lambda$setMultiWallpaperFromW01W02_W11W12$33(name, reply, (MultiWallpaperController.MultiWallpaperData) obj, (Bundle) obj2);
                    }
                });
                newWallpaper.mShowFlags = 10;
                newWallpaper.mWhich = 2;
                success = this.mService.bindWallpaperComponentLocked(name, true, false, newWallpaper, callback5);
                break;
            case 3:
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W02_W11W12:3 start");
                newWallpaper = this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true);
                success = bindWallpaperComponentForAllScreen(name, reply);
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W02_W11W12:3 end");
                break;
            case 1073741825:
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W02_W11W12:4 start");
                final WallpaperData originalWallpaperData2 = new WallpaperData(this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true));
                WallpaperData newWallpaper3 = this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true);
                IRemoteCallback.Stub callback6 = updateMultiWallpaperData(this.mCurrentMultiWallpaper, new Consumer() { // from class: com.android.server.wallpaper.MultiWallpaperController$$ExternalSyntheticLambda81
                    @Override // com.android.server.wallpaper.MultiWallpaperController.Consumer
                    public final void accept(Object obj, Object obj2) {
                        this.f$0.lambda$setMultiWallpaperFromW01W02_W11W12$34(originalWallpaperData2, name, reply, (MultiWallpaperController.MultiWallpaperData) obj, (Bundle) obj2);
                    }
                });
                newWallpaper3.mShowFlags = 1;
                newWallpaper3.mWhich = 1073741825;
                success = this.mService.bindWallpaperComponentLocked(name, true, false, newWallpaper3, callback6);
                newWallpaper = newWallpaper3;
                break;
            case 1073741826:
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W02_W11W12:5 start");
                newWallpaper = this.mCurrentMultiWallpaper.getLockWallpaperDataOrCreate(true);
                IRemoteCallback.Stub callback7 = updateMultiWallpaperData(this.mCurrentMultiWallpaper, new Consumer() { // from class: com.android.server.wallpaper.MultiWallpaperController$$ExternalSyntheticLambda82
                    @Override // com.android.server.wallpaper.MultiWallpaperController.Consumer
                    public final void accept(Object obj, Object obj2) {
                        this.f$0.lambda$setMultiWallpaperFromW01W02_W11W12$35(name, reply, (MultiWallpaperController.MultiWallpaperData) obj, (Bundle) obj2);
                    }
                });
                newWallpaper.mShowFlags = 2;
                newWallpaper.mWhich = 1073741826;
                success = this.mService.bindWallpaperComponentLocked(name, true, false, newWallpaper, callback7);
                break;
            case 1073741827:
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W02_W11W12:6 start");
                newWallpaper = this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true);
                IRemoteCallback.Stub callback8 = updateMultiWallpaperData(this.mCurrentMultiWallpaper, new Consumer() { // from class: com.android.server.wallpaper.MultiWallpaperController$$ExternalSyntheticLambda83
                    @Override // com.android.server.wallpaper.MultiWallpaperController.Consumer
                    public final void accept(Object obj, Object obj2) {
                        this.f$0.lambda$setMultiWallpaperFromW01W02_W11W12$36(name, reply, (MultiWallpaperController.MultiWallpaperData) obj, (Bundle) obj2);
                    }
                });
                newWallpaper.mShowFlags = 3;
                newWallpaper.mWhich = 1073741827;
                success = this.mService.bindWallpaperComponentLocked(name, true, false, newWallpaper, callback8);
                break;
            default:
                newWallpaper = this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true);
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W11W12_W02 error.");
                break;
        }
        if (success && !fromImageWallpaper) {
            finishBindWallpaperComponent(newWallpaper, name);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setMultiWallpaperFromW01W02_W11W12$32(WallpaperData originalWallpaperData, WallpaperData originalSecondWallpaperData, ComponentName name, IRemoteCallback reply, MultiWallpaperData wallpaper, Bundle data) {
        WallpaperData lockWallpaperData = this.mCurrentMultiWallpaper.getLockWallpaperDataOrCreate(true);
        WallpaperData secondLockWallpaperData = this.mCurrentMultiWallpaper.getSecondLockWallpaperDataOrCreate(true);
        if (data != null && data.getBoolean("isUpdatingState", false)) {
            lockWallpaperData.mShowFlags = 2;
            lockWallpaperData.wallpaperComponent = originalWallpaperData.wallpaperComponent;
            lockWallpaperData.connection = originalWallpaperData.connection;
            lockWallpaperData.connection.mWallpaper = lockWallpaperData;
            lockWallpaperData.mWhich = 1073741826;
            updateCurrentWallpapers(lockWallpaperData);
            this.mCurrentMultiWallpaper.mLockWallpaperName = this.mCurrentMultiWallpaper.mWallpaperName;
            secondLockWallpaperData.mShowFlags = 8;
            secondLockWallpaperData.wallpaperComponent = originalSecondWallpaperData.wallpaperComponent;
            secondLockWallpaperData.connection = originalSecondWallpaperData.connection;
            secondLockWallpaperData.connection.mWallpaper = lockWallpaperData;
            secondLockWallpaperData.mWhich = -2147483646;
            updateCurrentWallpapers(secondLockWallpaperData);
            this.mCurrentMultiWallpaper.mSecondLockWallpaperName = this.mCurrentMultiWallpaper.mSecondWallpaperName;
            this.mCurrentMultiWallpaper.mWallpaperName = name;
            this.mCurrentMultiWallpaper.mSecondWallpaperName = name;
            this.mCurrentMultiWallpaper.removeWallpaperData(-2147483647);
            this.mCurrentState = 10;
            updateHostWallpaperInfo();
            VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W02_W11W12:1 end mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
            return;
        }
        if (data != null && data.getBoolean("isUpdatingFlags", false)) {
            updateEngineForMultiWallpaper(lockWallpaperData);
            updateEngineForMultiWallpaper(secondLockWallpaperData);
            return;
        }
        if (reply != null) {
            try {
                reply.sendResult((Bundle) null);
            } catch (RemoteException e) {
                Slog.w("MultiWallpaperController", "Error sending reply to wallpaper before disconnect", e);
            }
        }
        VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W02_W11W12:1 end engine show mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setMultiWallpaperFromW01W02_W11W12$33(ComponentName name, IRemoteCallback reply, MultiWallpaperData wallpaper, Bundle data) {
        WallpaperData wallpaperData = this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true);
        WallpaperData secondWallpaperData = this.mCurrentMultiWallpaper.getSecondWallpaperDataOrCreate(true);
        if (data != null && data.getBoolean("isUpdatingState", false)) {
            wallpaperData.mShowFlags = 1;
            wallpaperData.mWhich = 1073741826;
            secondWallpaperData.mShowFlags = 4;
            secondWallpaperData.mWhich = -2147483647;
            updateCurrentWallpapers(secondWallpaperData);
            this.mCurrentMultiWallpaper.mLockWallpaperName = name;
            this.mCurrentMultiWallpaper.mSecondLockWallpaperName = name;
            this.mCurrentMultiWallpaper.removeWallpaperData(-2147483646);
            updateHostWallpaperInfo();
            this.mCurrentState = 11;
            VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W02_W11W12:2 end mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
            return;
        }
        if (data != null && data.getBoolean("isUpdatingFlags", false)) {
            updateEngineForMultiWallpaper(wallpaperData);
            updateEngineForMultiWallpaper(secondWallpaperData);
            return;
        }
        if (reply != null) {
            try {
                reply.sendResult((Bundle) null);
            } catch (RemoteException e) {
                Slog.w("MultiWallpaperController", "Error sending reply to wallpaper before disconnect", e);
            }
        }
        VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W02_W11W12:2 end engine show mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setMultiWallpaperFromW01W02_W11W12$34(WallpaperData originalWallpaperData, ComponentName name, IRemoteCallback reply, MultiWallpaperData wallpaper, Bundle data) {
        WallpaperData lockWallpaperData = this.mCurrentMultiWallpaper.getLockWallpaperDataOrCreate(true);
        if (data != null && data.getBoolean("isUpdatingState", false)) {
            lockWallpaperData.mShowFlags = 2;
            lockWallpaperData.wallpaperComponent = originalWallpaperData.wallpaperComponent;
            lockWallpaperData.connection = originalWallpaperData.connection;
            lockWallpaperData.connection.mWallpaper = lockWallpaperData;
            lockWallpaperData.mWhich = 1073741826;
            this.mCurrentMultiWallpaper.mLockWallpaperName = this.mCurrentMultiWallpaper.mWallpaperName;
            updateCurrentWallpapers(lockWallpaperData);
            this.mCurrentMultiWallpaper.mWallpaperName = name;
            this.mCurrentState = 3;
            updateHostWallpaperInfo();
            VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W02_W11W12:4 end mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
            return;
        }
        if (data != null && data.getBoolean("isUpdatingFlags", false)) {
            updateEngineForMultiWallpaper(lockWallpaperData);
            return;
        }
        if (reply != null) {
            try {
                reply.sendResult((Bundle) null);
            } catch (RemoteException e) {
                Slog.w("MultiWallpaperController", "Error sending reply to wallpaper before disconnect", e);
            }
        }
        VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W02_W11W12:4 end engine show mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setMultiWallpaperFromW01W02_W11W12$35(ComponentName name, IRemoteCallback reply, MultiWallpaperData wallpaper, Bundle data) {
        WallpaperData wallpaperData = this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true);
        if (data != null && data.getBoolean("isUpdatingState", false)) {
            wallpaperData.mShowFlags = 1;
            wallpaperData.mWhich = 1073741825;
            updateCurrentWallpapers(wallpaperData);
            this.mCurrentMultiWallpaper.mLockWallpaperName = name;
            this.mCurrentState = 3;
            updateHostWallpaperInfo();
            VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W02_W11W12:5 end mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
            return;
        }
        if (data != null && data.getBoolean("isUpdatingFlags", false)) {
            updateEngineForMultiWallpaper(wallpaperData);
            return;
        }
        if (reply != null) {
            try {
                reply.sendResult((Bundle) null);
            } catch (RemoteException e) {
                Slog.w("MultiWallpaperController", "Error sending reply to wallpaper before disconnect", e);
            }
        }
        VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W02_W11W12:5 end engine show mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setMultiWallpaperFromW01W02_W11W12$36(ComponentName name, IRemoteCallback reply, MultiWallpaperData wallpaper, Bundle data) {
        if (data != null && data.getBoolean("isUpdatingState", false)) {
            this.mCurrentMultiWallpaper.mWallpaperName = name;
            this.mCurrentMultiWallpaper.mLockWallpaperName = name;
            this.mCurrentState = 5;
            updateHostWallpaperInfo();
            VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W02_W11W12:6 end mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
            return;
        }
        if ((data == null || !data.getBoolean("isUpdatingFlags", false)) && reply != null) {
            try {
                reply.sendResult((Bundle) null);
            } catch (RemoteException e) {
                Slog.w("MultiWallpaperController", "Error sending reply to wallpaper before disconnect", e);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setMultiWallpaperFromW01W02_W11W12$37(WallpaperData originalSecondWallpaperData, ComponentName name, IRemoteCallback reply, MultiWallpaperData wallpaper, Bundle data) {
        WallpaperData secondLockWallpaperData = this.mCurrentMultiWallpaper.getSecondLockWallpaperDataOrCreate(true);
        if (data != null && data.getBoolean("isUpdatingState", false)) {
            secondLockWallpaperData.mShowFlags = 8;
            secondLockWallpaperData.wallpaperComponent = originalSecondWallpaperData.wallpaperComponent;
            secondLockWallpaperData.connection = originalSecondWallpaperData.connection;
            secondLockWallpaperData.connection.mWallpaper = secondLockWallpaperData;
            secondLockWallpaperData.mWhich = -2147483646;
            this.mCurrentMultiWallpaper.mSecondLockWallpaperName = this.mCurrentMultiWallpaper.mSecondWallpaperName;
            updateCurrentWallpapers(secondLockWallpaperData);
            this.mCurrentMultiWallpaper.mSecondWallpaperName = name;
            this.mCurrentState = 8;
            updateHostWallpaperInfo();
            VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W02_W11W12:7 end mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
            return;
        }
        if (data != null && data.getBoolean("isUpdatingFlags", false)) {
            updateEngineForMultiWallpaper(secondLockWallpaperData);
            return;
        }
        if (reply != null) {
            try {
                reply.sendResult((Bundle) null);
            } catch (RemoteException e) {
                Slog.w("MultiWallpaperController", "Error sending reply to wallpaper before disconnect", e);
            }
        }
        VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W02_W11W12:7 end engine show mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setMultiWallpaperFromW01W02_W11W12$38(ComponentName name, IRemoteCallback reply, MultiWallpaperData wallpaper, Bundle data) {
        WallpaperData secondWallpaperData = this.mCurrentMultiWallpaper.getSecondWallpaperDataOrCreate(true);
        if (data != null && data.getBoolean("isUpdatingState", false)) {
            secondWallpaperData.mShowFlags = 4;
            secondWallpaperData.mWhich = -2147483647;
            updateCurrentWallpapers(secondWallpaperData);
            this.mCurrentMultiWallpaper.mSecondLockWallpaperName = name;
            this.mCurrentState = 8;
            updateHostWallpaperInfo();
            VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W02_W11W12:8 end mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
            return;
        }
        if (data != null && data.getBoolean("isUpdatingFlags", false)) {
            updateEngineForMultiWallpaper(secondWallpaperData);
            return;
        }
        if (reply != null) {
            try {
                reply.sendResult((Bundle) null);
            } catch (RemoteException e) {
                Slog.w("MultiWallpaperController", "Error sending reply to wallpaper before disconnect", e);
            }
        }
        VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W02_W11W12:8 end engine show mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setMultiWallpaperFromW01W02_W11W12$39(ComponentName name, IRemoteCallback reply, MultiWallpaperData wallpaper, Bundle data) {
        if (data != null && data.getBoolean("isUpdatingState", false)) {
            this.mCurrentMultiWallpaper.mSecondWallpaperName = name;
            this.mCurrentMultiWallpaper.mSecondLockWallpaperName = name;
            this.mCurrentState = 5;
            updateHostWallpaperInfo();
            VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W02_W11W12:9 end mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
            return;
        }
        if ((data == null || !data.getBoolean("isUpdatingFlags", false)) && reply != null) {
            try {
                reply.sendResult((Bundle) null);
            } catch (RemoteException e) {
                Slog.w("MultiWallpaperController", "Error sending reply to wallpaper before disconnect", e);
            }
        }
    }

    public void setMultiWallpaperFromW01W02W11_W12(final ComponentName name, int which, boolean fromImageWallpaper, final IRemoteCallback reply) {
        WallpaperData newWallpaper;
        boolean success = false;
        switch (which) {
            case -2147483647:
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W02W11_W12:7 start");
                newWallpaper = this.mCurrentMultiWallpaper.getSecondWallpaperDataOrCreate(true);
                IRemoteCallback.Stub callback = updateMultiWallpaperData(this.mCurrentMultiWallpaper, new Consumer() { // from class: com.android.server.wallpaper.MultiWallpaperController$$ExternalSyntheticLambda13
                    @Override // com.android.server.wallpaper.MultiWallpaperController.Consumer
                    public final void accept(Object obj, Object obj2) {
                        this.f$0.lambda$setMultiWallpaperFromW01W02W11_W12$45(name, reply, (MultiWallpaperController.MultiWallpaperData) obj, (Bundle) obj2);
                    }
                });
                newWallpaper.mShowFlags = 4;
                newWallpaper.mWhich = -2147483647;
                success = this.mService.bindWallpaperComponentLocked(name, true, false, newWallpaper, callback);
                break;
            case -2147483646:
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W02W11_W12:8 start");
                newWallpaper = this.mCurrentMultiWallpaper.getSecondWallpaperDataOrCreate(true);
                IRemoteCallback.Stub callback2 = updateMultiWallpaperData(this.mCurrentMultiWallpaper, new Consumer() { // from class: com.android.server.wallpaper.MultiWallpaperController$$ExternalSyntheticLambda14
                    @Override // com.android.server.wallpaper.MultiWallpaperController.Consumer
                    public final void accept(Object obj, Object obj2) {
                        this.f$0.lambda$setMultiWallpaperFromW01W02W11_W12$46(name, reply, (MultiWallpaperController.MultiWallpaperData) obj, (Bundle) obj2);
                    }
                });
                newWallpaper.mShowFlags = 8;
                newWallpaper.mWhich = -2147483646;
                success = this.mService.bindWallpaperComponentLocked(name, true, false, newWallpaper, callback2);
                break;
            case -2147483645:
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W02W11_W12:9 start");
                new WallpaperData(this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true));
                newWallpaper = this.mCurrentMultiWallpaper.getSecondWallpaperDataOrCreate(true);
                IRemoteCallback.Stub callback3 = updateMultiWallpaperData(this.mCurrentMultiWallpaper, new Consumer() { // from class: com.android.server.wallpaper.MultiWallpaperController$$ExternalSyntheticLambda15
                    @Override // com.android.server.wallpaper.MultiWallpaperController.Consumer
                    public final void accept(Object obj, Object obj2) {
                        this.f$0.lambda$setMultiWallpaperFromW01W02W11_W12$47(name, reply, (MultiWallpaperController.MultiWallpaperData) obj, (Bundle) obj2);
                    }
                });
                newWallpaper.mShowFlags = 12;
                newWallpaper.mWhich = -2147483633;
                success = this.mService.bindWallpaperComponentLocked(name, true, false, newWallpaper, callback3);
                break;
            case 1:
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W02W11_W12:1 start");
                final WallpaperData originalWallpaperData = new WallpaperData(this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true));
                newWallpaper = this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true);
                IRemoteCallback.Stub callback4 = updateMultiWallpaperData(this.mCurrentMultiWallpaper, new Consumer() { // from class: com.android.server.wallpaper.MultiWallpaperController$$ExternalSyntheticLambda8
                    @Override // com.android.server.wallpaper.MultiWallpaperController.Consumer
                    public final void accept(Object obj, Object obj2) {
                        this.f$0.lambda$setMultiWallpaperFromW01W02W11_W12$40(originalWallpaperData, name, reply, (MultiWallpaperController.MultiWallpaperData) obj, (Bundle) obj2);
                    }
                });
                newWallpaper.mShowFlags = 5;
                newWallpaper.mWhich = 1;
                success = this.mService.bindWallpaperComponentLocked(name, true, false, newWallpaper, callback4);
                break;
            case 2:
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W02W11_W12:2 start");
                newWallpaper = this.mCurrentMultiWallpaper.getLockWallpaperDataOrCreate(true);
                IRemoteCallback.Stub callback5 = updateMultiWallpaperData(this.mCurrentMultiWallpaper, new Consumer() { // from class: com.android.server.wallpaper.MultiWallpaperController$$ExternalSyntheticLambda9
                    @Override // com.android.server.wallpaper.MultiWallpaperController.Consumer
                    public final void accept(Object obj, Object obj2) {
                        this.f$0.lambda$setMultiWallpaperFromW01W02W11_W12$41(name, reply, (MultiWallpaperController.MultiWallpaperData) obj, (Bundle) obj2);
                    }
                });
                newWallpaper.mShowFlags = 10;
                newWallpaper.mWhich = 2;
                success = this.mService.bindWallpaperComponentLocked(name, true, false, newWallpaper, callback5);
                break;
            case 3:
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W02W11_W12:3 start");
                WallpaperData newWallpaper2 = this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true);
                success = bindWallpaperComponentForAllScreen(name, reply);
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W02W11_W12:3 end");
                newWallpaper = newWallpaper2;
                break;
            case 1073741825:
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W02W11_W12:4 start");
                final WallpaperData originalWallpaperData2 = new WallpaperData(this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true));
                newWallpaper = this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true);
                IRemoteCallback.Stub callback6 = updateMultiWallpaperData(this.mCurrentMultiWallpaper, new Consumer() { // from class: com.android.server.wallpaper.MultiWallpaperController$$ExternalSyntheticLambda10
                    @Override // com.android.server.wallpaper.MultiWallpaperController.Consumer
                    public final void accept(Object obj, Object obj2) {
                        this.f$0.lambda$setMultiWallpaperFromW01W02W11_W12$42(originalWallpaperData2, name, reply, (MultiWallpaperController.MultiWallpaperData) obj, (Bundle) obj2);
                    }
                });
                newWallpaper.mShowFlags = 1;
                newWallpaper.mWhich = 1073741825;
                success = this.mService.bindWallpaperComponentLocked(name, true, false, newWallpaper, callback6);
                break;
            case 1073741826:
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W02W11_W12:5 start");
                newWallpaper = this.mCurrentMultiWallpaper.getLockWallpaperDataOrCreate(true);
                IRemoteCallback.Stub callback7 = updateMultiWallpaperData(this.mCurrentMultiWallpaper, new Consumer() { // from class: com.android.server.wallpaper.MultiWallpaperController$$ExternalSyntheticLambda11
                    @Override // com.android.server.wallpaper.MultiWallpaperController.Consumer
                    public final void accept(Object obj, Object obj2) {
                        this.f$0.lambda$setMultiWallpaperFromW01W02W11_W12$43(name, reply, (MultiWallpaperController.MultiWallpaperData) obj, (Bundle) obj2);
                    }
                });
                newWallpaper.mShowFlags = 2;
                newWallpaper.mWhich = 1073741826;
                success = this.mService.bindWallpaperComponentLocked(name, true, false, newWallpaper, callback7);
                break;
            case 1073741827:
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W02W11_W12:6 start");
                final WallpaperData originalWallpaperData3 = new WallpaperData(this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true));
                newWallpaper = this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true);
                IRemoteCallback.Stub callback8 = updateMultiWallpaperData(this.mCurrentMultiWallpaper, new Consumer() { // from class: com.android.server.wallpaper.MultiWallpaperController$$ExternalSyntheticLambda12
                    @Override // com.android.server.wallpaper.MultiWallpaperController.Consumer
                    public final void accept(Object obj, Object obj2) {
                        this.f$0.lambda$setMultiWallpaperFromW01W02W11_W12$44(originalWallpaperData3, name, reply, (MultiWallpaperController.MultiWallpaperData) obj, (Bundle) obj2);
                    }
                });
                newWallpaper.mShowFlags = 3;
                newWallpaper.mWhich = 1073741827;
                success = this.mService.bindWallpaperComponentLocked(name, true, false, newWallpaper, callback8);
                break;
            default:
                WallpaperData newWallpaper3 = this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true);
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W11W12_W02 error.");
                newWallpaper = newWallpaper3;
                break;
        }
        if (success && !fromImageWallpaper) {
            finishBindWallpaperComponent(newWallpaper, name);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setMultiWallpaperFromW01W02W11_W12$40(WallpaperData originalWallpaperData, ComponentName name, IRemoteCallback reply, MultiWallpaperData wallpaper, Bundle data) {
        WallpaperData lockWallpaperData = this.mCurrentMultiWallpaper.getLockWallpaperDataOrCreate(true);
        if (data != null && data.getBoolean("isUpdatingState", false)) {
            lockWallpaperData.mShowFlags = 2;
            lockWallpaperData.mWhich = 1073741826;
            lockWallpaperData.wallpaperComponent = originalWallpaperData.wallpaperComponent;
            lockWallpaperData.connection = originalWallpaperData.connection;
            lockWallpaperData.connection.mWallpaper = lockWallpaperData;
            updateCurrentWallpapers(lockWallpaperData);
            this.mCurrentMultiWallpaper.removeWallpaperData(-2147483647);
            this.mCurrentMultiWallpaper.mWallpaperName = name;
            this.mCurrentMultiWallpaper.mSecondWallpaperName = name;
            this.mCurrentState = 10;
            updateHostWallpaperInfo();
            VSlog.d("MultiWallpaperController", "setMultiWallpaper W01_W02W11W12:1 end mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
            return;
        }
        if (data != null && data.getBoolean("isUpdatingFlags", false)) {
            updateEngineForMultiWallpaper(lockWallpaperData);
            return;
        }
        if (reply != null) {
            try {
                reply.sendResult((Bundle) null);
            } catch (RemoteException e) {
                Slog.w("MultiWallpaperController", "Error sending reply to wallpaper before disconnect", e);
            }
        }
        VSlog.d("MultiWallpaperController", "setMultiWallpaper W01_W02W11W12:1 end engine show mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setMultiWallpaperFromW01W02W11_W12$41(ComponentName name, IRemoteCallback reply, MultiWallpaperData wallpaper, Bundle data) {
        WallpaperData wallpaperData = this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true);
        if (data != null && data.getBoolean("isUpdatingState", false)) {
            wallpaperData.mShowFlags = 5;
            wallpaperData.mWhich = 1;
            updateCurrentWallpapers(wallpaperData);
            this.mCurrentMultiWallpaper.removeWallpaperData(-2147483646);
            this.mCurrentMultiWallpaper.mLockWallpaperName = name;
            this.mCurrentMultiWallpaper.mSecondLockWallpaperName = name;
            this.mCurrentState = 9;
            updateHostWallpaperInfo();
            VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W02W11_W12:2 end mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
            return;
        }
        if (data != null && data.getBoolean("isUpdatingFlags", false)) {
            updateEngineForMultiWallpaper(wallpaperData);
            return;
        }
        if (reply != null) {
            try {
                reply.sendResult((Bundle) null);
            } catch (RemoteException e) {
                Slog.w("MultiWallpaperController", "Error sending reply to wallpaper before disconnect", e);
            }
        }
        VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W02W11_W12:2 end engine show mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setMultiWallpaperFromW01W02W11_W12$42(WallpaperData originalWallpaperData, ComponentName name, IRemoteCallback reply, MultiWallpaperData wallpaper, Bundle data) {
        WallpaperData lockWallpaperData = this.mCurrentMultiWallpaper.getLockWallpaperDataOrCreate(true);
        if (data != null && data.getBoolean("isUpdatingState", false)) {
            lockWallpaperData.mShowFlags = 6;
            lockWallpaperData.mWhich = 3;
            lockWallpaperData.wallpaperComponent = originalWallpaperData.wallpaperComponent;
            lockWallpaperData.connection = originalWallpaperData.connection;
            lockWallpaperData.connection.mWallpaper = lockWallpaperData;
            updateCurrentWallpapers(lockWallpaperData);
            this.mCurrentMultiWallpaper.mSecondWallpaperName = this.mCurrentMultiWallpaper.mWallpaperName;
            this.mCurrentMultiWallpaper.mLockWallpaperName = this.mCurrentMultiWallpaper.mWallpaperName;
            this.mCurrentMultiWallpaper.mWallpaperName = name;
            this.mCurrentState = 12;
            this.mCurrentMultiWallpaper.removeWallpaperData(-2147483646);
            updateHostWallpaperInfo();
            VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W02W11_W12:4 end mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
            return;
        }
        if (data != null && data.getBoolean("isUpdatingFlags", false)) {
            updateEngineForMultiWallpaper(lockWallpaperData);
            return;
        }
        if (reply != null) {
            try {
                reply.sendResult((Bundle) null);
            } catch (RemoteException e) {
                Slog.w("MultiWallpaperController", "Error sending reply to wallpaper before disconnect", e);
            }
        }
        VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W02W11_W12:4 end engine show mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setMultiWallpaperFromW01W02W11_W12$43(ComponentName name, IRemoteCallback reply, MultiWallpaperData wallpaper, Bundle data) {
        WallpaperData wallpaperData = this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true);
        if (data != null && data.getBoolean("isUpdatingState", false)) {
            wallpaperData.mShowFlags = 5;
            wallpaperData.mWhich = 1;
            updateCurrentWallpapers(wallpaperData);
            this.mCurrentMultiWallpaper.mLockWallpaperName = name;
            this.mCurrentState = 10;
            updateHostWallpaperInfo();
            VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W02W11_W12:5 end mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
            return;
        }
        if (data != null && data.getBoolean("isUpdatingFlags", false)) {
            updateEngineForMultiWallpaper(wallpaperData);
            return;
        }
        if (reply != null) {
            try {
                reply.sendResult((Bundle) null);
            } catch (RemoteException e) {
                Slog.w("MultiWallpaperController", "Error sending reply to wallpaper before disconnect", e);
            }
        }
        VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W02W11_W12:5 end engine show mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setMultiWallpaperFromW01W02W11_W12$44(WallpaperData originalWallpaperData, ComponentName name, IRemoteCallback reply, MultiWallpaperData wallpaper, Bundle data) {
        WallpaperData secondWallpaperData = this.mCurrentMultiWallpaper.getSecondWallpaperDataOrCreate(true);
        if (data != null && data.getBoolean("isUpdatingState", false)) {
            secondWallpaperData.mShowFlags = 4;
            secondWallpaperData.mWhich = -2147483647;
            secondWallpaperData.wallpaperComponent = originalWallpaperData.wallpaperComponent;
            secondWallpaperData.connection = originalWallpaperData.connection;
            secondWallpaperData.connection.mWallpaper = secondWallpaperData;
            updateCurrentWallpapers(secondWallpaperData);
            this.mCurrentMultiWallpaper.mSecondWallpaperName = this.mCurrentMultiWallpaper.mWallpaperName;
            this.mCurrentMultiWallpaper.mWallpaperName = name;
            this.mCurrentMultiWallpaper.mLockWallpaperName = name;
            this.mCurrentMultiWallpaper.removeWallpaperData(1073741826);
            this.mCurrentState = 8;
            updateHostWallpaperInfo();
            VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W02W11_W12:6 end mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
            return;
        }
        if (data != null && data.getBoolean("isUpdatingFlags", false)) {
            updateEngineForMultiWallpaper(secondWallpaperData);
            return;
        }
        if (reply != null) {
            try {
                reply.sendResult((Bundle) null);
            } catch (RemoteException e) {
                Slog.w("MultiWallpaperController", "Error sending reply to wallpaper before disconnect", e);
            }
        }
        VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W02W11_W12:6 end engine show mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setMultiWallpaperFromW01W02W11_W12$45(ComponentName name, IRemoteCallback reply, MultiWallpaperData wallpaper, Bundle data) {
        WallpaperData wallpaperData = this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true);
        if (data != null && data.getBoolean("isUpdatingState", false)) {
            wallpaperData.mShowFlags = 3;
            wallpaperData.mWhich = 1073741827;
            updateCurrentWallpapers(wallpaperData);
            this.mCurrentMultiWallpaper.mSecondWallpaperName = name;
            this.mCurrentState = 8;
            updateHostWallpaperInfo();
            VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W11W12_W02:7 end mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
            return;
        }
        if (data != null && data.getBoolean("isUpdatingFlags", false)) {
            updateEngineForMultiWallpaper(wallpaperData);
            return;
        }
        if (reply != null) {
            try {
                reply.sendResult((Bundle) null);
            } catch (RemoteException e) {
                Slog.w("MultiWallpaperController", "Error sending reply to wallpaper before disconnect", e);
            }
        }
        VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W11W12_W02:7 end engine show mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setMultiWallpaperFromW01W02W11_W12$46(ComponentName name, IRemoteCallback reply, MultiWallpaperData wallpaper, Bundle data) {
        if (data != null && data.getBoolean("isUpdatingState", false)) {
            this.mCurrentMultiWallpaper.mSecondLockWallpaperName = name;
            this.mCurrentState = 6;
            updateHostWallpaperInfo();
            VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W02W11_W12:8 end mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
            return;
        }
        if ((data == null || !data.getBoolean("isUpdatingFlags", false)) && reply != null) {
            try {
                reply.sendResult((Bundle) null);
            } catch (RemoteException e) {
                Slog.w("MultiWallpaperController", "Error sending reply to wallpaper before disconnect", e);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setMultiWallpaperFromW01W02W11_W12$47(ComponentName name, IRemoteCallback reply, MultiWallpaperData wallpaper, Bundle data) {
        WallpaperData wallpaperData = this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true);
        if (data != null && data.getBoolean("isUpdatingState", false)) {
            wallpaperData.mShowFlags = 3;
            wallpaperData.mWhich = 1073741827;
            updateCurrentWallpapers(wallpaperData);
            this.mCurrentMultiWallpaper.removeWallpaperData(-2147483646);
            this.mCurrentMultiWallpaper.mSecondWallpaperName = name;
            this.mCurrentMultiWallpaper.mSecondLockWallpaperName = name;
            this.mCurrentState = 3;
            updateHostWallpaperInfo();
            VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W11W12_W02:6 end mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
            return;
        }
        if (data != null && data.getBoolean("isUpdatingFlags", false)) {
            updateEngineForMultiWallpaper(wallpaperData);
            return;
        }
        if (reply != null) {
            try {
                reply.sendResult((Bundle) null);
            } catch (RemoteException e) {
                Slog.w("MultiWallpaperController", "Error sending reply to wallpaper before disconnect", e);
            }
        }
        VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W11W12_W02:6 end engine show mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
    }

    public void setMultiWallpaperFromW01W02W12_W11(final ComponentName name, int which, boolean fromImageWallpaper, final IRemoteCallback reply) {
        WallpaperData newWallpaper;
        boolean success = false;
        switch (which) {
            case -2147483647:
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W02W12_W11:7 start");
                newWallpaper = this.mCurrentMultiWallpaper.getSecondWallpaperDataOrCreate(true);
                IRemoteCallback.Stub callback = updateMultiWallpaperData(this.mCurrentMultiWallpaper, new Consumer() { // from class: com.android.server.wallpaper.MultiWallpaperController$$ExternalSyntheticLambda76
                    @Override // com.android.server.wallpaper.MultiWallpaperController.Consumer
                    public final void accept(Object obj, Object obj2) {
                        this.f$0.lambda$setMultiWallpaperFromW01W02W12_W11$53(name, reply, (MultiWallpaperController.MultiWallpaperData) obj, (Bundle) obj2);
                    }
                });
                newWallpaper.mShowFlags = 4;
                newWallpaper.mWhich = -2147483647;
                success = this.mService.bindWallpaperComponentLocked(name, true, false, newWallpaper, callback);
                break;
            case -2147483646:
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W02W12_W11:8 start");
                newWallpaper = this.mCurrentMultiWallpaper.getSecondLockWallpaperDataOrCreate(true);
                IRemoteCallback.Stub callback2 = updateMultiWallpaperData(this.mCurrentMultiWallpaper, new Consumer() { // from class: com.android.server.wallpaper.MultiWallpaperController$$ExternalSyntheticLambda77
                    @Override // com.android.server.wallpaper.MultiWallpaperController.Consumer
                    public final void accept(Object obj, Object obj2) {
                        this.f$0.lambda$setMultiWallpaperFromW01W02W12_W11$54(name, reply, (MultiWallpaperController.MultiWallpaperData) obj, (Bundle) obj2);
                    }
                });
                newWallpaper.mShowFlags = 8;
                newWallpaper.mWhich = -2147483646;
                success = this.mService.bindWallpaperComponentLocked(name, true, false, newWallpaper, callback2);
                break;
            case -2147483645:
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W02W12_W11:9 start");
                new WallpaperData(this.mCurrentMultiWallpaper.getSecondWallpaperDataOrCreate(true));
                newWallpaper = this.mCurrentMultiWallpaper.getSecondWallpaperDataOrCreate(true);
                IRemoteCallback.Stub callback3 = updateMultiWallpaperData(this.mCurrentMultiWallpaper, new Consumer() { // from class: com.android.server.wallpaper.MultiWallpaperController$$ExternalSyntheticLambda78
                    @Override // com.android.server.wallpaper.MultiWallpaperController.Consumer
                    public final void accept(Object obj, Object obj2) {
                        this.f$0.lambda$setMultiWallpaperFromW01W02W12_W11$55(name, reply, (MultiWallpaperController.MultiWallpaperData) obj, (Bundle) obj2);
                    }
                });
                newWallpaper.mShowFlags = 12;
                newWallpaper.mWhich = -2147483633;
                success = this.mService.bindWallpaperComponentLocked(name, true, false, newWallpaper, callback3);
                break;
            case 1:
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W02W12_W11:1 start");
                final WallpaperData originalWallpaperData = new WallpaperData(this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true));
                newWallpaper = this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true);
                IRemoteCallback.Stub callback4 = updateMultiWallpaperData(this.mCurrentMultiWallpaper, new Consumer() { // from class: com.android.server.wallpaper.MultiWallpaperController$$ExternalSyntheticLambda71
                    @Override // com.android.server.wallpaper.MultiWallpaperController.Consumer
                    public final void accept(Object obj, Object obj2) {
                        this.f$0.lambda$setMultiWallpaperFromW01W02W12_W11$48(originalWallpaperData, name, reply, (MultiWallpaperController.MultiWallpaperData) obj, (Bundle) obj2);
                    }
                });
                newWallpaper.mShowFlags = 5;
                newWallpaper.mWhich = 1;
                success = this.mService.bindWallpaperComponentLocked(name, true, false, newWallpaper, callback4);
                break;
            case 2:
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W02W12_W11:2 start");
                newWallpaper = this.mCurrentMultiWallpaper.getLockWallpaperDataOrCreate(true);
                IRemoteCallback.Stub callback5 = updateMultiWallpaperData(this.mCurrentMultiWallpaper, new Consumer() { // from class: com.android.server.wallpaper.MultiWallpaperController$$ExternalSyntheticLambda72
                    @Override // com.android.server.wallpaper.MultiWallpaperController.Consumer
                    public final void accept(Object obj, Object obj2) {
                        this.f$0.lambda$setMultiWallpaperFromW01W02W12_W11$49(name, reply, (MultiWallpaperController.MultiWallpaperData) obj, (Bundle) obj2);
                    }
                });
                newWallpaper.mShowFlags = 10;
                newWallpaper.mWhich = 2;
                success = this.mService.bindWallpaperComponentLocked(name, true, false, newWallpaper, callback5);
                break;
            case 3:
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W02W12_W11:3 start");
                WallpaperData newWallpaper2 = this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true);
                success = bindWallpaperComponentForAllScreen(name, reply);
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W02W12_W11:3 end");
                newWallpaper = newWallpaper2;
                break;
            case 1073741825:
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W02W12_W11:4 start");
                final WallpaperData originalWallpaperData2 = new WallpaperData(this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true));
                newWallpaper = this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true);
                IRemoteCallback.Stub callback6 = updateMultiWallpaperData(this.mCurrentMultiWallpaper, new Consumer() { // from class: com.android.server.wallpaper.MultiWallpaperController$$ExternalSyntheticLambda73
                    @Override // com.android.server.wallpaper.MultiWallpaperController.Consumer
                    public final void accept(Object obj, Object obj2) {
                        this.f$0.lambda$setMultiWallpaperFromW01W02W12_W11$50(originalWallpaperData2, name, reply, (MultiWallpaperController.MultiWallpaperData) obj, (Bundle) obj2);
                    }
                });
                newWallpaper.mShowFlags = 1;
                newWallpaper.mWhich = 1073741825;
                success = this.mService.bindWallpaperComponentLocked(name, true, false, newWallpaper, callback6);
                break;
            case 1073741826:
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W02W12_W11:5 start");
                newWallpaper = this.mCurrentMultiWallpaper.getLockWallpaperDataOrCreate(true);
                IRemoteCallback.Stub callback7 = updateMultiWallpaperData(this.mCurrentMultiWallpaper, new Consumer() { // from class: com.android.server.wallpaper.MultiWallpaperController$$ExternalSyntheticLambda74
                    @Override // com.android.server.wallpaper.MultiWallpaperController.Consumer
                    public final void accept(Object obj, Object obj2) {
                        this.f$0.lambda$setMultiWallpaperFromW01W02W12_W11$51(name, reply, (MultiWallpaperController.MultiWallpaperData) obj, (Bundle) obj2);
                    }
                });
                newWallpaper.mShowFlags = 2;
                newWallpaper.mWhich = 1073741826;
                success = this.mService.bindWallpaperComponentLocked(name, true, false, newWallpaper, callback7);
                break;
            case 1073741827:
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W02W12_W11:6 start");
                final WallpaperData originalWallpaperData3 = new WallpaperData(this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true));
                newWallpaper = this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true);
                IRemoteCallback.Stub callback8 = updateMultiWallpaperData(this.mCurrentMultiWallpaper, new Consumer() { // from class: com.android.server.wallpaper.MultiWallpaperController$$ExternalSyntheticLambda75
                    @Override // com.android.server.wallpaper.MultiWallpaperController.Consumer
                    public final void accept(Object obj, Object obj2) {
                        this.f$0.lambda$setMultiWallpaperFromW01W02W12_W11$52(originalWallpaperData3, name, reply, (MultiWallpaperController.MultiWallpaperData) obj, (Bundle) obj2);
                    }
                });
                newWallpaper.mShowFlags = 3;
                newWallpaper.mWhich = 1073741827;
                success = this.mService.bindWallpaperComponentLocked(name, true, false, newWallpaper, callback8);
                break;
            default:
                WallpaperData newWallpaper3 = this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true);
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W11W12_W02 error.");
                newWallpaper = newWallpaper3;
                break;
        }
        if (success && !fromImageWallpaper) {
            finishBindWallpaperComponent(newWallpaper, name);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setMultiWallpaperFromW01W02W12_W11$48(WallpaperData originalWallpaperData, ComponentName name, IRemoteCallback reply, MultiWallpaperData wallpaper, Bundle data) {
        WallpaperData lockWallpaperData = this.mCurrentMultiWallpaper.getLockWallpaperDataOrCreate(true);
        if (data != null && data.getBoolean("isUpdatingState", false)) {
            lockWallpaperData.mShowFlags = 10;
            lockWallpaperData.mWhich = 2;
            lockWallpaperData.wallpaperComponent = originalWallpaperData.wallpaperComponent;
            lockWallpaperData.connection = originalWallpaperData.connection;
            lockWallpaperData.connection.mWallpaper = lockWallpaperData;
            updateCurrentWallpapers(lockWallpaperData);
            this.mCurrentMultiWallpaper.removeWallpaperData(-2147483647);
            this.mCurrentMultiWallpaper.mWallpaperName = name;
            this.mCurrentMultiWallpaper.mSecondWallpaperName = name;
            this.mCurrentState = 9;
            updateHostWallpaperInfo();
            VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W02W12_W11:1 end mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
            return;
        }
        if (data != null && data.getBoolean("isUpdatingFlags", false)) {
            updateEngineForMultiWallpaper(lockWallpaperData);
            return;
        }
        if (reply != null) {
            try {
                reply.sendResult((Bundle) null);
            } catch (RemoteException e) {
                Slog.w("MultiWallpaperController", "Error sending reply to wallpaper before disconnect", e);
            }
        }
        VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W02W12_W11:1 end engine show mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setMultiWallpaperFromW01W02W12_W11$49(ComponentName name, IRemoteCallback reply, MultiWallpaperData wallpaper, Bundle data) {
        WallpaperData wallpaperData = this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true);
        if (data != null && data.getBoolean("isUpdatingState", false)) {
            wallpaperData.mShowFlags = 1;
            wallpaperData.mWhich = 1073741825;
            updateCurrentWallpapers(wallpaperData);
            this.mCurrentMultiWallpaper.mLockWallpaperName = name;
            this.mCurrentMultiWallpaper.mSecondLockWallpaperName = name;
            this.mCurrentState = 11;
            updateHostWallpaperInfo();
            VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W02W12_W11:2 end mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
            return;
        }
        if (data != null && data.getBoolean("isUpdatingFlags", false)) {
            updateEngineForMultiWallpaper(wallpaperData);
            return;
        }
        if (reply != null) {
            try {
                reply.sendResult((Bundle) null);
            } catch (RemoteException e) {
                Slog.w("MultiWallpaperController", "Error sending reply to wallpaper before disconnect", e);
            }
        }
        VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W02W12_W11:2 end engine show mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setMultiWallpaperFromW01W02W12_W11$50(WallpaperData originalWallpaperData, ComponentName name, IRemoteCallback reply, MultiWallpaperData wallpaper, Bundle data) {
        WallpaperData lockWallpaperData = this.mCurrentMultiWallpaper.getLockWallpaperDataOrCreate(true);
        if (data != null && data.getBoolean("isUpdatingState", false)) {
            lockWallpaperData.wallpaperId = originalWallpaperData.wallpaperId;
            lockWallpaperData.mShowFlags = 10;
            lockWallpaperData.mWhich = 2;
            lockWallpaperData.wallpaperComponent = originalWallpaperData.wallpaperComponent;
            lockWallpaperData.connection = originalWallpaperData.connection;
            lockWallpaperData.connection.mWallpaper = lockWallpaperData;
            updateCurrentWallpapers(lockWallpaperData);
            this.mCurrentMultiWallpaper.mWallpaperName = name;
            this.mCurrentState = 11;
            updateHostWallpaperInfo();
            VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W02W12_W11:4 end mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
            return;
        }
        if (data != null && data.getBoolean("isUpdatingFlags", false)) {
            updateEngineForMultiWallpaper(lockWallpaperData);
            return;
        }
        if (reply != null) {
            try {
                reply.sendResult((Bundle) null);
            } catch (RemoteException e) {
                Slog.w("MultiWallpaperController", "Error sending reply to wallpaper before disconnect", e);
            }
        }
        VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W02W12_W11:4 end engine show mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setMultiWallpaperFromW01W02W12_W11$51(ComponentName name, IRemoteCallback reply, MultiWallpaperData wallpaper, Bundle data) {
        WallpaperData wallpaperData = this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true);
        if (data != null && data.getBoolean("isUpdatingState", false)) {
            wallpaperData.mShowFlags = 9;
            wallpaperData.mWhich = 9;
            updateCurrentWallpapers(wallpaperData);
            this.mCurrentMultiWallpaper.mLockWallpaperName = name;
            this.mCurrentState = 14;
            updateHostWallpaperInfo();
            VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W02W12_W11:5 end mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
            return;
        }
        if (data != null && data.getBoolean("isUpdatingFlags", false)) {
            updateEngineForMultiWallpaper(wallpaperData);
            return;
        }
        if (reply != null) {
            try {
                reply.sendResult((Bundle) null);
            } catch (RemoteException e) {
                Slog.w("MultiWallpaperController", "Error sending reply to wallpaper before disconnect", e);
            }
        }
        VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W02W12_W11:5 end engine show mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setMultiWallpaperFromW01W02W12_W11$52(WallpaperData originalWallpaperData, ComponentName name, IRemoteCallback reply, MultiWallpaperData wallpaper, Bundle data) {
        WallpaperData secondLockWallpaperData = this.mCurrentMultiWallpaper.getSecondLockWallpaperDataOrCreate(true);
        if (data != null && data.getBoolean("isUpdatingState", false)) {
            secondLockWallpaperData.mShowFlags = 8;
            secondLockWallpaperData.mWhich = -2147483646;
            secondLockWallpaperData.wallpaperComponent = originalWallpaperData.wallpaperComponent;
            secondLockWallpaperData.connection = originalWallpaperData.connection;
            secondLockWallpaperData.connection.mWallpaper = secondLockWallpaperData;
            updateCurrentWallpapers(secondLockWallpaperData);
            this.mCurrentMultiWallpaper.mSecondLockWallpaperName = this.mCurrentMultiWallpaper.mWallpaperName;
            this.mCurrentMultiWallpaper.mWallpaperName = name;
            this.mCurrentMultiWallpaper.mLockWallpaperName = name;
            this.mCurrentMultiWallpaper.removeWallpaperData(1073741826);
            this.mCurrentState = 8;
            updateHostWallpaperInfo();
            VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W02W12_W11:6 end mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
            return;
        }
        if (data != null && data.getBoolean("isUpdatingFlags", false)) {
            updateEngineForMultiWallpaper(secondLockWallpaperData);
            return;
        }
        if (reply != null) {
            try {
                reply.sendResult((Bundle) null);
            } catch (RemoteException e) {
                Slog.w("MultiWallpaperController", "Error sending reply to wallpaper before disconnect", e);
            }
        }
        VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W02W12_W11:6 end engine show mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setMultiWallpaperFromW01W02W12_W11$53(ComponentName name, IRemoteCallback reply, MultiWallpaperData wallpaper, Bundle data) {
        if (data != null && data.getBoolean("isUpdatingState", false)) {
            this.mCurrentMultiWallpaper.mSecondWallpaperName = name;
            this.mCurrentState = 7;
            updateHostWallpaperInfo();
            VSlog.d("MultiWallpaperController", "setMultiWallpaper W01_W02_W11_W12:7 end mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
            return;
        }
        if ((data == null || !data.getBoolean("isUpdatingFlags", false)) && reply != null) {
            try {
                reply.sendResult((Bundle) null);
            } catch (RemoteException e) {
                Slog.w("MultiWallpaperController", "Error sending reply to wallpaper before disconnect", e);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setMultiWallpaperFromW01W02W12_W11$54(ComponentName name, IRemoteCallback reply, MultiWallpaperData wallpaper, Bundle data) {
        WallpaperData wallpaperData = this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true);
        if (data != null && data.getBoolean("isUpdatingState", false)) {
            wallpaperData.mShowFlags = 3;
            wallpaperData.mWhich = 1073741827;
            updateCurrentWallpapers(wallpaperData);
            this.mCurrentMultiWallpaper.mSecondLockWallpaperName = name;
            this.mCurrentState = 8;
            updateHostWallpaperInfo();
            VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W02W12_W11:8 end mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
            return;
        }
        if (data != null && data.getBoolean("isUpdatingFlags", false)) {
            updateEngineForMultiWallpaper(wallpaperData);
            return;
        }
        if (reply != null) {
            try {
                reply.sendResult((Bundle) null);
            } catch (RemoteException e) {
                Slog.w("MultiWallpaperController", "Error sending reply to wallpaper before disconnect", e);
            }
        }
        VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W02W12_W11:8 end engine show mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setMultiWallpaperFromW01W02W12_W11$55(ComponentName name, IRemoteCallback reply, MultiWallpaperData wallpaper, Bundle data) {
        WallpaperData wallpaperData = this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true);
        if (data != null && data.getBoolean("isUpdatingState", false)) {
            wallpaperData.mShowFlags = 3;
            wallpaperData.mWhich = 1073741827;
            updateCurrentWallpapers(wallpaperData);
            this.mCurrentMultiWallpaper.removeWallpaperData(1073741826);
            this.mCurrentMultiWallpaper.mSecondWallpaperName = name;
            this.mCurrentMultiWallpaper.mSecondLockWallpaperName = name;
            this.mCurrentState = 5;
            updateHostWallpaperInfo();
            VSlog.d("MultiWallpaperController", "setMultiWallpaper W01_W02W11W12:9 end mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
            return;
        }
        if (data != null && data.getBoolean("isUpdatingFlags", false)) {
            updateEngineForMultiWallpaper(wallpaperData);
            return;
        }
        if (reply != null) {
            try {
                reply.sendResult((Bundle) null);
            } catch (RemoteException e) {
                Slog.w("MultiWallpaperController", "Error sending reply to wallpaper before disconnect", e);
            }
        }
        VSlog.d("MultiWallpaperController", "setMultiWallpaper W01_W02W11W12:9 end engine show mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
    }

    public void setMultiWallpaperFromW01W02_W11_W12(final ComponentName name, int which, boolean fromImageWallpaper, final IRemoteCallback reply) {
        WallpaperData newWallpaper;
        boolean success = false;
        switch (which) {
            case -2147483647:
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W02_W11_W12:7 start");
                newWallpaper = this.mCurrentMultiWallpaper.getSecondWallpaperDataOrCreate(true);
                IRemoteCallback.Stub callback = updateMultiWallpaperData(this.mCurrentMultiWallpaper, new Consumer() { // from class: com.android.server.wallpaper.MultiWallpaperController$$ExternalSyntheticLambda29
                    @Override // com.android.server.wallpaper.MultiWallpaperController.Consumer
                    public final void accept(Object obj, Object obj2) {
                        this.f$0.lambda$setMultiWallpaperFromW01W02_W11_W12$61(name, reply, (MultiWallpaperController.MultiWallpaperData) obj, (Bundle) obj2);
                    }
                });
                newWallpaper.mShowFlags = 4;
                newWallpaper.mWhich = -2147483647;
                success = this.mService.bindWallpaperComponentLocked(name, true, false, newWallpaper, callback);
                break;
            case -2147483646:
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W02_W11_W12:8 start");
                newWallpaper = this.mCurrentMultiWallpaper.getSecondLockWallpaperDataOrCreate(true);
                IRemoteCallback.Stub callback2 = updateMultiWallpaperData(this.mCurrentMultiWallpaper, new Consumer() { // from class: com.android.server.wallpaper.MultiWallpaperController$$ExternalSyntheticLambda30
                    @Override // com.android.server.wallpaper.MultiWallpaperController.Consumer
                    public final void accept(Object obj, Object obj2) {
                        this.f$0.lambda$setMultiWallpaperFromW01W02_W11_W12$62(name, reply, (MultiWallpaperController.MultiWallpaperData) obj, (Bundle) obj2);
                    }
                });
                newWallpaper.mShowFlags = 8;
                newWallpaper.mWhich = -2147483646;
                success = this.mService.bindWallpaperComponentLocked(name, true, false, newWallpaper, callback2);
                break;
            case -2147483645:
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W02_W11_W12:9 start");
                newWallpaper = this.mCurrentMultiWallpaper.getSecondWallpaperDataOrCreate(true);
                IRemoteCallback.Stub callback3 = updateMultiWallpaperData(this.mCurrentMultiWallpaper, new Consumer() { // from class: com.android.server.wallpaper.MultiWallpaperController$$ExternalSyntheticLambda31
                    @Override // com.android.server.wallpaper.MultiWallpaperController.Consumer
                    public final void accept(Object obj, Object obj2) {
                        this.f$0.lambda$setMultiWallpaperFromW01W02_W11_W12$63(name, reply, (MultiWallpaperController.MultiWallpaperData) obj, (Bundle) obj2);
                    }
                });
                newWallpaper.mShowFlags = 12;
                newWallpaper.mWhich = -2147483633;
                success = this.mService.bindWallpaperComponentLocked(name, true, false, newWallpaper, callback3);
                break;
            case 1:
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W02_W11_W12:1 start");
                final WallpaperData originalWallpaperData = new WallpaperData(this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true));
                WallpaperData newWallpaper2 = this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true);
                IRemoteCallback.Stub callback4 = updateMultiWallpaperData(this.mCurrentMultiWallpaper, new Consumer() { // from class: com.android.server.wallpaper.MultiWallpaperController$$ExternalSyntheticLambda24
                    @Override // com.android.server.wallpaper.MultiWallpaperController.Consumer
                    public final void accept(Object obj, Object obj2) {
                        this.f$0.lambda$setMultiWallpaperFromW01W02_W11_W12$56(originalWallpaperData, name, reply, (MultiWallpaperController.MultiWallpaperData) obj, (Bundle) obj2);
                    }
                });
                newWallpaper2.mShowFlags = 5;
                newWallpaper2.mWhich = 1;
                success = this.mService.bindWallpaperComponentLocked(name, true, false, newWallpaper2, callback4);
                newWallpaper = newWallpaper2;
                break;
            case 2:
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W02_W11_W12:2 start");
                WallpaperData newWallpaper3 = this.mCurrentMultiWallpaper.getLockWallpaperDataOrCreate(true);
                IRemoteCallback.Stub callback5 = updateMultiWallpaperData(this.mCurrentMultiWallpaper, new Consumer() { // from class: com.android.server.wallpaper.MultiWallpaperController$$ExternalSyntheticLambda25
                    @Override // com.android.server.wallpaper.MultiWallpaperController.Consumer
                    public final void accept(Object obj, Object obj2) {
                        this.f$0.lambda$setMultiWallpaperFromW01W02_W11_W12$57(name, reply, (MultiWallpaperController.MultiWallpaperData) obj, (Bundle) obj2);
                    }
                });
                newWallpaper3.mShowFlags = 10;
                newWallpaper3.mWhich = 2;
                success = this.mService.bindWallpaperComponentLocked(name, true, false, newWallpaper3, callback5);
                newWallpaper = newWallpaper3;
                break;
            case 3:
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W02_W11_W12:3 start");
                newWallpaper = this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true);
                success = bindWallpaperComponentForAllScreen(name, reply);
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W02_W11_W12:3 end");
                break;
            case 1073741825:
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W02_W11_W12:4 start");
                final WallpaperData originalWallpaperData2 = new WallpaperData(this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true));
                WallpaperData newWallpaper4 = this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true);
                IRemoteCallback.Stub callback6 = updateMultiWallpaperData(this.mCurrentMultiWallpaper, new Consumer() { // from class: com.android.server.wallpaper.MultiWallpaperController$$ExternalSyntheticLambda26
                    @Override // com.android.server.wallpaper.MultiWallpaperController.Consumer
                    public final void accept(Object obj, Object obj2) {
                        this.f$0.lambda$setMultiWallpaperFromW01W02_W11_W12$58(originalWallpaperData2, name, reply, (MultiWallpaperController.MultiWallpaperData) obj, (Bundle) obj2);
                    }
                });
                newWallpaper4.mShowFlags = 1;
                newWallpaper4.mWhich = 1073741825;
                success = this.mService.bindWallpaperComponentLocked(name, true, false, newWallpaper4, callback6);
                newWallpaper = newWallpaper4;
                break;
            case 1073741826:
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W02_W11_W12:5 start");
                WallpaperData newWallpaper5 = this.mCurrentMultiWallpaper.getLockWallpaperDataOrCreate(true);
                IRemoteCallback.Stub callback7 = updateMultiWallpaperData(this.mCurrentMultiWallpaper, new Consumer() { // from class: com.android.server.wallpaper.MultiWallpaperController$$ExternalSyntheticLambda27
                    @Override // com.android.server.wallpaper.MultiWallpaperController.Consumer
                    public final void accept(Object obj, Object obj2) {
                        this.f$0.lambda$setMultiWallpaperFromW01W02_W11_W12$59(name, reply, (MultiWallpaperController.MultiWallpaperData) obj, (Bundle) obj2);
                    }
                });
                newWallpaper5.mShowFlags = 2;
                newWallpaper5.mWhich = 1073741826;
                success = this.mService.bindWallpaperComponentLocked(name, true, false, newWallpaper5, callback7);
                newWallpaper = newWallpaper5;
                break;
            case 1073741827:
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W02_W11_W12:6 start");
                newWallpaper = this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true);
                IRemoteCallback.Stub callback8 = updateMultiWallpaperData(this.mCurrentMultiWallpaper, new Consumer() { // from class: com.android.server.wallpaper.MultiWallpaperController$$ExternalSyntheticLambda28
                    @Override // com.android.server.wallpaper.MultiWallpaperController.Consumer
                    public final void accept(Object obj, Object obj2) {
                        this.f$0.lambda$setMultiWallpaperFromW01W02_W11_W12$60(name, reply, (MultiWallpaperController.MultiWallpaperData) obj, (Bundle) obj2);
                    }
                });
                newWallpaper.mShowFlags = 3;
                newWallpaper.mWhich = 1073741827;
                success = this.mService.bindWallpaperComponentLocked(name, true, false, newWallpaper, callback8);
                break;
            default:
                newWallpaper = this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true);
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W11W12_W02 error.");
                break;
        }
        if (success && !fromImageWallpaper) {
            finishBindWallpaperComponent(newWallpaper, name);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setMultiWallpaperFromW01W02_W11_W12$56(WallpaperData originalWallpaperData, ComponentName name, IRemoteCallback reply, MultiWallpaperData wallpaper, Bundle data) {
        WallpaperData lockWallpaperData = this.mCurrentMultiWallpaper.getLockWallpaperDataOrCreate(true);
        if (data != null && data.getBoolean("isUpdatingState", false)) {
            lockWallpaperData.mShowFlags = 10;
            lockWallpaperData.mWhich = 2;
            lockWallpaperData.wallpaperComponent = originalWallpaperData.wallpaperComponent;
            lockWallpaperData.connection = originalWallpaperData.connection;
            lockWallpaperData.connection.mWallpaper = lockWallpaperData;
            updateCurrentWallpapers(lockWallpaperData);
            this.mCurrentMultiWallpaper.removeWallpaperData(-2147483647);
            this.mCurrentMultiWallpaper.mWallpaperName = name;
            this.mCurrentMultiWallpaper.mSecondWallpaperName = name;
            this.mCurrentState = 10;
            updateHostWallpaperInfo();
            VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W02_W11_W12:1 end mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
            return;
        }
        if (data != null && data.getBoolean("isUpdatingFlags", false)) {
            updateEngineForMultiWallpaper(lockWallpaperData);
            return;
        }
        if (reply != null) {
            try {
                reply.sendResult((Bundle) null);
            } catch (RemoteException e) {
                Slog.w("MultiWallpaperController", "Error sending reply to wallpaper before disconnect", e);
            }
        }
        VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W02_W11_W12:1 end engine show mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setMultiWallpaperFromW01W02_W11_W12$57(ComponentName name, IRemoteCallback reply, MultiWallpaperData wallpaper, Bundle data) {
        WallpaperData wallpaperData = this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true);
        if (data != null && data.getBoolean("isUpdatingState", false)) {
            wallpaperData.mShowFlags = 1;
            wallpaperData.mWhich = 1073741825;
            updateCurrentWallpapers(wallpaperData);
            this.mCurrentMultiWallpaper.removeWallpaperData(-2147483646);
            this.mCurrentMultiWallpaper.mLockWallpaperName = name;
            this.mCurrentMultiWallpaper.mSecondLockWallpaperName = name;
            this.mCurrentState = 11;
            updateHostWallpaperInfo();
            VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W02_W11_W12:2 end mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
            return;
        }
        if (data != null && data.getBoolean("isUpdatingFlags", false)) {
            updateEngineForMultiWallpaper(wallpaperData);
            return;
        }
        if (reply != null) {
            try {
                reply.sendResult((Bundle) null);
            } catch (RemoteException e) {
                Slog.w("MultiWallpaperController", "Error sending reply to wallpaper before disconnect", e);
            }
        }
        VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W02_W11_W12:2 end engine show mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setMultiWallpaperFromW01W02_W11_W12$58(WallpaperData originalWallpaperData, ComponentName name, IRemoteCallback reply, MultiWallpaperData wallpaper, Bundle data) {
        WallpaperData lockWallpaperData = this.mCurrentMultiWallpaper.getLockWallpaperDataOrCreate(true);
        if (data != null && data.getBoolean("isUpdatingState", false)) {
            lockWallpaperData.mShowFlags = 2;
            lockWallpaperData.mWhich = 1073741826;
            lockWallpaperData.wallpaperComponent = originalWallpaperData.wallpaperComponent;
            lockWallpaperData.connection = originalWallpaperData.connection;
            lockWallpaperData.connection.mWallpaper = lockWallpaperData;
            updateCurrentWallpapers(lockWallpaperData);
            this.mCurrentMultiWallpaper.mLockWallpaperName = this.mCurrentMultiWallpaper.mWallpaperName;
            this.mCurrentMultiWallpaper.mWallpaperName = name;
            this.mCurrentState = 15;
            updateHostWallpaperInfo();
            VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W11W12_W02:4 end mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
            return;
        }
        if (data != null && data.getBoolean("isUpdatingFlags", false)) {
            updateEngineForMultiWallpaper(lockWallpaperData);
            return;
        }
        if (reply != null) {
            try {
                reply.sendResult((Bundle) null);
            } catch (RemoteException e) {
                Slog.w("MultiWallpaperController", "Error sending reply to wallpaper before disconnect", e);
            }
        }
        VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W11W12_W02:4 end engine show mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setMultiWallpaperFromW01W02_W11_W12$59(ComponentName name, IRemoteCallback reply, MultiWallpaperData wallpaper, Bundle data) {
        WallpaperData wallpaperData = this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true);
        if (data != null && data.getBoolean("isUpdatingState", false)) {
            wallpaperData.mShowFlags = 1;
            wallpaperData.mWhich = 1073741825;
            updateCurrentWallpapers(wallpaperData);
            this.mCurrentMultiWallpaper.mLockWallpaperName = name;
            this.mCurrentState = 15;
            updateHostWallpaperInfo();
            VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W02_W11_W12:5 end mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
            return;
        }
        if (data != null && data.getBoolean("isUpdatingFlags", false)) {
            updateEngineForMultiWallpaper(wallpaperData);
        } else if (reply != null) {
            try {
                reply.sendResult((Bundle) null);
            } catch (RemoteException e) {
                Slog.w("MultiWallpaperController", "Error sending reply to wallpaper before disconnect", e);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setMultiWallpaperFromW01W02_W11_W12$60(ComponentName name, IRemoteCallback reply, MultiWallpaperData wallpaper, Bundle data) {
        if (data != null && data.getBoolean("isUpdatingState", false)) {
            this.mCurrentMultiWallpaper.mWallpaperName = name;
            this.mCurrentMultiWallpaper.mLockWallpaperName = name;
            this.mCurrentState = 8;
            updateHostWallpaperInfo();
            VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W02_W11_W12:6 end mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
            return;
        }
        if ((data == null || !data.getBoolean("isUpdatingFlags", false)) && reply != null) {
            try {
                reply.sendResult((Bundle) null);
            } catch (RemoteException e) {
                Slog.w("MultiWallpaperController", "Error sending reply to wallpaper before disconnect", e);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setMultiWallpaperFromW01W02_W11_W12$61(ComponentName name, IRemoteCallback reply, MultiWallpaperData wallpaper, Bundle data) {
        if (data != null && data.getBoolean("isUpdatingState", false)) {
            this.mCurrentMultiWallpaper.mSecondWallpaperName = name;
            this.mCurrentState = 8;
            updateHostWallpaperInfo();
            VSlog.d("MultiWallpaperController", "setMultiWallpaper W01_W02_W11_W12:7 end mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
            return;
        }
        if ((data == null || !data.getBoolean("isUpdatingFlags", false)) && reply != null) {
            try {
                reply.sendResult((Bundle) null);
            } catch (RemoteException e) {
                Slog.w("MultiWallpaperController", "Error sending reply to wallpaper before disconnect", e);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setMultiWallpaperFromW01W02_W11_W12$62(ComponentName name, IRemoteCallback reply, MultiWallpaperData wallpaper, Bundle data) {
        if (data != null && data.getBoolean("isUpdatingState", false)) {
            this.mCurrentMultiWallpaper.mSecondLockWallpaperName = name;
            this.mCurrentState = 8;
            updateHostWallpaperInfo();
            VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W02_W11_W12:8 end mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
            return;
        }
        if ((data == null || !data.getBoolean("isUpdatingFlags", false)) && reply != null) {
            try {
                reply.sendResult((Bundle) null);
            } catch (RemoteException e) {
                Slog.w("MultiWallpaperController", "Error sending reply to wallpaper before disconnect", e);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setMultiWallpaperFromW01W02_W11_W12$63(ComponentName name, IRemoteCallback reply, MultiWallpaperData wallpaper, Bundle data) {
        if (data != null && data.getBoolean("isUpdatingState", false)) {
            this.mCurrentMultiWallpaper.removeWallpaperData(-2147483646);
            this.mCurrentMultiWallpaper.mSecondWallpaperName = name;
            this.mCurrentMultiWallpaper.mSecondLockWallpaperName = name;
            this.mCurrentState = 5;
            updateHostWallpaperInfo();
            VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W02_W11_W12:6 end mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
            return;
        }
        if ((data == null || !data.getBoolean("isUpdatingFlags", false)) && reply != null) {
            try {
                reply.sendResult((Bundle) null);
            } catch (RemoteException e) {
                Slog.w("MultiWallpaperController", "Error sending reply to wallpaper before disconnect", e);
            }
        }
    }

    public void setMultiWallpaperFromW01W11_W02W12(final ComponentName name, int which, boolean fromImageWallpaper, final IRemoteCallback reply) {
        WallpaperData newWallpaper;
        boolean success = false;
        switch (which) {
            case -2147483647:
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W11_W02W12:7 start");
                newWallpaper = this.mCurrentMultiWallpaper.getSecondWallpaperDataOrCreate(true);
                IRemoteCallback.Stub callback = updateMultiWallpaperData(this.mCurrentMultiWallpaper, new Consumer() { // from class: com.android.server.wallpaper.MultiWallpaperController$$ExternalSyntheticLambda124
                    @Override // com.android.server.wallpaper.MultiWallpaperController.Consumer
                    public final void accept(Object obj, Object obj2) {
                        this.f$0.lambda$setMultiWallpaperFromW01W11_W02W12$69(name, reply, (MultiWallpaperController.MultiWallpaperData) obj, (Bundle) obj2);
                    }
                });
                newWallpaper.mShowFlags = 4;
                newWallpaper.mWhich = -2147483647;
                success = this.mService.bindWallpaperComponentLocked(name, true, false, newWallpaper, callback);
                break;
            case -2147483646:
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W11_W02W12:8 start");
                newWallpaper = this.mCurrentMultiWallpaper.getSecondLockWallpaperDataOrCreate(true);
                IRemoteCallback.Stub callback2 = updateMultiWallpaperData(this.mCurrentMultiWallpaper, new Consumer() { // from class: com.android.server.wallpaper.MultiWallpaperController$$ExternalSyntheticLambda125
                    @Override // com.android.server.wallpaper.MultiWallpaperController.Consumer
                    public final void accept(Object obj, Object obj2) {
                        this.f$0.lambda$setMultiWallpaperFromW01W11_W02W12$70(name, reply, (MultiWallpaperController.MultiWallpaperData) obj, (Bundle) obj2);
                    }
                });
                newWallpaper.mShowFlags = 8;
                newWallpaper.mWhich = -2147483646;
                success = this.mService.bindWallpaperComponentLocked(name, true, false, newWallpaper, callback2);
                break;
            case -2147483645:
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W11_W02W12:9 start");
                newWallpaper = this.mCurrentMultiWallpaper.getSecondWallpaperDataOrCreate(true);
                IRemoteCallback.Stub callback3 = updateMultiWallpaperData(this.mCurrentMultiWallpaper, new Consumer() { // from class: com.android.server.wallpaper.MultiWallpaperController$$ExternalSyntheticLambda126
                    @Override // com.android.server.wallpaper.MultiWallpaperController.Consumer
                    public final void accept(Object obj, Object obj2) {
                        this.f$0.lambda$setMultiWallpaperFromW01W11_W02W12$71(name, reply, (MultiWallpaperController.MultiWallpaperData) obj, (Bundle) obj2);
                    }
                });
                newWallpaper.mShowFlags = 12;
                newWallpaper.mWhich = -2147483645;
                success = this.mService.bindWallpaperComponentLocked(name, true, false, newWallpaper, callback3);
                break;
            case 1:
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W11_W02W12:1 start");
                newWallpaper = this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true);
                IRemoteCallback.Stub callback4 = updateMultiWallpaperData(this.mCurrentMultiWallpaper, new Consumer() { // from class: com.android.server.wallpaper.MultiWallpaperController$$ExternalSyntheticLambda119
                    @Override // com.android.server.wallpaper.MultiWallpaperController.Consumer
                    public final void accept(Object obj, Object obj2) {
                        this.f$0.lambda$setMultiWallpaperFromW01W11_W02W12$64(name, reply, (MultiWallpaperController.MultiWallpaperData) obj, (Bundle) obj2);
                    }
                });
                newWallpaper.mShowFlags = 5;
                newWallpaper.mWhich = 1;
                success = this.mService.bindWallpaperComponentLocked(name, true, false, newWallpaper, callback4);
                break;
            case 2:
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W11_W02W12:2 start");
                newWallpaper = this.mCurrentMultiWallpaper.getLockWallpaperDataOrCreate(true);
                IRemoteCallback.Stub callback5 = updateMultiWallpaperData(this.mCurrentMultiWallpaper, new Consumer() { // from class: com.android.server.wallpaper.MultiWallpaperController$$ExternalSyntheticLambda120
                    @Override // com.android.server.wallpaper.MultiWallpaperController.Consumer
                    public final void accept(Object obj, Object obj2) {
                        this.f$0.lambda$setMultiWallpaperFromW01W11_W02W12$65(name, reply, (MultiWallpaperController.MultiWallpaperData) obj, (Bundle) obj2);
                    }
                });
                newWallpaper.mShowFlags = 10;
                newWallpaper.mWhich = 2;
                success = this.mService.bindWallpaperComponentLocked(name, true, false, newWallpaper, callback5);
                break;
            case 3:
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W11_W02W12:3 start");
                newWallpaper = this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true);
                if (!isImageWallpaper(name) && this.mService.changingToSame(name, newWallpaper)) {
                    newWallpaper.mShowFlags = 15;
                    newWallpaper.mWhich = 3;
                    updateCurrentWallpapers(newWallpaper);
                    this.mCurrentMultiWallpaper.mWallpaperName = name;
                    this.mCurrentMultiWallpaper.mLockWallpaperName = name;
                    this.mCurrentMultiWallpaper.mSecondWallpaperName = name;
                    this.mCurrentMultiWallpaper.mSecondLockWallpaperName = name;
                    if (this.mCurrentMultiWallpaper.getLockWallpaperDataOrCreate(false) != null) {
                        this.mService.detachWallpaperLocked(this.mCurrentMultiWallpaper.getLockWallpaperDataOrCreate(false));
                    }
                    this.mCurrentMultiWallpaper.removeWallpaperData(1073741826);
                    this.mCurrentMultiWallpaper.removeWallpaperData(-2147483647);
                    this.mCurrentMultiWallpaper.removeWallpaperData(-2147483646);
                    this.mCurrentState = 4;
                    updateHostWallpaperInfo();
                    updateEngineForMultiWallpaper(newWallpaper);
                    success = true;
                } else {
                    boolean success2 = bindWallpaperComponentForAllScreen(name, reply);
                    success = success2;
                }
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W02W11W12:3 end mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
                break;
            case 1073741825:
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W11_W02W12:4 start");
                final WallpaperData originalWallpaperData = new WallpaperData(this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true));
                newWallpaper = this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true);
                IRemoteCallback.Stub callback6 = updateMultiWallpaperData(this.mCurrentMultiWallpaper, new Consumer() { // from class: com.android.server.wallpaper.MultiWallpaperController$$ExternalSyntheticLambda121
                    @Override // com.android.server.wallpaper.MultiWallpaperController.Consumer
                    public final void accept(Object obj, Object obj2) {
                        this.f$0.lambda$setMultiWallpaperFromW01W11_W02W12$66(originalWallpaperData, name, reply, (MultiWallpaperController.MultiWallpaperData) obj, (Bundle) obj2);
                    }
                });
                newWallpaper.mShowFlags = 1;
                newWallpaper.mWhich = 1073741825;
                success = this.mService.bindWallpaperComponentLocked(name, true, false, newWallpaper, callback6);
                break;
            case 1073741826:
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W11_W02W12:5 start");
                final WallpaperData originalLockWallpaperData = new WallpaperData(this.mCurrentMultiWallpaper.getLockWallpaperDataOrCreate(true));
                newWallpaper = this.mCurrentMultiWallpaper.getLockWallpaperDataOrCreate(true);
                IRemoteCallback.Stub callback7 = updateMultiWallpaperData(this.mCurrentMultiWallpaper, new Consumer() { // from class: com.android.server.wallpaper.MultiWallpaperController$$ExternalSyntheticLambda122
                    @Override // com.android.server.wallpaper.MultiWallpaperController.Consumer
                    public final void accept(Object obj, Object obj2) {
                        this.f$0.lambda$setMultiWallpaperFromW01W11_W02W12$67(originalLockWallpaperData, name, reply, (MultiWallpaperController.MultiWallpaperData) obj, (Bundle) obj2);
                    }
                });
                newWallpaper.mShowFlags = 2;
                newWallpaper.mWhich = 1073741826;
                success = this.mService.bindWallpaperComponentLocked(name, true, false, newWallpaper, callback7);
                break;
            case 1073741827:
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W11_W02W12:6 start");
                final WallpaperData originalWallpaperData2 = new WallpaperData(this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true));
                final WallpaperData originalLockWallpaperData2 = new WallpaperData(this.mCurrentMultiWallpaper.getLockWallpaperDataOrCreate(true));
                WallpaperData newWallpaper2 = this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true);
                IRemoteCallback.Stub callback8 = updateMultiWallpaperData(this.mCurrentMultiWallpaper, new Consumer() { // from class: com.android.server.wallpaper.MultiWallpaperController$$ExternalSyntheticLambda123
                    @Override // com.android.server.wallpaper.MultiWallpaperController.Consumer
                    public final void accept(Object obj, Object obj2) {
                        this.f$0.lambda$setMultiWallpaperFromW01W11_W02W12$68(originalWallpaperData2, originalLockWallpaperData2, name, reply, (MultiWallpaperController.MultiWallpaperData) obj, (Bundle) obj2);
                    }
                });
                newWallpaper2.mShowFlags = 3;
                newWallpaper2.mWhich = 1073741827;
                success = this.mService.bindWallpaperComponentLocked(name, true, false, newWallpaper2, callback8);
                newWallpaper = newWallpaper2;
                break;
            default:
                newWallpaper = this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true);
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W11W12_W02 error.");
                break;
        }
        if (success && !fromImageWallpaper) {
            finishBindWallpaperComponent(newWallpaper, name);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setMultiWallpaperFromW01W11_W02W12$64(ComponentName name, IRemoteCallback reply, MultiWallpaperData wallpaper, Bundle data) {
        if (data != null && data.getBoolean("isUpdatingState", false)) {
            this.mCurrentMultiWallpaper.mWallpaperName = name;
            this.mCurrentMultiWallpaper.mSecondWallpaperName = name;
            this.mCurrentMultiWallpaper.removeWallpaperData(-2147483647);
            this.mCurrentMultiWallpaper.removeWallpaperData(-2147483646);
            this.mCurrentState = 9;
            updateHostWallpaperInfo();
            VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W11_W02W12:1 end mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
            return;
        }
        if ((data == null || !data.getBoolean("isUpdatingFlags", false)) && reply != null) {
            try {
                reply.sendResult((Bundle) null);
            } catch (RemoteException e) {
                Slog.w("MultiWallpaperController", "Error sending reply to wallpaper before disconnect", e);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setMultiWallpaperFromW01W11_W02W12$65(ComponentName name, IRemoteCallback reply, MultiWallpaperData wallpaper, Bundle data) {
        if (data != null && data.getBoolean("isUpdatingState", false)) {
            this.mCurrentMultiWallpaper.mLockWallpaperName = name;
            this.mCurrentMultiWallpaper.mSecondLockWallpaperName = name;
            this.mCurrentMultiWallpaper.removeWallpaperData(-2147483647);
            this.mCurrentMultiWallpaper.removeWallpaperData(-2147483646);
            this.mCurrentState = 9;
            updateHostWallpaperInfo();
            VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W11_W02W12:2 end mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
            return;
        }
        if ((data == null || !data.getBoolean("isUpdatingFlags", false)) && reply != null) {
            try {
                reply.sendResult((Bundle) null);
            } catch (RemoteException e) {
                Slog.w("MultiWallpaperController", "Error sending reply to wallpaper before disconnect", e);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setMultiWallpaperFromW01W11_W02W12$66(WallpaperData originalWallpaperData, ComponentName name, IRemoteCallback reply, MultiWallpaperData wallpaper, Bundle data) {
        WallpaperData secondWallpaperData = this.mCurrentMultiWallpaper.getSecondWallpaperDataOrCreate(true);
        if (data != null && data.getBoolean("isUpdatingState", false)) {
            secondWallpaperData.mShowFlags = 4;
            secondWallpaperData.mWhich = -2147483647;
            secondWallpaperData.wallpaperComponent = originalWallpaperData.wallpaperComponent;
            secondWallpaperData.connection = originalWallpaperData.connection;
            secondWallpaperData.connection.mWallpaper = secondWallpaperData;
            updateCurrentWallpapers(secondWallpaperData);
            this.mCurrentMultiWallpaper.mSecondWallpaperName = this.mCurrentMultiWallpaper.mWallpaperName;
            this.mCurrentMultiWallpaper.mWallpaperName = name;
            this.mCurrentMultiWallpaper.removeWallpaperData(-2147483646);
            this.mCurrentState = 11;
            updateHostWallpaperInfo();
            VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W11_W02W12:4 end mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
            return;
        }
        if (data != null && data.getBoolean("isUpdatingFlags", false)) {
            updateEngineForMultiWallpaper(secondWallpaperData);
            return;
        }
        if (reply != null) {
            try {
                reply.sendResult((Bundle) null);
            } catch (RemoteException e) {
                Slog.w("MultiWallpaperController", "Error sending reply to wallpaper before disconnect", e);
            }
        }
        VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W11_W02W12:4 end engine show mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setMultiWallpaperFromW01W11_W02W12$67(WallpaperData originalLockWallpaperData, ComponentName name, IRemoteCallback reply, MultiWallpaperData wallpaper, Bundle data) {
        WallpaperData secondLockWallpaperData = this.mCurrentMultiWallpaper.getSecondLockWallpaperDataOrCreate(true);
        if (data != null && data.getBoolean("isUpdatingState", false)) {
            secondLockWallpaperData.mShowFlags = 8;
            secondLockWallpaperData.mWhich = -2147483646;
            secondLockWallpaperData.wallpaperComponent = originalLockWallpaperData.wallpaperComponent;
            secondLockWallpaperData.connection = originalLockWallpaperData.connection;
            secondLockWallpaperData.connection.mWallpaper = secondLockWallpaperData;
            updateCurrentWallpapers(secondLockWallpaperData);
            this.mCurrentMultiWallpaper.mSecondLockWallpaperName = this.mCurrentMultiWallpaper.mLockWallpaperName;
            this.mCurrentMultiWallpaper.mLockWallpaperName = name;
            this.mCurrentMultiWallpaper.removeWallpaperData(-2147483647);
            this.mCurrentState = 10;
            updateHostWallpaperInfo();
            VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W11_W02W12:5 end mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
            return;
        }
        if (data != null && data.getBoolean("isUpdatingFlags", false)) {
            updateEngineForMultiWallpaper(secondLockWallpaperData);
            return;
        }
        if (reply != null) {
            try {
                reply.sendResult((Bundle) null);
            } catch (RemoteException e) {
                Slog.w("MultiWallpaperController", "Error sending reply to wallpaper before disconnect", e);
            }
        }
        VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W11_W02W12:5 end engine show mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setMultiWallpaperFromW01W11_W02W12$68(WallpaperData originalWallpaperData, WallpaperData originalLockWallpaperData, ComponentName name, IRemoteCallback reply, MultiWallpaperData wallpaper, Bundle data) {
        WallpaperData secondWallpaperData = this.mCurrentMultiWallpaper.getSecondWallpaperDataOrCreate(true);
        WallpaperData secondLockWallpaperData = this.mCurrentMultiWallpaper.getSecondLockWallpaperDataOrCreate(true);
        if (data != null && data.getBoolean("isUpdatingState", false)) {
            secondWallpaperData.mShowFlags = 4;
            secondWallpaperData.mWhich = -2147483647;
            secondWallpaperData.wallpaperComponent = originalWallpaperData.wallpaperComponent;
            secondWallpaperData.connection = originalWallpaperData.connection;
            secondWallpaperData.connection.mWallpaper = secondWallpaperData;
            updateCurrentWallpapers(secondWallpaperData);
            secondLockWallpaperData.mShowFlags = 8;
            secondLockWallpaperData.mWhich = -2147483646;
            secondLockWallpaperData.wallpaperComponent = originalLockWallpaperData.wallpaperComponent;
            secondLockWallpaperData.connection = originalLockWallpaperData.connection;
            secondLockWallpaperData.connection.mWallpaper = secondLockWallpaperData;
            updateCurrentWallpapers(secondLockWallpaperData);
            this.mCurrentMultiWallpaper.mSecondWallpaperName = this.mCurrentMultiWallpaper.mWallpaperName;
            this.mCurrentMultiWallpaper.mSecondLockWallpaperName = this.mCurrentMultiWallpaper.mLockWallpaperName;
            this.mCurrentMultiWallpaper.mLockWallpaperName = name;
            this.mCurrentMultiWallpaper.mWallpaperName = name;
            this.mCurrentMultiWallpaper.removeWallpaperData(1073741826);
            this.mCurrentState = 8;
            updateHostWallpaperInfo();
            VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W11_W02W12:6 end mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
            return;
        }
        if (data != null && data.getBoolean("isUpdatingFlags", false)) {
            updateEngineForMultiWallpaper(secondWallpaperData);
            updateEngineForMultiWallpaper(secondLockWallpaperData);
            return;
        }
        if (reply != null) {
            try {
                reply.sendResult((Bundle) null);
            } catch (RemoteException e) {
                Slog.w("MultiWallpaperController", "Error sending reply to wallpaper before disconnect", e);
            }
        }
        VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W11_W02W12:6 end mCurrentState engine show =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setMultiWallpaperFromW01W11_W02W12$69(ComponentName name, IRemoteCallback reply, MultiWallpaperData wallpaper, Bundle data) {
        WallpaperData sysWallpaperData = this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true);
        if (data != null && data.getBoolean("isUpdatingState", false)) {
            sysWallpaperData.mShowFlags = 1;
            sysWallpaperData.mWhich = 1073741825;
            updateCurrentWallpapers(sysWallpaperData);
            this.mCurrentMultiWallpaper.mSecondWallpaperName = name;
            this.mCurrentMultiWallpaper.removeWallpaperData(-2147483646);
            this.mCurrentState = 11;
            updateHostWallpaperInfo();
            VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W11_W02W12:7 end mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
            return;
        }
        if (data != null && data.getBoolean("isUpdatingFlags", false)) {
            updateEngineForMultiWallpaper(sysWallpaperData);
            return;
        }
        if (reply != null) {
            try {
                reply.sendResult((Bundle) null);
            } catch (RemoteException e) {
                Slog.w("MultiWallpaperController", "Error sending reply to wallpaper before disconnect", e);
            }
        }
        VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W11_W02W12:7 end engine show mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setMultiWallpaperFromW01W11_W02W12$70(ComponentName name, IRemoteCallback reply, MultiWallpaperData wallpaper, Bundle data) {
        WallpaperData lockWallpaperData = this.mCurrentMultiWallpaper.getLockWallpaperDataOrCreate(true);
        if (data != null && data.getBoolean("isUpdatingState", false)) {
            lockWallpaperData.mShowFlags = 2;
            lockWallpaperData.mWhich = 1073741826;
            updateCurrentWallpapers(lockWallpaperData);
            this.mCurrentMultiWallpaper.mSecondLockWallpaperName = name;
            this.mCurrentMultiWallpaper.removeWallpaperData(-2147483647);
            this.mCurrentState = 10;
            updateHostWallpaperInfo();
            VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W11_W02W12:8 end mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
            return;
        }
        if (data != null && data.getBoolean("isUpdatingFlags", false)) {
            updateEngineForMultiWallpaper(lockWallpaperData);
            return;
        }
        if (reply != null) {
            try {
                reply.sendResult((Bundle) null);
            } catch (RemoteException e) {
                Slog.w("MultiWallpaperController", "Error sending reply to wallpaper before disconnect", e);
            }
        }
        VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W11_W02W12:8 end engine show mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setMultiWallpaperFromW01W11_W02W12$71(ComponentName name, IRemoteCallback reply, MultiWallpaperData wallpaper, Bundle data) {
        WallpaperData sysWallpaperData = this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true);
        WallpaperData lockWallpaperData = this.mCurrentMultiWallpaper.getLockWallpaperDataOrCreate(true);
        if (data != null && data.getBoolean("isUpdatingState", false)) {
            sysWallpaperData.mShowFlags = 1;
            sysWallpaperData.mWhich = 1073741825;
            updateCurrentWallpapers(sysWallpaperData);
            lockWallpaperData.mShowFlags = 2;
            lockWallpaperData.mWhich = 1073741826;
            updateCurrentWallpapers(lockWallpaperData);
            this.mCurrentMultiWallpaper.mSecondWallpaperName = name;
            this.mCurrentMultiWallpaper.mSecondLockWallpaperName = name;
            this.mCurrentMultiWallpaper.removeWallpaperData(-2147483646);
            this.mCurrentState = 3;
            updateHostWallpaperInfo();
            VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W11_W02W12:9 end mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
            return;
        }
        if (data != null && data.getBoolean("isUpdatingFlags", false)) {
            updateEngineForMultiWallpaper(sysWallpaperData);
            updateEngineForMultiWallpaper(lockWallpaperData);
            return;
        }
        if (reply != null) {
            try {
                reply.sendResult((Bundle) null);
            } catch (RemoteException e) {
                Slog.w("MultiWallpaperController", "Error sending reply to wallpaper before disconnect", e);
            }
        }
        VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W11_W02W12:9 end engine show mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
    }

    public void setMultiWallpaperFromW01W11_W02_W12(final ComponentName name, int which, boolean fromImageWallpaper, final IRemoteCallback reply) {
        WallpaperData newWallpaper;
        boolean success = false;
        switch (which) {
            case -2147483647:
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W11_W02_W12:7 start");
                newWallpaper = this.mCurrentMultiWallpaper.getSecondWallpaperDataOrCreate(true);
                IRemoteCallback.Stub callback = updateMultiWallpaperData(this.mCurrentMultiWallpaper, new Consumer() { // from class: com.android.server.wallpaper.MultiWallpaperController$$ExternalSyntheticLambda5
                    @Override // com.android.server.wallpaper.MultiWallpaperController.Consumer
                    public final void accept(Object obj, Object obj2) {
                        this.f$0.lambda$setMultiWallpaperFromW01W11_W02_W12$77(name, reply, (MultiWallpaperController.MultiWallpaperData) obj, (Bundle) obj2);
                    }
                });
                newWallpaper.mShowFlags = 4;
                newWallpaper.mWhich = -2147483647;
                success = this.mService.bindWallpaperComponentLocked(name, true, false, newWallpaper, callback);
                break;
            case -2147483646:
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W11_W02_W12:8 start");
                newWallpaper = this.mCurrentMultiWallpaper.getSecondLockWallpaperDataOrCreate(true);
                IRemoteCallback.Stub callback2 = updateMultiWallpaperData(this.mCurrentMultiWallpaper, new Consumer() { // from class: com.android.server.wallpaper.MultiWallpaperController$$ExternalSyntheticLambda6
                    @Override // com.android.server.wallpaper.MultiWallpaperController.Consumer
                    public final void accept(Object obj, Object obj2) {
                        this.f$0.lambda$setMultiWallpaperFromW01W11_W02_W12$78(name, reply, (MultiWallpaperController.MultiWallpaperData) obj, (Bundle) obj2);
                    }
                });
                newWallpaper.mShowFlags = 8;
                newWallpaper.mWhich = -2147483646;
                success = this.mService.bindWallpaperComponentLocked(name, true, false, newWallpaper, callback2);
                break;
            case -2147483645:
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W11_W02_W12:9 start");
                newWallpaper = this.mCurrentMultiWallpaper.getSecondWallpaperDataOrCreate(true);
                IRemoteCallback.Stub callback3 = updateMultiWallpaperData(this.mCurrentMultiWallpaper, new Consumer() { // from class: com.android.server.wallpaper.MultiWallpaperController$$ExternalSyntheticLambda7
                    @Override // com.android.server.wallpaper.MultiWallpaperController.Consumer
                    public final void accept(Object obj, Object obj2) {
                        this.f$0.lambda$setMultiWallpaperFromW01W11_W02_W12$79(name, reply, (MultiWallpaperController.MultiWallpaperData) obj, (Bundle) obj2);
                    }
                });
                newWallpaper.mShowFlags = 12;
                newWallpaper.mWhich = -2147483633;
                success = this.mService.bindWallpaperComponentLocked(name, true, false, newWallpaper, callback3);
                break;
            case 1:
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W11_W02_W12:1 start");
                newWallpaper = this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true);
                IRemoteCallback.Stub callback4 = updateMultiWallpaperData(this.mCurrentMultiWallpaper, new Consumer() { // from class: com.android.server.wallpaper.MultiWallpaperController$$ExternalSyntheticLambda0
                    @Override // com.android.server.wallpaper.MultiWallpaperController.Consumer
                    public final void accept(Object obj, Object obj2) {
                        this.f$0.lambda$setMultiWallpaperFromW01W11_W02_W12$72(name, reply, (MultiWallpaperController.MultiWallpaperData) obj, (Bundle) obj2);
                    }
                });
                newWallpaper.mShowFlags = 5;
                newWallpaper.mWhich = 1;
                success = this.mService.bindWallpaperComponentLocked(name, true, false, newWallpaper, callback4);
                break;
            case 2:
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W11_W02_W12:2 start");
                newWallpaper = this.mCurrentMultiWallpaper.getLockWallpaperDataOrCreate(true);
                IRemoteCallback.Stub callback5 = updateMultiWallpaperData(this.mCurrentMultiWallpaper, new Consumer() { // from class: com.android.server.wallpaper.MultiWallpaperController$$ExternalSyntheticLambda1
                    @Override // com.android.server.wallpaper.MultiWallpaperController.Consumer
                    public final void accept(Object obj, Object obj2) {
                        this.f$0.lambda$setMultiWallpaperFromW01W11_W02_W12$73(name, reply, (MultiWallpaperController.MultiWallpaperData) obj, (Bundle) obj2);
                    }
                });
                newWallpaper.mShowFlags = 10;
                newWallpaper.mWhich = 2;
                success = this.mService.bindWallpaperComponentLocked(name, true, false, newWallpaper, callback5);
                break;
            case 3:
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W11_W02_W12:3 start");
                WallpaperData newWallpaper2 = this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true);
                success = bindWallpaperComponentForAllScreen(name, reply);
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W11_W02_W12:3 end");
                newWallpaper = newWallpaper2;
                break;
            case 1073741825:
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W11_W02_W12:4 start");
                final WallpaperData originalWallpaperData = new WallpaperData(this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true));
                newWallpaper = this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true);
                IRemoteCallback.Stub callback6 = updateMultiWallpaperData(this.mCurrentMultiWallpaper, new Consumer() { // from class: com.android.server.wallpaper.MultiWallpaperController$$ExternalSyntheticLambda2
                    @Override // com.android.server.wallpaper.MultiWallpaperController.Consumer
                    public final void accept(Object obj, Object obj2) {
                        this.f$0.lambda$setMultiWallpaperFromW01W11_W02_W12$74(originalWallpaperData, name, reply, (MultiWallpaperController.MultiWallpaperData) obj, (Bundle) obj2);
                    }
                });
                newWallpaper.mShowFlags = 1;
                newWallpaper.mWhich = 1073741825;
                success = this.mService.bindWallpaperComponentLocked(name, true, false, newWallpaper, callback6);
                break;
            case 1073741826:
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W11_W02_W12:5 start");
                newWallpaper = this.mCurrentMultiWallpaper.getLockWallpaperDataOrCreate(true);
                IRemoteCallback.Stub callback7 = updateMultiWallpaperData(this.mCurrentMultiWallpaper, new Consumer() { // from class: com.android.server.wallpaper.MultiWallpaperController$$ExternalSyntheticLambda3
                    @Override // com.android.server.wallpaper.MultiWallpaperController.Consumer
                    public final void accept(Object obj, Object obj2) {
                        this.f$0.lambda$setMultiWallpaperFromW01W11_W02_W12$75(name, reply, (MultiWallpaperController.MultiWallpaperData) obj, (Bundle) obj2);
                    }
                });
                newWallpaper.mShowFlags = 2;
                newWallpaper.mWhich = 1073741826;
                success = this.mService.bindWallpaperComponentLocked(name, true, false, newWallpaper, callback7);
                break;
            case 1073741827:
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W11_W02_W12:6 start");
                final WallpaperData originalWallpaperData2 = new WallpaperData(this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true));
                newWallpaper = this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true);
                IRemoteCallback.Stub callback8 = updateMultiWallpaperData(this.mCurrentMultiWallpaper, new Consumer() { // from class: com.android.server.wallpaper.MultiWallpaperController$$ExternalSyntheticLambda4
                    @Override // com.android.server.wallpaper.MultiWallpaperController.Consumer
                    public final void accept(Object obj, Object obj2) {
                        this.f$0.lambda$setMultiWallpaperFromW01W11_W02_W12$76(originalWallpaperData2, name, reply, (MultiWallpaperController.MultiWallpaperData) obj, (Bundle) obj2);
                    }
                });
                newWallpaper.mShowFlags = 3;
                newWallpaper.mWhich = 1073741827;
                success = this.mService.bindWallpaperComponentLocked(name, true, false, newWallpaper, callback8);
                break;
            default:
                WallpaperData newWallpaper3 = this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true);
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W11W12_W02 error.");
                newWallpaper = newWallpaper3;
                break;
        }
        if (success && !fromImageWallpaper) {
            finishBindWallpaperComponent(newWallpaper, name);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setMultiWallpaperFromW01W11_W02_W12$72(ComponentName name, IRemoteCallback reply, MultiWallpaperData wallpaper, Bundle data) {
        if (data != null && data.getBoolean("isUpdatingState", false)) {
            this.mCurrentMultiWallpaper.mWallpaperName = name;
            this.mCurrentMultiWallpaper.mSecondWallpaperName = name;
            this.mCurrentState = 10;
            updateHostWallpaperInfo();
            VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W11_W02_W12:1 end mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
            return;
        }
        if ((data == null || !data.getBoolean("isUpdatingFlags", false)) && reply != null) {
            try {
                reply.sendResult((Bundle) null);
            } catch (RemoteException e) {
                Slog.w("MultiWallpaperController", "Error sending reply to wallpaper before disconnect", e);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setMultiWallpaperFromW01W11_W02_W12$73(ComponentName name, IRemoteCallback reply, MultiWallpaperData wallpaper, Bundle data) {
        if (data != null && data.getBoolean("isUpdatingState", false)) {
            this.mCurrentMultiWallpaper.mLockWallpaperName = name;
            this.mCurrentMultiWallpaper.mSecondLockWallpaperName = name;
            this.mCurrentMultiWallpaper.removeWallpaperData(-2147483646);
            this.mCurrentState = 9;
            updateHostWallpaperInfo();
            VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W11_W02_W12:2 end mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
            return;
        }
        if ((data == null || !data.getBoolean("isUpdatingFlags", false)) && reply != null) {
            try {
                reply.sendResult((Bundle) null);
            } catch (RemoteException e) {
                Slog.w("MultiWallpaperController", "Error sending reply to wallpaper before disconnect", e);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setMultiWallpaperFromW01W11_W02_W12$74(WallpaperData originalWallpaperData, ComponentName name, IRemoteCallback reply, MultiWallpaperData wallpaper, Bundle data) {
        WallpaperData secondWallpaperData = this.mCurrentMultiWallpaper.getSecondWallpaperDataOrCreate(true);
        if (data != null && data.getBoolean("isUpdatingState", false)) {
            secondWallpaperData.mShowFlags = 4;
            secondWallpaperData.mWhich = -2147483647;
            secondWallpaperData.wallpaperComponent = originalWallpaperData.wallpaperComponent;
            secondWallpaperData.connection = originalWallpaperData.connection;
            secondWallpaperData.connection.mWallpaper = secondWallpaperData;
            updateCurrentWallpapers(secondWallpaperData);
            this.mCurrentMultiWallpaper.mSecondWallpaperName = this.mCurrentMultiWallpaper.mWallpaperName;
            this.mCurrentMultiWallpaper.mWallpaperName = name;
            this.mCurrentState = 15;
            updateHostWallpaperInfo();
            VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W11_W02_W12:4 end mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
            return;
        }
        if (data != null && data.getBoolean("isUpdatingFlags", false)) {
            updateEngineForMultiWallpaper(secondWallpaperData);
            return;
        }
        if (reply != null) {
            try {
                reply.sendResult((Bundle) null);
            } catch (RemoteException e) {
                Slog.w("MultiWallpaperController", "Error sending reply to wallpaper before disconnect", e);
            }
        }
        VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W11_W02_W12:4 end engine show mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setMultiWallpaperFromW01W11_W02_W12$75(ComponentName name, IRemoteCallback reply, MultiWallpaperData wallpaper, Bundle data) {
        if (data != null && data.getBoolean("isUpdatingState", false)) {
            this.mCurrentMultiWallpaper.mLockWallpaperName = name;
            this.mCurrentState = 10;
            updateHostWallpaperInfo();
            VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W11_W02_W12:5 end mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
            return;
        }
        if ((data == null || !data.getBoolean("isUpdatingFlags", false)) && reply != null) {
            try {
                reply.sendResult((Bundle) null);
            } catch (RemoteException e) {
                Slog.w("MultiWallpaperController", "Error sending reply to wallpaper before disconnect", e);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setMultiWallpaperFromW01W11_W02_W12$76(WallpaperData originalWallpaperData, ComponentName name, IRemoteCallback reply, MultiWallpaperData wallpaper, Bundle data) {
        WallpaperData secondWallpaperData = this.mCurrentMultiWallpaper.getSecondWallpaperDataOrCreate(true);
        if (data != null && data.getBoolean("isUpdatingState", false)) {
            secondWallpaperData.mShowFlags = 4;
            secondWallpaperData.mWhich = -2147483647;
            secondWallpaperData.wallpaperComponent = originalWallpaperData.wallpaperComponent;
            secondWallpaperData.connection = originalWallpaperData.connection;
            secondWallpaperData.connection.mWallpaper = secondWallpaperData;
            updateCurrentWallpapers(secondWallpaperData);
            this.mCurrentMultiWallpaper.removeWallpaperData(1073741826);
            this.mCurrentMultiWallpaper.mSecondWallpaperName = this.mCurrentMultiWallpaper.mWallpaperName;
            this.mCurrentMultiWallpaper.mWallpaperName = name;
            this.mCurrentMultiWallpaper.mLockWallpaperName = name;
            this.mCurrentState = 8;
            updateHostWallpaperInfo();
            VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W11_W02_W12:6 end mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
            return;
        }
        if (data != null && data.getBoolean("isUpdatingFlags", false)) {
            updateEngineForMultiWallpaper(secondWallpaperData);
        } else if (reply != null) {
            try {
                reply.sendResult((Bundle) null);
            } catch (RemoteException e) {
                Slog.w("MultiWallpaperController", "Error sending reply to wallpaper before disconnect", e);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setMultiWallpaperFromW01W11_W02_W12$77(ComponentName name, IRemoteCallback reply, MultiWallpaperData wallpaper, Bundle data) {
        WallpaperData wallpaperData = this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true);
        if (data != null && data.getBoolean("isUpdatingState", false)) {
            wallpaperData.mShowFlags = 1;
            wallpaperData.mWhich = 1073741825;
            updateCurrentWallpapers(wallpaperData);
            this.mCurrentMultiWallpaper.mSecondWallpaperName = name;
            this.mCurrentMultiWallpaper.removeWallpaperData(-2147483647);
            this.mCurrentState = 15;
            updateHostWallpaperInfo();
            VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W11_W02_W12:7 end mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
            return;
        }
        if (data != null && data.getBoolean("isUpdatingFlags", false)) {
            updateEngineForMultiWallpaper(wallpaperData);
            return;
        }
        if (reply != null) {
            try {
                reply.sendResult((Bundle) null);
            } catch (RemoteException e) {
                Slog.w("MultiWallpaperController", "Error sending reply to wallpaper before disconnect", e);
            }
        }
        VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W11_W02_W12:7 end engine show mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setMultiWallpaperFromW01W11_W02_W12$78(ComponentName name, IRemoteCallback reply, MultiWallpaperData wallpaper, Bundle data) {
        if (data != null && data.getBoolean("isUpdatingState", false)) {
            this.mCurrentMultiWallpaper.mSecondLockWallpaperName = name;
            this.mCurrentState = 10;
            updateHostWallpaperInfo();
            VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W11_W02_W12:8 end mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
            return;
        }
        if ((data == null || !data.getBoolean("isUpdatingFlags", false)) && reply != null) {
            try {
                reply.sendResult((Bundle) null);
            } catch (RemoteException e) {
                Slog.w("MultiWallpaperController", "Error sending reply to wallpaper before disconnect", e);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setMultiWallpaperFromW01W11_W02_W12$79(ComponentName name, IRemoteCallback reply, MultiWallpaperData wallpaper, Bundle data) {
        WallpaperData wallpaperData = this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true);
        if (data != null && data.getBoolean("isUpdatingState", false)) {
            wallpaperData.mShowFlags = 1;
            wallpaperData.mWhich = -2147483647;
            updateCurrentWallpapers(wallpaperData);
            this.mCurrentMultiWallpaper.removeWallpaperData(-2147483646);
            this.mCurrentMultiWallpaper.mSecondWallpaperName = name;
            this.mCurrentMultiWallpaper.mSecondLockWallpaperName = name;
            this.mCurrentState = 3;
            updateHostWallpaperInfo();
            VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W11_W02_W12:9 end mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
            return;
        }
        if (data != null && data.getBoolean("isUpdatingFlags", false)) {
            updateEngineForMultiWallpaper(wallpaperData);
            return;
        }
        if (reply != null) {
            try {
                reply.sendResult((Bundle) null);
            } catch (RemoteException e) {
                Slog.w("MultiWallpaperController", "Error sending reply to wallpaper before disconnect", e);
            }
        }
        VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W11_W02_W12:9 end engine show mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
    }

    public void setMultiWallpaperFromW01_W02W12_W11(final ComponentName name, int which, boolean fromImageWallpaper, final IRemoteCallback reply) {
        WallpaperData newWallpaper;
        boolean success = false;
        switch (which) {
            case -2147483647:
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01_W02W12_W11:7 start");
                newWallpaper = this.mCurrentMultiWallpaper.getSecondWallpaperDataOrCreate(true);
                IRemoteCallback.Stub callback = updateMultiWallpaperData(this.mCurrentMultiWallpaper, new Consumer() { // from class: com.android.server.wallpaper.MultiWallpaperController$$ExternalSyntheticLambda21
                    @Override // com.android.server.wallpaper.MultiWallpaperController.Consumer
                    public final void accept(Object obj, Object obj2) {
                        this.f$0.lambda$setMultiWallpaperFromW01_W02W12_W11$85(name, reply, (MultiWallpaperController.MultiWallpaperData) obj, (Bundle) obj2);
                    }
                });
                newWallpaper.mShowFlags = 4;
                newWallpaper.mWhich = -2147483647;
                success = this.mService.bindWallpaperComponentLocked(name, true, false, newWallpaper, callback);
                break;
            case -2147483646:
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01_W02W12_W11:8 start");
                newWallpaper = this.mCurrentMultiWallpaper.getSecondLockWallpaperDataOrCreate(true);
                IRemoteCallback.Stub callback2 = updateMultiWallpaperData(this.mCurrentMultiWallpaper, new Consumer() { // from class: com.android.server.wallpaper.MultiWallpaperController$$ExternalSyntheticLambda22
                    @Override // com.android.server.wallpaper.MultiWallpaperController.Consumer
                    public final void accept(Object obj, Object obj2) {
                        this.f$0.lambda$setMultiWallpaperFromW01_W02W12_W11$86(name, reply, (MultiWallpaperController.MultiWallpaperData) obj, (Bundle) obj2);
                    }
                });
                newWallpaper.mShowFlags = 8;
                newWallpaper.mWhich = -2147483646;
                success = this.mService.bindWallpaperComponentLocked(name, true, false, newWallpaper, callback2);
                break;
            case -2147483645:
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01_W02W12_W11:9 start");
                newWallpaper = this.mCurrentMultiWallpaper.getSecondWallpaperDataOrCreate(true);
                IRemoteCallback.Stub callback3 = updateMultiWallpaperData(this.mCurrentMultiWallpaper, new Consumer() { // from class: com.android.server.wallpaper.MultiWallpaperController$$ExternalSyntheticLambda23
                    @Override // com.android.server.wallpaper.MultiWallpaperController.Consumer
                    public final void accept(Object obj, Object obj2) {
                        this.f$0.lambda$setMultiWallpaperFromW01_W02W12_W11$87(name, reply, (MultiWallpaperController.MultiWallpaperData) obj, (Bundle) obj2);
                    }
                });
                newWallpaper.mShowFlags = 12;
                newWallpaper.mWhich = -2147483633;
                success = this.mService.bindWallpaperComponentLocked(name, true, false, newWallpaper, callback3);
                break;
            case 1:
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01_W02W12_W11:1 start");
                newWallpaper = this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true);
                IRemoteCallback.Stub callback4 = updateMultiWallpaperData(this.mCurrentMultiWallpaper, new Consumer() { // from class: com.android.server.wallpaper.MultiWallpaperController$$ExternalSyntheticLambda16
                    @Override // com.android.server.wallpaper.MultiWallpaperController.Consumer
                    public final void accept(Object obj, Object obj2) {
                        this.f$0.lambda$setMultiWallpaperFromW01_W02W12_W11$80(name, reply, (MultiWallpaperController.MultiWallpaperData) obj, (Bundle) obj2);
                    }
                });
                newWallpaper.mShowFlags = 5;
                newWallpaper.mWhich = 1;
                success = this.mService.bindWallpaperComponentLocked(name, true, false, newWallpaper, callback4);
                break;
            case 2:
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01_W02W12_W11:2 start");
                newWallpaper = this.mCurrentMultiWallpaper.getLockWallpaperDataOrCreate(true);
                IRemoteCallback.Stub callback5 = updateMultiWallpaperData(this.mCurrentMultiWallpaper, new Consumer() { // from class: com.android.server.wallpaper.MultiWallpaperController$$ExternalSyntheticLambda17
                    @Override // com.android.server.wallpaper.MultiWallpaperController.Consumer
                    public final void accept(Object obj, Object obj2) {
                        this.f$0.lambda$setMultiWallpaperFromW01_W02W12_W11$81(name, reply, (MultiWallpaperController.MultiWallpaperData) obj, (Bundle) obj2);
                    }
                });
                newWallpaper.mShowFlags = 10;
                newWallpaper.mWhich = 2;
                success = this.mService.bindWallpaperComponentLocked(name, true, false, newWallpaper, callback5);
                break;
            case 3:
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01_W02W12_W11:3 start");
                newWallpaper = this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true);
                success = bindWallpaperComponentForAllScreen(name, reply);
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01_W02W12_W11:3 end");
                break;
            case 1073741825:
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01_W02W12_W11:4 start");
                newWallpaper = this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true);
                IRemoteCallback.Stub callback6 = updateMultiWallpaperData(this.mCurrentMultiWallpaper, new Consumer() { // from class: com.android.server.wallpaper.MultiWallpaperController$$ExternalSyntheticLambda18
                    @Override // com.android.server.wallpaper.MultiWallpaperController.Consumer
                    public final void accept(Object obj, Object obj2) {
                        this.f$0.lambda$setMultiWallpaperFromW01_W02W12_W11$82(name, reply, (MultiWallpaperController.MultiWallpaperData) obj, (Bundle) obj2);
                    }
                });
                newWallpaper.mShowFlags = 1;
                newWallpaper.mWhich = 1073741825;
                success = this.mService.bindWallpaperComponentLocked(name, true, false, newWallpaper, callback6);
                break;
            case 1073741826:
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01_W02W12_W11:5 start");
                final WallpaperData originalLockWallpaperData = new WallpaperData(this.mCurrentMultiWallpaper.getLockWallpaperDataOrCreate(true));
                newWallpaper = this.mCurrentMultiWallpaper.getLockWallpaperDataOrCreate(true);
                IRemoteCallback.Stub callback7 = updateMultiWallpaperData(this.mCurrentMultiWallpaper, new Consumer() { // from class: com.android.server.wallpaper.MultiWallpaperController$$ExternalSyntheticLambda19
                    @Override // com.android.server.wallpaper.MultiWallpaperController.Consumer
                    public final void accept(Object obj, Object obj2) {
                        this.f$0.lambda$setMultiWallpaperFromW01_W02W12_W11$83(originalLockWallpaperData, name, reply, (MultiWallpaperController.MultiWallpaperData) obj, (Bundle) obj2);
                    }
                });
                newWallpaper.mShowFlags = 2;
                newWallpaper.mWhich = 1073741826;
                success = this.mService.bindWallpaperComponentLocked(name, true, false, newWallpaper, callback7);
                break;
            case 1073741827:
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01_W02W12_W11:6 start");
                final WallpaperData originalLockWallpaperData2 = new WallpaperData(this.mCurrentMultiWallpaper.getLockWallpaperDataOrCreate(true));
                newWallpaper = this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true);
                IRemoteCallback.Stub callback8 = updateMultiWallpaperData(this.mCurrentMultiWallpaper, new Consumer() { // from class: com.android.server.wallpaper.MultiWallpaperController$$ExternalSyntheticLambda20
                    @Override // com.android.server.wallpaper.MultiWallpaperController.Consumer
                    public final void accept(Object obj, Object obj2) {
                        this.f$0.lambda$setMultiWallpaperFromW01_W02W12_W11$84(originalLockWallpaperData2, name, reply, (MultiWallpaperController.MultiWallpaperData) obj, (Bundle) obj2);
                    }
                });
                newWallpaper.mShowFlags = 3;
                newWallpaper.mWhich = 1073741827;
                success = this.mService.bindWallpaperComponentLocked(name, true, false, newWallpaper, callback8);
                break;
            default:
                newWallpaper = this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true);
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W11W12_W02 error.");
                break;
        }
        if (success && !fromImageWallpaper) {
            finishBindWallpaperComponent(newWallpaper, name);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setMultiWallpaperFromW01_W02W12_W11$80(ComponentName name, IRemoteCallback reply, MultiWallpaperData wallpaper, Bundle data) {
        if (data != null && data.getBoolean("isUpdatingState", false)) {
            this.mCurrentMultiWallpaper.mSecondWallpaperName = name;
            this.mCurrentMultiWallpaper.mWallpaperName = name;
            this.mCurrentMultiWallpaper.removeWallpaperData(-2147483646);
            this.mCurrentMultiWallpaper.removeWallpaperData(-2147483647);
            this.mCurrentState = 9;
            updateHostWallpaperInfo();
            VSlog.d("MultiWallpaperController", "setMultiWallpaper W01_W02W12_W11:1 end mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
            return;
        }
        if ((data == null || !data.getBoolean("isUpdatingFlags", false)) && reply != null) {
            try {
                reply.sendResult((Bundle) null);
            } catch (RemoteException e) {
                Slog.w("MultiWallpaperController", "Error sending reply to wallpaper before disconnect", e);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setMultiWallpaperFromW01_W02W12_W11$81(ComponentName name, IRemoteCallback reply, MultiWallpaperData wallpaper, Bundle data) {
        if (data != null && data.getBoolean("isUpdatingState", false)) {
            this.mCurrentMultiWallpaper.mLockWallpaperName = name;
            this.mCurrentMultiWallpaper.mSecondLockWallpaperName = name;
            this.mCurrentMultiWallpaper.removeWallpaperData(-2147483646);
            this.mCurrentState = 11;
            updateHostWallpaperInfo();
            VSlog.d("MultiWallpaperController", "setMultiWallpaper W01_W02W12_W11:2 end mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
            return;
        }
        if ((data == null || !data.getBoolean("isUpdatingFlags", false)) && reply != null) {
            try {
                reply.sendResult((Bundle) null);
            } catch (RemoteException e) {
                Slog.w("MultiWallpaperController", "Error sending reply to wallpaper before disconnect", e);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setMultiWallpaperFromW01_W02W12_W11$82(ComponentName name, IRemoteCallback reply, MultiWallpaperData wallpaper, Bundle data) {
        if (data != null && data.getBoolean("isUpdatingState", false)) {
            this.mCurrentMultiWallpaper.mWallpaperName = name;
            this.mCurrentState = 11;
            updateHostWallpaperInfo();
            VSlog.d("MultiWallpaperController", "setMultiWallpaper W01_W02W12_W11:4 end mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
            return;
        }
        if ((data == null || !data.getBoolean("isUpdatingFlags", false)) && reply != null) {
            try {
                reply.sendResult((Bundle) null);
            } catch (RemoteException e) {
                Slog.w("MultiWallpaperController", "Error sending reply to wallpaper before disconnect", e);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setMultiWallpaperFromW01_W02W12_W11$83(WallpaperData originalLockWallpaperData, ComponentName name, IRemoteCallback reply, MultiWallpaperData wallpaper, Bundle data) {
        WallpaperData secondLockWallpaperData = this.mCurrentMultiWallpaper.getSecondLockWallpaperDataOrCreate(true);
        if (data != null && data.getBoolean("isUpdatingState", false)) {
            secondLockWallpaperData.mShowFlags = 8;
            secondLockWallpaperData.mWhich = -2147483646;
            secondLockWallpaperData.wallpaperComponent = originalLockWallpaperData.wallpaperComponent;
            secondLockWallpaperData.connection = originalLockWallpaperData.connection;
            secondLockWallpaperData.connection.mWallpaper = secondLockWallpaperData;
            updateCurrentWallpapers(secondLockWallpaperData);
            this.mCurrentMultiWallpaper.mSecondLockWallpaperName = this.mCurrentMultiWallpaper.mLockWallpaperName;
            this.mCurrentMultiWallpaper.mLockWallpaperName = name;
            this.mCurrentState = 15;
            updateHostWallpaperInfo();
            VSlog.d("MultiWallpaperController", "setMultiWallpaper W01_W02W12_W11:5 end mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
            return;
        }
        if (data != null && data.getBoolean("isUpdatingFlags", false)) {
            updateEngineForMultiWallpaper(secondLockWallpaperData);
            return;
        }
        if (reply != null) {
            try {
                reply.sendResult((Bundle) null);
            } catch (RemoteException e) {
                Slog.w("MultiWallpaperController", "Error sending reply to wallpaper before disconnect", e);
            }
        }
        VSlog.d("MultiWallpaperController", "setMultiWallpaper W01_W02W12_W11:5 end engine show mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setMultiWallpaperFromW01_W02W12_W11$84(WallpaperData originalLockWallpaperData, ComponentName name, IRemoteCallback reply, MultiWallpaperData wallpaper, Bundle data) {
        WallpaperData secondLockWallpaperData = this.mCurrentMultiWallpaper.getSecondLockWallpaperDataOrCreate(true);
        if (data != null && data.getBoolean("isUpdatingState", false)) {
            secondLockWallpaperData.mShowFlags = 8;
            secondLockWallpaperData.mWhich = -2147483646;
            secondLockWallpaperData.wallpaperComponent = originalLockWallpaperData.wallpaperComponent;
            secondLockWallpaperData.connection = originalLockWallpaperData.connection;
            secondLockWallpaperData.connection.mWallpaper = secondLockWallpaperData;
            updateCurrentWallpapers(secondLockWallpaperData);
            this.mCurrentMultiWallpaper.mSecondLockWallpaperName = this.mCurrentMultiWallpaper.mLockWallpaperName;
            this.mCurrentMultiWallpaper.mWallpaperName = name;
            this.mCurrentMultiWallpaper.mLockWallpaperName = name;
            this.mCurrentState = 8;
            updateHostWallpaperInfo();
            VSlog.d("MultiWallpaperController", "setMultiWallpaper W01_W02W12_W11:6 end mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
            return;
        }
        if (data != null && data.getBoolean("isUpdatingFlags", false)) {
            updateEngineForMultiWallpaper(secondLockWallpaperData);
            return;
        }
        if (reply != null) {
            try {
                reply.sendResult((Bundle) null);
            } catch (RemoteException e) {
                Slog.w("MultiWallpaperController", "Error sending reply to wallpaper before disconnect", e);
            }
        }
        VSlog.d("MultiWallpaperController", "setMultiWallpaper W01_W02W12_W11:6 end engine show mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setMultiWallpaperFromW01_W02W12_W11$85(ComponentName name, IRemoteCallback reply, MultiWallpaperData wallpaper, Bundle data) {
        if (data != null && data.getBoolean("isUpdatingState", false)) {
            this.mCurrentMultiWallpaper.mSecondWallpaperName = name;
            this.mCurrentState = 11;
            updateHostWallpaperInfo();
            VSlog.d("MultiWallpaperController", "setMultiWallpaper W01_W02W12_W11:7 end mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
            return;
        }
        if ((data == null || !data.getBoolean("isUpdatingFlags", false)) && reply != null) {
            try {
                reply.sendResult((Bundle) null);
            } catch (RemoteException e) {
                Slog.w("MultiWallpaperController", "Error sending reply to wallpaper before disconnect", e);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setMultiWallpaperFromW01_W02W12_W11$86(ComponentName name, IRemoteCallback reply, MultiWallpaperData wallpaper, Bundle data) {
        WallpaperData lockWallpaperData = this.mCurrentMultiWallpaper.getLockWallpaperDataOrCreate(true);
        if (data != null && data.getBoolean("isUpdatingState", false)) {
            lockWallpaperData.mShowFlags = 2;
            lockWallpaperData.mWhich = -2147483646;
            updateCurrentWallpapers(lockWallpaperData);
            this.mCurrentMultiWallpaper.mSecondLockWallpaperName = name;
            this.mCurrentState = 15;
            updateHostWallpaperInfo();
            VSlog.d("MultiWallpaperController", "setMultiWallpaper W01_W02W12_W11:8 end mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
            return;
        }
        if (data != null && data.getBoolean("isUpdatingFlags", false)) {
            updateEngineForMultiWallpaper(lockWallpaperData);
        } else if (reply != null) {
            try {
                reply.sendResult((Bundle) null);
            } catch (RemoteException e) {
                Slog.w("MultiWallpaperController", "Error sending reply to wallpaper before disconnect", e);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setMultiWallpaperFromW01_W02W12_W11$87(ComponentName name, IRemoteCallback reply, MultiWallpaperData wallpaper, Bundle data) {
        WallpaperData lockWallpaperData = this.mCurrentMultiWallpaper.getLockWallpaperDataOrCreate(true);
        if (data != null && data.getBoolean("isUpdatingState", false)) {
            lockWallpaperData.mShowFlags = 2;
            lockWallpaperData.mWhich = 1073741826;
            updateCurrentWallpapers(lockWallpaperData);
            this.mCurrentMultiWallpaper.mSecondWallpaperName = name;
            this.mCurrentMultiWallpaper.mSecondLockWallpaperName = name;
            this.mCurrentMultiWallpaper.removeWallpaperData(-2147483646);
            this.mCurrentState = 3;
            updateHostWallpaperInfo();
            VSlog.d("MultiWallpaperController", "setMultiWallpaper W01_W02W12_W11:9 end mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
            return;
        }
        if (data != null && data.getBoolean("isUpdatingFlags", false)) {
            updateEngineForMultiWallpaper(lockWallpaperData);
        } else if (reply != null) {
            try {
                reply.sendResult((Bundle) null);
            } catch (RemoteException e) {
                Slog.w("MultiWallpaperController", "Error sending reply to wallpaper before disconnect", e);
            }
        }
    }

    public void setMultiWallpaperFromW01_W02W11_W12(final ComponentName name, int which, boolean fromImageWallpaper, final IRemoteCallback reply) {
        WallpaperData newWallpaper;
        boolean success = false;
        switch (which) {
            case -2147483647:
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01_W02W11_W12:7 start");
                newWallpaper = this.mCurrentMultiWallpaper.getSecondWallpaperDataOrCreate(true);
                IRemoteCallback.Stub callback = updateMultiWallpaperData(this.mCurrentMultiWallpaper, new Consumer() { // from class: com.android.server.wallpaper.MultiWallpaperController$$ExternalSyntheticLambda37
                    @Override // com.android.server.wallpaper.MultiWallpaperController.Consumer
                    public final void accept(Object obj, Object obj2) {
                        this.f$0.lambda$setMultiWallpaperFromW01_W02W11_W12$93(name, reply, (MultiWallpaperController.MultiWallpaperData) obj, (Bundle) obj2);
                    }
                });
                newWallpaper.mShowFlags = 4;
                newWallpaper.mWhich = -2147483647;
                success = this.mService.bindWallpaperComponentLocked(name, true, false, newWallpaper, callback);
                break;
            case -2147483646:
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01_W02W11_W12:8 start");
                newWallpaper = this.mCurrentMultiWallpaper.getSecondLockWallpaperDataOrCreate(true);
                IRemoteCallback.Stub callback2 = updateMultiWallpaperData(this.mCurrentMultiWallpaper, new Consumer() { // from class: com.android.server.wallpaper.MultiWallpaperController$$ExternalSyntheticLambda38
                    @Override // com.android.server.wallpaper.MultiWallpaperController.Consumer
                    public final void accept(Object obj, Object obj2) {
                        this.f$0.lambda$setMultiWallpaperFromW01_W02W11_W12$94(name, reply, (MultiWallpaperController.MultiWallpaperData) obj, (Bundle) obj2);
                    }
                });
                newWallpaper.mShowFlags = 8;
                newWallpaper.mWhich = -2147483646;
                success = this.mService.bindWallpaperComponentLocked(name, true, false, newWallpaper, callback2);
                break;
            case -2147483645:
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01_W02W11_W12:9 start");
                newWallpaper = this.mCurrentMultiWallpaper.getSecondWallpaperDataOrCreate(true);
                IRemoteCallback.Stub callback3 = updateMultiWallpaperData(this.mCurrentMultiWallpaper, new Consumer() { // from class: com.android.server.wallpaper.MultiWallpaperController$$ExternalSyntheticLambda39
                    @Override // com.android.server.wallpaper.MultiWallpaperController.Consumer
                    public final void accept(Object obj, Object obj2) {
                        this.f$0.lambda$setMultiWallpaperFromW01_W02W11_W12$95(name, reply, (MultiWallpaperController.MultiWallpaperData) obj, (Bundle) obj2);
                    }
                });
                newWallpaper.mShowFlags = 12;
                newWallpaper.mWhich = -2147483645;
                success = this.mService.bindWallpaperComponentLocked(name, true, false, newWallpaper, callback3);
                break;
            case 1:
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01_W02W11_W12:1 start");
                newWallpaper = this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true);
                IRemoteCallback.Stub callback4 = updateMultiWallpaperData(this.mCurrentMultiWallpaper, new Consumer() { // from class: com.android.server.wallpaper.MultiWallpaperController$$ExternalSyntheticLambda32
                    @Override // com.android.server.wallpaper.MultiWallpaperController.Consumer
                    public final void accept(Object obj, Object obj2) {
                        this.f$0.lambda$setMultiWallpaperFromW01_W02W11_W12$88(name, reply, (MultiWallpaperController.MultiWallpaperData) obj, (Bundle) obj2);
                    }
                });
                newWallpaper.mShowFlags = 5;
                newWallpaper.mWhich = 1;
                success = this.mService.bindWallpaperComponentLocked(name, true, false, newWallpaper, callback4);
                break;
            case 2:
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01_W02W11_W12:2 start");
                final WallpaperData originalLockWallpaperData = new WallpaperData(this.mCurrentMultiWallpaper.getLockWallpaperDataOrCreate(true));
                WallpaperData newWallpaper2 = this.mCurrentMultiWallpaper.getLockWallpaperDataOrCreate(true);
                IRemoteCallback.Stub callback5 = updateMultiWallpaperData(this.mCurrentMultiWallpaper, new Consumer() { // from class: com.android.server.wallpaper.MultiWallpaperController$$ExternalSyntheticLambda33
                    @Override // com.android.server.wallpaper.MultiWallpaperController.Consumer
                    public final void accept(Object obj, Object obj2) {
                        this.f$0.lambda$setMultiWallpaperFromW01_W02W11_W12$89(originalLockWallpaperData, name, reply, (MultiWallpaperController.MultiWallpaperData) obj, (Bundle) obj2);
                    }
                });
                newWallpaper2.mShowFlags = 10;
                newWallpaper2.mWhich = 2;
                success = this.mService.bindWallpaperComponentLocked(name, true, false, newWallpaper2, callback5);
                newWallpaper = newWallpaper2;
                break;
            case 3:
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01_W02W11_W12:3 start");
                newWallpaper = this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true);
                success = bindWallpaperComponentForAllScreen(name, reply);
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01_W02W11_W12:3 end");
                break;
            case 1073741825:
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01_W02W11_W12:4 start");
                newWallpaper = this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true);
                IRemoteCallback.Stub callback6 = updateMultiWallpaperData(this.mCurrentMultiWallpaper, new Consumer() { // from class: com.android.server.wallpaper.MultiWallpaperController$$ExternalSyntheticLambda34
                    @Override // com.android.server.wallpaper.MultiWallpaperController.Consumer
                    public final void accept(Object obj, Object obj2) {
                        this.f$0.lambda$setMultiWallpaperFromW01_W02W11_W12$90(name, reply, (MultiWallpaperController.MultiWallpaperData) obj, (Bundle) obj2);
                    }
                });
                newWallpaper.mShowFlags = 1;
                newWallpaper.mWhich = 1073741825;
                success = this.mService.bindWallpaperComponentLocked(name, true, false, newWallpaper, callback6);
                break;
            case 1073741826:
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01_W02W11_W12:5 start");
                final WallpaperData originalLockWallpaperData2 = new WallpaperData(this.mCurrentMultiWallpaper.getLockWallpaperDataOrCreate(true));
                WallpaperData newWallpaper3 = this.mCurrentMultiWallpaper.getLockWallpaperDataOrCreate(true);
                IRemoteCallback.Stub callback7 = updateMultiWallpaperData(this.mCurrentMultiWallpaper, new Consumer() { // from class: com.android.server.wallpaper.MultiWallpaperController$$ExternalSyntheticLambda35
                    @Override // com.android.server.wallpaper.MultiWallpaperController.Consumer
                    public final void accept(Object obj, Object obj2) {
                        this.f$0.lambda$setMultiWallpaperFromW01_W02W11_W12$91(originalLockWallpaperData2, name, reply, (MultiWallpaperController.MultiWallpaperData) obj, (Bundle) obj2);
                    }
                });
                newWallpaper3.mShowFlags = 2;
                newWallpaper3.mWhich = 1073741826;
                success = this.mService.bindWallpaperComponentLocked(name, true, false, newWallpaper3, callback7);
                newWallpaper = newWallpaper3;
                break;
            case 1073741827:
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01_W02W11_W12:6 start");
                newWallpaper = this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true);
                new WallpaperData(this.mCurrentMultiWallpaper.getLockWallpaperDataOrCreate(true));
                IRemoteCallback.Stub callback8 = updateMultiWallpaperData(this.mCurrentMultiWallpaper, new Consumer() { // from class: com.android.server.wallpaper.MultiWallpaperController$$ExternalSyntheticLambda36
                    @Override // com.android.server.wallpaper.MultiWallpaperController.Consumer
                    public final void accept(Object obj, Object obj2) {
                        this.f$0.lambda$setMultiWallpaperFromW01_W02W11_W12$92(name, reply, (MultiWallpaperController.MultiWallpaperData) obj, (Bundle) obj2);
                    }
                });
                newWallpaper.mShowFlags = 3;
                newWallpaper.mWhich = 1073741827;
                success = this.mService.bindWallpaperComponentLocked(name, true, false, newWallpaper, callback8);
                break;
            default:
                newWallpaper = this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true);
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01_W02W11_W12 error.");
                break;
        }
        if (success && !fromImageWallpaper) {
            finishBindWallpaperComponent(newWallpaper, name);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setMultiWallpaperFromW01_W02W11_W12$88(ComponentName name, IRemoteCallback reply, MultiWallpaperData wallpaper, Bundle data) {
        WallpaperData lockWallpaperData = this.mCurrentMultiWallpaper.getLockWallpaperDataOrCreate(true);
        if (data != null && data.getBoolean("isUpdatingState", false)) {
            lockWallpaperData.mShowFlags = 2;
            lockWallpaperData.mWhich = 1073741826;
            updateCurrentWallpapers(lockWallpaperData);
            this.mCurrentMultiWallpaper.mWallpaperName = name;
            this.mCurrentMultiWallpaper.mSecondWallpaperName = name;
            this.mCurrentMultiWallpaper.removeWallpaperData(-2147483647);
            this.mCurrentState = 10;
            updateHostWallpaperInfo();
            VSlog.d("MultiWallpaperController", "setMultiWallpaper W01_W02W11_W12:1 end mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
            return;
        }
        if (data != null && data.getBoolean("isUpdatingFlags", false)) {
            updateEngineForMultiWallpaper(lockWallpaperData);
        } else if (reply != null) {
            try {
                reply.sendResult((Bundle) null);
            } catch (RemoteException e) {
                Slog.w("MultiWallpaperController", "Error sending reply to wallpaper before disconnect", e);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setMultiWallpaperFromW01_W02W11_W12$89(WallpaperData originalLockWallpaperData, ComponentName name, IRemoteCallback reply, MultiWallpaperData wallpaper, Bundle data) {
        WallpaperData secondWallpaperData = this.mCurrentMultiWallpaper.getSecondWallpaperDataOrCreate(true);
        if (data != null && data.getBoolean("isUpdatingState", false)) {
            secondWallpaperData.mShowFlags = 4;
            secondWallpaperData.mWhich = -2147483647;
            secondWallpaperData.wallpaperComponent = originalLockWallpaperData.wallpaperComponent;
            secondWallpaperData.connection = originalLockWallpaperData.connection;
            secondWallpaperData.connection.mWallpaper = secondWallpaperData;
            updateCurrentWallpapers(secondWallpaperData);
            this.mCurrentMultiWallpaper.removeWallpaperData(-2147483646);
            this.mCurrentMultiWallpaper.mLockWallpaperName = name;
            this.mCurrentMultiWallpaper.mSecondLockWallpaperName = name;
            this.mCurrentState = 11;
            updateHostWallpaperInfo();
            VSlog.d("MultiWallpaperController", "setMultiWallpaper W01_W02W11_W12:1 end mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
            return;
        }
        if (data != null && data.getBoolean("isUpdatingFlags", false)) {
            updateEngineForMultiWallpaper(secondWallpaperData);
            return;
        }
        if (reply != null) {
            try {
                reply.sendResult((Bundle) null);
            } catch (RemoteException e) {
                Slog.w("MultiWallpaperController", "Error sending reply to wallpaper before disconnect", e);
            }
        }
        VSlog.d("MultiWallpaperController", "setMultiWallpaper W01_W02W11_W12:1 end engine show mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setMultiWallpaperFromW01_W02W11_W12$90(ComponentName name, IRemoteCallback reply, MultiWallpaperData wallpaper, Bundle data) {
        if (data != null && data.getBoolean("isUpdatingState", false)) {
            this.mCurrentMultiWallpaper.mWallpaperName = name;
            this.mCurrentState = 12;
            updateHostWallpaperInfo();
            VSlog.d("MultiWallpaperController", "setMultiWallpaper W01_W02W11_W12:4 end mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
            return;
        }
        if ((data == null || !data.getBoolean("isUpdatingFlags", false)) && reply != null) {
            try {
                reply.sendResult((Bundle) null);
            } catch (RemoteException e) {
                Slog.w("MultiWallpaperController", "Error sending reply to wallpaper before disconnect", e);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setMultiWallpaperFromW01_W02W11_W12$91(WallpaperData originalLockWallpaperData, ComponentName name, IRemoteCallback reply, MultiWallpaperData wallpaper, Bundle data) {
        WallpaperData secondWallpaperData = this.mCurrentMultiWallpaper.getSecondWallpaperDataOrCreate(true);
        if (data != null && data.getBoolean("isUpdatingState", false)) {
            secondWallpaperData.mShowFlags = 4;
            secondWallpaperData.mWhich = -2147483647;
            secondWallpaperData.wallpaperComponent = originalLockWallpaperData.wallpaperComponent;
            secondWallpaperData.connection = originalLockWallpaperData.connection;
            secondWallpaperData.connection.mWallpaper = secondWallpaperData;
            updateCurrentWallpapers(secondWallpaperData);
            this.mCurrentMultiWallpaper.mLockWallpaperName = name;
            this.mCurrentState = 15;
            updateHostWallpaperInfo();
            VSlog.d("MultiWallpaperController", "setMultiWallpaper W01_W02W11_W12:5 end mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
            return;
        }
        if (data != null && data.getBoolean("isUpdatingFlags", false)) {
            updateEngineForMultiWallpaper(secondWallpaperData);
            return;
        }
        if (reply != null) {
            try {
                reply.sendResult((Bundle) null);
            } catch (RemoteException e) {
                Slog.w("MultiWallpaperController", "Error sending reply to wallpaper before disconnect", e);
            }
        }
        VSlog.d("MultiWallpaperController", "setMultiWallpaper W01_W02W11_W12:5 end engine show mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setMultiWallpaperFromW01_W02W11_W12$92(ComponentName name, IRemoteCallback reply, MultiWallpaperData wallpaper, Bundle data) {
        WallpaperData secondWallpaperData = this.mCurrentMultiWallpaper.getSecondWallpaperDataOrCreate(true);
        if (data != null && data.getBoolean("isUpdatingState", false)) {
            secondWallpaperData.mShowFlags = 4;
            secondWallpaperData.mWhich = -2147483647;
            updateCurrentWallpapers(secondWallpaperData);
            this.mCurrentMultiWallpaper.removeWallpaperData(1073741826);
            this.mCurrentMultiWallpaper.mWallpaperName = name;
            this.mCurrentMultiWallpaper.mLockWallpaperName = name;
            this.mCurrentState = 8;
            updateHostWallpaperInfo();
            VSlog.d("MultiWallpaperController", "setMultiWallpaper W01_W02W11_W12:6 end mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
            return;
        }
        if (data != null && data.getBoolean("isUpdatingFlags", false)) {
            updateEngineForMultiWallpaper(secondWallpaperData);
            return;
        }
        if (reply != null) {
            try {
                reply.sendResult((Bundle) null);
            } catch (RemoteException e) {
                Slog.w("MultiWallpaperController", "Error sending reply to wallpaper before disconnect", e);
            }
        }
        VSlog.d("MultiWallpaperController", "setMultiWallpaper W01_W02W11_W12:6 end engine show mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setMultiWallpaperFromW01_W02W11_W12$93(ComponentName name, IRemoteCallback reply, MultiWallpaperData wallpaper, Bundle data) {
        WallpaperData lockWallpaperData = this.mCurrentMultiWallpaper.getLockWallpaperDataOrCreate(true);
        if (data != null && data.getBoolean("isUpdatingState", false)) {
            lockWallpaperData.mShowFlags = 2;
            lockWallpaperData.mWhich = 1073741826;
            updateCurrentWallpapers(lockWallpaperData);
            this.mCurrentMultiWallpaper.mSecondWallpaperName = name;
            this.mCurrentState = 15;
            updateHostWallpaperInfo();
            VSlog.d("MultiWallpaperController", "setMultiWallpaper W01_W02W11_W12:7 end mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
            return;
        }
        if (data != null && data.getBoolean("isUpdatingFlags", false)) {
            updateEngineForMultiWallpaper(lockWallpaperData);
            return;
        }
        if (reply != null) {
            try {
                reply.sendResult((Bundle) null);
            } catch (RemoteException e) {
                Slog.w("MultiWallpaperController", "Error sending reply to wallpaper before disconnect", e);
            }
        }
        VSlog.d("MultiWallpaperController", "setMultiWallpaper W01_W02W11_W12:7 end engine show mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setMultiWallpaperFromW01_W02W11_W12$94(ComponentName name, IRemoteCallback reply, MultiWallpaperData wallpaper, Bundle data) {
        if (data != null && data.getBoolean("isUpdatingState", false)) {
            this.mCurrentMultiWallpaper.mSecondLockWallpaperName = name;
            this.mCurrentState = 12;
            updateHostWallpaperInfo();
            VSlog.d("MultiWallpaperController", "setMultiWallpaper W01_W02W11_W12:8 end mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
            return;
        }
        if ((data == null || !data.getBoolean("isUpdatingFlags", false)) && reply != null) {
            try {
                reply.sendResult((Bundle) null);
            } catch (RemoteException e) {
                Slog.w("MultiWallpaperController", "Error sending reply to wallpaper before disconnect", e);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setMultiWallpaperFromW01_W02W11_W12$95(ComponentName name, IRemoteCallback reply, MultiWallpaperData wallpaper, Bundle data) {
        WallpaperData lockWallpaperData = this.mCurrentMultiWallpaper.getLockWallpaperDataOrCreate(true);
        if (data != null && data.getBoolean("isUpdatingState", false)) {
            lockWallpaperData.mShowFlags = 2;
            lockWallpaperData.mWhich = 1073741826;
            updateCurrentWallpapers(lockWallpaperData);
            this.mCurrentMultiWallpaper.removeWallpaperData(-2147483646);
            this.mCurrentMultiWallpaper.mSecondWallpaperName = name;
            this.mCurrentMultiWallpaper.mSecondLockWallpaperName = name;
            this.mCurrentState = 3;
            updateHostWallpaperInfo();
            VSlog.d("MultiWallpaperController", "setMultiWallpaper W01_W02W11_W12:7 end mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
            return;
        }
        if (data != null && data.getBoolean("isUpdatingFlags", false)) {
            updateEngineForMultiWallpaper(lockWallpaperData);
            return;
        }
        if (reply != null) {
            try {
                reply.sendResult((Bundle) null);
            } catch (RemoteException e) {
                Slog.w("MultiWallpaperController", "Error sending reply to wallpaper before disconnect", e);
            }
        }
        VSlog.d("MultiWallpaperController", "setMultiWallpaper W01_W02W11_W12:7 end mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
    }

    /* JADX WARN: Failed to find 'out' block for switch in B:2:0x0000. Please report as an issue. */
    public void setMultiWallpaperFromW01W12_W02W11(ComponentName name, int which) {
        switch (which) {
        }
    }

    public void setMultiWallpaperFromW01W12_W02_W11(final ComponentName name, int which, boolean fromImageWallpaper, final IRemoteCallback reply) {
        WallpaperData newWallpaper;
        boolean success = false;
        switch (which) {
            case -2147483647:
                newWallpaper = this.mCurrentMultiWallpaper.getSecondWallpaperDataOrCreate(true);
                IRemoteCallback.Stub callback = updateMultiWallpaperData(this.mCurrentMultiWallpaper, new Consumer() { // from class: com.android.server.wallpaper.MultiWallpaperController$$ExternalSyntheticLambda100
                    @Override // com.android.server.wallpaper.MultiWallpaperController.Consumer
                    public final void accept(Object obj, Object obj2) {
                        this.f$0.lambda$setMultiWallpaperFromW01W12_W02_W11$101(name, reply, (MultiWallpaperController.MultiWallpaperData) obj, (Bundle) obj2);
                    }
                });
                newWallpaper.mShowFlags = 4;
                newWallpaper.mWhich = -2147483647;
                success = this.mService.bindWallpaperComponentLocked(name, true, false, newWallpaper, callback);
                break;
            case -2147483646:
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W12_W02_W11:8 start");
                newWallpaper = this.mCurrentMultiWallpaper.getSecondLockWallpaperDataOrCreate(true);
                IRemoteCallback.Stub callback2 = updateMultiWallpaperData(this.mCurrentMultiWallpaper, new Consumer() { // from class: com.android.server.wallpaper.MultiWallpaperController$$ExternalSyntheticLambda101
                    @Override // com.android.server.wallpaper.MultiWallpaperController.Consumer
                    public final void accept(Object obj, Object obj2) {
                        this.f$0.lambda$setMultiWallpaperFromW01W12_W02_W11$102(name, reply, (MultiWallpaperController.MultiWallpaperData) obj, (Bundle) obj2);
                    }
                });
                newWallpaper.mShowFlags = 8;
                newWallpaper.mWhich = -2147483647;
                success = this.mService.bindWallpaperComponentLocked(name, true, false, newWallpaper, callback2);
                break;
            case -2147483645:
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W12_W02_W11:9 start");
                newWallpaper = this.mCurrentMultiWallpaper.getSecondWallpaperDataOrCreate(true);
                IRemoteCallback.Stub callback3 = updateMultiWallpaperData(this.mCurrentMultiWallpaper, new Consumer() { // from class: com.android.server.wallpaper.MultiWallpaperController$$ExternalSyntheticLambda102
                    @Override // com.android.server.wallpaper.MultiWallpaperController.Consumer
                    public final void accept(Object obj, Object obj2) {
                        this.f$0.lambda$setMultiWallpaperFromW01W12_W02_W11$103(name, reply, (MultiWallpaperController.MultiWallpaperData) obj, (Bundle) obj2);
                    }
                });
                newWallpaper.mShowFlags = 12;
                newWallpaper.mWhich = -2147483633;
                success = this.mService.bindWallpaperComponentLocked(name, true, false, newWallpaper, callback3);
                break;
            case 1:
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W12_W02_W11:1 start");
                final WallpaperData originalWallpaperData = new WallpaperData(this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true));
                newWallpaper = this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true);
                IRemoteCallback.Stub callback4 = updateMultiWallpaperData(this.mCurrentMultiWallpaper, new Consumer() { // from class: com.android.server.wallpaper.MultiWallpaperController$$ExternalSyntheticLambda95
                    @Override // com.android.server.wallpaper.MultiWallpaperController.Consumer
                    public final void accept(Object obj, Object obj2) {
                        this.f$0.lambda$setMultiWallpaperFromW01W12_W02_W11$96(originalWallpaperData, name, reply, (MultiWallpaperController.MultiWallpaperData) obj, (Bundle) obj2);
                    }
                });
                newWallpaper.mShowFlags = 5;
                newWallpaper.mWhich = 1;
                success = this.mService.bindWallpaperComponentLocked(name, true, false, newWallpaper, callback4);
                break;
            case 2:
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W12_W02_W11:2 start");
                newWallpaper = this.mCurrentMultiWallpaper.getLockWallpaperDataOrCreate(true);
                IRemoteCallback.Stub callback5 = updateMultiWallpaperData(this.mCurrentMultiWallpaper, new Consumer() { // from class: com.android.server.wallpaper.MultiWallpaperController$$ExternalSyntheticLambda96
                    @Override // com.android.server.wallpaper.MultiWallpaperController.Consumer
                    public final void accept(Object obj, Object obj2) {
                        this.f$0.lambda$setMultiWallpaperFromW01W12_W02_W11$97(name, reply, (MultiWallpaperController.MultiWallpaperData) obj, (Bundle) obj2);
                    }
                });
                newWallpaper.mShowFlags = 10;
                newWallpaper.mWhich = 2;
                success = this.mService.bindWallpaperComponentLocked(name, true, false, newWallpaper, callback5);
                break;
            case 3:
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W12_W02_W11:3 start");
                newWallpaper = this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true);
                success = bindWallpaperComponentForAllScreen(name, reply);
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W12_W02_W11:3 end");
                break;
            case 1073741825:
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W12_W02_W11:4 start");
                final WallpaperData originalWallpaperData2 = new WallpaperData(this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true));
                newWallpaper = this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true);
                IRemoteCallback.Stub callback6 = updateMultiWallpaperData(this.mCurrentMultiWallpaper, new Consumer() { // from class: com.android.server.wallpaper.MultiWallpaperController$$ExternalSyntheticLambda97
                    @Override // com.android.server.wallpaper.MultiWallpaperController.Consumer
                    public final void accept(Object obj, Object obj2) {
                        this.f$0.lambda$setMultiWallpaperFromW01W12_W02_W11$98(originalWallpaperData2, name, reply, (MultiWallpaperController.MultiWallpaperData) obj, (Bundle) obj2);
                    }
                });
                newWallpaper.mShowFlags = 1;
                newWallpaper.mWhich = 1073741825;
                success = this.mService.bindWallpaperComponentLocked(name, true, false, newWallpaper, callback6);
                break;
            case 1073741826:
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W12_W02_W11:5 start");
                newWallpaper = this.mCurrentMultiWallpaper.getLockWallpaperDataOrCreate(true);
                IRemoteCallback.Stub callback7 = updateMultiWallpaperData(this.mCurrentMultiWallpaper, new Consumer() { // from class: com.android.server.wallpaper.MultiWallpaperController$$ExternalSyntheticLambda98
                    @Override // com.android.server.wallpaper.MultiWallpaperController.Consumer
                    public final void accept(Object obj, Object obj2) {
                        this.f$0.lambda$setMultiWallpaperFromW01W12_W02_W11$99(name, reply, (MultiWallpaperController.MultiWallpaperData) obj, (Bundle) obj2);
                    }
                });
                newWallpaper.mShowFlags = 2;
                newWallpaper.mWhich = 1073741826;
                success = this.mService.bindWallpaperComponentLocked(name, true, false, newWallpaper, callback7);
                break;
            case 1073741827:
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W12_W02_W11:6 start");
                final WallpaperData originalWallpaperData3 = new WallpaperData(this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true));
                newWallpaper = this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true);
                IRemoteCallback.Stub callback8 = updateMultiWallpaperData(this.mCurrentMultiWallpaper, new Consumer() { // from class: com.android.server.wallpaper.MultiWallpaperController$$ExternalSyntheticLambda99
                    @Override // com.android.server.wallpaper.MultiWallpaperController.Consumer
                    public final void accept(Object obj, Object obj2) {
                        this.f$0.lambda$setMultiWallpaperFromW01W12_W02_W11$100(originalWallpaperData3, name, reply, (MultiWallpaperController.MultiWallpaperData) obj, (Bundle) obj2);
                    }
                });
                newWallpaper.mShowFlags = 3;
                newWallpaper.mWhich = 1073741827;
                success = this.mService.bindWallpaperComponentLocked(name, true, false, newWallpaper, callback8);
                break;
            default:
                newWallpaper = this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true);
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W11W12_W02 error.");
                break;
        }
        if (success && !fromImageWallpaper) {
            finishBindWallpaperComponent(newWallpaper, name);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setMultiWallpaperFromW01W12_W02_W11$96(WallpaperData originalWallpaperData, ComponentName name, IRemoteCallback reply, MultiWallpaperData wallpaper, Bundle data) {
        WallpaperData secondLockWallpaperData = this.mCurrentMultiWallpaper.getSecondLockWallpaperDataOrCreate(true);
        if (data != null && data.getBoolean("isUpdatingState", false)) {
            secondLockWallpaperData.mShowFlags = 8;
            secondLockWallpaperData.mWhich = -2147483646;
            secondLockWallpaperData.wallpaperComponent = originalWallpaperData.wallpaperComponent;
            secondLockWallpaperData.connection = originalWallpaperData.connection;
            secondLockWallpaperData.connection.mWallpaper = originalWallpaperData;
            updateCurrentWallpapers(secondLockWallpaperData);
            this.mCurrentMultiWallpaper.removeWallpaperData(-2147483647);
            this.mCurrentMultiWallpaper.mWallpaperName = name;
            this.mCurrentMultiWallpaper.mSecondWallpaperName = name;
            this.mCurrentState = 10;
            updateHostWallpaperInfo();
            VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W12_W02_W11:1 end mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
            return;
        }
        if (data != null && data.getBoolean("isUpdatingFlags", false)) {
            updateEngineForMultiWallpaper(secondLockWallpaperData);
            return;
        }
        if (reply != null) {
            try {
                reply.sendResult((Bundle) null);
            } catch (RemoteException e) {
                Slog.w("MultiWallpaperController", "Error sending reply to wallpaper before disconnect", e);
            }
        }
        VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W12_W02_W11:1 end engine show mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setMultiWallpaperFromW01W12_W02_W11$97(ComponentName name, IRemoteCallback reply, MultiWallpaperData wallpaper, Bundle data) {
        WallpaperData wallpaperData = this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true);
        if (data != null && data.getBoolean("isUpdatingState", false)) {
            wallpaperData.mShowFlags = 1;
            wallpaperData.mWhich = 1073741825;
            updateCurrentWallpapers(wallpaperData);
            this.mCurrentMultiWallpaper.removeWallpaperData(-2147483646);
            this.mCurrentMultiWallpaper.mLockWallpaperName = name;
            this.mCurrentMultiWallpaper.mSecondLockWallpaperName = name;
            this.mCurrentState = 11;
            updateHostWallpaperInfo();
            VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W12_W02_W11:1 end mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
            return;
        }
        if (data != null && data.getBoolean("isUpdatingFlags", false)) {
            updateEngineForMultiWallpaper(wallpaperData);
            return;
        }
        if (reply != null) {
            try {
                reply.sendResult((Bundle) null);
            } catch (RemoteException e) {
                Slog.w("MultiWallpaperController", "Error sending reply to wallpaper before disconnect", e);
            }
        }
        VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W12_W02_W11:1 end engine show mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setMultiWallpaperFromW01W12_W02_W11$98(WallpaperData originalWallpaperData, ComponentName name, IRemoteCallback reply, MultiWallpaperData wallpaper, Bundle data) {
        WallpaperData secondLockWallpaperData = this.mCurrentMultiWallpaper.getSecondLockWallpaperDataOrCreate(true);
        if (data != null && data.getBoolean("isUpdatingState", false)) {
            secondLockWallpaperData.mShowFlags = 8;
            secondLockWallpaperData.mWhich = -2147483646;
            secondLockWallpaperData.wallpaperComponent = originalWallpaperData.wallpaperComponent;
            secondLockWallpaperData.connection = originalWallpaperData.connection;
            secondLockWallpaperData.connection.mWallpaper = originalWallpaperData;
            updateCurrentWallpapers(secondLockWallpaperData);
            this.mCurrentMultiWallpaper.mWallpaperName = name;
            this.mCurrentState = 12;
            updateHostWallpaperInfo();
            VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W12_W02_W11:4 end mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
            return;
        }
        if (data != null && data.getBoolean("isUpdatingFlags", false)) {
            updateEngineForMultiWallpaper(secondLockWallpaperData);
            return;
        }
        if (reply != null) {
            try {
                reply.sendResult((Bundle) null);
            } catch (RemoteException e) {
                Slog.w("MultiWallpaperController", "Error sending reply to wallpaper before disconnect", e);
            }
        }
        VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W12_W02_W11:4 end engine show mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setMultiWallpaperFromW01W12_W02_W11$99(ComponentName name, IRemoteCallback reply, MultiWallpaperData wallpaper, Bundle data) {
        if (data != null && data.getBoolean("isUpdatingState", false)) {
            this.mCurrentMultiWallpaper.mLockWallpaperName = name;
            this.mCurrentState = 14;
            updateHostWallpaperInfo();
            VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W12_W02_W11:5 end mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
            return;
        }
        if ((data == null || !data.getBoolean("isUpdatingFlags", false)) && reply != null) {
            try {
                reply.sendResult((Bundle) null);
            } catch (RemoteException e) {
                Slog.w("MultiWallpaperController", "Error sending reply to wallpaper before disconnect", e);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setMultiWallpaperFromW01W12_W02_W11$100(WallpaperData originalWallpaperData, ComponentName name, IRemoteCallback reply, MultiWallpaperData wallpaper, Bundle data) {
        WallpaperData secondLockWallpaperData = this.mCurrentMultiWallpaper.getSecondLockWallpaperDataOrCreate(true);
        if (data != null && data.getBoolean("isUpdatingState", false)) {
            secondLockWallpaperData.mShowFlags = 8;
            secondLockWallpaperData.mWhich = -2147483646;
            secondLockWallpaperData.wallpaperComponent = originalWallpaperData.wallpaperComponent;
            secondLockWallpaperData.connection = originalWallpaperData.connection;
            secondLockWallpaperData.connection.mWallpaper = originalWallpaperData;
            updateCurrentWallpapers(secondLockWallpaperData);
            this.mCurrentMultiWallpaper.removeWallpaperData(1073741826);
            this.mCurrentMultiWallpaper.mWallpaperName = name;
            this.mCurrentMultiWallpaper.mLockWallpaperName = name;
            this.mCurrentState = 8;
            updateHostWallpaperInfo();
            VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W12_W02_W11:6 end mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
            return;
        }
        updateEngineForMultiWallpaper(secondLockWallpaperData);
        if (reply != null) {
            try {
                reply.sendResult((Bundle) null);
            } catch (RemoteException e) {
                Slog.w("MultiWallpaperController", "Error sending reply to wallpaper before disconnect", e);
            }
        }
        VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W12_W02_W11:6 end engine show mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setMultiWallpaperFromW01W12_W02_W11$101(ComponentName name, IRemoteCallback reply, MultiWallpaperData wallpaper, Bundle data) {
        if (data != null && data.getBoolean("isUpdatingState", false)) {
            this.mCurrentMultiWallpaper.mSecondWallpaperName = name;
            this.mCurrentState = 14;
            updateHostWallpaperInfo();
            VSlog.d("MultiWallpaperController", "setMultiWallpaper W01_W02W11_W12:7 end mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
            return;
        }
        if ((data == null || !data.getBoolean("isUpdatingFlags", false)) && reply != null) {
            try {
                reply.sendResult((Bundle) null);
            } catch (RemoteException e) {
                Slog.w("MultiWallpaperController", "Error sending reply to wallpaper before disconnect", e);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setMultiWallpaperFromW01W12_W02_W11$102(ComponentName name, IRemoteCallback reply, MultiWallpaperData wallpaper, Bundle data) {
        WallpaperData wallpaperData = this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true);
        if (data != null && data.getBoolean("isUpdatingState", false)) {
            wallpaperData.mShowFlags = 1;
            wallpaperData.mWhich = 1073741825;
            updateCurrentWallpapers(wallpaperData);
            this.mCurrentMultiWallpaper.mSecondLockWallpaperName = name;
            this.mCurrentState = 15;
            updateHostWallpaperInfo();
            VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W12_W02_W11:8 end mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
            return;
        }
        if (data != null && data.getBoolean("isUpdatingFlags", false)) {
            updateEngineForMultiWallpaper(wallpaperData);
            return;
        }
        if (reply != null) {
            try {
                reply.sendResult((Bundle) null);
            } catch (RemoteException e) {
                Slog.w("MultiWallpaperController", "Error sending reply to wallpaper before disconnect", e);
            }
        }
        VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W12_W02_W11:8 end engine show mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setMultiWallpaperFromW01W12_W02_W11$103(ComponentName name, IRemoteCallback reply, MultiWallpaperData wallpaper, Bundle data) {
        WallpaperData sysWallpaperData = this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true);
        if (data != null && data.getBoolean("isUpdatingState", false)) {
            sysWallpaperData.mShowFlags = 1;
            sysWallpaperData.mWhich = 1073741825;
            updateCurrentWallpapers(sysWallpaperData);
            this.mCurrentMultiWallpaper.removeWallpaperData(1073741825);
            this.mCurrentMultiWallpaper.mSecondWallpaperName = name;
            this.mCurrentMultiWallpaper.mSecondLockWallpaperName = name;
            this.mCurrentMultiWallpaper.removeWallpaperData(-2147483646);
            this.mCurrentState = 3;
            updateHostWallpaperInfo();
            VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W12_W02_W11:9 end mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
            return;
        }
        if (data != null && data.getBoolean("isUpdatingFlags", false)) {
            updateEngineForMultiWallpaper(sysWallpaperData);
        } else if (reply != null) {
            try {
                reply.sendResult((Bundle) null);
            } catch (RemoteException e) {
                Slog.w("MultiWallpaperController", "Error sending reply to wallpaper before disconnect", e);
            }
        }
    }

    public void setMultiWallpaperFromW01_W02_W11_W12(final ComponentName name, int which, boolean fromImageWallpaper, final IRemoteCallback reply) {
        WallpaperData newWallpaper;
        boolean success = false;
        switch (which) {
            case -2147483647:
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01_W02_W11_W12:7 start");
                newWallpaper = this.mCurrentMultiWallpaper.getSecondWallpaperDataOrCreate(true);
                IRemoteCallback.Stub callback = updateMultiWallpaperData(this.mCurrentMultiWallpaper, new Consumer() { // from class: com.android.server.wallpaper.MultiWallpaperController$$ExternalSyntheticLambda116
                    @Override // com.android.server.wallpaper.MultiWallpaperController.Consumer
                    public final void accept(Object obj, Object obj2) {
                        this.f$0.lambda$setMultiWallpaperFromW01_W02_W11_W12$109(name, reply, (MultiWallpaperController.MultiWallpaperData) obj, (Bundle) obj2);
                    }
                });
                newWallpaper.mShowFlags = 4;
                newWallpaper.mWhich = -2147483647;
                success = this.mService.bindWallpaperComponentLocked(name, true, false, newWallpaper, callback);
                break;
            case -2147483646:
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01_W02_W11_W12:8 start");
                newWallpaper = this.mCurrentMultiWallpaper.getSecondLockWallpaperDataOrCreate(true);
                IRemoteCallback.Stub callback2 = updateMultiWallpaperData(this.mCurrentMultiWallpaper, new Consumer() { // from class: com.android.server.wallpaper.MultiWallpaperController$$ExternalSyntheticLambda117
                    @Override // com.android.server.wallpaper.MultiWallpaperController.Consumer
                    public final void accept(Object obj, Object obj2) {
                        this.f$0.lambda$setMultiWallpaperFromW01_W02_W11_W12$110(name, reply, (MultiWallpaperController.MultiWallpaperData) obj, (Bundle) obj2);
                    }
                });
                newWallpaper.mShowFlags = 8;
                newWallpaper.mWhich = -2147483646;
                success = this.mService.bindWallpaperComponentLocked(name, true, false, newWallpaper, callback2);
                break;
            case -2147483645:
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01_W02_W11_W12:9 start");
                newWallpaper = this.mCurrentMultiWallpaper.getSecondWallpaperDataOrCreate(true);
                IRemoteCallback.Stub callback3 = updateMultiWallpaperData(this.mCurrentMultiWallpaper, new Consumer() { // from class: com.android.server.wallpaper.MultiWallpaperController$$ExternalSyntheticLambda118
                    @Override // com.android.server.wallpaper.MultiWallpaperController.Consumer
                    public final void accept(Object obj, Object obj2) {
                        this.f$0.lambda$setMultiWallpaperFromW01_W02_W11_W12$111(name, reply, (MultiWallpaperController.MultiWallpaperData) obj, (Bundle) obj2);
                    }
                });
                newWallpaper.mShowFlags = 12;
                newWallpaper.mWhich = -2147483633;
                success = this.mService.bindWallpaperComponentLocked(name, true, false, newWallpaper, callback3);
                break;
            case 1:
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01_W02_W11_W12:1 start");
                newWallpaper = this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true);
                IRemoteCallback.Stub callback4 = updateMultiWallpaperData(this.mCurrentMultiWallpaper, new Consumer() { // from class: com.android.server.wallpaper.MultiWallpaperController$$ExternalSyntheticLambda111
                    @Override // com.android.server.wallpaper.MultiWallpaperController.Consumer
                    public final void accept(Object obj, Object obj2) {
                        this.f$0.lambda$setMultiWallpaperFromW01_W02_W11_W12$104(name, reply, (MultiWallpaperController.MultiWallpaperData) obj, (Bundle) obj2);
                    }
                });
                newWallpaper.mShowFlags = 5;
                newWallpaper.mWhich = 1;
                success = this.mService.bindWallpaperComponentLocked(name, true, false, newWallpaper, callback4);
                break;
            case 2:
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01_W02_W11_W12:2 start");
                WallpaperData newWallpaper2 = this.mCurrentMultiWallpaper.getLockWallpaperDataOrCreate(true);
                IRemoteCallback.Stub callback5 = updateMultiWallpaperData(this.mCurrentMultiWallpaper, new Consumer() { // from class: com.android.server.wallpaper.MultiWallpaperController$$ExternalSyntheticLambda112
                    @Override // com.android.server.wallpaper.MultiWallpaperController.Consumer
                    public final void accept(Object obj, Object obj2) {
                        this.f$0.lambda$setMultiWallpaperFromW01_W02_W11_W12$105(name, reply, (MultiWallpaperController.MultiWallpaperData) obj, (Bundle) obj2);
                    }
                });
                newWallpaper2.mShowFlags = 10;
                newWallpaper2.mWhich = 2;
                success = this.mService.bindWallpaperComponentLocked(name, true, false, newWallpaper2, callback5);
                newWallpaper = newWallpaper2;
                break;
            case 3:
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01_W02_W11_W12:3 start");
                newWallpaper = this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true);
                success = bindWallpaperComponentForAllScreen(name, reply);
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01_W02_W11_W12:3 end");
                break;
            case 1073741825:
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01_W02_W11_W12:4 start");
                newWallpaper = this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true);
                IRemoteCallback.Stub callback6 = updateMultiWallpaperData(this.mCurrentMultiWallpaper, new Consumer() { // from class: com.android.server.wallpaper.MultiWallpaperController$$ExternalSyntheticLambda113
                    @Override // com.android.server.wallpaper.MultiWallpaperController.Consumer
                    public final void accept(Object obj, Object obj2) {
                        this.f$0.lambda$setMultiWallpaperFromW01_W02_W11_W12$106(name, reply, (MultiWallpaperController.MultiWallpaperData) obj, (Bundle) obj2);
                    }
                });
                newWallpaper.mShowFlags = 1;
                newWallpaper.mWhich = 1073741825;
                success = this.mService.bindWallpaperComponentLocked(name, true, false, newWallpaper, callback6);
                break;
            case 1073741826:
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01_W02_W11_W12:5 start");
                WallpaperData newWallpaper3 = this.mCurrentMultiWallpaper.getLockWallpaperDataOrCreate(true);
                IRemoteCallback.Stub callback7 = updateMultiWallpaperData(this.mCurrentMultiWallpaper, new Consumer() { // from class: com.android.server.wallpaper.MultiWallpaperController$$ExternalSyntheticLambda114
                    @Override // com.android.server.wallpaper.MultiWallpaperController.Consumer
                    public final void accept(Object obj, Object obj2) {
                        this.f$0.lambda$setMultiWallpaperFromW01_W02_W11_W12$107(name, reply, (MultiWallpaperController.MultiWallpaperData) obj, (Bundle) obj2);
                    }
                });
                newWallpaper3.mShowFlags = 2;
                newWallpaper3.mWhich = 1073741826;
                success = this.mService.bindWallpaperComponentLocked(name, true, false, newWallpaper3, callback7);
                newWallpaper = newWallpaper3;
                break;
            case 1073741827:
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01_W02_W11_W12:6 start");
                newWallpaper = this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true);
                IRemoteCallback.Stub callback8 = updateMultiWallpaperData(this.mCurrentMultiWallpaper, new Consumer() { // from class: com.android.server.wallpaper.MultiWallpaperController$$ExternalSyntheticLambda115
                    @Override // com.android.server.wallpaper.MultiWallpaperController.Consumer
                    public final void accept(Object obj, Object obj2) {
                        this.f$0.lambda$setMultiWallpaperFromW01_W02_W11_W12$108(name, reply, (MultiWallpaperController.MultiWallpaperData) obj, (Bundle) obj2);
                    }
                });
                newWallpaper.mShowFlags = 3;
                newWallpaper.mWhich = 1073741827;
                success = this.mService.bindWallpaperComponentLocked(name, true, false, newWallpaper, callback8);
                break;
            default:
                newWallpaper = this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true);
                VSlog.d("MultiWallpaperController", "setMultiWallpaper W01W11W12_W02 error.");
                break;
        }
        if (success && !fromImageWallpaper) {
            finishBindWallpaperComponent(newWallpaper, name);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setMultiWallpaperFromW01_W02_W11_W12$104(ComponentName name, IRemoteCallback reply, MultiWallpaperData wallpaper, Bundle data) {
        if (data != null && data.getBoolean("isUpdatingState", false)) {
            this.mCurrentMultiWallpaper.mSecondWallpaperName = name;
            this.mCurrentMultiWallpaper.mWallpaperName = name;
            this.mCurrentMultiWallpaper.removeWallpaperData(-2147483647);
            this.mCurrentState = 10;
            VSlog.d("MultiWallpaperController", "setMultiWallpaper W01_W02_W11_W12:1 end mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
            return;
        }
        if ((data == null || !data.getBoolean("isUpdatingFlags", false)) && reply != null) {
            try {
                reply.sendResult((Bundle) null);
            } catch (RemoteException e) {
                Slog.w("MultiWallpaperController", "Error sending reply to wallpaper before disconnect", e);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setMultiWallpaperFromW01_W02_W11_W12$105(ComponentName name, IRemoteCallback reply, MultiWallpaperData wallpaper, Bundle data) {
        if (data != null && data.getBoolean("isUpdatingState", false)) {
            this.mCurrentMultiWallpaper.mSecondLockWallpaperName = name;
            this.mCurrentMultiWallpaper.mLockWallpaperName = name;
            this.mCurrentState = 11;
            updateHostWallpaperInfo();
            VSlog.d("MultiWallpaperController", "setMultiWallpaper W01_W02_W11_W12:2 end mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
            return;
        }
        if ((data == null || !data.getBoolean("isUpdatingFlags", false)) && reply != null) {
            try {
                reply.sendResult((Bundle) null);
            } catch (RemoteException e) {
                Slog.w("MultiWallpaperController", "Error sending reply to wallpaper before disconnect", e);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setMultiWallpaperFromW01_W02_W11_W12$106(ComponentName name, IRemoteCallback reply, MultiWallpaperData wallpaper, Bundle data) {
        if (data != null && data.getBoolean("isUpdatingState", false)) {
            this.mCurrentMultiWallpaper.mWallpaperName = name;
            this.mCurrentState = 15;
            updateHostWallpaperInfo();
            VSlog.d("MultiWallpaperController", "setMultiWallpaper W01_W02_W11_W12:4 end mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
            return;
        }
        if ((data == null || !data.getBoolean("isUpdatingFlags", false)) && reply != null) {
            try {
                reply.sendResult((Bundle) null);
            } catch (RemoteException e) {
                Slog.w("MultiWallpaperController", "Error sending reply to wallpaper before disconnect", e);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setMultiWallpaperFromW01_W02_W11_W12$107(ComponentName name, IRemoteCallback reply, MultiWallpaperData wallpaper, Bundle data) {
        if (data != null && data.getBoolean("isUpdatingState", false)) {
            this.mCurrentMultiWallpaper.mLockWallpaperName = name;
            this.mCurrentState = 15;
            updateHostWallpaperInfo();
            VSlog.d("MultiWallpaperController", "setMultiWallpaper W01_W02_W11_W12:5 end mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
            return;
        }
        if ((data == null || !data.getBoolean("isUpdatingFlags", false)) && reply != null) {
            try {
                reply.sendResult((Bundle) null);
            } catch (RemoteException e) {
                Slog.w("MultiWallpaperController", "Error sending reply to wallpaper before disconnect", e);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setMultiWallpaperFromW01_W02_W11_W12$108(ComponentName name, IRemoteCallback reply, MultiWallpaperData wallpaper, Bundle data) {
        if (data != null && data.getBoolean("isUpdatingState", false)) {
            this.mCurrentMultiWallpaper.mWallpaperName = name;
            this.mCurrentMultiWallpaper.mLockWallpaperName = name;
            this.mCurrentMultiWallpaper.removeWallpaperData(1073741826);
            this.mCurrentState = 8;
            updateHostWallpaperInfo();
            VSlog.d("MultiWallpaperController", "setMultiWallpaper W01_W02_W11_W12:6 end mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
            return;
        }
        if ((data == null || !data.getBoolean("isUpdatingFlags", false)) && reply != null) {
            try {
                reply.sendResult((Bundle) null);
            } catch (RemoteException e) {
                Slog.w("MultiWallpaperController", "Error sending reply to wallpaper before disconnect", e);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setMultiWallpaperFromW01_W02_W11_W12$109(ComponentName name, IRemoteCallback reply, MultiWallpaperData wallpaper, Bundle data) {
        if (data != null && data.getBoolean("isUpdatingState", false)) {
            this.mCurrentMultiWallpaper.mSecondWallpaperName = name;
            this.mCurrentState = 15;
            updateHostWallpaperInfo();
            VSlog.d("MultiWallpaperController", "setMultiWallpaper W01_W02_W11_W12:7 end mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
            return;
        }
        if ((data == null || !data.getBoolean("isUpdatingFlags", false)) && reply != null) {
            try {
                reply.sendResult((Bundle) null);
            } catch (RemoteException e) {
                Slog.w("MultiWallpaperController", "Error sending reply to wallpaper before disconnect", e);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setMultiWallpaperFromW01_W02_W11_W12$110(ComponentName name, IRemoteCallback reply, MultiWallpaperData wallpaper, Bundle data) {
        if (data != null && data.getBoolean("isUpdatingState", false)) {
            this.mCurrentMultiWallpaper.mSecondLockWallpaperName = name;
            this.mCurrentState = 15;
            updateHostWallpaperInfo();
            VSlog.d("MultiWallpaperController", "setMultiWallpaper W01_W02_W11_W12:8 end mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
            return;
        }
        if ((data == null || !data.getBoolean("isUpdatingFlags", false)) && reply != null) {
            try {
                reply.sendResult((Bundle) null);
            } catch (RemoteException e) {
                Slog.w("MultiWallpaperController", "Error sending reply to wallpaper before disconnect", e);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setMultiWallpaperFromW01_W02_W11_W12$111(ComponentName name, IRemoteCallback reply, MultiWallpaperData wallpaper, Bundle data) {
        if (data != null && data.getBoolean("isUpdatingState", false)) {
            this.mCurrentMultiWallpaper.removeWallpaperData(-2147483646);
            this.mCurrentMultiWallpaper.mSecondWallpaperName = name;
            this.mCurrentMultiWallpaper.mSecondLockWallpaperName = name;
            this.mCurrentState = 3;
            updateHostWallpaperInfo();
            VSlog.d("MultiWallpaperController", "setMultiWallpaper W01_W02_W11_W12:9 end mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
            return;
        }
        if ((data == null || !data.getBoolean("isUpdatingFlags", false)) && reply != null) {
            try {
                reply.sendResult((Bundle) null);
            } catch (RemoteException e) {
                Slog.w("MultiWallpaperController", "Error sending reply to wallpaper before disconnect", e);
            }
        }
    }

    public boolean bindWallpaperComponentForAllScreen(final ComponentName name, final IRemoteCallback reply) {
        VSlog.d("MultiWallpaperController", "setMultiWallpaper bindWallpaperComponentForAllScreen: start");
        WallpaperData newWallpaper = this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true);
        IRemoteCallback.Stub callback = updateMultiWallpaperData(this.mCurrentMultiWallpaper, new Consumer() { // from class: com.android.server.wallpaper.MultiWallpaperController$$ExternalSyntheticLambda127
            @Override // com.android.server.wallpaper.MultiWallpaperController.Consumer
            public final void accept(Object obj, Object obj2) {
                this.f$0.lambda$bindWallpaperComponentForAllScreen$112(name, reply, (MultiWallpaperController.MultiWallpaperData) obj, (Bundle) obj2);
            }
        });
        newWallpaper.mShowFlags = 15;
        newWallpaper.mWhich = 3;
        return this.mService.bindWallpaperComponentLocked(name, true, false, newWallpaper, callback);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$bindWallpaperComponentForAllScreen$112(ComponentName name, IRemoteCallback reply, MultiWallpaperData wallpaper, Bundle data) {
        if (data != null && data.getBoolean("isUpdatingState", false)) {
            this.mCurrentMultiWallpaper.mWallpaperName = name;
            this.mCurrentMultiWallpaper.mLockWallpaperName = name;
            this.mCurrentMultiWallpaper.mSecondWallpaperName = name;
            this.mCurrentMultiWallpaper.mSecondLockWallpaperName = name;
            this.mCurrentMultiWallpaper.removeWallpaperData(1073741826);
            this.mCurrentMultiWallpaper.removeWallpaperData(-2147483647);
            this.mCurrentMultiWallpaper.removeWallpaperData(-2147483646);
            this.mCurrentState = 4;
            updateHostWallpaperInfo();
            VSlog.d("MultiWallpaperController", "setMultiWallpaper bindWallpaperComponentForAllScreen: end mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
            return;
        }
        if ((data == null || !data.getBoolean("isUpdatingFlags", false)) && reply != null) {
            try {
                reply.sendResult((Bundle) null);
            } catch (RemoteException e) {
                Slog.w("MultiWallpaperController", "Error sending reply to wallpaper before disconnect", e);
            }
        }
    }

    public void finishBindWallpaperComponent(WallpaperData newWallpaper, ComponentName name) {
        boolean same = this.mService.changingToSame(name, newWallpaper);
        if (!same) {
            newWallpaper.primaryColors = null;
        } else if (newWallpaper.connection != null) {
            newWallpaper.connection.forEachDisplayConnector(new java.util.function.Consumer() { // from class: com.android.server.wallpaper.MultiWallpaperController$$ExternalSyntheticLambda56
                @Override // java.util.function.Consumer
                public final void accept(Object obj) {
                    this.f$0.lambda$finishBindWallpaperComponent$113((WallpaperManagerService.DisplayConnector) obj);
                }
            });
        }
        newWallpaper.wallpaperId = WallpaperUtils.makeWallpaperIdLocked();
        this.mService.notifyCallbacksLocked(newWallpaper);
        this.mShouldNotifyColors = true;
        if (name != null) {
            updateWallpaperResDbInfo(this.mWhich, name.toString(), this.mService.mCurrentUserId);
        }
        updateJingShenWallpaperDbInfo(this.mIsJingShenWallpaper ? this.mWhich | 32 : this.mWhich, this.mService.mCurrentUserId);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$finishBindWallpaperComponent$113(WallpaperManagerService.DisplayConnector displayConnector) {
        try {
            if (displayConnector.mEngine != null) {
                displayConnector.mEngine.dispatchWallpaperCommand("android.wallpaper.reapply", 0, 0, 0, (Bundle) null);
            }
        } catch (RemoteException e) {
            Slog.w("MultiWallpaperController", "Error sending apply message to wallpaper", e);
        }
    }

    /* JADX WARN: Failed to find 'out' block for switch in B:3:0x0002. Please report as an issue. */
    private void notifyCallbacksLocked() {
        switch (this.mCurrentState) {
        }
    }

    public void maybeDetachLastWallpapers(WallpaperData newWallpaper) {
        if (getUserId(newWallpaper.userId) != this.mCurrentMultiWallpaper.mUserId || newWallpaper.equals(this.mService.mFallbackWallpaper)) {
            if (newWallpaper != null) {
                VSlog.d("MultiWallpaperController", "updateCurrentWallpapers error! newWallpaper.userId =" + newWallpaper.userId + " mCurrentMultiWallpaper.mUserId =" + this.mCurrentMultiWallpaper.mUserId);
                return;
            }
            return;
        }
        boolean homeUpdated = (newWallpaper.mShowFlags & 1) != 0;
        boolean lockUpdated = (newWallpaper.mShowFlags & 2) != 0;
        boolean secondHomeUpdated = (newWallpaper.mShowFlags & 4) != 0;
        boolean secondLockUpdated = (newWallpaper.mShowFlags & 8) != 0;
        VSlog.d("MultiWallpaperController", "maybeDetachLastWallpapers mCurrentState:" + this.mCurrentState + " newWallpaper =" + newWallpaper + " newWallpaper.mShowFlags =" + (newWallpaper == null ? "--" : Integer.valueOf(newWallpaper.mShowFlags)) + " mLastWallpaper.mShowFlags =" + (this.mService.mLastWallpaper == null ? "--" : Integer.valueOf(this.mService.mLastWallpaper.mShowFlags)) + " mLastLockWallpaper.mShowFlags =" + (this.mService.mLastLockWallpaper == null ? "--" : Integer.valueOf(this.mService.mLastLockWallpaper.mShowFlags)) + " mLastSecondWallpaper.mShowFlags =" + (this.mLastSecondWallpaper == null ? "--" : Integer.valueOf(this.mLastSecondWallpaper.mShowFlags)) + " mLastSecondLockWallpaper.mShowFlags =" + (this.mLastSecondLockWallpaper != null ? Integer.valueOf(this.mLastSecondLockWallpaper.mShowFlags) : "--") + " mLastFlagShow =" + this.mCurrentMultiWallpaper.mLastFlagShow + " mLastLockFlagShow =" + this.mCurrentMultiWallpaper.mLastLockFlagShow + " mLastSecondFlagShow =" + this.mCurrentMultiWallpaper.mLastSecondFlagShow + " mLastSecondLockFlagShow =" + this.mCurrentMultiWallpaper.mLastSecondLockFlagShow + " mCurrentMultiWallpaper =" + this.mCurrentMultiWallpaper.toString() + " caller =" + Debug.getCallers(5));
        if (this.mService.mLastWallpaper != null && homeUpdated && newWallpaper.mShowFlags >= this.mCurrentMultiWallpaper.mLastFlagShow && (this.mCurrentMultiWallpaper.mLastFlagShow & newWallpaper.mShowFlags) == this.mCurrentMultiWallpaper.mLastFlagShow) {
            VSlog.d("MultiWallpaperController", "maybeDetachLastWallpapers detachWallpaperLocked mLastWallpaper:" + this.mService.mLastWallpaper);
            this.mService.detachWallpaperLocked(this.mService.mLastWallpaper);
        }
        if (this.mService.mLastLockWallpaper != null && lockUpdated && newWallpaper.mShowFlags >= this.mCurrentMultiWallpaper.mLastLockFlagShow && (this.mCurrentMultiWallpaper.mLastLockFlagShow & newWallpaper.mShowFlags) == this.mCurrentMultiWallpaper.mLastLockFlagShow) {
            VSlog.d("MultiWallpaperController", "maybeDetachLastWallpapers detachWallpaperLocked mLastLockWallpaper:" + this.mService.mLastLockWallpaper);
            this.mService.detachWallpaperLocked(this.mService.mLastLockWallpaper);
        }
        if (this.mLastSecondWallpaper != null && secondHomeUpdated && newWallpaper.mShowFlags >= this.mCurrentMultiWallpaper.mLastSecondFlagShow && (this.mCurrentMultiWallpaper.mLastSecondFlagShow & newWallpaper.mShowFlags) == this.mCurrentMultiWallpaper.mLastSecondFlagShow) {
            VSlog.d("MultiWallpaperController", "maybeDetachLastWallpapers detachWallpaperLocked mLastSecondWallpaper:" + this.mLastSecondWallpaper);
            this.mService.detachWallpaperLocked(this.mLastSecondWallpaper);
        }
        if (this.mLastSecondLockWallpaper != null && secondLockUpdated && newWallpaper.mShowFlags >= this.mCurrentMultiWallpaper.mLastSecondLockFlagShow && (this.mCurrentMultiWallpaper.mLastSecondLockFlagShow & newWallpaper.mShowFlags) == this.mCurrentMultiWallpaper.mLastSecondLockFlagShow) {
            VSlog.d("MultiWallpaperController", "maybeDetachLastWallpapers detachWallpaperLocked mLastSecondLockWallpaper:" + this.mLastSecondLockWallpaper);
            this.mService.detachWallpaperLocked(this.mLastSecondLockWallpaper);
        }
    }

    public void updateCurrentWallpapers(WallpaperData newWallpaper) {
        updateCurrentWallpapers(newWallpaper, false);
    }

    public void updateCurrentWallpapers(WallpaperData newWallpaper, boolean fromService) {
        if (newWallpaper == null || getUserId(newWallpaper.userId) != this.mCurrentMultiWallpaper.mUserId) {
            if (newWallpaper != null) {
                VSlog.d("MultiWallpaperController", "updateCurrentWallpapers error! newWallpaper.userId =" + newWallpaper.userId + " mCurrentMultiWallpaper.mUserId =" + this.mCurrentMultiWallpaper.mUserId);
                return;
            }
            return;
        }
        if (newWallpaper == this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(false)) {
            this.mService.mLastWallpaper = newWallpaper;
            this.mCurrentMultiWallpaper.mLastFlagShow = newWallpaper.mShowFlags;
        }
        if (newWallpaper == this.mCurrentMultiWallpaper.getLockWallpaperDataOrCreate(false)) {
            this.mService.mLastLockWallpaper = newWallpaper;
            this.mCurrentMultiWallpaper.mLastLockFlagShow = newWallpaper.mShowFlags;
        }
        if (newWallpaper == this.mCurrentMultiWallpaper.getSecondWallpaperDataOrCreate(false)) {
            this.mLastSecondWallpaper = newWallpaper;
            this.mCurrentMultiWallpaper.mLastSecondFlagShow = newWallpaper.mShowFlags;
        }
        if (newWallpaper == this.mCurrentMultiWallpaper.getSecondLockWallpaperDataOrCreate(false)) {
            this.mLastSecondLockWallpaper = newWallpaper;
            this.mCurrentMultiWallpaper.mLastSecondLockFlagShow = newWallpaper.mShowFlags;
        }
        if (fromService && newWallpaper.connection != null && newWallpaper.connection.mReply != null) {
            try {
                Bundle bundle = new Bundle();
                bundle.putBoolean("isUpdatingState", true);
                VSlog.d("MultiWallpaperController", "updateCurrentWallpapers isUpdatingState!");
                newWallpaper.connection.mReply.sendResult(bundle);
            } catch (RemoteException e) {
                Slog.w("MultiWallpaperController", "Error sending reply to wallpaper before disconnect", e);
            }
        }
    }

    public int migrateStaticSystemToLockAndUpdateWhich(int which, int userId) {
        WallpaperData originalSystemWallpaper = (WallpaperData) this.mService.mWallpaperMap.get(which > 0 ? userId : getFolderUserId(userId));
        if (originalSystemWallpaper == null) {
            throw new IllegalStateException("Wallpaper not yet initialized for user " + userId);
        }
        boolean systemIsStatic = this.mService.mImageWallpaper.equals(originalSystemWallpaper.wallpaperComponent);
        boolean systemIsBoth = this.mService.mLockWallpaperMap.get(which > 0 ? userId : getFolderUserId(userId)) == null;
        if (getWhichForCompatic(which) == 1 && systemIsBoth && systemIsStatic) {
            VSlog.d("MultiWallpaperController", "Migrating current wallpaper to be lock-only beforeupdating system wallpaper");
            this.mService.migrateStaticSystemToLockWallpaperLocked(which > 0 ? userId : getFolderUserId(userId));
        }
        return which;
    }

    public int migrateStaticSystemToLockAndUpdateWhichForLiveWallpaper(int which, int userId) {
        WallpaperData originalSystemWallpaper = (WallpaperData) this.mService.mWallpaperMap.get(which > 0 ? userId : getFolderUserId(userId));
        if (originalSystemWallpaper == null) {
            throw new IllegalStateException("Wallpaper not yet initialized for user " + userId);
        }
        if (this.mService.mImageWallpaper.equals(originalSystemWallpaper.wallpaperComponent) && this.mService.mLockWallpaperMap.get(userId) == null) {
            VSlog.d("MultiWallpaperController", "Migrating current wallpaper to be lock-only beforeupdating system wallpaper");
            this.mService.migrateStaticSystemToLockWallpaperLocked(which > 0 ? userId : getFolderUserId(userId));
        }
        if (this.mService.mLockWallpaperMap.get(userId) == null) {
            return which | 2;
        }
        return which;
    }

    private void updateHostWallpaperInfo() {
        WallpaperData wallpaper = this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true);
        wallpaper.secondWallpaperComponent = this.mCurrentMultiWallpaper.mSecondWallpaperName;
        wallpaper.lockWallpaperComponent = this.mCurrentMultiWallpaper.mLockWallpaperName;
        wallpaper.secondLockWallpaperComponent = this.mCurrentMultiWallpaper.mSecondLockWallpaperName;
        this.mService.saveSettingsLocked(this.mCurrentMultiWallpaper.mUserId);
    }

    public void writeWallpaperAttributesForMultiService(TypedXmlSerializer out, WallpaperData wallpaper) throws IllegalStateException, IOException, IllegalArgumentException {
        VSlog.v("MultiWallpaperController", "writeWallpaperAttributesForMultiService: wallpaperComponent" + wallpaper.wallpaperComponent + " nextWallpaperComponent =" + wallpaper.nextWallpaperComponent + " lockWallpaperComponent =" + wallpaper.lockWallpaperComponent + " secondWallpaperComponent =" + wallpaper.secondWallpaperComponent + " secondLockWallpaperComponent =" + wallpaper.secondLockWallpaperComponent + " caller =" + Debug.getCallers(5));
        if (wallpaper.lockWallpaperComponent != null) {
            out.attribute((String) null, "lockWallpaperComponent", wallpaper.lockWallpaperComponent.flattenToShortString());
        }
        if (wallpaper.secondWallpaperComponent != null) {
            out.attribute((String) null, "secondWallpaperComponent", wallpaper.secondWallpaperComponent.flattenToShortString());
        }
        if (wallpaper.secondLockWallpaperComponent != null) {
            out.attribute((String) null, "secondLockWallpaperComponent", wallpaper.secondLockWallpaperComponent.flattenToShortString());
        }
        out.attributeInt((String) null, "showFlags", wallpaper.mShowFlags);
    }

    public void switchUserForMultiService(final WallpaperData wallpaper, final IRemoteCallback reply) {
        this.mCurrentMultiWallpaper.switchUserId(this.mService.mCurrentUserId);
        this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true);
        this.mCurrentMultiWallpaper.getSecondWallpaperDataOrCreate(true);
        WallpaperData secondSystemWallpaper = this.mService.getWallpaperSafeLocked(getFolderUserId(this.mService.mCurrentUserId), 1);
        WallpaperUtils.getWallpaperDir(getFolderUserId(this.mService.mCurrentUserId)).mkdirs();
        WallpaperUtils.getWallpaperDir(this.mService.mCurrentUserId).mkdirs();
        if (secondSystemWallpaper.wallpaperObserver == null) {
            WallpaperManagerService wallpaperManagerService = this.mService;
            Objects.requireNonNull(wallpaperManagerService);
            secondSystemWallpaper.wallpaperObserver = new WallpaperManagerService.WallpaperObserver(wallpaperManagerService, secondSystemWallpaper);
        }
        VSlog.d("MultiWallpaperController", "switchUserForMultiService secondSystemWallpaper =" + secondSystemWallpaper);
        secondSystemWallpaper.wallpaperObserver.startWatching();
        int currentState = generateMultiWallpaperState(wallpaper);
        VSlog.d("MultiWallpaperController", "switchUserForMultiService currentState =" + currentState);
        wallpaper.mShowFlags = 15;
        this.mService.switchWallpaper(wallpaper, reply);
        switch (currentState) {
            case 1:
                WallpaperData newWallpaper = this.mCurrentMultiWallpaper.getLockWallpaperDataOrCreate(true);
                IRemoteCallback.Stub callback = updateMultiWallpaperData(this.mCurrentMultiWallpaper, new Consumer() { // from class: com.android.server.wallpaper.MultiWallpaperController$$ExternalSyntheticLambda57
                    @Override // com.android.server.wallpaper.MultiWallpaperController.Consumer
                    public final void accept(Object obj, Object obj2) {
                        this.f$0.lambda$switchUserForMultiService$114(wallpaper, reply, (MultiWallpaperController.MultiWallpaperData) obj, (Bundle) obj2);
                    }
                });
                newWallpaper.mShowFlags = 2;
                newWallpaper.mWhich = 1073741826;
                this.mService.bindWallpaperComponentLocked(wallpaper.lockWallpaperComponent, true, false, newWallpaper, callback);
                break;
            case 2:
                WallpaperData newWallpaper2 = this.mCurrentMultiWallpaper.getLockWallpaperDataOrCreate(true);
                IRemoteCallback.Stub callback2 = updateMultiWallpaperData(this.mCurrentMultiWallpaper, new Consumer() { // from class: com.android.server.wallpaper.MultiWallpaperController$$ExternalSyntheticLambda61
                    @Override // com.android.server.wallpaper.MultiWallpaperController.Consumer
                    public final void accept(Object obj, Object obj2) {
                        this.f$0.lambda$switchUserForMultiService$115(wallpaper, reply, (MultiWallpaperController.MultiWallpaperData) obj, (Bundle) obj2);
                    }
                });
                newWallpaper2.mShowFlags = 14;
                newWallpaper2.mWhich = 3;
                this.mService.bindWallpaperComponentLocked(wallpaper.lockWallpaperComponent, true, false, newWallpaper2, callback2);
                break;
            case 3:
                WallpaperData newWallpaper3 = this.mCurrentMultiWallpaper.getLockWallpaperDataOrCreate(true);
                WallpaperData secondWallpaper = this.mCurrentMultiWallpaper.getSecondWallpaperDataOrCreate(true);
                IRemoteCallback.Stub callback3 = updateMultiWallpaperData(this.mCurrentMultiWallpaper, new Consumer() { // from class: com.android.server.wallpaper.MultiWallpaperController$$ExternalSyntheticLambda62
                    @Override // com.android.server.wallpaper.MultiWallpaperController.Consumer
                    public final void accept(Object obj, Object obj2) {
                        this.f$0.lambda$switchUserForMultiService$116(wallpaper, reply, (MultiWallpaperController.MultiWallpaperData) obj, (Bundle) obj2);
                    }
                });
                newWallpaper3.mShowFlags = 2;
                newWallpaper3.mWhich = 1073741826;
                secondWallpaper.mShowFlags = 12;
                secondWallpaper.mWhich = -2147483633;
                boolean success = this.mService.bindWallpaperComponentLocked(wallpaper.lockWallpaperComponent, true, false, newWallpaper3, (IRemoteCallback) null) | this.mService.bindWallpaperComponentLocked(wallpaper.secondWallpaperComponent, true, false, secondWallpaper, callback3);
                break;
            case 4:
                this.mCurrentMultiWallpaper.removeWallpaperData(1073741826);
                this.mCurrentMultiWallpaper.removeWallpaperData(-2147483647);
                this.mCurrentMultiWallpaper.removeWallpaperData(-2147483646);
                this.mCurrentMultiWallpaper.mWallpaperName = wallpaper.wallpaperComponent;
                this.mCurrentMultiWallpaper.mLockWallpaperName = wallpaper.wallpaperComponent;
                this.mCurrentMultiWallpaper.mSecondLockWallpaperName = wallpaper.wallpaperComponent;
                this.mCurrentMultiWallpaper.mSecondWallpaperName = wallpaper.wallpaperComponent;
                this.mCurrentState = 4;
                updateHostWallpaperInfo();
                break;
            case 5:
                WallpaperData newWallpaper4 = this.mCurrentMultiWallpaper.getSecondWallpaperDataOrCreate(true);
                IRemoteCallback.Stub callback4 = updateMultiWallpaperData(this.mCurrentMultiWallpaper, new Consumer() { // from class: com.android.server.wallpaper.MultiWallpaperController$$ExternalSyntheticLambda63
                    @Override // com.android.server.wallpaper.MultiWallpaperController.Consumer
                    public final void accept(Object obj, Object obj2) {
                        this.f$0.lambda$switchUserForMultiService$117(wallpaper, reply, (MultiWallpaperController.MultiWallpaperData) obj, (Bundle) obj2);
                    }
                });
                newWallpaper4.mShowFlags = 12;
                newWallpaper4.mWhich = -2147483633;
                this.mService.bindWallpaperComponentLocked(wallpaper.secondWallpaperComponent, true, false, newWallpaper4, callback4);
                break;
            case 6:
                WallpaperData newWallpaper5 = this.mCurrentMultiWallpaper.getSecondLockWallpaperDataOrCreate(true);
                IRemoteCallback.Stub callback5 = updateMultiWallpaperData(this.mCurrentMultiWallpaper, new Consumer() { // from class: com.android.server.wallpaper.MultiWallpaperController$$ExternalSyntheticLambda64
                    @Override // com.android.server.wallpaper.MultiWallpaperController.Consumer
                    public final void accept(Object obj, Object obj2) {
                        this.f$0.lambda$switchUserForMultiService$118(wallpaper, reply, (MultiWallpaperController.MultiWallpaperData) obj, (Bundle) obj2);
                    }
                });
                newWallpaper5.mShowFlags = 8;
                newWallpaper5.mWhich = -2147483646;
                this.mService.bindWallpaperComponentLocked(wallpaper.secondLockWallpaperComponent, true, false, newWallpaper5, callback5);
                break;
            case 7:
                WallpaperData newWallpaper6 = this.mCurrentMultiWallpaper.getSecondWallpaperDataOrCreate(true);
                IRemoteCallback.Stub callback6 = updateMultiWallpaperData(this.mCurrentMultiWallpaper, new Consumer() { // from class: com.android.server.wallpaper.MultiWallpaperController$$ExternalSyntheticLambda65
                    @Override // com.android.server.wallpaper.MultiWallpaperController.Consumer
                    public final void accept(Object obj, Object obj2) {
                        this.f$0.lambda$switchUserForMultiService$119(wallpaper, reply, (MultiWallpaperController.MultiWallpaperData) obj, (Bundle) obj2);
                    }
                });
                newWallpaper6.mShowFlags = 4;
                newWallpaper6.mWhich = -2147483647;
                this.mService.bindWallpaperComponentLocked(wallpaper.secondWallpaperComponent, true, false, newWallpaper6, callback6);
                break;
            case 8:
                WallpaperData newWallpaper7 = this.mCurrentMultiWallpaper.getSecondWallpaperDataOrCreate(true);
                WallpaperData secondLockWallpaper = this.mCurrentMultiWallpaper.getSecondLockWallpaperDataOrCreate(true);
                IRemoteCallback.Stub callback7 = updateMultiWallpaperData(this.mCurrentMultiWallpaper, new Consumer() { // from class: com.android.server.wallpaper.MultiWallpaperController$$ExternalSyntheticLambda66
                    @Override // com.android.server.wallpaper.MultiWallpaperController.Consumer
                    public final void accept(Object obj, Object obj2) {
                        this.f$0.lambda$switchUserForMultiService$120(wallpaper, reply, (MultiWallpaperController.MultiWallpaperData) obj, (Bundle) obj2);
                    }
                });
                newWallpaper7.mShowFlags = 4;
                newWallpaper7.mWhich = -2147483647;
                secondLockWallpaper.mShowFlags = 8;
                secondLockWallpaper.mWhich = -2147483646;
                boolean success2 = this.mService.bindWallpaperComponentLocked(wallpaper.secondWallpaperComponent, true, false, newWallpaper7, (IRemoteCallback) null) | this.mService.bindWallpaperComponentLocked(wallpaper.secondLockWallpaperComponent, true, false, secondLockWallpaper, callback7);
                break;
            case 9:
                WallpaperData newWallpaper8 = this.mCurrentMultiWallpaper.getLockWallpaperDataOrCreate(true);
                IRemoteCallback.Stub callback8 = updateMultiWallpaperData(this.mCurrentMultiWallpaper, new Consumer() { // from class: com.android.server.wallpaper.MultiWallpaperController$$ExternalSyntheticLambda67
                    @Override // com.android.server.wallpaper.MultiWallpaperController.Consumer
                    public final void accept(Object obj, Object obj2) {
                        this.f$0.lambda$switchUserForMultiService$121(wallpaper, reply, (MultiWallpaperController.MultiWallpaperData) obj, (Bundle) obj2);
                    }
                });
                newWallpaper8.mShowFlags = 10;
                newWallpaper8.mWhich = 2;
                this.mService.bindWallpaperComponentLocked(wallpaper.lockWallpaperComponent, true, false, newWallpaper8, callback8);
                break;
            case 10:
                WallpaperData newWallpaper9 = this.mCurrentMultiWallpaper.getLockWallpaperDataOrCreate(true);
                WallpaperData secondLockWallpaper2 = this.mCurrentMultiWallpaper.getSecondLockWallpaperDataOrCreate(true);
                IRemoteCallback.Stub callback9 = updateMultiWallpaperData(this.mCurrentMultiWallpaper, new Consumer() { // from class: com.android.server.wallpaper.MultiWallpaperController$$ExternalSyntheticLambda68
                    @Override // com.android.server.wallpaper.MultiWallpaperController.Consumer
                    public final void accept(Object obj, Object obj2) {
                        this.f$0.lambda$switchUserForMultiService$122(wallpaper, reply, (MultiWallpaperController.MultiWallpaperData) obj, (Bundle) obj2);
                    }
                });
                newWallpaper9.mShowFlags = 2;
                newWallpaper9.mWhich = 1073741826;
                secondLockWallpaper2.mShowFlags = 8;
                secondLockWallpaper2.mWhich = -2147483646;
                boolean success3 = this.mService.bindWallpaperComponentLocked(wallpaper.lockWallpaperComponent, true, false, newWallpaper9, (IRemoteCallback) null) | this.mService.bindWallpaperComponentLocked(wallpaper.secondLockWallpaperComponent, true, false, secondLockWallpaper2, callback9);
                break;
            case 11:
                WallpaperData newWallpaper10 = this.mCurrentMultiWallpaper.getLockWallpaperDataOrCreate(true);
                WallpaperData secondWallpaper2 = this.mCurrentMultiWallpaper.getSecondWallpaperDataOrCreate(true);
                IRemoteCallback.Stub callback10 = updateMultiWallpaperData(this.mCurrentMultiWallpaper, new Consumer() { // from class: com.android.server.wallpaper.MultiWallpaperController$$ExternalSyntheticLambda69
                    @Override // com.android.server.wallpaper.MultiWallpaperController.Consumer
                    public final void accept(Object obj, Object obj2) {
                        this.f$0.lambda$switchUserForMultiService$123(wallpaper, reply, (MultiWallpaperController.MultiWallpaperData) obj, (Bundle) obj2);
                    }
                });
                newWallpaper10.mShowFlags = 10;
                newWallpaper10.mWhich = 2;
                secondWallpaper2.mShowFlags = 4;
                secondWallpaper2.mWhich = -2147483647;
                boolean success4 = this.mService.bindWallpaperComponentLocked(wallpaper.lockWallpaperComponent, true, false, newWallpaper10, (IRemoteCallback) null) | this.mService.bindWallpaperComponentLocked(wallpaper.secondWallpaperComponent, true, false, secondWallpaper2, callback10);
                break;
            case 12:
                WallpaperData newWallpaper11 = this.mCurrentMultiWallpaper.getLockWallpaperDataOrCreate(true);
                WallpaperData secondLockWallpaper3 = this.mCurrentMultiWallpaper.getSecondLockWallpaperDataOrCreate(true);
                IRemoteCallback.Stub callback11 = updateMultiWallpaperData(this.mCurrentMultiWallpaper, new Consumer() { // from class: com.android.server.wallpaper.MultiWallpaperController$$ExternalSyntheticLambda58
                    @Override // com.android.server.wallpaper.MultiWallpaperController.Consumer
                    public final void accept(Object obj, Object obj2) {
                        this.f$0.lambda$switchUserForMultiService$124(wallpaper, reply, (MultiWallpaperController.MultiWallpaperData) obj, (Bundle) obj2);
                    }
                });
                newWallpaper11.mShowFlags = 6;
                newWallpaper11.mWhich = 3;
                secondLockWallpaper3.mShowFlags = 8;
                secondLockWallpaper3.mWhich = -2147483646;
                boolean success5 = this.mService.bindWallpaperComponentLocked(wallpaper.lockWallpaperComponent, true, false, newWallpaper11, (IRemoteCallback) null) | this.mService.bindWallpaperComponentLocked(wallpaper.secondLockWallpaperComponent, true, false, secondLockWallpaper3, callback11);
                break;
            case 13:
            case 14:
                WallpaperData newWallpaper12 = this.mCurrentMultiWallpaper.getLockWallpaperDataOrCreate(true);
                WallpaperData secondWallpaper3 = this.mCurrentMultiWallpaper.getSecondWallpaperDataOrCreate(true);
                IRemoteCallback.Stub callback12 = updateMultiWallpaperData(this.mCurrentMultiWallpaper, new Consumer() { // from class: com.android.server.wallpaper.MultiWallpaperController$$ExternalSyntheticLambda59
                    @Override // com.android.server.wallpaper.MultiWallpaperController.Consumer
                    public final void accept(Object obj, Object obj2) {
                        this.f$0.lambda$switchUserForMultiService$125(wallpaper, reply, (MultiWallpaperController.MultiWallpaperData) obj, (Bundle) obj2);
                    }
                });
                newWallpaper12.mShowFlags = 2;
                newWallpaper12.mWhich = -2147483646;
                secondWallpaper3.mShowFlags = 4;
                secondWallpaper3.mWhich = -2147483647;
                boolean success6 = this.mService.bindWallpaperComponentLocked(wallpaper.lockWallpaperComponent, true, false, newWallpaper12, (IRemoteCallback) null) | this.mService.bindWallpaperComponentLocked(wallpaper.secondWallpaperComponent, true, false, secondWallpaper3, callback12);
                break;
            case 15:
                WallpaperData newWallpaper13 = this.mCurrentMultiWallpaper.getLockWallpaperDataOrCreate(true);
                WallpaperData secondWallpaper4 = this.mCurrentMultiWallpaper.getSecondWallpaperDataOrCreate(true);
                WallpaperData secondLockWallpaper4 = this.mCurrentMultiWallpaper.getSecondLockWallpaperDataOrCreate(true);
                IRemoteCallback.Stub callback13 = updateMultiWallpaperData(this.mCurrentMultiWallpaper, new Consumer() { // from class: com.android.server.wallpaper.MultiWallpaperController$$ExternalSyntheticLambda60
                    @Override // com.android.server.wallpaper.MultiWallpaperController.Consumer
                    public final void accept(Object obj, Object obj2) {
                        this.f$0.lambda$switchUserForMultiService$126(wallpaper, reply, (MultiWallpaperController.MultiWallpaperData) obj, (Bundle) obj2);
                    }
                });
                newWallpaper13.mShowFlags = 2;
                newWallpaper13.mWhich = 1073741826;
                secondWallpaper4.mShowFlags = 4;
                secondWallpaper4.mWhich = -2147483647;
                secondLockWallpaper4.mShowFlags = 8;
                secondLockWallpaper4.mWhich = -2147483646;
                boolean success7 = this.mService.bindWallpaperComponentLocked(wallpaper.lockWallpaperComponent, true, false, newWallpaper13, (IRemoteCallback) null) | this.mService.bindWallpaperComponentLocked(wallpaper.secondWallpaperComponent, true, false, secondWallpaper4, (IRemoteCallback) null) | this.mService.bindWallpaperComponentLocked(wallpaper.secondLockWallpaperComponent, true, false, secondLockWallpaper4, callback13);
                break;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$switchUserForMultiService$114(WallpaperData wallpaper, IRemoteCallback reply, MultiWallpaperData wall, Bundle data) {
        WallpaperData wallpaperData = this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true);
        if (data != null && data.getBoolean("isUpdatingState", false)) {
            wallpaperData.mShowFlags = 13;
            wallpaperData.mWhich = 3;
            updateCurrentWallpapers(wallpaperData);
            this.mCurrentMultiWallpaper.removeWallpaperData(-2147483646);
            this.mCurrentMultiWallpaper.removeWallpaperData(-2147483647);
            this.mCurrentMultiWallpaper.mWallpaperName = wallpaper.wallpaperComponent;
            this.mCurrentMultiWallpaper.mLockWallpaperName = wallpaper.lockWallpaperComponent;
            this.mCurrentMultiWallpaper.mSecondLockWallpaperName = wallpaper.wallpaperComponent;
            this.mCurrentMultiWallpaper.mSecondWallpaperName = wallpaper.wallpaperComponent;
            this.mCurrentState = 1;
            updateHostWallpaperInfo();
            VSlog.d("MultiWallpaperController", "switchUserForMultiService STATE_W01W11W12_W02: end mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
            return;
        }
        updateEngineForMultiWallpaper(wallpaperData);
        if (reply != null) {
            try {
                reply.sendResult((Bundle) null);
            } catch (RemoteException e) {
                Slog.w("MultiWallpaperController", "Error sending reply to wallpaper before disconnect", e);
            }
        }
        VSlog.d("MultiWallpaperController", "switchUserForMultiService STATE_W01W11W12_W02: end engine show mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$switchUserForMultiService$115(WallpaperData wallpaper, IRemoteCallback reply, MultiWallpaperData wall, Bundle data) {
        WallpaperData wallpaperData = this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true);
        if (data != null && data.getBoolean("isUpdatingState", false)) {
            wallpaperData.mShowFlags = 1;
            wallpaperData.mWhich = 1073741826;
            updateCurrentWallpapers(wallpaperData);
            this.mCurrentMultiWallpaper.removeWallpaperData(-2147483646);
            this.mCurrentMultiWallpaper.removeWallpaperData(-2147483647);
            this.mCurrentMultiWallpaper.mWallpaperName = wallpaper.wallpaperComponent;
            this.mCurrentMultiWallpaper.mLockWallpaperName = wallpaper.lockWallpaperComponent;
            this.mCurrentMultiWallpaper.mSecondLockWallpaperName = wallpaper.lockWallpaperComponent;
            this.mCurrentMultiWallpaper.mSecondWallpaperName = wallpaper.lockWallpaperComponent;
            this.mCurrentState = 2;
            updateHostWallpaperInfo();
            VSlog.d("MultiWallpaperController", "switchUserForMultiService STATE_W01_W02W11W12: end mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
            return;
        }
        updateEngineForMultiWallpaper(wallpaperData);
        if (reply != null) {
            try {
                reply.sendResult((Bundle) null);
            } catch (RemoteException e) {
                Slog.w("MultiWallpaperController", "Error sending reply to wallpaper before disconnect", e);
            }
        }
        VSlog.d("MultiWallpaperController", "switchUserForMultiService STATE_W01_W02W11W12: end engine show mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$switchUserForMultiService$116(WallpaperData wallpaper, IRemoteCallback reply, MultiWallpaperData wall, Bundle data) {
        WallpaperData wallpaperData = this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true);
        if (data != null && data.getBoolean("isUpdatingState", false)) {
            wallpaperData.mShowFlags = 1;
            wallpaperData.mWhich = 1073741826;
            updateCurrentWallpapers(wallpaperData);
            this.mCurrentMultiWallpaper.removeWallpaperData(-2147483646);
            this.mCurrentMultiWallpaper.mWallpaperName = wallpaper.wallpaperComponent;
            this.mCurrentMultiWallpaper.mLockWallpaperName = wallpaper.lockWallpaperComponent;
            this.mCurrentMultiWallpaper.mSecondLockWallpaperName = wallpaper.secondWallpaperComponent;
            this.mCurrentMultiWallpaper.mSecondWallpaperName = wallpaper.secondWallpaperComponent;
            this.mCurrentState = 3;
            updateHostWallpaperInfo();
            VSlog.d("MultiWallpaperController", "switchUserForMultiService STATE_W01_W02_W11W12: end mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
            return;
        }
        updateEngineForMultiWallpaper(wallpaperData);
        if (reply != null) {
            try {
                reply.sendResult((Bundle) null);
            } catch (RemoteException e) {
                Slog.w("MultiWallpaperController", "Error sending reply to wallpaper before disconnect", e);
            }
        }
        VSlog.d("MultiWallpaperController", "switchUserForMultiService STATE_W01_W02_W11W12: end engine show mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$switchUserForMultiService$117(WallpaperData wallpaper, IRemoteCallback reply, MultiWallpaperData wall, Bundle data) {
        WallpaperData wallpaperData = this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true);
        if (data != null && data.getBoolean("isUpdatingState", false)) {
            wallpaperData.mShowFlags = 3;
            wallpaperData.mWhich = 1073741827;
            updateCurrentWallpapers(wallpaperData);
            this.mCurrentMultiWallpaper.removeWallpaperData(1073741826);
            this.mCurrentMultiWallpaper.removeWallpaperData(-2147483646);
            this.mCurrentMultiWallpaper.mWallpaperName = wallpaper.wallpaperComponent;
            this.mCurrentMultiWallpaper.mLockWallpaperName = wallpaper.wallpaperComponent;
            this.mCurrentMultiWallpaper.mSecondLockWallpaperName = wallpaper.secondWallpaperComponent;
            this.mCurrentMultiWallpaper.mSecondWallpaperName = wallpaper.secondWallpaperComponent;
            this.mCurrentState = 5;
            updateHostWallpaperInfo();
            VSlog.d("MultiWallpaperController", "switchUserForMultiService STATE_W01W02_W11W12: end mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
            return;
        }
        updateEngineForMultiWallpaper(wallpaperData);
        if (reply != null) {
            try {
                reply.sendResult((Bundle) null);
            } catch (RemoteException e) {
                Slog.w("MultiWallpaperController", "Error sending reply to wallpaper before disconnect", e);
            }
        }
        VSlog.d("MultiWallpaperController", "switchUserForMultiService STATE_W01W02_W11W12: end engine show mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$switchUserForMultiService$118(WallpaperData wallpaper, IRemoteCallback reply, MultiWallpaperData wall, Bundle data) {
        WallpaperData wallpaperData = this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true);
        if (data != null && data.getBoolean("isUpdatingState", false)) {
            wallpaperData.mShowFlags = 7;
            wallpaperData.mWhich = 1073741827;
            updateCurrentWallpapers(wallpaperData);
            this.mCurrentMultiWallpaper.removeWallpaperData(1073741826);
            this.mCurrentMultiWallpaper.removeWallpaperData(-2147483647);
            this.mCurrentMultiWallpaper.mWallpaperName = wallpaper.wallpaperComponent;
            this.mCurrentMultiWallpaper.mLockWallpaperName = wallpaper.wallpaperComponent;
            this.mCurrentMultiWallpaper.mSecondLockWallpaperName = wallpaper.secondLockWallpaperComponent;
            this.mCurrentMultiWallpaper.mSecondWallpaperName = wallpaper.wallpaperComponent;
            this.mCurrentState = 6;
            updateHostWallpaperInfo();
            VSlog.d("MultiWallpaperController", "switchUserForMultiService STATE_W01W02W11_W12: end mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
            return;
        }
        updateEngineForMultiWallpaper(wallpaperData);
        if (reply != null) {
            try {
                reply.sendResult((Bundle) null);
            } catch (RemoteException e) {
                Slog.w("MultiWallpaperController", "Error sending reply to wallpaper before disconnect", e);
            }
        }
        VSlog.d("MultiWallpaperController", "switchUserForMultiService STATE_W01W02W11_W12: end engine show mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$switchUserForMultiService$119(WallpaperData wallpaper, IRemoteCallback reply, MultiWallpaperData wall, Bundle data) {
        WallpaperData wallpaperData = this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true);
        if (data != null && data.getBoolean("isUpdatingState", false)) {
            wallpaperData.mShowFlags = 11;
            wallpaperData.mWhich = 1073741827;
            updateCurrentWallpapers(wallpaperData);
            this.mCurrentMultiWallpaper.removeWallpaperData(1073741826);
            this.mCurrentMultiWallpaper.removeWallpaperData(-2147483646);
            this.mCurrentMultiWallpaper.mWallpaperName = wallpaper.wallpaperComponent;
            this.mCurrentMultiWallpaper.mLockWallpaperName = wallpaper.wallpaperComponent;
            this.mCurrentMultiWallpaper.mSecondLockWallpaperName = wallpaper.wallpaperComponent;
            this.mCurrentMultiWallpaper.mSecondWallpaperName = wallpaper.secondWallpaperComponent;
            this.mCurrentState = 7;
            updateHostWallpaperInfo();
            VSlog.d("MultiWallpaperController", "switchUserForMultiService STATE_W01W02W12_W11: end mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
            return;
        }
        updateEngineForMultiWallpaper(wallpaperData);
        if (reply != null) {
            try {
                reply.sendResult((Bundle) null);
            } catch (RemoteException e) {
                Slog.w("MultiWallpaperController", "Error sending reply to wallpaper before disconnect", e);
            }
        }
        VSlog.d("MultiWallpaperController", "switchUserForMultiService STATE_W01W02W12_W11: end engine show mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$switchUserForMultiService$120(WallpaperData wallpaper, IRemoteCallback reply, MultiWallpaperData wall, Bundle data) {
        WallpaperData wallpaperData = this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true);
        if (data != null && data.getBoolean("isUpdatingState", false)) {
            wallpaperData.mShowFlags = 3;
            wallpaperData.mWhich = 1073741827;
            updateCurrentWallpapers(wallpaperData);
            this.mCurrentMultiWallpaper.removeWallpaperData(1073741826);
            this.mCurrentMultiWallpaper.mWallpaperName = wallpaper.wallpaperComponent;
            this.mCurrentMultiWallpaper.mLockWallpaperName = wallpaper.wallpaperComponent;
            this.mCurrentMultiWallpaper.mSecondLockWallpaperName = wallpaper.secondLockWallpaperComponent;
            this.mCurrentMultiWallpaper.mSecondWallpaperName = wallpaper.secondWallpaperComponent;
            this.mCurrentState = 8;
            updateHostWallpaperInfo();
            VSlog.d("MultiWallpaperController", "switchUserForMultiService STATE_W01W02_W11_W12: end mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
            return;
        }
        updateEngineForMultiWallpaper(wallpaperData);
        if (reply != null) {
            try {
                reply.sendResult((Bundle) null);
            } catch (RemoteException e) {
                Slog.w("MultiWallpaperController", "Error sending reply to wallpaper before disconnect", e);
            }
        }
        VSlog.d("MultiWallpaperController", "switchUserForMultiService STATE_W01W02_W11_W12: end engine show mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$switchUserForMultiService$121(WallpaperData wallpaper, IRemoteCallback reply, MultiWallpaperData wall, Bundle data) {
        WallpaperData wallpaperData = this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true);
        if (data != null && data.getBoolean("isUpdatingState", false)) {
            wallpaperData.mShowFlags = 5;
            wallpaperData.mWhich = 1;
            updateCurrentWallpapers(wallpaperData);
            this.mCurrentMultiWallpaper.removeWallpaperData(-2147483646);
            this.mCurrentMultiWallpaper.removeWallpaperData(-2147483647);
            this.mCurrentMultiWallpaper.mWallpaperName = wallpaper.wallpaperComponent;
            this.mCurrentMultiWallpaper.mLockWallpaperName = wallpaper.lockWallpaperComponent;
            this.mCurrentMultiWallpaper.mSecondLockWallpaperName = wallpaper.lockWallpaperComponent;
            this.mCurrentMultiWallpaper.mSecondWallpaperName = wallpaper.wallpaperComponent;
            this.mCurrentState = 9;
            updateHostWallpaperInfo();
            VSlog.d("MultiWallpaperController", "switchUserForMultiService STATE_W01W11_W02W12: end mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
            return;
        }
        updateEngineForMultiWallpaper(wallpaperData);
        if (reply != null) {
            try {
                reply.sendResult((Bundle) null);
            } catch (RemoteException e) {
                Slog.w("MultiWallpaperController", "Error sending reply to wallpaper before disconnect", e);
            }
        }
        VSlog.d("MultiWallpaperController", "switchUserForMultiService STATE_W01W11_W02W12: end engine show mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$switchUserForMultiService$122(WallpaperData wallpaper, IRemoteCallback reply, MultiWallpaperData wall, Bundle data) {
        WallpaperData wallpaperData = this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true);
        if (data != null && data.getBoolean("isUpdatingState", false)) {
            wallpaperData.mShowFlags = 5;
            wallpaperData.mWhich = 1;
            updateCurrentWallpapers(wallpaperData);
            this.mCurrentMultiWallpaper.removeWallpaperData(-2147483647);
            this.mCurrentMultiWallpaper.mWallpaperName = wallpaper.wallpaperComponent;
            this.mCurrentMultiWallpaper.mLockWallpaperName = wallpaper.lockWallpaperComponent;
            this.mCurrentMultiWallpaper.mSecondLockWallpaperName = wallpaper.secondLockWallpaperComponent;
            this.mCurrentMultiWallpaper.mSecondWallpaperName = wallpaper.wallpaperComponent;
            this.mCurrentState = 10;
            updateHostWallpaperInfo();
            VSlog.d("MultiWallpaperController", "switchUserForMultiService STATE_W01W11_W02_W12: end mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
            return;
        }
        updateEngineForMultiWallpaper(wallpaperData);
        if (reply != null) {
            try {
                reply.sendResult((Bundle) null);
            } catch (RemoteException e) {
                Slog.w("MultiWallpaperController", "Error sending reply to wallpaper before disconnect", e);
            }
        }
        VSlog.d("MultiWallpaperController", "switchUserForMultiService STATE_W01W11_W02_W12: end engine show mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$switchUserForMultiService$123(WallpaperData wallpaper, IRemoteCallback reply, MultiWallpaperData wall, Bundle data) {
        WallpaperData wallpaperData = this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true);
        if (data != null && data.getBoolean("isUpdatingState", false)) {
            wallpaperData.mShowFlags = 1;
            wallpaperData.mWhich = 1073741825;
            updateCurrentWallpapers(wallpaperData);
            this.mCurrentMultiWallpaper.removeWallpaperData(-2147483646);
            this.mCurrentMultiWallpaper.mWallpaperName = wallpaper.wallpaperComponent;
            this.mCurrentMultiWallpaper.mLockWallpaperName = wallpaper.lockWallpaperComponent;
            this.mCurrentMultiWallpaper.mSecondLockWallpaperName = wallpaper.lockWallpaperComponent;
            this.mCurrentMultiWallpaper.mSecondWallpaperName = wallpaper.secondWallpaperComponent;
            this.mCurrentState = 11;
            updateHostWallpaperInfo();
            VSlog.d("MultiWallpaperController", "switchUserForMultiService STATE_W01_W02W12_W11: end mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
            return;
        }
        if (reply != null) {
            try {
                reply.sendResult((Bundle) null);
            } catch (RemoteException e) {
                Slog.w("MultiWallpaperController", "Error sending reply to wallpaper before disconnect", e);
            }
        }
        VSlog.d("MultiWallpaperController", "switchUserForMultiService STATE_W01_W02W12_W11: end engine show mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$switchUserForMultiService$124(WallpaperData wallpaper, IRemoteCallback reply, MultiWallpaperData wall, Bundle data) {
        WallpaperData wallpaperData = this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true);
        if (data != null && data.getBoolean("isUpdatingState", false)) {
            wallpaperData.mShowFlags = 1;
            wallpaperData.mWhich = 1073741825;
            updateCurrentWallpapers(wallpaperData);
            this.mCurrentMultiWallpaper.removeWallpaperData(-2147483647);
            this.mCurrentMultiWallpaper.mWallpaperName = wallpaper.wallpaperComponent;
            this.mCurrentMultiWallpaper.mLockWallpaperName = wallpaper.lockWallpaperComponent;
            this.mCurrentMultiWallpaper.mSecondLockWallpaperName = wallpaper.secondLockWallpaperComponent;
            this.mCurrentMultiWallpaper.mSecondWallpaperName = wallpaper.lockWallpaperComponent;
            this.mCurrentState = 12;
            updateHostWallpaperInfo();
            VSlog.d("MultiWallpaperController", "switchUserForMultiService STATE_W01_W02W11_W12: end mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
            return;
        }
        updateEngineForMultiWallpaper(wallpaperData);
        if (reply != null) {
            try {
                reply.sendResult((Bundle) null);
            } catch (RemoteException e) {
                Slog.w("MultiWallpaperController", "Error sending reply to wallpaper before disconnect", e);
            }
        }
        VSlog.d("MultiWallpaperController", "switchUserForMultiService STATE_W01_W02W11_W12: end engine show mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$switchUserForMultiService$125(WallpaperData wallpaper, IRemoteCallback reply, MultiWallpaperData wall, Bundle data) {
        WallpaperData wallpaperData = this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true);
        if (data != null && data.getBoolean("isUpdatingState", false)) {
            wallpaperData.mShowFlags = 9;
            wallpaperData.mWhich = 1073741827;
            updateCurrentWallpapers(wallpaperData);
            this.mCurrentMultiWallpaper.removeWallpaperData(-2147483646);
            this.mCurrentMultiWallpaper.mWallpaperName = wallpaper.wallpaperComponent;
            this.mCurrentMultiWallpaper.mLockWallpaperName = wallpaper.lockWallpaperComponent;
            this.mCurrentMultiWallpaper.mSecondLockWallpaperName = wallpaper.wallpaperComponent;
            this.mCurrentMultiWallpaper.mSecondWallpaperName = wallpaper.secondWallpaperComponent;
            this.mCurrentState = 14;
            updateHostWallpaperInfo();
            VSlog.d("MultiWallpaperController", "switchUserForMultiService STATE_W01W12_W02_W11: end mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
            return;
        }
        updateEngineForMultiWallpaper(wallpaperData);
        if (reply != null) {
            try {
                reply.sendResult((Bundle) null);
            } catch (RemoteException e) {
                Slog.w("MultiWallpaperController", "Error sending reply to wallpaper before disconnect", e);
            }
        }
        VSlog.d("MultiWallpaperController", "switchUserForMultiService STATE_W01_W02W11_W12: end engine show mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$switchUserForMultiService$126(WallpaperData wallpaper, IRemoteCallback reply, MultiWallpaperData wall, Bundle data) {
        WallpaperData wallpaperData = this.mCurrentMultiWallpaper.getWallpaperDataOrCreate(true);
        if (data != null && data.getBoolean("isUpdatingState", false)) {
            wallpaperData.mShowFlags = 1;
            wallpaperData.mWhich = 1073741825;
            updateCurrentWallpapers(wallpaperData);
            this.mCurrentMultiWallpaper.mWallpaperName = wallpaper.wallpaperComponent;
            this.mCurrentMultiWallpaper.mLockWallpaperName = wallpaper.lockWallpaperComponent;
            this.mCurrentMultiWallpaper.mSecondLockWallpaperName = wallpaper.secondLockWallpaperComponent;
            this.mCurrentMultiWallpaper.mSecondWallpaperName = wallpaper.secondWallpaperComponent;
            this.mCurrentState = 15;
            updateHostWallpaperInfo();
            VSlog.d("MultiWallpaperController", "switchUserForMultiService STATE_W01_W02_W11_W12: end mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
            return;
        }
        updateEngineForMultiWallpaper(wallpaperData);
        if (reply != null) {
            try {
                reply.sendResult((Bundle) null);
            } catch (RemoteException e) {
                Slog.w("MultiWallpaperController", "Error sending reply to wallpaper before disconnect", e);
            }
        }
        VSlog.d("MultiWallpaperController", "switchUserForMultiService STATE_W01_W02_W11_W12: end engine show mCurrentState =" + this.mCurrentState + " mCurrentMultiWallpaper=" + this.mCurrentMultiWallpaper.toString());
    }

    private int generateMultiWallpaperState(WallpaperData wallpaper) {
        ComponentName componentName;
        VSlog.v("MultiWallpaperController", "switchUserForMultiService: wallpaperComponent" + wallpaper.wallpaperComponent + " nextWallpaperComponent =" + wallpaper.nextWallpaperComponent + " secondWallpaperComponent =" + wallpaper.secondWallpaperComponent + " lockWallpaperComponent =" + wallpaper.lockWallpaperComponent + " secondLockWallpaperComponent =" + wallpaper.secondLockWallpaperComponent);
        ComponentName cname = wallpaper.wallpaperComponent != null ? wallpaper.wallpaperComponent : wallpaper.nextWallpaperComponent;
        if (this.mService.mDefaultWallpaperComponent != null && !isImageWallpaper(this.mService.mDefaultWallpaperComponent) && ((cname == null || this.mService.mDefaultWallpaperComponent.equals(cname)) && ((wallpaper.secondWallpaperComponent == null || this.mService.mDefaultWallpaperComponent.equals(wallpaper.secondWallpaperComponent)) && ((wallpaper.lockWallpaperComponent == null || this.mService.mDefaultWallpaperComponent.equals(wallpaper.lockWallpaperComponent)) && (wallpaper.secondLockWallpaperComponent == null || this.mService.mDefaultWallpaperComponent.equals(wallpaper.secondLockWallpaperComponent)))))) {
            return 4;
        }
        if (wallpaper.secondWallpaperComponent == null && cname != null && cname.equals(this.mService.mDefaultWallpaperComponent)) {
            if (XFLIP) {
                if (this.mService.mDefaultAuxiliaryWallpaperComponent != null) {
                    componentName = this.mService.mDefaultAuxiliaryWallpaperComponent;
                } else {
                    componentName = this.mService.mDefaultWallpaperComponent != null ? this.mService.mDefaultWallpaperComponent : null;
                }
                wallpaper.secondWallpaperComponent = componentName;
            }
            Settings.System.putStringForUser(this.mContext.getContentResolver(), "wallpaper_apply_info_secondary", "", wallpaper.userId);
        }
        if (isSameWallpaperComponent(cname, wallpaper.lockWallpaperComponent) && !isImageWallpaper(cname)) {
            if (isSameWallpaperComponent(wallpaper.lockWallpaperComponent, wallpaper.secondWallpaperComponent) && !isImageWallpaper(wallpaper.lockWallpaperComponent)) {
                if (isSameWallpaperComponent(wallpaper.secondWallpaperComponent, wallpaper.secondLockWallpaperComponent) && !isImageWallpaper(wallpaper.secondWallpaperComponent)) {
                    return 4;
                }
                return 6;
            }
            if (isSameWallpaperComponent(wallpaper.secondWallpaperComponent, wallpaper.secondLockWallpaperComponent) && !isImageWallpaper(wallpaper.secondWallpaperComponent)) {
                return 5;
            }
            if (isSameWallpaperComponent(cname, wallpaper.secondLockWallpaperComponent) && !isImageWallpaper(cname)) {
                return 7;
            }
            return 8;
        }
        if (isSameWallpaperComponent(cname, wallpaper.secondWallpaperComponent) && !isImageWallpaper(cname)) {
            if (isSameWallpaperComponent(wallpaper.secondWallpaperComponent, wallpaper.secondLockWallpaperComponent) && !isImageWallpaper(wallpaper.secondWallpaperComponent)) {
                return 1;
            }
            if (isSameWallpaperComponent(wallpaper.lockWallpaperComponent, wallpaper.secondLockWallpaperComponent) && !isImageWallpaper(wallpaper.lockWallpaperComponent)) {
                return 9;
            }
            return 10;
        }
        if (isSameWallpaperComponent(cname, wallpaper.secondLockWallpaperComponent) && !isImageWallpaper(cname)) {
            if (isSameWallpaperComponent(wallpaper.lockWallpaperComponent, wallpaper.secondWallpaperComponent) && !isImageWallpaper(wallpaper.lockWallpaperComponent)) {
                return 13;
            }
            return 14;
        }
        if (isSameWallpaperComponent(wallpaper.lockWallpaperComponent, wallpaper.secondWallpaperComponent) && !isImageWallpaper(wallpaper.lockWallpaperComponent)) {
            if (isSameWallpaperComponent(wallpaper.secondWallpaperComponent, wallpaper.secondLockWallpaperComponent) && !isImageWallpaper(wallpaper.secondWallpaperComponent)) {
                return 2;
            }
            return 12;
        }
        if (isSameWallpaperComponent(wallpaper.secondWallpaperComponent, wallpaper.secondLockWallpaperComponent) && !isImageWallpaper(wallpaper.secondWallpaperComponent)) {
            return 3;
        }
        if (isSameWallpaperComponent(wallpaper.lockWallpaperComponent, wallpaper.secondLockWallpaperComponent) && !isImageWallpaper(wallpaper.lockWallpaperComponent)) {
            return 11;
        }
        return 15;
    }

    private boolean isSameWallpaperComponent(ComponentName name, ComponentName CompareName) {
        return name != null && name.equals(CompareName);
    }

    private boolean isImageWallpaper(ComponentName name) {
        return isSameWallpaperComponent(name, this.mService.mImageWallpaper);
    }

    class MultiWallpaperData {
        int mLastFlagShow;
        int mLastLockFlagShow;
        int mLastSecondFlagShow;
        int mLastSecondLockFlagShow;
        private WallpaperData mLockWallpaperData;
        ComponentName mLockWallpaperName;
        private WallpaperData mSecondLockWallpaperData;
        ComponentName mSecondLockWallpaperName;
        private WallpaperData mSecondWallpaperData;
        ComponentName mSecondWallpaperName;
        int mUserId;
        private WallpaperData mWallpaperData;
        ComponentName mWallpaperName;

        public MultiWallpaperData(int userId) {
            this.mUserId = userId;
        }

        WallpaperData getWallpaperDataOrCreate(boolean created) {
            if (this.mUserId != MultiWallpaperController.this.mService.mCurrentUserId) {
                switchUserId(MultiWallpaperController.this.mService.mCurrentUserId);
            }
            this.mWallpaperData = (WallpaperData) MultiWallpaperController.this.mService.mWallpaperMap.get(this.mUserId);
            if (created && this.mWallpaperData == null) {
                this.mWallpaperData = MultiWallpaperController.this.mService.getWallpaperSafeLocked(this.mUserId, 1);
            }
            if (this.mWallpaperData != null && this.mWallpaperData.userId != this.mUserId) {
                this.mWallpaperData = MultiWallpaperController.this.mService.getWallpaperSafeLocked(this.mUserId, 1);
            }
            return this.mWallpaperData;
        }

        WallpaperData getLockWallpaperDataOrCreate(boolean created) {
            if (this.mUserId != MultiWallpaperController.this.mService.mCurrentUserId) {
                switchUserId(MultiWallpaperController.this.mService.mCurrentUserId);
            }
            this.mLockWallpaperData = (WallpaperData) MultiWallpaperController.this.mService.mLockWallpaperMap.get(this.mUserId);
            if (created && this.mLockWallpaperData == null) {
                this.mLockWallpaperData = MultiWallpaperController.this.mService.getWallpaperSafeLocked(this.mUserId, 2);
            }
            if (this.mLockWallpaperData != null && this.mLockWallpaperData.userId != this.mUserId) {
                this.mLockWallpaperData = MultiWallpaperController.this.mService.getWallpaperSafeLocked(this.mUserId, 2);
            }
            return this.mLockWallpaperData;
        }

        WallpaperData getSecondWallpaperDataOrCreate(boolean created) {
            if (this.mUserId != MultiWallpaperController.this.mService.mCurrentUserId) {
                switchUserId(MultiWallpaperController.this.mService.mCurrentUserId);
            }
            this.mSecondWallpaperData = (WallpaperData) MultiWallpaperController.this.mService.mWallpaperMap.get(MultiWallpaperController.getFolderUserId(this.mUserId));
            if (created && this.mSecondWallpaperData == null) {
                this.mSecondWallpaperData = MultiWallpaperController.this.mService.getWallpaperSafeLocked(MultiWallpaperController.getFolderUserId(this.mUserId), 1);
            }
            if (this.mSecondWallpaperData != null && MultiWallpaperController.getUserId(this.mSecondWallpaperData.userId) != this.mUserId) {
                this.mSecondWallpaperData = MultiWallpaperController.this.mService.getWallpaperSafeLocked(MultiWallpaperController.getFolderUserId(this.mUserId), 1);
            }
            return this.mSecondWallpaperData;
        }

        WallpaperData getSecondLockWallpaperDataOrCreate(boolean created) {
            if (this.mUserId != MultiWallpaperController.this.mService.mCurrentUserId) {
                switchUserId(MultiWallpaperController.this.mService.mCurrentUserId);
            }
            this.mLockWallpaperData = (WallpaperData) MultiWallpaperController.this.mService.mLockWallpaperMap.get(MultiWallpaperController.getFolderUserId(this.mUserId));
            if (created && this.mSecondLockWallpaperData == null) {
                this.mSecondLockWallpaperData = MultiWallpaperController.this.mService.getWallpaperSafeLocked(MultiWallpaperController.getFolderUserId(this.mUserId), 2);
            }
            if (this.mSecondLockWallpaperData != null && MultiWallpaperController.getUserId(this.mSecondLockWallpaperData.userId) != this.mUserId) {
                this.mSecondLockWallpaperData = MultiWallpaperController.this.mService.getWallpaperSafeLocked(MultiWallpaperController.getFolderUserId(this.mUserId), 2);
            }
            return this.mSecondLockWallpaperData;
        }

        void switchUserId(int userId) {
            this.mUserId = userId;
            VSlog.d("MultiWallpaperController", "switchUserId to :" + userId + " from =" + this.mUserId);
        }

        void removeWallpaperData(int flags) {
            VSlog.d("MultiWallpaperController", "removeWallpaperData  flags:" + flags);
            if (flags == -2147483647) {
                this.mSecondWallpaperData = null;
                MultiWallpaperController.this.mLastSecondWallpaper = null;
                this.mLastSecondFlagShow = 0;
            } else {
                if (flags == -2147483646) {
                    MultiWallpaperController.this.mService.mLockWallpaperMap.remove(MultiWallpaperController.getFolderUserId(this.mUserId));
                    this.mSecondLockWallpaperData = null;
                    MultiWallpaperController.this.mLastSecondLockWallpaper = null;
                    this.mLastSecondLockFlagShow = 0;
                    return;
                }
                if (flags == 1073741826) {
                    MultiWallpaperController.this.mService.mLockWallpaperMap.remove(this.mUserId);
                    this.mLockWallpaperData = null;
                    MultiWallpaperController.this.mService.mLastLockWallpaper = null;
                    this.mLastLockFlagShow = 0;
                }
            }
        }

        public String toString() {
            StringBuilder out = new StringBuilder("MultiWallpaperData { ");
            out.append("userId: ");
            out.append(this.mUserId);
            out.append(", mLastFlagShow: ");
            out.append(this.mLastFlagShow);
            out.append(", mLastLockFlagShow: ");
            out.append(this.mLastLockFlagShow);
            out.append(", mLastSecondFlagShow: ");
            out.append(this.mLastSecondFlagShow);
            out.append(", mLastSecondLockFlagShow: ");
            out.append(this.mLastSecondLockFlagShow);
            out.append(", mWallpaperName: ");
            out.append(this.mWallpaperName == null ? "" : this.mWallpaperName);
            out.append(", mLockWallpaperName: ");
            out.append(this.mLockWallpaperName == null ? "" : this.mLockWallpaperName);
            out.append(", mSecondWallpaperName: ");
            out.append(this.mSecondWallpaperName == null ? "" : this.mSecondWallpaperName);
            out.append(", mSecondLockWallpaperName: ");
            out.append(this.mSecondLockWallpaperName == null ? "" : this.mSecondLockWallpaperName);
            out.append(", mWallpaperData: ");
            out.append(this.mWallpaperData == null ? "" : this.mWallpaperData);
            out.append(", mSecondWallpaperData: ");
            out.append(this.mSecondWallpaperData == null ? "" : this.mSecondWallpaperData);
            out.append(", mLockWallpaperData: ");
            out.append(this.mLockWallpaperData == null ? "" : this.mLockWallpaperData);
            out.append(", mSecondLockWallpaperData: ");
            out.append(this.mSecondLockWallpaperData != null ? this.mSecondLockWallpaperData : "");
            out.append(" } ");
            out.append("  mLastWallpaperData =");
            out.append(MultiWallpaperController.this.mService.mLastWallpaper != null ? MultiWallpaperController.this.mService.mLastWallpaper : "[    ]");
            out.append("  mLastLockWallpaper =  ");
            out.append(MultiWallpaperController.this.mService.mLastLockWallpaper != null ? MultiWallpaperController.this.mService.mLastLockWallpaper : "[    ]");
            out.append("  mLastSecondWallpaper =");
            out.append(MultiWallpaperController.this.mLastSecondWallpaper != null ? MultiWallpaperController.this.mLastSecondWallpaper : "[    ]");
            out.append("  mLastSecondLockWallpaper =  ");
            out.append(MultiWallpaperController.this.mLastSecondLockWallpaper != null ? MultiWallpaperController.this.mLastSecondLockWallpaper : "[    ]");
            return out.toString();
        }
    }

    private void updateEngineForMultiWallpaper(final WallpaperData wallpaper) {
        if (wallpaper.connection == null) {
            return;
        }
        wallpaper.connection.forEachDisplayConnector(new java.util.function.Consumer() { // from class: com.android.server.wallpaper.MultiWallpaperController$$ExternalSyntheticLambda70
            @Override // java.util.function.Consumer
            public final void accept(Object obj) {
                this.f$0.lambda$updateEngineForMultiWallpaper$127(wallpaper, (WallpaperManagerService.DisplayConnector) obj);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$updateEngineForMultiWallpaper$127(WallpaperData wallpaper, WallpaperManagerService.DisplayConnector connector) {
        try {
            if (connector.mEngine != null) {
                connector.mEngine.setWallpaperFlags(wallpaper.mWhich);
                this.mWindowManagerInternal.setShowFlagsForMultiWallpaper(connector.mToken, wallpaper.mShowFlags);
            }
        } catch (RemoteException e) {
            Slog.e("MultiWallpaperController", "Failed to update wallpaper engine flags", e);
        }
    }

    private IRemoteCallback.Stub updateMultiWallpaperData(final MultiWallpaperData multiWallpaperData, final Consumer<MultiWallpaperData, Bundle> handle) {
        IRemoteCallback.Stub callback = new IRemoteCallback.Stub() { // from class: com.android.server.wallpaper.MultiWallpaperController.1
            public void sendResult(Bundle data) throws RemoteException {
                Slog.d("MultiWallpaperController", "publish lock wallpaper changed!");
                if (handle != null) {
                    handle.accept(multiWallpaperData, data);
                }
            }
        };
        return callback;
    }

    public void bindWallpaperForMultiWallpaper(WallpaperData wallpaper, ComponentName name) {
    }

    public static int getFolderUserId(int userId) {
        return 1073741824 | userId;
    }

    public static int getUserId(int userId) {
        return (-1073741825) & userId;
    }

    public static int getWhichForCompatic(int which) {
        return which & 1073741823;
    }

    public void setLastSystemWallpaperId(int wallpaperId) {
        this.mLastSystemWallpaperId = wallpaperId;
    }

    public void updateWallpaperResDbInfo(int which, String value, int userId) {
        String key = getWhichForCompatic(which) == 2 ? "lockscreen_wallpaper_res" : "desktop_wallpaper_res";
        String secondKey = getWhichForCompatic(which) == 2 ? "lockscreen_wallpaper_second_res" : "desktop_wallpaper_second_res";
        putStringForUser(which, key, secondKey, value, userId, false);
        if (getWhichForCompatic(which) == 3) {
            putStringForUser(which, "lockscreen_wallpaper_res", "lockscreen_wallpaper_second_res", value, userId, false);
        }
    }

    public void updateJingShenWallpaperDbInfo(int which, int userId) {
        if ((getWhichForCompatic(which) & 2) != 0) {
            if ((which & 32) == 32) {
                putIntForUser(which, "unlock_wallpaper_type", "second_unlock_wallpaper_type", 32, userId, true);
            } else {
                putIntForUser(which, "unlock_wallpaper_type", "second_unlock_wallpaper_type", 0, userId, true);
            }
        }
    }

    public void putStringForUser(int which, String key, String secondKey, String value, int userId, boolean isSecureDb) {
        long origId = Binder.clearCallingIdentity();
        try {
            if (which < 0) {
                if (isSecureDb) {
                    Settings.Secure.putStringForUser(this.mContext.getContentResolver(), secondKey, value, userId);
                } else {
                    Settings.System.putStringForUser(this.mContext.getContentResolver(), secondKey, value, userId);
                }
            } else if (which > 1073741824) {
                if (isSecureDb) {
                    Settings.Secure.putStringForUser(this.mContext.getContentResolver(), key, value, userId);
                } else {
                    Settings.System.putStringForUser(this.mContext.getContentResolver(), key, value, userId);
                }
            } else if (isSecureDb) {
                Settings.Secure.putStringForUser(this.mContext.getContentResolver(), secondKey, value, userId);
                Settings.Secure.putStringForUser(this.mContext.getContentResolver(), key, value, userId);
            } else {
                Settings.System.putStringForUser(this.mContext.getContentResolver(), secondKey, value, userId);
                Settings.System.putStringForUser(this.mContext.getContentResolver(), key, value, userId);
            }
            Binder.restoreCallingIdentity(origId);
        } catch (Throwable th) {
            Binder.restoreCallingIdentity(origId);
            throw th;
        }
    }

    public void putIntForUser(int which, String key, String secondKey, int value, int userId, boolean isSecureDb) {
        long origId = Binder.clearCallingIdentity();
        try {
            if (which < 0) {
                if (isSecureDb) {
                    Settings.Secure.putIntForUser(this.mContext.getContentResolver(), secondKey, value, userId);
                } else {
                    Settings.System.putIntForUser(this.mContext.getContentResolver(), secondKey, value, userId);
                }
            } else if (which > 1073741824) {
                if (isSecureDb) {
                    Settings.Secure.putIntForUser(this.mContext.getContentResolver(), key, value, userId);
                } else {
                    Settings.System.putIntForUser(this.mContext.getContentResolver(), key, value, userId);
                }
            } else if (isSecureDb) {
                Settings.Secure.putIntForUser(this.mContext.getContentResolver(), secondKey, value, userId);
                Settings.Secure.putIntForUser(this.mContext.getContentResolver(), key, value, userId);
            } else {
                Settings.System.putIntForUser(this.mContext.getContentResolver(), secondKey, value, userId);
                Settings.System.putIntForUser(this.mContext.getContentResolver(), key, value, userId);
            }
            Binder.restoreCallingIdentity(origId);
        } catch (Throwable th) {
            Binder.restoreCallingIdentity(origId);
            throw th;
        }
    }

    public void updateSpecialWallpaperForFold(boolean isOcean, ComponentName componentName) {
        if (isOcean && componentName != null) {
            this.mSpecialWallpapers.add(componentName);
        }
        this.mService.mSpecialComponentName = null;
        this.mService.mIspecialWallpaper = false;
        this.mService.mSpecialComponentNameForAuxiliaryDisplay = null;
        this.mService.mIspecialWallpaperForAuxiliaryDisplay = false;
        Iterator<ComponentName> it = this.mSpecialWallpapers.iterator();
        while (it.hasNext()) {
            ComponentName name = it.next();
            if (name.equals(this.mCurrentMultiWallpaper.mWallpaperName)) {
                this.mService.mSpecialComponentName = name;
                this.mService.mIspecialWallpaper = true;
            } else if (name.equals(this.mCurrentMultiWallpaper.mSecondWallpaperName)) {
                this.mService.mSpecialComponentNameForAuxiliaryDisplay = name;
                this.mService.mIspecialWallpaperForAuxiliaryDisplay = true;
            } else {
                this.mSpecialWallpapers.remove(name);
            }
        }
        VSlog.d("MultiWallpaperController", "updateSpecialWallpaperForFold mIsSpecialLock:" + this.mService.mIspecialWallpaper + " mIspecialWallpaperForAuxiliaryDisplay =" + this.mService.mIspecialWallpaperForAuxiliaryDisplay);
    }
}

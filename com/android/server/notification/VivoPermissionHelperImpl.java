package com.android.server.notification;

import android.content.Context;
import android.content.Intent;
import android.content.pm.IPackageManager;
import android.content.pm.PackageInfo;
import android.os.Binder;
import android.os.Handler;
import android.os.RemoteException;
import android.os.UserHandle;
import android.permission.IPermissionManager;
import android.util.Slog;
import com.android.server.display.common.config.LcmContext;
import com.android.server.pm.permission.PermissionManagerServiceInternal;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoPermissionHelperImpl implements IVivoPermissionHelper {
    private static final String NOTIFICATION_PERMISSION = "android.permission.POST_NOTIFICATIONS";
    private static final String NOTIFY_PARENT_CHANNEL_CHANGED_ACTION = "vivo.intent.action.PARENT_CHANNEL_CHANGE";
    private static final String TAG = "PermissionHelper";

    public int fixFlagsForUnblockablePackage(PermissionManagerServiceInternal pmi, String pkg, int userId, boolean granted, IPackageManager packageManager) {
        PackageInfo info;
        if (!granted || (info = getPackageInfo(packageManager, pkg, userId)) == null || !pmi.shouldGrantFixedNotificationsPermission(info)) {
            return 1;
        }
        return 49;
    }

    private PackageInfo getPackageInfo(IPackageManager packageManager, String packageName, int userId) {
        try {
            return packageManager.getPackageInfo(packageName, 0L, userId);
        } catch (RemoteException e) {
            VSlog.e(TAG, "Could not reach system server", e);
            return null;
        }
    }

    public void removeGrantedByDefaultFlag(IPermissionManager permManager, String pkg, int uid) {
        long callingId = Binder.clearCallingIdentity();
        try {
            try {
                int flags = permManager.getPermissionFlags(pkg, NOTIFICATION_PERMISSION, "default:0", UserHandle.getUserId(uid));
                boolean hasFlag = (flags & 32) != 0;
                Slog.e("DefaultTest", "revokeGrantedByDefaultFlag pkg= " + pkg + " flags = " + Integer.toBinaryString(flags) + " hasFlag = " + hasFlag + " targetFlag= " + (flags & (-33)));
                if (hasFlag) {
                    permManager.updatePermissionFlags(pkg, NOTIFICATION_PERMISSION, flags, flags & (-33), true, "default:0", UserHandle.getUserId(uid));
                }
            } catch (RemoteException e) {
                Slog.e(TAG, "Could not reach system server", e);
            }
        } finally {
            Binder.restoreCallingIdentity(callingId);
        }
    }

    public void sendParentBroadcastMainThread(String pkg, boolean isEnabled, int uid, Context context) {
        Intent intent = new Intent(NOTIFY_PARENT_CHANNEL_CHANGED_ACTION);
        intent.putExtra("app_package", pkg);
        intent.putExtra(LcmContext.LCM_JSON_VALUE_OBJ, isEnabled);
        intent.putExtra("uid", uid);
        VSlog.d(TAG, "notifyParentChannelChanged app_package = " + pkg + "value = " + isEnabled);
        intent.setPackage("com.vivo.pushservice");
        context.sendBroadcast(intent, "com.vivo.push.permission.updatechannel");
    }

    public void notifyParentChannelChanged(final String pkg, final boolean isEnabled, final int uid, final Context context) {
        Handler.getMain().post(new Runnable() { // from class: com.android.server.notification.VivoPermissionHelperImpl.1
            @Override // java.lang.Runnable
            public void run() {
                VivoPermissionHelperImpl.this.sendParentBroadcastMainThread(pkg, isEnabled, uid, context);
            }
        });
    }
}

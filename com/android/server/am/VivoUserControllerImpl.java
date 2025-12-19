package com.android.server.am;

import android.app.IStopUserCallback;
import android.content.Context;
import android.content.pm.UserInfo;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Message;
import com.android.server.LocalServices;
import com.android.server.am.UserState;
import java.util.ArrayList;
import vivo.app.clipboard.VivoClipboardManagerInternal;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoUserControllerImpl implements IVivoUserController, Handler.Callback {
    private static final int START_MEM_MONITOR = 102;
    static final String TAG = "VivoUserControllerImpl";
    private static final long USER_BACKGROUND_TIMEOUT = 1800000;
    private static final int USER_TO_BACKGROUND = 100;
    private static final int USER_TO_FOREGROUND = 101;
    private final UserController mUserController;
    private final Handler mVivoUserControllerHandler;
    private final Object mLock = new Object();
    private final ArrayList<Integer> mUserInBackgroundList = new ArrayList<>();

    public VivoUserControllerImpl(UserController userController) {
        HandlerThread handleThread = new HandlerThread("vivo_user_controller");
        handleThread.start();
        this.mVivoUserControllerHandler = new Handler(handleThread.getLooper(), this);
        this.mUserController = userController;
    }

    public void startUserInForeground(Context context, int targetUserId) {
    }

    @Override // android.os.Handler.Callback
    public boolean handleMessage(Message message) {
        switch (message.what) {
            case 100:
                addUserBackgroundList(message.arg1);
                break;
            case 101:
                removeUserBackgroundList(message.arg1);
                break;
        }
        return false;
    }

    public void notifyUserForegroundState(int userId, boolean foreground) {
        int msgWhat = foreground ? 101 : 100;
        Message msg = this.mVivoUserControllerHandler.obtainMessage(msgWhat);
        msg.arg1 = userId;
        this.mVivoUserControllerHandler.sendMessage(msg);
    }

    private void addUserBackgroundList(final int userId) {
        UserInfo userInfo;
        if (userId == 0 || (userInfo = this.mUserController.getUserInfo(userId)) == null || userInfo.isGuest() || userInfo.isProfile() || userInfo.isRootOrShellCreated()) {
            return;
        }
        synchronized (this.mLock) {
            if (!this.mUserInBackgroundList.contains(Integer.valueOf(userId))) {
                this.mUserInBackgroundList.add(Integer.valueOf(userId));
                this.mVivoUserControllerHandler.postDelayed(new Runnable() { // from class: com.android.server.am.VivoUserControllerImpl$$ExternalSyntheticLambda1
                    @Override // java.lang.Runnable
                    public final void run() {
                        this.f$0.lambda$addUserBackgroundList$0(userId);
                    }
                }, Integer.valueOf(userId), USER_BACKGROUND_TIMEOUT);
                VSlog.d(TAG, "add user  " + userId + " to background list.");
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* renamed from: stopUser, reason: merged with bridge method [inline-methods] */
    public void lambda$addUserBackgroundList$0(int userId) {
        int result = this.mUserController.stopUser(userId, false, false, (IStopUserCallback) null, (UserState.KeyEvictedCallback) null);
        VSlog.d(TAG, "stop user " + userId + " in background result:" + result);
        synchronized (this.mLock) {
            if (result == 0) {
                this.mUserInBackgroundList.remove(Integer.valueOf(userId));
            }
        }
    }

    private void removeUserBackgroundList(int userId) {
        synchronized (this.mLock) {
            this.mVivoUserControllerHandler.removeCallbacksAndMessages(Integer.valueOf(userId));
            boolean removed = this.mUserInBackgroundList.remove(Integer.valueOf(userId));
            if (removed) {
                VSlog.d(TAG, "remove user " + userId + " from background list");
            }
        }
    }

    public void notifyClipboardBootCompleted(final int userId) {
        final VivoClipboardManagerInternal vcm = (VivoClipboardManagerInternal) LocalServices.getService(VivoClipboardManagerInternal.class);
        if (vcm != null) {
            this.mVivoUserControllerHandler.post(new Runnable() { // from class: com.android.server.am.VivoUserControllerImpl$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    vcm.unLockUser(userId);
                }
            });
        }
    }
}

package com.android.server.textclassifier;

import android.os.UserHandle;
import com.vivo.common.utils.VLog;

/* loaded from: classes.dex */
public class VivoTextClassificationManagerService implements IVivoTextClassificationManagerService {
    private static final String LOG_TAG = "VivoTextClassificationManagerService";

    public int convertUserIdByCloneProfileUser(int userId, String callingPackageName) {
        if (isCloneProfileUser(userId) || isXSpaceProfileUser(userId)) {
            VLog.d(LOG_TAG, " convertUserIdByCloneProfileUser " + callingPackageName + " get parentUser ExtService");
            return 0;
        }
        return userId;
    }

    private boolean isCloneProfileUser(int userId) {
        if (999 == userId && 999 == UserHandle.getCallingUserId()) {
            return true;
        }
        return false;
    }

    private boolean isXSpaceProfileUser(int userId) {
        if (666 == userId && 666 == UserHandle.getCallingUserId()) {
            return true;
        }
        return false;
    }
}

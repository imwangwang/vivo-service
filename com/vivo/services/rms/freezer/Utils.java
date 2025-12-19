package com.vivo.services.rms.freezer;

import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import java.util.List;

/* loaded from: classes.dex */
public class Utils {
    public static ApplicationInfo getApplicationInfo(Context context, String packageName) {
        return getApplicationInfoAsUser(context, packageName, 0);
    }

    public static ApplicationInfo getApplicationInfoAsUser(Context context, String packageName, int userId) {
        PackageManager pm = context.getPackageManager();
        if (pm == null) {
            return null;
        }
        try {
            return pm.getApplicationInfoAsUser(packageName, 0, userId);
        } catch (PackageManager.NameNotFoundException e) {
            return null;
        }
    }

    public static int getUidForPackage(Context context, String packageName) {
        return getUidForPackage(context, packageName, 0);
    }

    public static int getUidForPackage(Context context, String packageName, int userId) {
        ApplicationInfo app = getApplicationInfoAsUser(context, packageName, userId);
        if (app != null) {
            return app.uid;
        }
        return -1;
    }

    public static int[] convertIntegers(List<Integer> integers) {
        int size = integers == null ? 0 : integers.size();
        if (size <= 0) {
            return null;
        }
        int[] ints = new int[size];
        for (int i = 0; i < size; i++) {
            ints[i] = integers.get(i).intValue();
        }
        return ints;
    }
}

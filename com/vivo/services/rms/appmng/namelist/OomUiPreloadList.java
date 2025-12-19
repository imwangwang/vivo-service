package com.vivo.services.rms.appmng.namelist;

import android.util.SparseArray;
import com.vivo.services.rms.ProcessList;
import com.vivo.services.rms.appmng.oom.OomManager;
import java.util.HashSet;

/* loaded from: classes.dex */
public class OomUiPreloadList {
    private static final SparseArray<HashSet<String>> PRELOADING_LIST = new SparseArray<>();

    public static void add(int userId, String pkgName) throws Throwable {
        synchronized (PRELOADING_LIST) {
            try {
            } catch (Throwable th) {
                th = th;
            }
            try {
                if (!contains(userId, pkgName)) {
                    addToList(userId, pkgName);
                    int tmpAdj = PRELOADING_LIST.get(userId).size() - 1;
                    if (tmpAdj > 9) {
                        tmpAdj = 9;
                    }
                    int tmpAdj2 = tmpAdj + ProcessList.FIRST_UI_PRELOAD_APP_ADJ;
                    OomManager.getInstance().addPolicy(OomManager.OOM_TYPE_UI_PRELOAD, userId, pkgName, null, -1, tmpAdj2, 1002, tmpAdj2, -1, -1, -1, true);
                    OomManager.getInstance().addPolicy(OomManager.OOM_TYPE_UI_PRELOAD, userId, pkgName, null, -1, 0, tmpAdj2, tmpAdj2, -1, -1, -1, false);
                }
            } catch (Throwable th2) {
                th = th2;
                throw th;
            }
        }
    }

    private static void addPolicy(int userId, String pkgName, int adj) {
    }

    public static void remove(int userId, String pkgName) {
        synchronized (PRELOADING_LIST) {
            if (contains(userId, pkgName)) {
                OomManager.getInstance().removePolicy(OomManager.OOM_TYPE_UI_PRELOAD, userId, pkgName, null, -1, true);
                OomManager.getInstance().removePolicy(OomManager.OOM_TYPE_UI_PRELOAD, userId, pkgName, null, -1, false);
                removeFromList(userId, pkgName);
            }
        }
    }

    private static boolean contains(int userId, String pkgName) {
        HashSet<String> setPerUser = PRELOADING_LIST.get(userId);
        return setPerUser != null && setPerUser.contains(pkgName);
    }

    private static void addToList(int userId, String pkgName) {
        HashSet<String> setPerUser = PRELOADING_LIST.get(userId);
        if (setPerUser == null) {
            setPerUser = new HashSet<>(1);
            PRELOADING_LIST.put(userId, setPerUser);
        }
        setPerUser.add(pkgName);
    }

    private static void removeFromList(int userId, String pkgName) {
        HashSet<String> setPerUser = PRELOADING_LIST.get(userId);
        if (setPerUser != null) {
            setPerUser.remove(pkgName);
        }
    }
}

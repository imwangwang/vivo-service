package com.vivo.services.rms.appmng.namelist;

import android.os.Bundle;
import com.vivo.services.rms.ProcessList;
import com.vivo.services.rms.appmng.oom.OomManager;
import java.util.ArrayList;

/* loaded from: classes.dex */
public class OomCommonList {
    private static final int ADD = 1;
    private static final int BOTH = 3;
    private static final int CLEAR = 4;
    private static final int DOWNGRADE = 2;
    private static final String KEY_ACTION = "act";
    private static final String KEY_DURATION_MILLIS = "dur_mills";
    private static final String KEY_GROUPS = "grp";
    private static final String KEY_MAXADJS = "max";
    private static final String KEY_MINADJS = "min";
    private static final String KEY_PKGNAMES = "pkg";
    private static final String KEY_POLICY = "policy";
    private static final String KEY_PROCNAMES = "proc";
    private static final String KEY_RECENTIDS = "id";
    private static final String KEY_SETADJS = "adj";
    private static final String KEY_STATES = "state";
    private static final String KEY_UPGRADE = "up";
    private static final String KEY_USERIDS = "uid";
    public static final String OOM_COMMON_OVERRIDE = "oom_common_override";
    public static final String OOM_COMMON_OVERRIDE_WITH_RECENT = "oom_common_override_with_recent";
    private static final int REMOVE = 2;
    private static final int REPLACE = 3;
    private static final int UPGRADE = 1;

    public static void restore() {
    }

    public static void setBundle(Bundle bundle) {
        if (bundle == null) {
            return;
        }
        int action = bundle.getInt(KEY_ACTION, -1);
        String policy = bundle.getString(KEY_POLICY);
        int upgrade = bundle.getInt(KEY_UPGRADE, 0);
        ArrayList<Integer> userIds = bundle.getIntegerArrayList("uid");
        ArrayList<String> pkgNames = bundle.getStringArrayList("pkg");
        ArrayList<String> procNames = bundle.getStringArrayList(KEY_PROCNAMES);
        ArrayList<Integer> minAdjs = bundle.getIntegerArrayList(KEY_MINADJS);
        ArrayList<Integer> maxAdjs = bundle.getIntegerArrayList(KEY_MAXADJS);
        ArrayList<Integer> setAdjs = bundle.getIntegerArrayList(KEY_SETADJS);
        ArrayList<Integer> states = bundle.getIntegerArrayList(KEY_STATES);
        ArrayList<Integer> groups = bundle.getIntegerArrayList(KEY_GROUPS);
        ArrayList<Integer> durations = bundle.getIntegerArrayList(KEY_DURATION_MILLIS);
        if (action == -1 || policy == null) {
            return;
        }
        apply(action, policy, upgrade, userIds, pkgNames, procNames, minAdjs, maxAdjs, setAdjs, states, groups, durations);
    }

    private static void apply(int action, String policy, int upgrade, ArrayList<Integer> userIds, ArrayList<String> pkgNames, ArrayList<String> procNames, ArrayList<Integer> minAdjs, ArrayList<Integer> maxAdjs, ArrayList<Integer> setAdjs, ArrayList<Integer> setStates, ArrayList<Integer> setGroups, ArrayList<Integer> durations) {
        switch (action) {
            case 1:
                add(policy, upgrade, userIds, pkgNames, procNames, minAdjs, maxAdjs, setAdjs, setStates, setGroups, durations);
                break;
            case 2:
                remove(policy, upgrade, userIds, pkgNames, procNames);
                break;
            case 3:
                replace(policy, upgrade, userIds, pkgNames, procNames, minAdjs, maxAdjs, setAdjs, setStates, setGroups, durations);
                break;
            case 4:
                clear(policy, upgrade);
                break;
        }
    }

    public static void setBundleWithRecent(Bundle bundle) {
        if (bundle == null) {
            return;
        }
        int action = bundle.getInt(KEY_ACTION, -1);
        String policy = bundle.getString(KEY_POLICY);
        int upgrade = bundle.getInt(KEY_UPGRADE, 0);
        ArrayList<Integer> userIds = bundle.getIntegerArrayList("uid");
        ArrayList<String> pkgNames = bundle.getStringArrayList("pkg");
        ArrayList<String> procNames = bundle.getStringArrayList(KEY_PROCNAMES);
        ArrayList<Integer> minAdjs = bundle.getIntegerArrayList(KEY_MINADJS);
        ArrayList<Integer> maxAdjs = bundle.getIntegerArrayList(KEY_MAXADJS);
        ArrayList<Integer> setAdjs = bundle.getIntegerArrayList(KEY_SETADJS);
        ArrayList<Integer> states = bundle.getIntegerArrayList(KEY_STATES);
        ArrayList<Integer> groups = bundle.getIntegerArrayList(KEY_GROUPS);
        ArrayList<Integer> recentIds = bundle.getIntegerArrayList("id");
        ArrayList<Integer> durations = bundle.getIntegerArrayList(KEY_DURATION_MILLIS);
        if (action == -1 || policy == null) {
            return;
        }
        applyWithRecentId(action, policy, upgrade, userIds, pkgNames, procNames, minAdjs, maxAdjs, setAdjs, states, groups, recentIds, durations);
    }

    private static void applyWithRecentId(int action, String policy, int upgrade, ArrayList<Integer> userIds, ArrayList<String> pkgNames, ArrayList<String> procNames, ArrayList<Integer> minAdjs, ArrayList<Integer> maxAdjs, ArrayList<Integer> setAdjs, ArrayList<Integer> setStates, ArrayList<Integer> setGroups, ArrayList<Integer> recentIds, ArrayList<Integer> durations) {
        switch (action) {
            case 1:
                addWithRecentIds(policy, upgrade, userIds, pkgNames, procNames, minAdjs, maxAdjs, setAdjs, setStates, setGroups, recentIds, durations);
                break;
            case 2:
                removeWithRecentIds(policy, upgrade, userIds, pkgNames, procNames, recentIds);
                break;
            case 3:
                replaceWithRecentIds(policy, upgrade, userIds, pkgNames, procNames, minAdjs, maxAdjs, setAdjs, setStates, setGroups, recentIds, durations);
                break;
            case 4:
                clear(policy, upgrade);
                break;
        }
    }

    private static void addWithRecentIds(String policy, int upgrade, ArrayList<Integer> userIds, ArrayList<String> pkgNames, ArrayList<String> procNames, ArrayList<Integer> minAdjs, ArrayList<Integer> maxAdjs, ArrayList<Integer> setAdjs, ArrayList<Integer> setStates, ArrayList<Integer> setGroups, ArrayList<Integer> recentIds, ArrayList<Integer> durations) {
        int N = setAdjs != null ? setAdjs.size() : 0;
        int i = 0;
        while (i < N) {
            int setAdj = setAdjs.get(i).intValue();
            int userId = (userIds == null || userIds.size() <= i) ? -1 : userIds.get(i).intValue();
            String str = null;
            String pkgName = (pkgNames == null || pkgNames.size() <= i) ? null : pkgNames.get(i);
            if (procNames != null && procNames.size() > i) {
                str = procNames.get(i);
            }
            String procName = str;
            int iIntValue = ProcessList.INVALID_ADJ;
            int minAdj = (minAdjs == null || minAdjs.size() <= i) ? -10000 : minAdjs.get(i).intValue();
            if (maxAdjs != null && maxAdjs.size() > i) {
                iIntValue = maxAdjs.get(i).intValue();
            }
            int maxAdj = iIntValue;
            int state = (setStates == null || setStates.size() <= i) ? -1 : setStates.get(i).intValue();
            int group = (setGroups == null || setGroups.size() <= i) ? -1 : setGroups.get(i).intValue();
            int recentId = (recentIds == null || recentIds.size() <= i) ? -1 : recentIds.get(i).intValue();
            int duration = (durations == null || durations.size() <= i) ? -1 : durations.get(i).intValue();
            if (pkgName != null || procName != null) {
                if ((upgrade & 1) != 0) {
                    OomManager.getInstance().addPolicy(policy, userId, pkgName, procName, recentId, setAdj, maxAdj, setAdj, state, group, duration, true);
                }
                if ((upgrade & 2) != 0) {
                    OomManager.getInstance().addPolicy(policy, userId, pkgName, procName, recentId, minAdj, setAdj, setAdj, state, group, duration, false);
                }
            }
            i++;
        }
    }

    private static void replaceWithRecentIds(String policy, int upgrade, ArrayList<Integer> userIds, ArrayList<String> pkgNames, ArrayList<String> procNames, ArrayList<Integer> minAdjs, ArrayList<Integer> maxAdjs, ArrayList<Integer> setAdjs, ArrayList<Integer> setStates, ArrayList<Integer> setGroups, ArrayList<Integer> recentIds, ArrayList<Integer> durations) {
        int userId;
        int N = setAdjs != null ? setAdjs.size() : 0;
        int i = 0;
        while (i < N) {
            int setAdj = setAdjs.get(i).intValue();
            int iIntValue = -1;
            if (userIds != null && userIds.size() > i) {
                userId = userIds.get(i).intValue();
            } else {
                userId = -1;
            }
            String str = null;
            String pkgName = (pkgNames == null || pkgNames.size() <= i) ? null : pkgNames.get(i);
            if (procNames != null && procNames.size() > i) {
                str = procNames.get(i);
            }
            String procName = str;
            int iIntValue2 = ProcessList.INVALID_ADJ;
            int minAdj = (minAdjs == null || minAdjs.size() <= i) ? -10000 : minAdjs.get(i).intValue();
            if (maxAdjs != null && maxAdjs.size() > i) {
                iIntValue2 = maxAdjs.get(i).intValue();
            }
            int maxAdj = iIntValue2;
            int state = (setStates == null || setStates.size() <= i) ? -1 : setStates.get(i).intValue();
            int group = (setGroups == null || setGroups.size() <= i) ? -1 : setGroups.get(i).intValue();
            int recentId = (recentIds == null || recentIds.size() <= i) ? -1 : recentIds.get(i).intValue();
            if (durations != null && durations.size() > i) {
                iIntValue = durations.get(i).intValue();
            }
            int duration = iIntValue;
            if (pkgName != null || procName != null) {
                if ((upgrade & 1) != 0) {
                    OomManager.getInstance().removePolicy(policy, userId, pkgName, procName, recentId, true);
                    OomManager.getInstance().addPolicy(policy, userId, pkgName, procName, recentId, setAdj, maxAdj, setAdj, state, group, duration, true);
                }
                if ((upgrade & 2) != 0) {
                    OomManager.getInstance().removePolicy(policy, userId, pkgName, procName, recentId, false);
                    OomManager.getInstance().addPolicy(policy, userId, pkgName, procName, recentId, minAdj, setAdj, setAdj, state, group, duration, false);
                }
            }
            i++;
        }
    }

    private static void removeWithRecentIds(String policy, int upgrade, ArrayList<Integer> userIds, ArrayList<String> pkgNames, ArrayList<String> procNames, ArrayList<Integer> recentIds) {
        int userId;
        int N = userIds != null ? userIds.size() : 0;
        if (N <= 0) {
            N = procNames != null ? procNames.size() : 0;
        }
        if (N <= 0) {
            N = pkgNames != null ? pkgNames.size() : 0;
        }
        int i = 0;
        while (i < N) {
            int iIntValue = -1;
            if (userIds != null && userIds.size() > i) {
                userId = userIds.get(i).intValue();
            } else {
                userId = -1;
            }
            String str = null;
            String pkgName = (pkgNames == null || pkgNames.size() <= i) ? null : pkgNames.get(i);
            if (procNames != null && procNames.size() > i) {
                str = procNames.get(i);
            }
            String procName = str;
            if (recentIds != null && recentIds.size() > i) {
                iIntValue = recentIds.get(i).intValue();
            }
            int recentId = iIntValue;
            if ((upgrade & 1) != 0) {
                OomManager.getInstance().removePolicy(policy, userId, pkgName, procName, recentId, true);
            }
            if ((upgrade & 2) != 0) {
                OomManager.getInstance().removePolicy(policy, userId, pkgName, procName, recentId, false);
            }
            i++;
        }
    }

    private static void add(String policy, int upgrade, ArrayList<Integer> userIds, ArrayList<String> pkgNames, ArrayList<String> procNames, ArrayList<Integer> minAdjs, ArrayList<Integer> maxAdjs, ArrayList<Integer> setAdjs, ArrayList<Integer> setStates, ArrayList<Integer> setGroups, ArrayList<Integer> durations) {
        int userId;
        int N = setAdjs != null ? setAdjs.size() : 0;
        int i = 0;
        while (i < N) {
            int setAdj = setAdjs.get(i).intValue();
            int iIntValue = -1;
            if (userIds != null && userIds.size() > i) {
                userId = userIds.get(i).intValue();
            } else {
                userId = -1;
            }
            String str = null;
            String pkgName = (pkgNames == null || pkgNames.size() <= i) ? null : pkgNames.get(i);
            if (procNames != null && procNames.size() > i) {
                str = procNames.get(i);
            }
            String procName = str;
            int iIntValue2 = ProcessList.INVALID_ADJ;
            int minAdj = (minAdjs == null || minAdjs.size() <= i) ? -10000 : minAdjs.get(i).intValue();
            if (maxAdjs != null && maxAdjs.size() > i) {
                iIntValue2 = maxAdjs.get(i).intValue();
            }
            int maxAdj = iIntValue2;
            int state = (setStates == null || setStates.size() <= i) ? -1 : setStates.get(i).intValue();
            int group = (setGroups == null || setGroups.size() <= i) ? -1 : setGroups.get(i).intValue();
            if (durations != null && durations.size() > i) {
                iIntValue = durations.get(i).intValue();
            }
            int duration = iIntValue;
            if (pkgName != null || procName != null) {
                if ((upgrade & 1) != 0) {
                    OomManager.getInstance().addPolicy(policy, userId, pkgName, procName, -1, setAdj, maxAdj, setAdj, state, group, duration, true);
                }
                if ((upgrade & 2) != 0) {
                    OomManager.getInstance().addPolicy(policy, userId, pkgName, procName, -1, minAdj, setAdj, setAdj, state, group, duration, false);
                }
            }
            i++;
        }
    }

    private static void replace(String policy, int upgrade, ArrayList<Integer> userIds, ArrayList<String> pkgNames, ArrayList<String> procNames, ArrayList<Integer> minAdjs, ArrayList<Integer> maxAdjs, ArrayList<Integer> setAdjs, ArrayList<Integer> setStates, ArrayList<Integer> setGroups, ArrayList<Integer> durations) {
        int userId;
        int N = setAdjs != null ? setAdjs.size() : 0;
        int i = 0;
        while (i < N) {
            int setAdj = setAdjs.get(i).intValue();
            int iIntValue = -1;
            if (userIds != null && userIds.size() > i) {
                userId = userIds.get(i).intValue();
            } else {
                userId = -1;
            }
            String str = null;
            String pkgName = (pkgNames == null || pkgNames.size() <= i) ? null : pkgNames.get(i);
            if (procNames != null && procNames.size() > i) {
                str = procNames.get(i);
            }
            String procName = str;
            int iIntValue2 = ProcessList.INVALID_ADJ;
            int minAdj = (minAdjs == null || minAdjs.size() <= i) ? -10000 : minAdjs.get(i).intValue();
            if (maxAdjs != null && maxAdjs.size() > i) {
                iIntValue2 = maxAdjs.get(i).intValue();
            }
            int maxAdj = iIntValue2;
            int state = (setStates == null || setStates.size() <= i) ? -1 : setStates.get(i).intValue();
            int group = (setGroups == null || setGroups.size() <= i) ? -1 : setGroups.get(i).intValue();
            if (durations != null && durations.size() > i) {
                iIntValue = durations.get(i).intValue();
            }
            int duration = iIntValue;
            if (pkgName != null || procName != null) {
                if ((upgrade & 1) != 0) {
                    OomManager.getInstance().removePolicy(policy, userId, pkgName, procName, -1, true);
                    OomManager.getInstance().addPolicy(policy, userId, pkgName, procName, -1, setAdj, maxAdj, setAdj, state, group, duration, true);
                }
                if ((upgrade & 2) != 0) {
                    OomManager.getInstance().removePolicy(policy, userId, pkgName, procName, -1, false);
                    OomManager.getInstance().addPolicy(policy, userId, pkgName, procName, -1, minAdj, setAdj, setAdj, state, group, duration, false);
                }
            }
            i++;
        }
    }

    private static void remove(String policy, int upgrade, ArrayList<Integer> userIds, ArrayList<String> pkgNames, ArrayList<String> procNames) {
        int N = userIds != null ? userIds.size() : 0;
        if (N <= 0) {
            N = procNames != null ? procNames.size() : 0;
        }
        if (N <= 0) {
            N = pkgNames != null ? pkgNames.size() : 0;
        }
        int i = 0;
        while (i < N) {
            int userId = (userIds == null || userIds.size() <= i) ? -1 : userIds.get(i).intValue();
            String str = null;
            String pkgName = (pkgNames == null || pkgNames.size() <= i) ? null : pkgNames.get(i);
            if (procNames != null && procNames.size() > i) {
                str = procNames.get(i);
            }
            String procName = str;
            if ((upgrade & 1) != 0) {
                OomManager.getInstance().removePolicy(policy, userId, pkgName, procName, -1, true);
            }
            if ((upgrade & 2) != 0) {
                OomManager.getInstance().removePolicy(policy, userId, pkgName, procName, -1, false);
            }
            i++;
        }
    }

    private static void clear(String policy, int upgrade) {
        if (upgrade == 0) {
            upgrade = 3;
        }
        if ("all-policy".equals(policy)) {
            if ((upgrade & 1) != 0) {
                OomManager.getInstance().clearAll(true);
            }
            if ((upgrade & 2) != 0) {
                OomManager.getInstance().clearAll(false);
                return;
            }
            return;
        }
        if ((upgrade & 1) != 0) {
            OomManager.getInstance().clear(policy, true);
        }
        if ((upgrade & 2) != 0) {
            OomManager.getInstance().clear(policy, false);
        }
    }
}

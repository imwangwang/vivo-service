package com.vivo.services.freezer;

import com.vivo.services.qos.event.VBoostEventConstants;
import java.util.HashMap;
import java.util.List;

/* loaded from: classes.dex */
public class FreezerHandle {
    public static final long DURATION_FOREVER = -1;
    private static HashMap<Owner, FreezerHandle> mHandles = new HashMap<>();
    private final FreezerManager mMgr = FreezerManager.getInstance();
    protected final Owner mOwner;
    protected final Params mParams;

    public static class OwnerFlag {
        public static final int FAST_FREEZER = 8;
        public static final int LONG_FREEZER = 58;
        public static final int PEM_FREEZER = 16;
        public static final int QUICK_FREEZER = 4;
        public static final int RMS_FREEZER = 32;
        public static final int SCENE_FREEZER = 64;
        public static final int SUPERVISOR = 1;
        public static final int TEST = 2;
    }

    public static class Params {
        FreezeStateListener listener = null;
        boolean freezeOnBroadcastReceiving = false;
        boolean freezeOnServiceExecuting = false;
        boolean freezeOnScreenOff = false;
        boolean freezeIgnoreVisable = false;
        boolean freezeOnProviderPublishing = false;
    }

    protected FreezerHandle(Owner owner, Params params) {
        this.mOwner = owner;
        this.mParams = params;
        this.mMgr.setHandleParams(params);
    }

    public boolean freeze(int uid, String pkgName) {
        return freezeWithFlag(uid, pkgName, -1);
    }

    public boolean freezeWithFlag(int uid, String pkgName, int resFlags) {
        return this.mMgr.freeze(this.mOwner, this.mParams, uid, pkgName, -1L, resFlags);
    }

    public boolean freeze(int uid, String pkgName, long duration) {
        return this.mMgr.freeze(this.mOwner, this.mParams, uid, pkgName, duration, -1);
    }

    public boolean forceFreeze(int uid, String pkgName) {
        return this.mMgr.forceFreeze(this.mOwner, this.mParams, uid, pkgName, -1L);
    }

    public boolean forceFreeze(int uid, String pkgName, long duration) {
        return this.mMgr.forceFreeze(this.mOwner, this.mParams, uid, pkgName, duration);
    }

    public boolean freeze(int[] uids, String[] pkgNames, long duration) {
        if (uids == null || pkgNames == null || uids.length != pkgNames.length) {
            return false;
        }
        int size = uids.length;
        for (int i = 0; i < size; i++) {
            if (!freeze(uids[i], pkgNames[i], duration)) {
                return false;
            }
        }
        return true;
    }

    public boolean freeze(int[] uids, String[] pkgNames) {
        return freeze(uids, pkgNames, -1L);
    }

    public boolean freeze(List<Integer> uids, List<String> pkgNames, long duration) {
        if (uids == null || pkgNames == null || uids.size() != pkgNames.size()) {
            return false;
        }
        int size = uids.size();
        for (int i = 0; i < size; i++) {
            if (!freeze(uids.get(i).intValue(), pkgNames.get(i), duration)) {
                return false;
            }
        }
        return true;
    }

    public boolean freeze(List<Integer> uids, List<String> pkgNames) {
        return freeze(uids, pkgNames, -1L);
    }

    public boolean thaw(int uid, String pkgName) {
        return this.mMgr.thaw(this.mOwner, uid, pkgName);
    }

    public boolean thaw(int uid, String pkgName, String thawReason) {
        return this.mMgr.thaw(this.mOwner, uid, pkgName, thawReason);
    }

    public boolean forceThaw(int uid, String pkgName, String thawReason) {
        return this.mMgr.forceThaw(this.mOwner, uid, pkgName, -1, thawReason);
    }

    public boolean thaw(int[] uids, String[] pkgNames) {
        if (uids == null || pkgNames == null || uids.length != pkgNames.length) {
            return false;
        }
        int size = uids.length;
        for (int i = 0; i < size; i++) {
            if (!thaw(uids[i], pkgNames[i])) {
                return false;
            }
        }
        return true;
    }

    public boolean thaw(List<Integer> uids, List<String> pkgNames) {
        if (uids == null || pkgNames == null || uids.size() != pkgNames.size()) {
            return false;
        }
        int size = uids.size();
        for (int i = 0; i < size; i++) {
            if (!thaw(uids.get(i).intValue(), pkgNames.get(i))) {
                return false;
            }
        }
        return true;
    }

    public boolean isPackageFrozen(int uid, String pkgName) {
        return this.mMgr.isPackageFrozen(uid, pkgName);
    }

    public boolean isPackageFrozenByMe(int uid, String pkgName) {
        return this.mMgr.isPackageFrozenByFlag(this.mOwner.getFlag(), uid, pkgName);
    }

    public boolean isPackageFrozenByFlag(int flag, int uid, String pkgName) {
        return this.mMgr.isPackageFrozenByFlag(flag, uid, pkgName);
    }

    public boolean isPackageByLongFrozen(int uid, String pkgName) {
        return this.mMgr.isPackageByLongFrozen(uid, pkgName);
    }

    public int checkPackageFrozenOwner(int uid, String pkgName) {
        return this.mMgr.checkPackageFrozenOwner(uid, pkgName);
    }

    public enum Owner {
        SUPERVISOR("supervisor", 1),
        TEST(VBoostEventConstants.BUNDLE_KEY_TEST, 2),
        QUICK("quick_freezer", 4),
        FAST("fast_freezer", 8),
        PEM("pem_freezer", 16),
        RMS("rms_freezer", 32),
        SCENE("scene_freezer", 64);

        private int flag;
        private String owner;

        Owner(String owner, int flag) {
            this.owner = owner;
            this.flag = flag;
        }

        public String getOwner() {
            return this.owner;
        }

        public int getFlag() {
            return this.flag;
        }
    }

    public static class Builder {
        private Owner owner;
        private Params params;

        public Builder(Owner owner) {
            assertIfNeeded(owner);
            this.owner = owner;
            this.params = new Params();
        }

        public FreezerHandle build() {
            FreezerHandle handle;
            synchronized (FreezerHandle.mHandles) {
                handle = (FreezerHandle) FreezerHandle.mHandles.get(this.owner);
                if (handle == null) {
                    handle = new FreezerHandle(this.owner, this.params);
                    FreezerHandle.mHandles.put(this.owner, handle);
                }
            }
            return handle;
        }

        public Builder setListener(FreezeStateListener listener) {
            this.params.listener = listener;
            return this;
        }

        public Builder freezeOnBroadcastReceiving(boolean ignore) {
            this.params.freezeOnBroadcastReceiving = ignore;
            return this;
        }

        public Builder freezeOnServiceExecuting(boolean ignore) {
            this.params.freezeOnServiceExecuting = ignore;
            return this;
        }

        public Builder freezeOnScreenOff(boolean force) {
            this.params.freezeOnScreenOff = force;
            return this;
        }

        private void assertIfNeeded(Owner owner) {
            if (owner == null) {
                throw new IllegalArgumentException("Create FreezerHandler with unkown owner");
            }
        }
    }
}

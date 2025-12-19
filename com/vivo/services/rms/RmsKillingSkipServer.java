package com.vivo.services.rms;

import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.util.ArraySet;
import android.util.SparseArray;
import java.util.ArrayList;
import java.util.Iterator;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class RmsKillingSkipServer {
    public static final int APPLICATION_EXIT_CODE_EXCESSIVE_CPU = 7;
    public static final int APPLICATION_EXIT_CODE_TOO_MANY_CACHED = 2;
    public static final int APPLICATION_EXIT_CODE_TOO_MANY_EMPTY = 3;
    public static final int APPLICATION_EXIT_CODE_TRIM_EMPTY = 4;
    public static final int POLICY_EXCESSIVE_CPU = 5;
    public static final int POLICY_TOO_LONG_EMPTY = 2;
    public static final int POLICY_TOO_MANY_CACHED = 3;
    public static final int POLICY_TOO_MANY_EMPTY = 1;
    public static final int POLICY_UNKNOWN = 0;
    public static final String TAG = "rms_skipper";
    private static final Object mLock;
    private static final SparseArray<ArraySet<String>> mPolicySkippedPkgs;
    public static final ArraySet<Integer> supportPolicies = new ArraySet<>();
    private Handler mH;

    static {
        supportPolicies.add(1);
        supportPolicies.add(2);
        supportPolicies.add(3);
        supportPolicies.add(5);
        mPolicySkippedPkgs = new SparseArray<>();
        mLock = new Object();
    }

    private RmsKillingSkipServer() {
    }

    private static final class Instance {
        private static final RmsKillingSkipServer INSTANCE = new RmsKillingSkipServer();

        private Instance() {
        }
    }

    public static RmsKillingSkipServer getInstance() {
        return Instance.INSTANCE;
    }

    public void initialize(Looper looper) {
        if (this.mH == null) {
            this.mH = new Handler(looper);
        }
    }

    public void updateAmsPolicySKipPackages(final int[] policies, final ArrayList<ArrayList<String>> packages) {
        if (this.mH != null) {
            this.mH.post(new Runnable() { // from class: com.vivo.services.rms.RmsKillingSkipServer$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$updateAmsPolicySKipPackages$0(policies, packages);
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* renamed from: updatePolicySkipPackages, reason: merged with bridge method [inline-methods] */
    public void lambda$updateAmsPolicySKipPackages$0(int[] policies, ArrayList<ArrayList<String>> packages) {
        if (policies == null || packages == null) {
            return;
        }
        int policySize = policies.length;
        int pkgSize = packages.size();
        if (policySize != pkgSize) {
            VSlog.e(TAG, "updatePolicySkipPackages failed");
            return;
        }
        for (int i = 0; i < policySize; i++) {
            VSlog.d(TAG, "policy: " + policies[i]);
            Iterator<String> it = packages.get(i).iterator();
            while (it.hasNext()) {
                String pkg = it.next();
                VSlog.d(TAG, "\tpkg: " + pkg);
            }
        }
        synchronized (mLock) {
            for (int i2 = 0; i2 < policySize; i2++) {
                if (!isPolicySupported(policies[i2])) {
                    VSlog.i(TAG, "unsupported policy: " + policies[i2]);
                } else {
                    ArraySet<String> pkgs = mPolicySkippedPkgs.get(policies[i2]);
                    if (pkgs == null) {
                        ArraySet<String> pkgs2 = new ArraySet<>();
                        pkgs2.addAll(packages.get(i2));
                        mPolicySkippedPkgs.put(policies[i2], pkgs2);
                    } else {
                        ArrayList<String> receivedPkgs = packages.get(i2);
                        if (receivedPkgs == null || receivedPkgs.isEmpty()) {
                            mPolicySkippedPkgs.remove(policies[i2]);
                        } else {
                            pkgs.clear();
                            pkgs.addAll(receivedPkgs);
                        }
                    }
                }
            }
        }
    }

    public boolean isPkgCanBeKilledForRms(String pkgName, int reasonCode) {
        boolean z = true;
        if (TextUtils.isEmpty(pkgName)) {
            return true;
        }
        int policy = convertReasonCode2Policy(reasonCode);
        if (policy == 0) {
            VSlog.e(TAG, "unknown reasonCode");
            return true;
        }
        synchronized (mLock) {
            ArraySet<String> pkgs = mPolicySkippedPkgs.get(policy);
            if (pkgs == null) {
                return true;
            }
            if (pkgs.contains(pkgName)) {
                z = false;
            }
            return z;
        }
    }

    private int convertReasonCode2Policy(int reasonCode) {
        switch (reasonCode) {
            case 2:
                return 3;
            case 3:
                return 1;
            case 4:
                return 2;
            case 5:
            case 6:
            default:
                return 0;
            case 7:
                return 5;
        }
    }

    private boolean isPolicySupported(int policy) {
        return supportPolicies.contains(Integer.valueOf(policy));
    }
}

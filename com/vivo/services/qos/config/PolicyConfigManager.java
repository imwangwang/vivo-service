package com.vivo.services.qos.config;

import android.os.Build;
import android.os.SystemProperties;
import android.util.SparseArray;
import com.vivo.services.qos.policy.PolicyManager;
import com.vivo.services.qos.util.DeviceUtils;
import com.vivo.services.qos.util.QoSUtils;
import com.vivo.services.qos.util.systemprop.ISystemPropKey;

/* loaded from: classes.dex */
public class PolicyConfigManager {
    private static volatile PolicyConfigManager sPolicyConfigManager;
    private PolicyManager mPolicyManager;
    private static final boolean sSupportUIFirstPolicy = SystemProperties.getBoolean(ISystemPropKey.QOS_UI_FIRST_SUPPORT, QoSConfigManager.sUiFirstSupport);
    private static final boolean sSupportAppBigDataPolicy = SystemProperties.getBoolean(ISystemPropKey.APP_BIGDATA_SUPPORT, QoSConfigManager.mAppBigDataSupport);
    private static final SparseArray<Integer> sPolicySwitchVersion = new SparseArray<>();
    private static final SparseArray<Boolean> sPolicyConfig = new SparseArray<>();

    static {
        sPolicySwitchVersion.put(2, 2);
    }

    private PolicyConfigManager() {
    }

    public static PolicyConfigManager getInstance() {
        if (sPolicyConfigManager == null) {
            synchronized (PolicyConfigManager.class) {
                if (sPolicyConfigManager == null) {
                    sPolicyConfigManager = new PolicyConfigManager();
                }
            }
        }
        return sPolicyConfigManager;
    }

    public void initialize() {
        this.mPolicyManager = PolicyManager.getInstance();
    }

    public void initPolicy() {
        if (this.mPolicyManager != null) {
            if (!DeviceUtils.isOverSea()) {
                if (getPolicyConfig(2) && Build.IS_USER) {
                    this.mPolicyManager.makeActive(2);
                }
                if (getPolicyConfig(6)) {
                    this.mPolicyManager.makeActive(6);
                }
            }
            if (QoSUtils.SUPPORT_QOS) {
                if (getPolicyConfig(1)) {
                    this.mPolicyManager.makeActive(1);
                }
                if (getPolicyConfig(5)) {
                    this.mPolicyManager.makeActive(5);
                }
                if (getPolicyConfig(9)) {
                    this.mPolicyManager.makeActive(9);
                }
                if (getPolicyConfig(13)) {
                    this.mPolicyManager.makeActive(13);
                }
                if (getPolicyConfig(7)) {
                    this.mPolicyManager.makeActive(7);
                }
                if (getPolicyConfig(16)) {
                    this.mPolicyManager.makeActive(16);
                }
                if (getPolicyConfig(23)) {
                    this.mPolicyManager.makeActive(23);
                }
                if (getPolicyConfig(24)) {
                    this.mPolicyManager.makeActive(24);
                }
            }
            if (DeviceUtils.isUNISOC() && getPolicyConfig(31)) {
                this.mPolicyManager.makeActive(31);
            }
            if (getPolicyConfig(3)) {
                this.mPolicyManager.makeActive(3);
            }
            if (getPolicyConfig(4)) {
                this.mPolicyManager.makeActive(4);
            }
            if (getPolicyConfig(8)) {
                this.mPolicyManager.makeActive(8);
            }
            if (getPolicyConfig(10)) {
                this.mPolicyManager.makeActive(10);
            }
            if (getPolicyConfig(11)) {
                this.mPolicyManager.makeActive(11);
            }
            if (getPolicyConfig(12)) {
                this.mPolicyManager.makeActive(12);
            }
            if (getPolicyConfig(14)) {
                this.mPolicyManager.makeActive(14);
            }
            if (getPolicyConfig(15)) {
                this.mPolicyManager.makeActive(15);
            }
            if (getPolicyConfig(17)) {
                this.mPolicyManager.makeActive(17);
            }
            if (getPolicyConfig(18)) {
                this.mPolicyManager.makeActive(18);
            }
            if (getPolicyConfig(19)) {
                this.mPolicyManager.makeActive(19);
            }
            if (getPolicyConfig(20)) {
                this.mPolicyManager.makeActive(20);
            }
            if (getPolicyConfig(21)) {
                this.mPolicyManager.makeActive(21);
            }
            if (getPolicyConfig(22)) {
                this.mPolicyManager.makeActive(22);
            }
            if (getPolicyConfig(25) && sSupportUIFirstPolicy) {
                this.mPolicyManager.makeActive(25);
            }
            if (getPolicyConfig(26)) {
                this.mPolicyManager.makeActive(26);
            }
            if (getPolicyConfig(27)) {
                this.mPolicyManager.makeActive(27);
            }
            if (getPolicyConfig(28) && sSupportAppBigDataPolicy) {
                this.mPolicyManager.makeActive(28);
            }
            if (getPolicyConfig(29)) {
                this.mPolicyManager.makeActive(29);
            }
            if (getPolicyConfig(30)) {
                this.mPolicyManager.makeActive(30);
            }
            if (getPolicyConfig(33)) {
                this.mPolicyManager.makeActive(33);
            }
        }
    }

    public void enablePolicy(int policyId, boolean enable, int version) {
        if (this.mPolicyManager != null && version >= sPolicySwitchVersion.get(policyId, 1).intValue()) {
            if (enable) {
                this.mPolicyManager.makeActive(policyId);
            } else {
                this.mPolicyManager.makeInactive(policyId);
            }
        }
    }

    public void setPolicyConfig(int policyId, boolean enable, int version) {
        if (version >= sPolicySwitchVersion.get(policyId, 1).intValue()) {
            synchronized (sPolicyConfig) {
                sPolicyConfig.put(policyId, Boolean.valueOf(enable));
            }
        }
    }

    private boolean getPolicyConfig(int policyId) {
        boolean zBooleanValue;
        synchronized (sPolicyConfig) {
            zBooleanValue = sPolicyConfig.get(policyId, true).booleanValue();
        }
        return zBooleanValue;
    }
}

package com.vivo.services.ods;

import android.content.Context;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.os.Handler;
import android.os.Looper;
import android.provider.DeviceConfig;
import com.android.server.pm.InstructionSets;
import com.android.server.pm.PackageSetting;
import dalvik.system.VMRuntime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import vivo.app.VivoFrameworkFactory;
import vivo.app.configuration.AbsConfigurationManager;
import vivo.app.configuration.ConfigurationObserver;
import vivo.app.configuration.StringList;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class OdsZygoteSecondary {
    private static final String ODS_ZYGOTE_SECONDARY_FILE = "/data/bbkcore/OdsZygoteSecondary_config_2.0.xml";
    private static final String ODS_ZYGOTE_SECONDARY_SWITCH = "ods_zygote_secondary_switch";
    private static final String TAG = "OdsZygoteSecondary";
    private static volatile OdsZygoteSecondary sInstance;
    private AbsConfigurationManager mConfigurationManager;
    private Context mContext;
    private StringList mOdsSwitchStringList;
    private static boolean mOdsZygoteSecondarySwitchOn = true;
    private static List<String> mOdsSwitchList = new ArrayList<String>() { // from class: com.vivo.services.ods.OdsZygoteSecondary.1
        {
            add("on");
        }
    };
    private boolean mFinishBooting = false;
    private HashSet<String> mInstalledApp32Packages = new HashSet<>();
    private ArrayList<Runnable> mPendingTasksBeforeFinishbooting = new ArrayList<>();
    private ArrayList<Runnable> mPendingTasksForCheck = new ArrayList<>();
    private ConfigurationObserver mConfigurationSwitchObserver = new ConfigurationObserver() { // from class: com.vivo.services.ods.OdsZygoteSecondary.2
        public void onConfigChange(String file, String name) {
            Handler mainHandler = new Handler(Looper.getMainLooper());
            mainHandler.post(new Runnable() { // from class: com.vivo.services.ods.OdsZygoteSecondary.2.1
                @Override // java.lang.Runnable
                public void run() {
                    if (OdsZygoteSecondary.this.mConfigurationManager != null) {
                        OdsZygoteSecondary.this.updateOdsConfigSwitch();
                    }
                }
            });
        }
    };

    public static OdsZygoteSecondary getInstance() {
        if (sInstance == null) {
            synchronized (OdsZygoteSecondary.class) {
                if (sInstance == null) {
                    sInstance = new OdsZygoteSecondary();
                }
            }
        }
        return sInstance;
    }

    public void initialize(Context context) {
        this.mContext = context;
        VivoFrameworkFactory vivoFrameworkFactory = VivoFrameworkFactory.getFrameworkFactoryImpl();
        if (vivoFrameworkFactory != null) {
            this.mConfigurationManager = vivoFrameworkFactory.getConfigurationManager();
            if (this.mConfigurationManager != null) {
                updateOdsConfigSwitch();
                this.mConfigurationManager.registerObserver(this.mOdsSwitchStringList, this.mConfigurationSwitchObserver);
            }
        }
        if (mOdsZygoteSecondarySwitchOn) {
            scanPackageAbi(context, true);
        }
    }

    public void finishBooting() {
        this.mFinishBooting = true;
        if (mOdsZygoteSecondarySwitchOn) {
            processPendingTasks(this.mPendingTasksBeforeFinishbooting);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateOdsConfigSwitch() {
        try {
            this.mOdsSwitchStringList = this.mConfigurationManager.getStringList(ODS_ZYGOTE_SECONDARY_FILE, ODS_ZYGOTE_SECONDARY_SWITCH);
            if (this.mOdsSwitchStringList != null && this.mOdsSwitchStringList.getValues().size() > 0) {
                boolean z = true;
                mOdsSwitchList = this.mOdsSwitchStringList.getValues().size() == 1 ? this.mOdsSwitchStringList.getValues() : mOdsSwitchList;
                if (!mOdsSwitchList.get(0).equals("on")) {
                    z = false;
                }
                boolean newSwitchOn = z;
                if (mOdsZygoteSecondarySwitchOn != newSwitchOn) {
                    if (newSwitchOn) {
                        scanPackageAbi(this.mContext, false);
                    } else {
                        synchronized (this.mInstalledApp32Packages) {
                            if (this.mInstalledApp32Packages.size() == 0) {
                                lambda$startZygoteSecondary$0();
                            } else {
                                this.mInstalledApp32Packages.clear();
                            }
                        }
                        Handler mainHandler = new Handler(Looper.getMainLooper());
                        mainHandler.postDelayed(new Runnable() { // from class: com.vivo.services.ods.OdsZygoteSecondary.3
                            @Override // java.lang.Runnable
                            public void run() {
                                OdsZygoteSecondary.this.lambda$deleteProperty$1();
                            }
                        }, 1000L);
                    }
                }
                mOdsZygoteSecondarySwitchOn = newSwitchOn;
                VSlog.i(TAG, "update config switch on: " + newSwitchOn);
            }
        } catch (Exception e) {
            VSlog.e(TAG, "update config switch failed", e);
        }
    }

    private void scanPackageAbi(Context context, boolean isFirstBoot) {
        VSlog.i(TAG, "scanPackageAbi");
        PackageManager pm = context.getPackageManager();
        List<PackageInfo> installedPackages = pm.getInstalledPackages(0);
        synchronized (this.mInstalledApp32Packages) {
            for (PackageInfo packageInfo : installedPackages) {
                String[] dexCodeInstructionSets = getOdsDexCodeInstructionSets(packageInfo.applicationInfo.primaryCpuAbi, packageInfo.applicationInfo.secondaryCpuAbi);
                if (isPackageSupporting32BitAbi(dexCodeInstructionSets)) {
                    VSlog.i(TAG, "package:" + packageInfo.packageName);
                    this.mInstalledApp32Packages.add(packageInfo.packageName);
                }
            }
            if (this.mInstalledApp32Packages.size() == 0) {
                if (isFirstBoot) {
                    lambda$deleteProperty$1();
                }
                lambda$stopZygoteSecondary$2();
            } else {
                lambda$startZygoteSecondary$0();
            }
        }
    }

    private void processPendingTasks(ArrayList<Runnable> tasks) {
        if (tasks.isEmpty()) {
            return;
        }
        Iterator<Runnable> it = tasks.iterator();
        while (it.hasNext()) {
            Runnable task = it.next();
            task.run();
        }
        tasks.clear();
    }

    private static String[] getOdsAppDexInstructionSets(String primaryCpuAbi, String secondaryCpuAbi) {
        if (primaryCpuAbi != null) {
            if (secondaryCpuAbi != null) {
                return new String[]{VMRuntime.getInstructionSet(primaryCpuAbi), VMRuntime.getInstructionSet(secondaryCpuAbi)};
            }
            return new String[]{VMRuntime.getInstructionSet(primaryCpuAbi)};
        }
        if (secondaryCpuAbi != null) {
            return new String[]{VMRuntime.getInstructionSet(secondaryCpuAbi)};
        }
        return new String[]{InstructionSets.getPreferredInstructionSet()};
    }

    private String[] getOdsDexCodeInstructionSets(String primaryCpuAbi, String secondaryCpuAbi) {
        String[] dexInstructionSets = getOdsAppDexInstructionSets(primaryCpuAbi, secondaryCpuAbi);
        ArrayList<String> dexCodeInstructionSets = new ArrayList<>(dexInstructionSets.length);
        for (String instructionSet : dexInstructionSets) {
            dexCodeInstructionSets.add(InstructionSets.getDexCodeInstructionSet(instructionSet));
        }
        return (String[]) dexCodeInstructionSets.toArray(new String[dexCodeInstructionSets.size()]);
    }

    private boolean isPackageSupporting32BitAbi(String[] dexCodeInstructionSets) {
        if (!dexCodeInstructionSets[0].equals("arm")) {
            return false;
        }
        return true;
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* renamed from: startZygoteSecondary, reason: merged with bridge method [inline-methods] and merged with bridge method [inline-methods] and merged with bridge method [inline-methods] */
    public void lambda$startZygoteSecondary$0() {
        if (this.mFinishBooting) {
            VSlog.i(TAG, "start zygote_secondary");
            DeviceConfig.setProperty("vendor_system_native", "zygote_secondary", "1", false);
        } else {
            VSlog.i(TAG, "add pending task start zygote_secondary");
            this.mPendingTasksBeforeFinishbooting.add(new Runnable() { // from class: com.vivo.services.ods.OdsZygoteSecondary$$ExternalSyntheticLambda1
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$startZygoteSecondary$0();
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* renamed from: deleteProperty, reason: merged with bridge method [inline-methods] */
    public void lambda$deleteProperty$1() {
        if (this.mFinishBooting) {
            VSlog.i(TAG, "deleteProperty");
            DeviceConfig.deleteProperty("vendor_system_native", "zygote_secondary");
        } else {
            VSlog.i(TAG, "add pending task deleteProperty");
            this.mPendingTasksBeforeFinishbooting.add(new Runnable() { // from class: com.vivo.services.ods.OdsZygoteSecondary$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$deleteProperty$1();
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* renamed from: stopZygoteSecondary, reason: merged with bridge method [inline-methods] and merged with bridge method [inline-methods] and merged with bridge method [inline-methods] */
    public void lambda$stopZygoteSecondary$2() {
        if (this.mFinishBooting) {
            VSlog.i(TAG, "stop zygote_secondary");
            DeviceConfig.setProperty("vendor_system_native", "zygote_secondary", "0", false);
        } else {
            VSlog.i(TAG, "add pending task stop zygote_secondary");
            this.mPendingTasksBeforeFinishbooting.add(new Runnable() { // from class: com.vivo.services.ods.OdsZygoteSecondary$$ExternalSyntheticLambda3
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$stopZygoteSecondary$2();
                }
            });
        }
    }

    public void checkInstall(PackageSetting newPkgSetting, PackageSetting oldPkgSetting) {
        if (!mOdsZygoteSecondarySwitchOn) {
            return;
        }
        boolean isUpdate = oldPkgSetting != null;
        String[] newDexCodeInstructionSets = getOdsDexCodeInstructionSets(newPkgSetting.getPrimaryCpuAbi(), newPkgSetting.getSecondaryCpuAbi());
        synchronized (this.mInstalledApp32Packages) {
            if (isUpdate) {
                String[] oldDexCodeInstructionSets = getOdsDexCodeInstructionSets(oldPkgSetting.getPrimaryCpuAbi(), oldPkgSetting.getSecondaryCpuAbi());
                if (oldDexCodeInstructionSets[0].equals("arm") && newDexCodeInstructionSets[0].equals("arm64")) {
                    this.mInstalledApp32Packages.remove(oldPkgSetting.getPackageName());
                    if (this.mInstalledApp32Packages.size() == 0) {
                        this.mPendingTasksForCheck.add(new Runnable() { // from class: com.vivo.services.ods.OdsZygoteSecondary$$ExternalSyntheticLambda4
                            @Override // java.lang.Runnable
                            public final void run() {
                                this.f$0.lambda$checkInstall$3();
                            }
                        });
                    }
                } else if (oldDexCodeInstructionSets[0].equals("arm64") && newDexCodeInstructionSets[0].equals("arm")) {
                    this.mInstalledApp32Packages.add(newPkgSetting.getPackageName());
                    if (this.mInstalledApp32Packages.size() == 1) {
                        this.mPendingTasksForCheck.add(new Runnable() { // from class: com.vivo.services.ods.OdsZygoteSecondary$$ExternalSyntheticLambda5
                            @Override // java.lang.Runnable
                            public final void run() {
                                this.f$0.lambda$checkInstall$4();
                            }
                        });
                    }
                }
            } else if (isPackageSupporting32BitAbi(newDexCodeInstructionSets)) {
                this.mInstalledApp32Packages.add(newPkgSetting.getPackageName());
                if (this.mInstalledApp32Packages.size() == 1) {
                    this.mPendingTasksForCheck.add(new Runnable() { // from class: com.vivo.services.ods.OdsZygoteSecondary$$ExternalSyntheticLambda6
                        @Override // java.lang.Runnable
                        public final void run() {
                            this.f$0.lambda$checkInstall$5();
                        }
                    });
                }
            }
        }
    }

    public void checkUninstall(PackageSetting pkgSetting) {
        if (!mOdsZygoteSecondarySwitchOn) {
            return;
        }
        String[] dexCodeInstructionSets = getOdsDexCodeInstructionSets(pkgSetting.getPrimaryCpuAbi(), pkgSetting.getSecondaryCpuAbi());
        if (isPackageSupporting32BitAbi(dexCodeInstructionSets)) {
            synchronized (this.mInstalledApp32Packages) {
                this.mInstalledApp32Packages.remove(pkgSetting.getPackageName());
                if (this.mInstalledApp32Packages.size() == 0) {
                    this.mPendingTasksForCheck.add(new Runnable() { // from class: com.vivo.services.ods.OdsZygoteSecondary$$ExternalSyntheticLambda2
                        @Override // java.lang.Runnable
                        public final void run() {
                            this.f$0.lambda$checkUninstall$6();
                        }
                    });
                }
            }
        }
    }

    public void updateZygoteSecondary() {
        processPendingTasks(this.mPendingTasksForCheck);
    }
}

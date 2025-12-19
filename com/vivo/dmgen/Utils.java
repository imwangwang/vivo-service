package com.vivo.dmgen;

import com.android.server.pm.InstructionSets;
import com.android.server.pm.PackageManagerLocal;
import com.android.server.pm.pkg.AndroidPackage;
import com.android.server.pm.pkg.PackageState;

/* loaded from: classes.dex */
public final class Utils {
    public static final String TAG = "Dmgen";

    private Utils() {
    }

    public static PackageState getPackageStateOrThrow(PackageManagerLocal.FilteredSnapshot snapshot, String packageName) {
        PackageState pkgState = snapshot.getPackageState(packageName);
        if (pkgState == null) {
            throw new IllegalArgumentException("Package not found: " + packageName);
        }
        return pkgState;
    }

    public static AndroidPackage getPackageOrThrow(PackageState pkgState) {
        AndroidPackage pkg = pkgState.getAndroidPackage();
        if (pkg == null) {
            throw new IllegalArgumentException("Unable to get package " + pkgState.getPackageName());
        }
        return pkg;
    }

    public static String getPrimaryAbiIsa(PackageState pkgState) {
        String[] instructionSets = InstructionSets.getAppDexInstructionSets(pkgState.getPrimaryCpuAbi(), pkgState.getSecondaryCpuAbi());
        String[] dexCodeInstructionSets = InstructionSets.getDexCodeInstructionSets(instructionSets);
        return dexCodeInstructionSets[0];
    }
}

package com.vivo.server.pem.usage.job;

import android.os.Bundle;
import android.util.ArrayMap;
import com.vivo.server.pem.usage.job.JobConstraints;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/* loaded from: classes.dex */
public class JobThermalConstants {
    public static final String CONSTRAINT_TYPE_JOB_THERMAL_RESTRICTION = "vptr_jc_thermal_restriction";
    private static final String KEY_ALLOW_CONSTANTS = "allow";
    private static final String KEY_FORBID_CONSTANTS = "forbid";
    private static final String KEY_JS_PREFIX = "JS";
    private static final String KEY_PKG_CONSTANTS_PREFIX = "PkgConstants";
    private static final String KEY_PKG_NAME_PREFIX = "PkgNames";
    private static final String TAG = "JobThermalConstants";

    public static void addConstants(ArrayList<JobConstraints.ThermalConstant> allowConstants, ArrayList<JobConstraints.ThermalConstant> forbidConstants, Bundle thermalConstants) {
        thermalConstants.putParcelableArrayList(KEY_ALLOW_CONSTANTS, allowConstants);
        thermalConstants.putParcelableArrayList(KEY_FORBID_CONSTANTS, forbidConstants);
    }

    public static void addExtraConstantsForPackage(ArrayMap<ArrayList<String>, ArrayList<JobConstraints.ThermalConstant>> allowConstants, ArrayMap<ArrayList<String>, ArrayList<JobConstraints.ThermalConstant>> forbidConstants, Bundle thermalConstants) {
        for (Map.Entry<ArrayList<String>, ArrayList<JobConstraints.ThermalConstant>> entry : allowConstants.entrySet()) {
            ArrayList<String> pkgList = entry.getKey();
            ArrayList<JobConstraints.ThermalConstant> constants = entry.getValue();
            int id = pkgList.hashCode();
            thermalConstants.putStringArrayList("allowPkgNames" + id, pkgList);
            thermalConstants.putParcelableArrayList("allowPkgConstants" + id, constants);
        }
        for (Map.Entry<ArrayList<String>, ArrayList<JobConstraints.ThermalConstant>> entry2 : forbidConstants.entrySet()) {
            ArrayList<String> pkgList2 = entry2.getKey();
            ArrayList<JobConstraints.ThermalConstant> constants2 = entry2.getValue();
            int id2 = pkgList2.hashCode();
            thermalConstants.putStringArrayList("forbidPkgNames" + id2, pkgList2);
            thermalConstants.putParcelableArrayList("forbidPkgConstants" + id2, constants2);
        }
    }

    public static void addExtraConstantsForJobService(ArrayMap<String, ArrayList<JobConstraints.ThermalConstant>> allowConstants, ArrayMap<String, ArrayList<JobConstraints.ThermalConstant>> forbidConstants, Bundle thermalConstants) {
        for (Map.Entry<String, ArrayList<JobConstraints.ThermalConstant>> entry : allowConstants.entrySet()) {
            String jsName = entry.getKey();
            thermalConstants.putParcelableArrayList("allowJS" + jsName, entry.getValue());
        }
        for (Map.Entry<String, ArrayList<JobConstraints.ThermalConstant>> entry2 : forbidConstants.entrySet()) {
            String jsName2 = entry2.getKey();
            thermalConstants.putParcelableArrayList("forbidJS" + jsName2, entry2.getValue());
        }
    }

    public static void parseConstants(Bundle thermalConstants, List<JobConstraints.ThermalConstant> allowConstants, List<JobConstraints.ThermalConstant> forbidConstants) {
        thermalConstants.setClassLoader(JobConstraints.ThermalConstant.class.getClassLoader());
        ArrayList<JobConstraints.ThermalConstant> allow = thermalConstants.getParcelableArrayList(KEY_ALLOW_CONSTANTS, JobConstraints.ThermalConstant.class);
        ArrayList<JobConstraints.ThermalConstant> forbid = thermalConstants.getParcelableArrayList(KEY_FORBID_CONSTANTS, JobConstraints.ThermalConstant.class);
        if (allow != null) {
            allowConstants.addAll(allow);
        }
        if (forbid != null) {
            forbidConstants.addAll(forbid);
        }
    }

    public static void parseExtraConstants(Bundle thermalConstants, Map<List<String>, List<JobConstraints.ThermalConstant>> pkgAllowConstants, Map<List<String>, List<JobConstraints.ThermalConstant>> pkgForbidConstants, Map<String, List<JobConstraints.ThermalConstant>> jSAllowConstants, Map<String, List<JobConstraints.ThermalConstant>> jSForbidConstants) {
        thermalConstants.setClassLoader(JobConstraints.ThermalConstant.class.getClassLoader());
        for (String key : thermalConstants.keySet()) {
            if (key.startsWith("allowPkgNames")) {
                parseExtraConstantsForPackage(thermalConstants, key, key.replace(KEY_PKG_NAME_PREFIX, KEY_PKG_CONSTANTS_PREFIX), pkgAllowConstants);
            } else if (key.startsWith("forbidPkgNames")) {
                parseExtraConstantsForPackage(thermalConstants, key, key.replace(KEY_PKG_NAME_PREFIX, KEY_PKG_CONSTANTS_PREFIX), pkgForbidConstants);
            } else {
                ArrayList<JobConstraints.ThermalConstant> constants = thermalConstants.getParcelableArrayList(key, JobConstraints.ThermalConstant.class);
                if (constants != null) {
                    if (key.startsWith("allowJS")) {
                        jSAllowConstants.put(key.substring("allowJS".length()), constants);
                    } else if (key.startsWith("forbidJS")) {
                        jSForbidConstants.put(key.substring("forbidJS".length()), constants);
                    }
                }
            }
        }
    }

    private static void parseExtraConstantsForPackage(Bundle thermalConstants, String keyPkgName, String keyPkgConstants, Map<List<String>, List<JobConstraints.ThermalConstant>> constants) {
        ArrayList<String> pkgNames = thermalConstants.getStringArrayList(keyPkgName);
        ArrayList<JobConstraints.ThermalConstant> pkgConstants = thermalConstants.getParcelableArrayList(keyPkgConstants, JobConstraints.ThermalConstant.class);
        if (pkgConstants != null && pkgNames != null && !pkgNames.isEmpty()) {
            constants.put(pkgNames, pkgConstants);
        }
    }
}

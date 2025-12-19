package com.vivo.services.vboost.function;

import android.os.Bundle;
import com.vivo.services.vboost.function.lists.CpuFreqFunction;
import com.vivo.services.vboost.function.lists.CpuInfoFunction;
import com.vivo.services.vboost.function.lists.CpuLimitFunction;
import com.vivo.services.vboost.function.lists.GpuFreqFunction;
import com.vivo.services.vboost.function.lists.GpuInfoFunction;
import com.vivo.services.vboost.function.lists.ProcessPriorityFunction;
import com.vivo.services.vboost.function.lists.ThreadAffinityFunction;
import com.vivo.services.vboost.function.lists.ThreadPriorityFunction;
import java.io.FileDescriptor;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class FunctionManager {
    private static final String TAG = "VBoost[FunctionsManager]";
    public static final List<Integer> sFunctionList = new ArrayList<Integer>() { // from class: com.vivo.services.vboost.function.FunctionManager.1
        {
            add(0, 100);
            add(1, 101);
            add(2, 102);
            add(3, 103);
            add(4, 104);
            add(5, 105);
            add(6, 106);
            add(7, 107);
        }
    };
    public static final int FUNCTION_ID_CPU_FREQ = sFunctionList.get(0).intValue();
    public static final int FUNCTION_ID_THREAD_AFFINITY = sFunctionList.get(1).intValue();
    public static final int FUNCTION_ID_CPU_INFO = sFunctionList.get(2).intValue();
    public static final int FUNCTION_ID_PROCESS_PRIORITY = sFunctionList.get(3).intValue();
    public static final int FUNCTION_ID_THREAD_PRIORITY = sFunctionList.get(4).intValue();
    public static final int FUNCTION_ID_GPU_INFO = sFunctionList.get(5).intValue();
    public static final int FUNCTION_ID_GPU_FREQ = sFunctionList.get(6).intValue();
    public static final int FUNCTION_ID_CPU_LIMIT = sFunctionList.get(7).intValue();
    private static final ConcurrentHashMap<Integer, BaseFunction> sFunctionsInstanceMap = new ConcurrentHashMap<>();

    private BaseFunction getFunctionInstance(int functionId) {
        BaseFunction baseFunction = sFunctionsInstanceMap.get(Integer.valueOf(functionId));
        if (baseFunction == null) {
            synchronized (FunctionManager.class) {
                baseFunction = sFunctionsInstanceMap.get(Integer.valueOf(functionId));
                if (baseFunction == null) {
                    if (functionId == FUNCTION_ID_CPU_FREQ) {
                        baseFunction = new CpuFreqFunction(functionId);
                    } else if (functionId == FUNCTION_ID_THREAD_AFFINITY) {
                        baseFunction = new ThreadAffinityFunction(functionId);
                    } else if (functionId == FUNCTION_ID_CPU_INFO) {
                        baseFunction = new CpuInfoFunction(functionId);
                    } else if (functionId == FUNCTION_ID_PROCESS_PRIORITY) {
                        baseFunction = new ProcessPriorityFunction(functionId);
                    } else if (functionId == FUNCTION_ID_THREAD_PRIORITY) {
                        baseFunction = new ThreadPriorityFunction(functionId);
                    } else if (functionId == FUNCTION_ID_GPU_INFO) {
                        baseFunction = new GpuInfoFunction(functionId);
                    } else if (functionId == FUNCTION_ID_GPU_FREQ) {
                        baseFunction = new GpuFreqFunction(functionId);
                    } else if (functionId == FUNCTION_ID_CPU_LIMIT) {
                        baseFunction = new CpuLimitFunction(functionId);
                    }
                    if (baseFunction != null) {
                        sFunctionsInstanceMap.put(Integer.valueOf(functionId), baseFunction);
                    }
                }
            }
        }
        return baseFunction;
    }

    public String getFunctionName(int functionId) {
        BaseFunction baseFunction = getFunctionInstance(functionId);
        if (baseFunction != null) {
            return baseFunction.getFunctionName();
        }
        VSlog.w(TAG, "getFunctionName failed!!!can't find instance for functionId:" + functionId);
        return "";
    }

    public int setBundle(int callingUid, int callingPid, int functionId, int apiId, Bundle bundle) {
        BaseFunction baseFunction = getFunctionInstance(functionId);
        if (baseFunction != null) {
            return baseFunction.setBundle(callingUid, callingPid, apiId, bundle);
        }
        VSlog.w(TAG, "setBundle failed!!!can't find instance for functionId:" + functionId);
        return -2;
    }

    public Bundle getBundle(int callingUid, int callingPid, int functionId, int apiId, Bundle bundle) {
        BaseFunction baseFunction = getFunctionInstance(functionId);
        if (baseFunction != null) {
            return baseFunction.getBundle(callingUid, callingPid, apiId, bundle);
        }
        VSlog.w(TAG, "getBundle failed!!!can't find instance for functionId:" + functionId);
        return new Bundle();
    }

    public void dump(int functionId, FileDescriptor fd, PrintWriter pw, String[] args) {
        BaseFunction baseFunction = getFunctionInstance(functionId);
        if (baseFunction != null) {
            baseFunction.dump(fd, pw, args);
        } else {
            VSlog.w(TAG, "dump failed!!!can't find instance for functionId:" + functionId);
        }
    }
}

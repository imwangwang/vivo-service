package com.vivo.services.vboost.utils;

import android.text.TextUtils;
import com.android.server.wm.VivoWmsFoldUiUtil;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class GpuInfoUtils {
    private static final String MTK_GPU_LEVEL_PATH = "/data/bbkcore/vboost-mtk_gpu_level";
    private static final String QCOM_GPU_LEVEL_PATH = "/data/bbkcore/vboost-qcom_gpu_level";
    private static final String TAG = "VBoost[CpuInfoUtils]";

    public static List<Long> loadQCOMGpuFreqLists() {
        try {
            File file = new File(QCOM_GPU_LEVEL_PATH);
            if (file.exists()) {
                String frequencies = VBoostFileUtils.readLine(file);
                if (!TextUtils.isEmpty(frequencies)) {
                    String[] list = frequencies.split(" ");
                    List<Long> gpuFreqLists = new ArrayList<>();
                    for (String freq : list) {
                        if (!TextUtils.isEmpty(freq)) {
                            gpuFreqLists.add(Long.valueOf(Long.parseLong(freq)));
                        }
                    }
                    if (list.length == gpuFreqLists.size()) {
                        return gpuFreqLists;
                    }
                }
            }
        } catch (Exception e) {
            VSlog.e(TAG, "loadQCOMFreqLists failed!!!", e);
        }
        return new ArrayList();
    }

    public static List<Long> loadMTKGpuFreqLists() throws IOException {
        int level;
        BufferedReader bufferedReader = null;
        try {
            try {
                try {
                    File file = new File(MTK_GPU_LEVEL_PATH);
                    if (file.exists()) {
                        bufferedReader = new BufferedReader(new FileReader(file));
                        List<Long> gpuFreqLists = new ArrayList<>();
                        int i = 0;
                        while (true) {
                            String line = bufferedReader.readLine();
                            if (line == null) {
                                break;
                            }
                            i++;
                            String[] result = line.split(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
                            if (result.length > 0) {
                                String firstResult = result[0];
                                if (!TextUtils.isEmpty(firstResult)) {
                                    String[] list = firstResult.split(VivoWmsFoldUiUtil.COLON_SEPARATOR);
                                    if (list.length == 2 && (level = Integer.parseInt(list[0].replaceAll("[^0-9]", ""))) == gpuFreqLists.size()) {
                                        gpuFreqLists.add(level, Long.valueOf(Long.parseLong(list[1].replaceAll("[^0-9]", ""))));
                                    }
                                }
                            }
                        }
                        if (i == gpuFreqLists.size()) {
                            try {
                                bufferedReader.close();
                            } catch (Exception e) {
                                VSlog.e(TAG, "loadGpuFreqLists failed!!!", e);
                            }
                            return gpuFreqLists;
                        }
                    }
                    if (bufferedReader != null) {
                        bufferedReader.close();
                    }
                } catch (Throwable th) {
                    if (bufferedReader != null) {
                        try {
                            bufferedReader.close();
                        } catch (Exception e2) {
                            VSlog.e(TAG, "loadGpuFreqLists failed!!!", e2);
                        }
                    }
                    throw th;
                }
            } catch (Exception e3) {
                VSlog.e(TAG, "loadGpuFreqLists failed!!!", e3);
            }
        } catch (Exception e4) {
            VSlog.e(TAG, "loadGpuFreqLists failed!!!", e4);
            if (bufferedReader != null) {
                bufferedReader.close();
            }
        }
        return new ArrayList();
    }
}

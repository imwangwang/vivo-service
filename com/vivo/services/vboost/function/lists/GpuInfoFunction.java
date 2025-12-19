package com.vivo.services.vboost.function.lists;

import android.os.Bundle;
import android.os.ServiceManager;
import com.vivo.services.daemon.VivoDmServiceProxy;
import com.vivo.services.vboost.function.BaseFunction;
import com.vivo.services.vboost.utils.DeviceUtils;
import com.vivo.services.vboost.utils.GpuInfoUtils;
import java.io.FileDescriptor;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class GpuInfoFunction extends BaseFunction {
    public static final int API_ID_GET_GPU_INFO = 1;
    public static final String BUNDLE_KEY_GPU_FREQ_LIST = "gpuFreqLists";
    private static final String CAT_MTK_GPU_LEVEL = "bYwy77P3uFa+65/mkP+H4mYDbTu4nJTASqSPJ/NRRKob51qBSS0xAZklytmGSnmwkVlR38fx17lRspozb/aX3njy0jGrUMiGKRL/2y5WEBlmXMqWWn+UqEIJOklr14SsjuLiCKmngqOSYF7ckRcIxA7hptw6yxjZSVzpqm3I6arN9IEOtd9LS1jqzf2SwdxblFWrxJ2VdDl23+HZuc6v+TqaGbehT4yQY4NZOdOoYbtDUueF6+JobEOT2nOqvtX4/8n60rmOuqmD/WxdCDJ31VUFv55uWaJNLdDgpU/JZOJnVisSYPaSi0qeXGGNSSgNQI0Jh5+90bmcNbFP8rRsbQ==";
    private static final String CAT_QCOM_GPU_LEVEL = "hKmz+xBz94FYa6YXCbm4ULcEpv4ppd6B7jRjJcEMp7TIg0QP620euvb/04kZkbuNZZ4D9dFeZnNl23a22kdmDKR3yzGaypUbc5V5+yWb/JfFtehApDaRBZ5mram5Xxo5e9ld/Y204V3+iPsXqsIVPeW1EpKdyGb0oFyeiS2nFcWYLLlQbKkbefWO8ymOQCK5phgHvgQpp21DrRvQP7FGbT06/TFnTfSJp+aU6eTY11rdJb/78HkWDggD7XyrAIS0cm1i5T01yx9+OwNrcN3abBfw6pH3qPcfsz1iHU06xb6efsIne27m6sye4zuuyTg3z9pSFEb+1liuigQf8YR/gg==";
    private static final String CHMOD_MTK_GPU_LEVEL = "GV3rS3OsBXsDkGAcqgdNo/5bnb50wD6gLi9sL7BUB6W51sVaK1MspAACe1OE6nhmtCRSte82ZgoCXrBW8ACmIfCqWg/FzWyiTbVGhWXBV7MHBr8rO7HNxCMiFzD304b797DJ+fLNZcE0dx0kTSudfBQhtd9d1jclJy8hxRedX2UP27zQHDcV9Y68XHzWtiq7BhwGkyFGOyaINvcgKPEOPJwMznU3SDIUQq3ibBa1FoLlpRbskWQs+zEcY3qZBQKUM+Og63QskErfHPy5ZYoJpw39HtAldvLtphKIwhidmqubRnB6xCo9HqqrCMoLCkQ+yHUnddmjCEpqt/SxNk6diw==";
    private static final String CHMOD_QCOM_GPU_LEVEL = "i8S6lfxVNnP1a14t76fuQs+o2o5yWqLWX+IQaRe4/wXFMCqIUPvq3oKe3Zm0W58ect/Als2mFgxpaq/YNiz4E+T9R0vQCDt2e1h4i2i5KPKkzXf0lL9pvFje7rGjOaJ9ZURMN+16ZIBHnDHjf9L/OwwvUV7A9X0mcvw8WaHNWysPQ7K9/hkgcY8BZIbjL6ApvUK0D1E5IT8EKNgoPgM68AQs1goG0fAMfnXU96/UkqkejrmwT/ygit2/MoEge9j8ELAFBXIQ+PplDm509QwXTu2GKGwGB6hVBY9uN5KZ5dL9r1PifD9Q6+vrb/xRFFgVcr1GBbpg73VOVqFpfHUbuA==";
    private static final String TAG = "VBoost[GpuInfoFunction]";
    private static final List<Long> sGpuFreqLists = new ArrayList();

    public GpuInfoFunction(int functionId) {
        super(functionId);
        initGpuInfo();
        VSlog.d(TAG, dumpGpuInfo());
    }

    @Override // com.vivo.services.vboost.function.BaseFunction
    public String getFunctionName() {
        return "GpuInfoFunction";
    }

    @Override // com.vivo.services.vboost.function.BaseFunction
    public int setBundle(int callingUid, int callingPid, int apiId, Bundle bundle) {
        return -1;
    }

    @Override // com.vivo.services.vboost.function.BaseFunction
    public Bundle getBundle(int callingUid, int callingPid, int apiId, Bundle bundle) {
        if (apiId == 1) {
            return getGpuInfo();
        }
        return new Bundle();
    }

    @Override // com.vivo.services.vboost.function.BaseFunction
    public void dump(FileDescriptor fd, PrintWriter pw, String[] args) {
        if (pw != null) {
            pw.println("----------------------------- GpuInfo -----------------------------");
            pw.println(dumpGpuInfo());
        }
    }

    private void initGpuInfo() {
        catGpuLevel();
        synchronized (sGpuFreqLists) {
            sGpuFreqLists.clear();
            if (DeviceUtils.isQCOM()) {
                sGpuFreqLists.addAll(GpuInfoUtils.loadQCOMGpuFreqLists());
            } else if (DeviceUtils.isMTK()) {
                if ("MTK6989".equals(DeviceUtils.getPlatform())) {
                    sGpuFreqLists.addAll(Arrays.asList(1300000L, 1274000L, 1248000L, 1222000L, 1196000L, 1170000L, 1144000L, 1118000L, 1092000L, 1066000L, 1040000L, 1014000L, 988000L, 962000L, 936000L, 910000L, 884000L, 858000L, 832000L, 806000L, 780000L, 754000L, 728000L, 702000L, 676000L, 650000L, 624000L, 598000L, 572000L, 546000L, 520000L, 494000L, 468000L, 442000L, 416000L, 390000L, 364000L, 338000L, 312000L, 286000L, 260000L, 260000L, 260000L));
                } else {
                    sGpuFreqLists.addAll(GpuInfoUtils.loadMTKGpuFreqLists());
                }
            }
        }
    }

    private void catGpuLevel() {
        try {
            VivoDmServiceProxy proxy = VivoDmServiceProxy.asInterface(ServiceManager.getService("vivo_daemon.service"));
            if (proxy != null) {
                if (DeviceUtils.isQCOM()) {
                    proxy.runShell(CAT_QCOM_GPU_LEVEL);
                    proxy.runShell(CHMOD_QCOM_GPU_LEVEL);
                } else if (DeviceUtils.isMTK() && !"MTK6989".equals(DeviceUtils.getPlatform())) {
                    proxy.runShell(CAT_MTK_GPU_LEVEL);
                    proxy.runShell(CHMOD_MTK_GPU_LEVEL);
                }
            }
        } catch (Exception e) {
            VSlog.e(TAG, "catGpuLevel failed!!!", e);
        }
    }

    /* JADX WARN: Unsupported multi-entry loop pattern (BACK_EDGE: B:23:? -> B:18:0x0048). Please report as a decompilation issue!!! */
    private String dumpGpuInfo() throws Throwable {
        Throwable th;
        StringBuilder buffer = new StringBuilder();
        int level = 0;
        synchronized (sGpuFreqLists) {
            try {
                Iterator<Long> it = sGpuFreqLists.iterator();
                while (it.hasNext()) {
                    long freq = it.next().longValue();
                    int level2 = level + 1;
                    try {
                        buffer.append("level:").append(level).append(",freq:").append(freq).append("\n");
                        level = level2;
                    } catch (Throwable th2) {
                        th = th2;
                        throw th;
                    }
                }
                return buffer.toString();
            } catch (Throwable th3) {
                th = th3;
                throw th;
            }
        }
    }

    private Bundle getGpuInfo() {
        Bundle gpuInfo = new Bundle();
        synchronized (sGpuFreqLists) {
            int size = sGpuFreqLists.size();
            if (size > 0) {
                long[] list = new long[size];
                for (int i = 0; i < size; i++) {
                    list[i] = sGpuFreqLists.get(i).longValue();
                }
                gpuInfo.putLongArray(BUNDLE_KEY_GPU_FREQ_LIST, list);
            }
        }
        return gpuInfo;
    }
}

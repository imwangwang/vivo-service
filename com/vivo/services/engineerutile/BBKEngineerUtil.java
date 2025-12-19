package com.vivo.services.engineerutile;

import android.app.ActivityManager;
import android.app.ActivityOptions;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.os.Handler;
import android.os.UserHandle;
import android.util.Log;
import com.android.server.am.firewall.VivoFirewall;
import com.android.server.display.brightness.VivoLcmBrightnessController;
import java.util.List;

/* loaded from: classes.dex */
public class BBKEngineerUtil {
    private static final String TAG = "BBKEngineerUtileService";
    private Context mContext;
    private Handler mHandler = new Handler();

    public BBKEngineerUtil(Context context) {
        this.mContext = null;
        Log.d(TAG, "BBKEngineerUtil start");
        this.mContext = context;
    }

    public void sendBroadcastFromAtcid(final String name, final String action, final String extra) {
        this.mHandler.post(new Runnable() { // from class: com.vivo.services.engineerutile.BBKEngineerUtil.1
            @Override // java.lang.Runnable
            public void run() {
                String[] strings;
                Intent intent = new Intent(action);
                intent.addFlags(16777216);
                intent.addFlags(VivoLcmBrightnessController.SCENE_WALLPAPER_BBQ);
                if (name != null && (strings = name.split("/")) != null && strings.length > 1 && strings[0] != null && strings[1] != null) {
                    if (!strings[1].contains(strings[0])) {
                        strings[1] = strings[0] + strings[1];
                    }
                    Log.d(BBKEngineerUtil.TAG, "packageName: " + strings[0] + "/" + strings[1]);
                    intent.setClassName(strings[0], strings[1]);
                }
                if (extra != null) {
                    String[] strings2 = extra.split(" ");
                    for (int i = 0; i + 2 < strings2.length; i += 3) {
                        if (strings2[i].equals("-e") || strings2[i].equals("--es")) {
                            intent.putExtra(strings2[i + 1], strings2[i + 2]);
                        } else if (strings2[i].equals("--ez")) {
                            intent.putExtra(strings2[i + 1], Boolean.parseBoolean(strings2[i + 2]));
                        } else if (strings2[i].equals("--ei")) {
                            intent.putExtra(strings2[i + 1], Integer.parseInt(strings2[i + 2]));
                        } else if (strings2[i].equals("--el")) {
                            intent.putExtra(strings2[i + 1], Long.parseLong(strings2[i + 2]));
                        }
                    }
                }
                Log.d(BBKEngineerUtil.TAG, "sendBroadcastFromAtcid intent: " + intent.toString());
                BBKEngineerUtil.this.mContext.sendBroadcastAsUser(intent, UserHandle.ALL);
            }
        });
    }

    public void startActivityFromAtcid(String name, String action, String extra) throws NumberFormatException {
        String[] strings;
        Intent intent = new Intent(action);
        if (name != null && (strings = name.split("/")) != null && strings.length > 1 && strings[0] != null && strings[1] != null) {
            if (!strings[1].contains(strings[0])) {
                strings[1] = strings[0] + strings[1];
            }
            Log.d(TAG, "packageName: " + strings[0] + "/" + strings[1]);
            intent.setClassName(strings[0], strings[1]);
        }
        int displayId = 0;
        if (extra != null) {
            String[] strings2 = extra.split(" ");
            for (int i = 0; i + 2 < strings2.length; i += 3) {
                if (strings2[i].equals("-e") || strings2[i].equals("--es")) {
                    intent.putExtra(strings2[i + 1], strings2[i + 2]);
                } else if (strings2[i].equals("--ez")) {
                    intent.putExtra(strings2[i + 1], Boolean.parseBoolean(strings2[i + 2]));
                } else if (strings2[i].equals("--ei")) {
                    intent.putExtra(strings2[i + 1], Integer.parseInt(strings2[i + 2]));
                    if ("display_id".equals(strings2[i + 1])) {
                        displayId = Integer.parseInt(strings2[i + 2]);
                    }
                } else if (strings2[i].equals("--el")) {
                    intent.putExtra(strings2[i + 1], Long.parseLong(strings2[i + 2]));
                }
            }
        }
        Log.d(TAG, "startActivityFromAtcid intent: " + intent.toString() + ", displayId: " + displayId);
        ActivityOptions options = ActivityOptions.makeBasic();
        options.setLaunchDisplayId(displayId);
        intent.setFlags(268435456);
        this.mContext.startActivity(intent, options.toBundle());
    }

    public void stopActivityFromAtcid(final String name, String action, String extra) {
        this.mHandler.post(new Runnable() { // from class: com.vivo.services.engineerutile.BBKEngineerUtil.2
            @Override // java.lang.Runnable
            public void run() {
                ActivityManager am = (ActivityManager) BBKEngineerUtil.this.mContext.getSystemService(VivoFirewall.TYPE_ACTIVITY);
                am.forceStopPackageWithMode(name, 1);
            }
        });
    }

    public void startServiceFromAtcid(String name, String action, String extra) throws PackageManager.NameNotFoundException {
        String[] strings;
        Intent intent = new Intent(action);
        String packageName = null;
        if (name != null && (strings = name.split("/")) != null && strings.length > 1 && strings[0] != null && strings[1] != null) {
            if (!strings[1].contains(strings[0])) {
                strings[1] = strings[0] + strings[1];
            }
            Log.d(TAG, "setClassName: " + strings[0] + "/" + strings[1]);
            packageName = strings[0];
            intent.setClassName(strings[0], strings[1]);
        }
        if (extra != null) {
            String[] strings2 = extra.split(" ");
            for (int i = 0; i + 2 < strings2.length; i += 3) {
                if (strings2[i].equals("-e") || strings2[i].equals("--es")) {
                    intent.putExtra(strings2[i + 1], strings2[i + 2]);
                } else if (strings2[i].equals("--ez")) {
                    intent.putExtra(strings2[i + 1], Boolean.parseBoolean(strings2[i + 2]));
                } else if (strings2[i].equals("--ei")) {
                    intent.putExtra(strings2[i + 1], Integer.parseInt(strings2[i + 2]));
                } else if (strings2[i].equals("--el")) {
                    intent.putExtra(strings2[i + 1], Long.parseLong(strings2[i + 2]));
                }
            }
        }
        if (packageName != null) {
            try {
                PackageManager pm = this.mContext.getPackageManager();
                ApplicationInfo appInfo = pm.getApplicationInfo(packageName, 1);
                Log.d(TAG, "startServiceFromAtcid, uid: " + appInfo.uid + ", intent: " + intent.toString());
                if (1000 == appInfo.uid) {
                    this.mContext.startService(intent);
                } else {
                    this.mContext.startForegroundService(intent);
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    public void stopServiceFromAtcid(final String name, final String action, final String extra) {
        this.mHandler.post(new Runnable() { // from class: com.vivo.services.engineerutile.BBKEngineerUtil.3
            @Override // java.lang.Runnable
            public void run() {
                String[] strings;
                Intent intent = new Intent(action);
                if (name != null && (strings = name.split("/")) != null && strings.length > 1 && strings[0] != null && strings[1] != null) {
                    if (!strings[1].contains(strings[0])) {
                        strings[1] = strings[0] + strings[1];
                    }
                    Log.d(BBKEngineerUtil.TAG, "packageName: " + strings[0] + "/" + strings[1]);
                    intent.setClassName(strings[0], strings[1]);
                }
                if (extra != null) {
                    String[] strings2 = extra.split(" ");
                    for (int i = 0; i + 2 < strings2.length; i += 3) {
                        if (strings2[i].equals("-e") || strings2[i].equals("--es")) {
                            intent.putExtra(strings2[i + 1], strings2[i + 2]);
                        } else if (strings2[i].equals("--ez")) {
                            intent.putExtra(strings2[i + 1], Boolean.parseBoolean(strings2[i + 2]));
                        } else if (strings2[i].equals("--ei")) {
                            intent.putExtra(strings2[i + 1], Integer.parseInt(strings2[i + 2]));
                        } else if (strings2[i].equals("--el")) {
                            intent.putExtra(strings2[i + 1], Long.parseLong(strings2[i + 2]));
                        }
                    }
                }
                Log.d(BBKEngineerUtil.TAG, "stopServiceFromAtcid intent: " + intent.toString());
                BBKEngineerUtil.this.mContext.stopService(intent);
            }
        });
    }

    public int isServiceWork(String serviceName) throws SecurityException {
        ActivityManager mAM = (ActivityManager) this.mContext.getSystemService(VivoFirewall.TYPE_ACTIVITY);
        List<ActivityManager.RunningServiceInfo> mList = mAM.getRunningServices(200);
        if (mList == null) {
            Log.v(TAG, "service list null");
            return 0;
        }
        Log.v(TAG, "List.size():" + mList.size());
        for (int i = mList.size() - 1; i >= 0; i--) {
            if (serviceName.equals(mList.get(i).service.getClassName())) {
                Log.v(TAG, "position:" + i);
                return 1;
            }
        }
        return 0;
    }

    public boolean checkFactoryApkPath(String data) throws PackageManager.NameNotFoundException {
        Log.d(TAG, "start checkFactoryApkPath");
        PackageManager pm = this.mContext.getPackageManager();
        try {
            ApplicationInfo appInfo = pm.getApplicationInfo("com.iqoo.engineermode", 1);
            Log.d(TAG, "apk install path" + appInfo.sourceDir);
            if (appInfo != null) {
                return appInfo.sourceDir.contains(data);
            }
            return false;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }
}

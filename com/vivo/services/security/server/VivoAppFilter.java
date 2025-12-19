package com.vivo.services.security.server;

import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Handler;
import android.util.Xml;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ConcurrentHashMap;
import org.xmlpull.v1.XmlPullParser;
import org.xmlpull.v1.XmlPullParserException;
import org.xmlpull.v1.XmlPullParserFactory;
import org.xmlpull.v1.XmlSerializer;

/* loaded from: classes.dex */
public class VivoAppFilter {
    private Context mContext;
    private Handler mHandler;
    private String mFilePath = "/data/bbkcore/vivo_app_filter.xml";
    private final ConcurrentHashMap<Integer, ConcurrentHashMap<String, ConcurrentHashMap<String, String>>> mAppsFilterRoles = new ConcurrentHashMap<>();
    private final String IGNORE = "ignore";
    private final String ALLOW = "allow";
    private final String DENIED = "denied";

    public VivoAppFilter(Context context, Handler handler) {
        this.mContext = context;
        readAppFilterRole();
        this.mHandler = handler;
    }

    public void doForUserInit(int userId) {
    }

    public void doForUserRemoved(int userId) {
        synchronized (this.mAppsFilterRoles) {
            this.mAppsFilterRoles.remove(Integer.valueOf(userId));
        }
    }

    public void doForClearRole(int userId, String sourceApp) {
        doForClearSourceApp(userId, sourceApp);
        doForClearToApp(userId, sourceApp);
    }

    private void doForClearSourceApp(int userId, String sourceApp) {
        synchronized (this.mAppsFilterRoles) {
            if (this.mAppsFilterRoles.get(Integer.valueOf(userId)) == null) {
                VivoPermissionService.printfDebug(" doForClearSourceApp currentUser=" + userId + " sourceApp=" + sourceApp + " userId not exist");
            } else if (this.mAppsFilterRoles.get(Integer.valueOf(userId)).get(sourceApp) == null) {
                VivoPermissionService.printfDebug(" doForClearSourceApp currentUser=" + userId + " sourceApp=" + sourceApp + " sourceApp not exist");
            } else {
                VivoPermissionService.printfDebug(" doForClearSourceApp currentUser=" + userId + " sourceApp=" + sourceApp);
                this.mAppsFilterRoles.get(Integer.valueOf(userId)).remove(sourceApp);
            }
        }
    }

    private void doForClearToApp(int userId, String toApp) {
        synchronized (this.mAppsFilterRoles) {
            if (this.mAppsFilterRoles.get(Integer.valueOf(userId)) == null) {
                VivoPermissionService.printfDebug(" doForClearToApp currentUser=" + userId + " toApp=" + toApp + " userId not exist");
                return;
            }
            ConcurrentHashMap<String, ConcurrentHashMap<String, String>> sourceApps = this.mAppsFilterRoles.get(Integer.valueOf(userId));
            for (String sourcePackage : sourceApps.keySet()) {
                ConcurrentHashMap<String, String> toAppMap = sourceApps.get(sourcePackage);
                for (String toAppName : toAppMap.keySet()) {
                    if (toAppName.equals(toApp)) {
                        VivoPermissionService.printfDebug(" doForClearToApp currentUser=" + userId + " toApp=" + toApp);
                        toAppMap.remove(toAppName);
                    }
                }
            }
        }
    }

    public String checkAppFilter(int userId, String sourceApp, String toApp) {
        synchronized (this.mAppsFilterRoles) {
            if (this.mAppsFilterRoles.get(Integer.valueOf(userId)) == null) {
                return "ignore";
            }
            if (this.mAppsFilterRoles.get(Integer.valueOf(userId)).get(sourceApp) == null) {
                return "ignore";
            }
            if (this.mAppsFilterRoles.get(Integer.valueOf(userId)).get(sourceApp).get(toApp) == null) {
                return "ignore";
            }
            return this.mAppsFilterRoles.get(Integer.valueOf(userId)).get(sourceApp).get(toApp);
        }
    }

    public void saveAppFilterRole(int userId, String sourceApp, String toApp, String role) {
        synchronized (this.mAppsFilterRoles) {
            if (this.mAppsFilterRoles.get(Integer.valueOf(userId)) == null) {
                this.mAppsFilterRoles.put(Integer.valueOf(userId), new ConcurrentHashMap<>());
                this.mAppsFilterRoles.get(Integer.valueOf(userId)).put(sourceApp, new ConcurrentHashMap<>());
                this.mAppsFilterRoles.get(Integer.valueOf(userId)).get(sourceApp).put(toApp, role);
            } else if (this.mAppsFilterRoles.get(Integer.valueOf(userId)).get(sourceApp) == null) {
                this.mAppsFilterRoles.get(Integer.valueOf(userId)).put(sourceApp, new ConcurrentHashMap<>());
                this.mAppsFilterRoles.get(Integer.valueOf(userId)).get(sourceApp).put(toApp, role);
            } else {
                this.mAppsFilterRoles.get(Integer.valueOf(userId)).get(sourceApp).put(toApp, role);
            }
        }
        this.mHandler.post(new AppFilterRunnable());
    }

    public class AppFilterRunnable implements Runnable {
        public AppFilterRunnable() {
        }

        @Override // java.lang.Runnable
        public void run() {
            VivoAppFilter.this.shutdownVivoAppFilter();
        }
    }

    public void readAppFilterRole() {
        if (rolesFileExists(this.mFilePath)) {
            synchronized (this.mAppsFilterRoles) {
                FileInputStream fis = null;
                this.mAppsFilterRoles.clear();
                try {
                    fis = new FileInputStream(new File(this.mFilePath));
                    XmlPullParserFactory pullFactory = XmlPullParserFactory.newInstance();
                    XmlPullParser parser = pullFactory.newPullParser();
                    parser.setInput(fis, StandardCharsets.UTF_8.name());
                    int currentUser = -1;
                    String sourcePackage = null;
                    for (int eventCode = parser.getEventType(); eventCode != 1; eventCode = parser.next()) {
                        switch (eventCode) {
                            case 2:
                                String name = parser.getName();
                                if ("user".equals(name)) {
                                    currentUser = Integer.parseInt(parser.getAttributeValue(null, "user"));
                                    this.mAppsFilterRoles.put(Integer.valueOf(currentUser), new ConcurrentHashMap<>());
                                    break;
                                } else {
                                    if ("App".equals(name)) {
                                        sourcePackage = parser.getAttributeValue(null, "package");
                                        ConcurrentHashMap<String, ConcurrentHashMap<String, String>> appRoles = this.mAppsFilterRoles.get(Integer.valueOf(currentUser));
                                        appRoles.put(sourcePackage, new ConcurrentHashMap<>());
                                        VivoPermissionService.printfDebug(" currentUser=" + currentUser + " sourcePackage=" + sourcePackage);
                                    } else if ("toApp".equals(name)) {
                                        String toAppName = parser.getAttributeValue(null, "name");
                                        ConcurrentHashMap<String, ConcurrentHashMap<String, String>> appRoles2 = this.mAppsFilterRoles.get(Integer.valueOf(currentUser));
                                        ConcurrentHashMap<String, String> toAppMap = appRoles2.get(sourcePackage);
                                        String role = parser.getAttributeValue(null, "role");
                                        toAppMap.put(toAppName, role);
                                        VivoPermissionService.printfDebug(" currentUser=" + currentUser + " toAppName=" + toAppName);
                                        break;
                                    }
                                    break;
                                }
                        }
                    }
                } catch (XmlPullParserException e) {
                    VivoPermissionService.printfError("Failed readAppFilterRole " + e);
                } catch (Exception e2) {
                    VivoPermissionService.printfError("Failed readAppFilterRole " + e2);
                } catch (IOException e3) {
                    VivoPermissionService.printfError("Failed readAppFilterRole " + e3);
                } finally {
                    closeQuietly(fis);
                }
            }
        }
    }

    public void shutdownVivoAppFilter() {
        synchronized (this.mAppsFilterRoles) {
            FileOutputStream fos = null;
            try {
                try {
                    File file = new File(this.mFilePath);
                    fos = new FileOutputStream(file);
                    XmlSerializer serializer = Xml.newSerializer();
                    serializer.setOutput(fos, StandardCharsets.UTF_8.name());
                    serializer.startDocument(null, true);
                    serializer.startTag(null, "Apps");
                    for (Integer user : this.mAppsFilterRoles.keySet()) {
                        serializer.startTag(null, "user");
                        serializer.attribute(null, "user", user + "");
                        ConcurrentHashMap<String, ConcurrentHashMap<String, String>> sourceApps = this.mAppsFilterRoles.get(user);
                        for (String sourcePackage : sourceApps.keySet()) {
                            if (packageExist(sourcePackage, user.intValue())) {
                                serializer.startTag(null, "App");
                                serializer.attribute(null, "package", sourcePackage);
                                ConcurrentHashMap<String, String> toAppMap = sourceApps.get(sourcePackage);
                                for (String toAppName : toAppMap.keySet()) {
                                    if (packageExist(toAppName, user.intValue())) {
                                        String role = toAppMap.get(toAppName);
                                        serializer.startTag(null, "toApp");
                                        serializer.attribute(null, "name", toAppName);
                                        serializer.attribute(null, "role", role);
                                        serializer.endTag(null, "toApp");
                                    }
                                }
                                serializer.endTag(null, "App");
                            }
                        }
                        serializer.endTag(null, "user");
                    }
                    serializer.endTag(null, "Apps");
                    serializer.endDocument();
                    serializer.flush();
                    VivoPermissionService.printfDebug("File written successfully");
                    closeQuietly(fos);
                } catch (IOException e) {
                    VivoPermissionService.printfError("Failed to write file" + e);
                }
            } finally {
                closeQuietly(null);
            }
        }
    }

    private boolean rolesFileExists(String filename) {
        try {
            File file = new File(filename);
            boolean exist = file.exists();
            return exist;
        } catch (Exception e) {
            VivoPermissionService.printfError("Failed to try read file" + e);
            return false;
        }
    }

    private static void closeQuietly(AutoCloseable closeable) throws Exception {
        if (closeable != null) {
            try {
                closeable.close();
            } catch (RuntimeException rethrown) {
                throw rethrown;
            } catch (Exception e) {
            }
        }
    }

    private boolean packageExist(String packageName, int userId) throws PackageManager.NameNotFoundException {
        try {
            this.mContext.getPackageManager().getPackageInfo(packageName, 320);
            VivoPermissionService.printfDebug("VivoAppFilter packageName " + packageName + " exist, save it");
            return true;
        } catch (PackageManager.NameNotFoundException e) {
            VivoPermissionService.printfError("VivoAppFilter packageName " + packageName + " not found, remove it");
            return false;
        }
    }
}

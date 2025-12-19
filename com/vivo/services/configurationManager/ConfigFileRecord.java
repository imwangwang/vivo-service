package com.vivo.services.configurationManager;

import android.content.ContentValues;
import android.os.Handler;
import android.os.RemoteCallbackList;
import android.os.RemoteException;
import com.vivo.common.utils.VLog;
import java.io.File;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import vivo.app.configuration.ContentValuesList;
import vivo.app.configuration.IConfigChangeCallback;
import vivo.app.configuration.StringList;
import vivo.app.configuration.Switch;

/* loaded from: classes.dex */
public class ConfigFileRecord {
    public static final int MASK_CONTENTVALUESLIST = 3;
    public static final int MASK_RAWFILECONTENT = 0;
    public static final int MASK_STRINGLIST = 2;
    public static final int MASK_SWITCH = 1;
    private static final String TAG = "ConfigurationManager";
    private static final String TAGOFRAWFILECONTENT = "ConfigurationManagerOfRawFileContent";
    List<Object> configs;
    List<Object> lastConfigs;
    final RemoteCallbackList<IConfigChangeCallback> mConfigChangeObservers;
    private ConfigFileObserver mConfigFileObserver;
    private final Object mDispatchChangeLock;
    private String mFilePath;
    final Object mLock;
    private int type;

    public boolean isRawFileContentConfigFile() {
        return this.type == 0;
    }

    public boolean isSwitchConfigFile() {
        return this.type == 1;
    }

    public boolean isStringListConfigFile() {
        return this.type == 2;
    }

    public boolean isContentValuesListConfigFile() {
        return this.type == 3;
    }

    public ConfigFileRecord(String path, int type) {
        this(path, type, null);
    }

    public ConfigFileRecord(String path, int type, List<Object> configs) {
        this.mLock = new Object();
        this.mDispatchChangeLock = new Object();
        this.mConfigChangeObservers = new RemoteCallbackList<>();
        this.mFilePath = path;
        this.type = type;
        this.configs = configs;
    }

    public String getFilePath() {
        return this.mFilePath;
    }

    public void setConfigList(List<Object> configs) {
        synchronized (this.mLock) {
            this.lastConfigs = this.configs;
            this.configs = configs;
        }
    }

    public List<String> computeChangedConfigNames() {
        List<ContentValuesList> last;
        List<ContentValuesList> current;
        List<StringList> last2;
        List<StringList> current2;
        List<Switch> last3;
        List<Switch> current3;
        ArrayList<String> changedNames = new ArrayList<>();
        if (this.lastConfigs == null) {
            return changedNames;
        }
        if (this.type == 1) {
            synchronized (this.mLock) {
                last3 = ListConvertHelper.convertObjectList2SwitchList(this.lastConfigs);
                current3 = ListConvertHelper.convertObjectList2SwitchList(this.configs);
            }
            for (Switch w : last3) {
                boolean found = false;
                boolean isChanged = false;
                String name = w.getName();
                boolean isOn = w.isOn();
                Iterator<Switch> it = current3.iterator();
                while (true) {
                    if (!it.hasNext()) {
                        break;
                    }
                    Switch k = it.next();
                    if (name.equals(k.getName())) {
                        found = true;
                        isChanged = isOn != k.isOn();
                    }
                }
                if (isChanged || !found) {
                    changedNames.add(name);
                }
            }
            Iterator<Switch> it2 = current3.iterator();
            while (it2.hasNext()) {
                boolean found2 = false;
                String name2 = it2.next().getName();
                Iterator<Switch> it3 = last3.iterator();
                while (true) {
                    if (!it3.hasNext()) {
                        break;
                    }
                    if (name2.equals(it3.next().getName())) {
                        found2 = true;
                        break;
                    }
                }
                if (!found2) {
                    changedNames.add(name2);
                }
            }
        } else if (this.type == 2) {
            synchronized (this.mLock) {
                last2 = ListConvertHelper.convertObjectList2StringList(this.lastConfigs);
                current2 = ListConvertHelper.convertObjectList2StringList(this.configs);
            }
            for (StringList w2 : last2) {
                boolean found3 = false;
                boolean isChanged2 = false;
                String name3 = w2.getName();
                List<String> values = w2.getValues();
                Iterator<StringList> it4 = current2.iterator();
                while (true) {
                    if (!it4.hasNext()) {
                        break;
                    }
                    StringList k2 = it4.next();
                    if (name3.equals(k2.getName())) {
                        found3 = true;
                        isChanged2 = ListConvertHelper.compareStringList(values, k2.getValues());
                        break;
                    }
                }
                if (isChanged2 || !found3) {
                    changedNames.add(name3);
                }
            }
            Iterator<StringList> it5 = current2.iterator();
            while (it5.hasNext()) {
                boolean found4 = false;
                String name4 = it5.next().getName();
                Iterator<StringList> it6 = last2.iterator();
                while (true) {
                    if (!it6.hasNext()) {
                        break;
                    }
                    if (name4.equals(it6.next().getName())) {
                        found4 = true;
                        break;
                    }
                }
                if (!found4) {
                    changedNames.add(name4);
                }
            }
        } else if (this.type == 3) {
            synchronized (this.mLock) {
                last = ListConvertHelper.convertObjectList2ContentValuesList(this.lastConfigs);
                current = ListConvertHelper.convertObjectList2ContentValuesList(this.configs);
            }
            for (ContentValuesList w3 : last) {
                boolean found5 = false;
                boolean isChanged3 = false;
                String name5 = w3.getName();
                HashMap<String, ContentValues> values2 = w3.getValues();
                Iterator<ContentValuesList> it7 = current.iterator();
                while (true) {
                    if (!it7.hasNext()) {
                        break;
                    }
                    ContentValuesList k3 = it7.next();
                    if (name5.equals(k3.getName())) {
                        found5 = true;
                        isChanged3 = ListConvertHelper.compareContentValuesList(values2, k3.getValues());
                        break;
                    }
                }
                if (isChanged3 || !found5) {
                    changedNames.add(name5);
                }
            }
            Iterator<ContentValuesList> it8 = current.iterator();
            while (it8.hasNext()) {
                boolean found6 = false;
                String name6 = it8.next().getName();
                Iterator<ContentValuesList> it9 = last.iterator();
                while (true) {
                    if (!it9.hasNext()) {
                        break;
                    }
                    if (name6.equals(it9.next().getName())) {
                        found6 = true;
                        break;
                    }
                }
                if (!found6) {
                    changedNames.add(name6);
                }
            }
        }
        return changedNames;
    }

    public void startObserverConfigFile(Handler handler) {
        synchronized (this) {
            VLog.d(TAG, "startObserverConfigFile " + this.mFilePath);
            if (this.mConfigFileObserver != null) {
                this.mConfigFileObserver.stopWatching();
            }
            File file = new File(this.mFilePath);
            if (!file.exists()) {
                try {
                    file.createNewFile();
                } catch (IOException e) {
                    e.printStackTrace();
                }
                this.mConfigFileObserver = new ConfigFileObserver(this.mFilePath, this.type, 1544, handler);
                this.mConfigFileObserver.startWatching();
            } else {
                this.mConfigFileObserver = new ConfigFileObserver(this.mFilePath, this.type, 1544, handler);
                this.mConfigFileObserver.startWatching();
            }
        }
    }

    public boolean isCallbackRegistered(IConfigChangeCallback callback) {
        synchronized (this) {
            int i = this.mConfigChangeObservers.beginBroadcast();
            while (i > 0) {
                i--;
                IConfigChangeCallback observer = this.mConfigChangeObservers.getBroadcastItem(i);
                if (callback.asBinder() == observer.asBinder()) {
                    VLog.d(TAG, "callback " + callback.asBinder() + " is registered");
                    this.mConfigChangeObservers.finishBroadcast();
                    return true;
                }
            }
            this.mConfigChangeObservers.finishBroadcast();
            return false;
        }
    }

    public boolean addConfigChangeCallback(IConfigChangeCallback callback, String name) {
        boolean zRegister;
        if (isCallbackRegistered(callback)) {
            VLog.d(TAG, "callback " + callback + " has registered, one ConfigurationObserver only observe one config...");
            return false;
        }
        synchronized (this) {
            zRegister = this.mConfigChangeObservers.register(callback, name);
        }
        return zRegister;
    }

    public boolean removeConfigChangeCallback(IConfigChangeCallback callback, String name) {
        boolean zUnregister;
        synchronized (this) {
            zUnregister = this.mConfigChangeObservers.unregister(callback);
        }
        return zUnregister;
    }

    public void dispatchConfigChanged() {
        List<String> names = computeChangedConfigNames();
        VLog.d(TAG, "dispatchConfigChanged " + this.mFilePath + " changed names={" + names + "}");
        if (names == null || names.size() == 0) {
            CommonUtils.log("changed names is null or empty, not dispatchConfigChanged");
            return;
        }
        synchronized (this.mDispatchChangeLock) {
            int i = this.mConfigChangeObservers.beginBroadcast();
            while (i > 0) {
                i--;
                IConfigChangeCallback observer = this.mConfigChangeObservers.getBroadcastItem(i);
                String name = (String) this.mConfigChangeObservers.getBroadcastCookie(i);
                if (names.contains(name) && observer != null) {
                    try {
                        observer.onConfigChange(this.mFilePath, name);
                    } catch (RemoteException e) {
                    }
                }
            }
            this.mConfigChangeObservers.finishBroadcast();
        }
    }

    public void dispatchConfigRawFileContentChanged() {
        VLog.d(TAGOFRAWFILECONTENT, "dispatchConfigRawFileContentChanged begin");
        synchronized (this.mDispatchChangeLock) {
            int i = this.mConfigChangeObservers.beginBroadcast();
            while (i > 0) {
                i--;
                IConfigChangeCallback observer = this.mConfigChangeObservers.getBroadcastItem(i);
                if (observer != null) {
                    try {
                        VLog.d(TAGOFRAWFILECONTENT, "dispatchConfigRawFileContentChanged file is changed" + this.mFilePath);
                        observer.onConfigChange(this.mFilePath, (String) null);
                    } catch (RemoteException e) {
                    }
                }
            }
            this.mConfigChangeObservers.finishBroadcast();
        }
    }

    public void dump(PrintWriter pw) {
        dump(pw, false);
    }

    public void dump(PrintWriter pw, boolean bRootDevDebug) {
        pw.println(this.mFilePath + "{ ");
        if (bRootDevDebug) {
            synchronized (this.mLock) {
                if (this.configs != null) {
                    if (isSwitchConfigFile()) {
                        for (Object o : this.configs) {
                            String str = (Switch) o;
                            pw.println((Object) (str != null ? str.toString() : str));
                        }
                    } else if (isStringListConfigFile()) {
                        for (Object o2 : this.configs) {
                            String str2 = (StringList) o2;
                            pw.println((Object) (str2 != null ? str2.toString() : str2));
                        }
                    } else if (isContentValuesListConfigFile()) {
                        for (Object o3 : this.configs) {
                            String str3 = (ContentValuesList) o3;
                            pw.println((Object) (str3 != null ? str3.toString() : str3));
                        }
                    }
                } else {
                    pw.println("nothing");
                }
            }
        } else {
            pw.println("not root dev");
        }
        pw.println(" }");
        pw.println("{");
        int i = this.mConfigChangeObservers.beginBroadcast();
        while (i > 0) {
            i--;
            IConfigChangeCallback observer = this.mConfigChangeObservers.getBroadcastItem(i);
            pw.println(((String) this.mConfigChangeObservers.getBroadcastCookie(i)) + " callback-->" + observer.asBinder());
        }
        this.mConfigChangeObservers.finishBroadcast();
        pw.println("}");
    }
}

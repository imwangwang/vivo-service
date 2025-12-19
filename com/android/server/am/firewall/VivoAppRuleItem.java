package com.android.server.am.firewall;

import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

/* loaded from: classes.dex */
public class VivoAppRuleItem {
    private static final int TYPE_ACTIVITY = 1;
    private static final int TYPE_ALL = 7;
    private static final int TYPE_PROVIDER = 4;
    private static final int TYPE_SERVICE = 2;
    private boolean mAllowBringup;
    private String mPackageName;
    private int mSystemType;
    private int mType1Limit;
    private int mType2Limit;
    private int mType3Limit;
    private int mType4Limit;
    private boolean hasRuleType1 = false;
    private boolean hasRuleType2 = false;
    private boolean hasRuleType3 = false;
    private boolean hasRuleType4 = false;
    private boolean hasRuleType6 = false;
    private boolean hasRuleType7 = false;
    private HashMap<String, Boolean> mBringupHashMap = new HashMap<>();
    private List<String> mType1PackageList = new ArrayList();
    private List<String> mType2PackageList = new ArrayList();
    private List<String> mType3PackageList = new ArrayList();
    private List<String> mType4PackageList = new ArrayList();
    private List<String> mType1ComponentList = new ArrayList();
    private List<String> mType2ComponentList = new ArrayList();

    public VivoAppRuleItem(String packageName) {
        this.mPackageName = packageName;
    }

    public boolean isAllowToBringup(String type, String pkgName) {
        return (this.hasRuleType3 && hasTypeLimit(3, type)) ? !this.mType3PackageList.contains(pkgName) : this.hasRuleType4 && hasTypeLimit(4, type) && this.mType4PackageList.contains(pkgName);
    }

    public boolean isAllowToBeBringedup(String type, String pkgName, String className) {
        if (this.hasRuleType1 && hasTypeLimit(1, type)) {
            return (this.mType1PackageList.contains(pkgName) || this.mType1ComponentList.contains(className)) ? false : true;
        }
        if (this.hasRuleType2 && hasTypeLimit(2, type)) {
            return this.mType2PackageList.contains(pkgName) || this.mType2ComponentList.contains(className);
        }
        return this.mAllowBringup;
    }

    public boolean isAllowToBeBringedupBySystem() {
        if (this.hasRuleType6) {
            return true;
        }
        if (this.hasRuleType7) {
            return false;
        }
        return this.mAllowBringup;
    }

    public void setRuleType(int ruleType, boolean hasType) {
        switch (ruleType) {
            case 1:
                this.hasRuleType1 = hasType;
                break;
            case 2:
                this.hasRuleType2 = hasType;
                break;
            case 3:
                this.hasRuleType3 = hasType;
                break;
            case 4:
                this.hasRuleType4 = hasType;
                break;
            case 6:
                this.hasRuleType6 = hasType;
                break;
            case 7:
                this.hasRuleType7 = hasType;
                break;
        }
    }

    public boolean hasType(int type) {
        switch (type) {
            case 0:
                return this.mBringupHashMap.size() > 0;
            case 1:
                return this.hasRuleType1;
            case 2:
                return this.hasRuleType2;
            case 3:
                return this.hasRuleType3;
            case 4:
                return this.hasRuleType4;
            case 5:
            default:
                return false;
            case 6:
                return this.hasRuleType6;
            case 7:
                return this.hasRuleType7;
        }
    }

    public void addToTypeList(int type, String packageName) {
        switch (type) {
            case 1:
                if (this.hasRuleType1) {
                    this.mType1PackageList.add(packageName);
                    break;
                }
                break;
            case 2:
                if (this.hasRuleType2) {
                    this.mType2PackageList.add(packageName);
                    break;
                }
                break;
            case 3:
                if (this.hasRuleType3) {
                    this.mType3PackageList.add(packageName);
                    break;
                }
                break;
            case 4:
                if (this.hasRuleType4) {
                    this.mType4PackageList.add(packageName);
                    break;
                }
                break;
        }
    }

    public void removeFromTypeList(int type, String packageName) {
        if (type < 1 || type > 4) {
            return;
        }
        if (type == 1) {
            if (this.hasRuleType1 && this.mType1PackageList.contains(packageName)) {
                this.mType1PackageList.remove(packageName);
                return;
            }
            return;
        }
        if (type == 2) {
            if (this.hasRuleType2 && this.mType2PackageList.contains(packageName)) {
                this.mType2PackageList.remove(packageName);
                return;
            }
            return;
        }
        if (type == 3) {
            if (this.hasRuleType3 && this.mType3PackageList.contains(packageName)) {
                this.mType3PackageList.remove(packageName);
                return;
            }
            return;
        }
        if (type == 4 && this.hasRuleType4 && this.mType4PackageList.contains(packageName)) {
            this.mType4PackageList.remove(packageName);
        }
    }

    public ArrayList<String> getTypeList(int type) {
        if (type < 1 || type > 4) {
            return null;
        }
        if (type == 1) {
            if (!this.hasRuleType1) {
                return null;
            }
            return (ArrayList) this.mType1PackageList;
        }
        if (type == 2) {
            if (!this.hasRuleType2) {
                return null;
            }
            return (ArrayList) this.mType2PackageList;
        }
        if (type == 3) {
            if (!this.hasRuleType3) {
                return null;
            }
            return (ArrayList) this.mType3PackageList;
        }
        if (type != 4 || !this.hasRuleType4) {
            return null;
        }
        return (ArrayList) this.mType4PackageList;
    }

    public void putBringupRule(String packageName, boolean allowBringup) {
        this.mBringupHashMap.put(packageName, Boolean.valueOf(allowBringup));
    }

    public HashMap<String, Boolean> getBringupRule() {
        return this.mBringupHashMap;
    }

    public String getPackageName() {
        return this.mPackageName;
    }

    public boolean isAllowBringup() {
        return this.mAllowBringup;
    }

    public void setAllowBringup(boolean allowed) {
        this.mAllowBringup = allowed;
    }

    public void setSystemType(int systemType) {
        this.mSystemType |= systemType;
    }

    public void setTypeLimit(int ruleType, int typeLimit) {
        if (typeLimit <= 0 || typeLimit > 7) {
            typeLimit = 7;
        }
        switch (ruleType) {
            case 1:
                this.mType1Limit = typeLimit;
                break;
            case 2:
                this.mType2Limit = typeLimit;
                break;
            case 3:
                this.mType3Limit = typeLimit;
                break;
            case 4:
                this.mType4Limit = typeLimit;
                break;
        }
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Removed duplicated region for block: B:21:0x003b  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    private boolean hasTypeLimit(int r5, java.lang.String r6) {
        /*
            r4 = this;
            r0 = 0
            r1 = 0
            switch(r5) {
                case 1: goto Lf;
                case 2: goto Lc;
                case 3: goto L9;
                case 4: goto L6;
                default: goto L5;
            }
        L5:
            return r1
        L6:
            int r0 = r4.mType4Limit
            goto L12
        L9:
            int r0 = r4.mType3Limit
            goto L12
        Lc:
            int r0 = r4.mType2Limit
            goto L12
        Lf:
            int r0 = r4.mType1Limit
        L12:
            int r2 = r6.hashCode()
            r3 = 1
            switch(r2) {
                case -1655966961: goto L31;
                case -987494927: goto L26;
                case 1984153269: goto L1b;
                default: goto L1a;
            }
        L1a:
            goto L3b
        L1b:
            java.lang.String r2 = "service"
            boolean r2 = r6.equals(r2)
            if (r2 == 0) goto L1a
            r2 = r3
            goto L3c
        L26:
            java.lang.String r2 = "provider"
            boolean r2 = r6.equals(r2)
            if (r2 == 0) goto L1a
            r2 = 2
            goto L3c
        L31:
            java.lang.String r2 = "activity"
            boolean r2 = r6.equals(r2)
            if (r2 == 0) goto L1a
            r2 = r1
            goto L3c
        L3b:
            r2 = -1
        L3c:
            switch(r2) {
                case 0: goto L4c;
                case 1: goto L46;
                case 2: goto L40;
                default: goto L3f;
            }
        L3f:
            return r1
        L40:
            r2 = r0 & 4
            if (r2 == 0) goto L45
            r1 = r3
        L45:
            return r1
        L46:
            r2 = r0 & 2
            if (r2 == 0) goto L4b
            r1 = r3
        L4b:
            return r1
        L4c:
            r2 = r0 & 1
            if (r2 == 0) goto L51
            r1 = r3
        L51:
            return r1
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.am.firewall.VivoAppRuleItem.hasTypeLimit(int, java.lang.String):boolean");
    }

    public void addToComponentList(int type, String componentName) {
        switch (type) {
            case 1:
                if (this.hasRuleType1) {
                    this.mType1ComponentList.add(componentName);
                    break;
                }
                break;
            case 2:
                if (this.hasRuleType2) {
                    this.mType2ComponentList.add(componentName);
                    break;
                }
                break;
        }
    }

    public void dump(PrintWriter pw) {
        pw.println(this.mPackageName + " " + this.mAllowBringup);
        if (this.mSystemType != 0) {
            pw.println("systemFlag: " + this.mSystemType);
        }
        if (this.hasRuleType1) {
            pw.println("has type 1");
            pw.println("typeLimit: " + this.mType1Limit);
            for (String item : this.mType1PackageList) {
                pw.println("  package:" + item);
            }
            for (String item2 : this.mType1ComponentList) {
                pw.println("  component:" + item2);
            }
        }
        if (this.hasRuleType2) {
            pw.println("has type 2");
            pw.println("typeLimit: " + this.mType2Limit);
            for (String item3 : this.mType2PackageList) {
                pw.println("  package:" + item3);
            }
            for (String item4 : this.mType2ComponentList) {
                pw.println("  component:" + item4);
            }
        }
        if (this.hasRuleType3) {
            pw.println("has type 3");
            pw.println("typeLimit: " + this.mType3Limit);
            for (String item5 : this.mType3PackageList) {
                pw.println("  package:" + item5);
            }
        }
        if (this.hasRuleType4) {
            pw.println("has type 4");
            pw.println("typeLimit: " + this.mType4Limit);
            for (String item6 : this.mType4PackageList) {
                pw.println("  package:" + item6);
            }
        }
        if (this.hasRuleType6) {
            pw.println("has type 6");
        }
        if (this.hasRuleType7) {
            pw.println("has type 7");
        }
    }

    public int getSystemType() {
        return this.mSystemType;
    }
}

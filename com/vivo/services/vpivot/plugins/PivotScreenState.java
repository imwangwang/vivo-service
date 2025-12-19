package com.vivo.services.vpivot.plugins;

import com.vivo.common.utils.VLog;
import com.vivo.services.vpivot.utils.PivotConfigManager;

/* loaded from: classes.dex */
public class PivotScreenState extends PivotBase {
    private final String TAG = "VP_Screen";

    public void processEvent(String strWhat) {
        if (strWhat.equals("screen_on")) {
            String strScreenON = PivotConfigManager.getInstance().getTimeScreenON();
            if (this.DEBUG) {
                VLog.d("VP_Screen", "strScreenON = " + strScreenON);
            }
            if (strScreenON != null) {
                strScreenON.equals("-1");
                return;
            }
            return;
        }
        if (strWhat.equals("screen_off")) {
            String strScreenOFF = PivotConfigManager.getInstance().getTimeScreenOFF();
            if (this.DEBUG) {
                VLog.d("VP_Screen", "strScreenOFF = " + strScreenOFF);
            }
            if (strScreenOFF != null && !strScreenOFF.equals("-1")) {
                sendVivoCheckEvent((short) 5, null, strScreenOFF, null);
            }
        }
    }
}

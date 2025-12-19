package com.android.server;

import android.content.Context;
import com.android.server.alarm.AlarmManagerService;
import com.android.server.alarm.IVivoAlarmMgrService;
import com.android.server.alarm.VivoAlarmMgrServiceImpl;
import com.android.server.am.FreezeStateHelperImpl;
import com.vivo.framework.pem.VivoEventManager;
import com.vivo.services.qos.QoSInjectorImpl;
import vivo.app.pem.AbsVivoEventManager;

/* loaded from: classes.dex */
public class VivoApexServiceFactoryImpl extends VivoApexServiceFactory {
    public IFreezeStateHelper createVivoFreezeStateHelper() {
        return FreezeStateHelperImpl.getInstance();
    }

    public IVivoQosInjector createVivoQosInjector() {
        return QoSInjectorImpl.getInstance();
    }

    public IVivoAlarmMgrService createVivoAlarmMgrService(AlarmManagerService alarmMgrService) {
        return new VivoAlarmMgrServiceImpl(alarmMgrService);
    }

    public AbsVivoEventManager createEventManager() {
        return VivoEventManager.getInstance((Context) null);
    }
}

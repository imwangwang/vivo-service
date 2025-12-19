package com.android.server.wm;

import android.R;
import android.app.ActivityOptions;
import android.app.ActivityTaskManager;
import android.app.AppGlobals;
import android.app.WindowConfiguration;
import android.content.ComponentName;
import android.content.Context;
import android.content.IIntentSender;
import android.content.Intent;
import android.content.IntentSender;
import android.content.pm.ActivityInfo;
import android.content.pm.ApplicationInfo;
import android.content.pm.ComponentInfo;
import android.content.pm.ResolveInfo;
import android.content.res.Resources;
import android.graphics.Point;
import android.graphics.Rect;
import android.hardware.graphics.common.V1_0.Dataspace;
import android.os.Binder;
import android.os.Bundle;
import android.os.FtBuild;
import android.os.IBinder;
import android.os.Parcelable;
import android.os.RemoteException;
import android.os.SystemClock;
import android.os.SystemProperties;
import android.provider.Settings;
import android.text.TextUtils;
import android.util.DisplayMetrics;
import android.util.FtDeviceInfo;
import android.util.Pair;
import android.util.VivoFreeformUtil;
import android.view.DisplayInfo;
import android.widget.Toast;
import android.window.WindowContainerToken;
import com.android.server.LocalServices;
import com.android.server.am.AmsConfigManager;
import com.android.server.am.VivoAmsUtils;
import com.android.server.am.firewall.VivoFirewall;
import com.android.server.display.brightness.VivoLcmBrightnessController;
import com.android.server.display.common.config.LcmProperty;
import com.android.server.uri.NeededUriGrants;
import com.android.server.wm.ActivityRecord;
import com.android.server.wm.LaunchParamsController;
import com.android.server.wm.VivoFreeformTask;
import com.vivo.common.utils.ChildrenModeHelper;
import com.vivo.services.autorecover.SystemAutoRecoverManagerInternal;
import com.vivo.services.qos.QoSConstants;
import com.vivo.services.qos.QoSInjectorImpl;
import com.vivo.services.qos.util.systemprop.ISystemPropKey;
import com.vivo.services.security.server.VivoPermissionUtils;
import com.vivo.vcodetransbase.EventTransfer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;
import java.util.function.Predicate;
import vivo.app.VivoFrameworkFactory;
import vivo.app.vivofreeform.VivoFreeformDebugConfig;
import vivo.app.vivofreeform.VivoFreeformTaskInfo;
import vivo.app.vperf.AbsVivoPerfManager;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoActivityStarterImpl implements IVivoActivityStarter {
    private static final ArrayList<String> BGACTIVITY_WHITELIST;
    private static final boolean IS_OVERSEAS;
    public static final int START_CHILDMODE_DENIED = 4001;
    static final String TAG = "VivoActivityStarterImpl";
    public static final int TYPE_MOVE_TASK = -2;
    private static final String VIVO_ACTION_INTERCEPT_REVIEW = "com.vivo.appstore.action.OFFICIAL_DOWNLOAD_GUIDE";
    private static final String VIVO_APPSTORE_PKG_NAME = "com.vivo.appstore";
    private static final String VIVO_EXTRA_INTENT = "vivo.intent.extra.ORIGINAL_INTENT";
    private static final String VIVO_EXTRA_INTENT_SENDER = "vivo.intent.extra.INTENT_SENDER";
    private static final String VIVO_EXTRA_RESULT_NEEDED = "vivo.intent.extra.RESULT_NEEDED";
    private static final String VIVO_EXTRA_SOURCE_NAME = "vivo.intent.extra.CALLING_NAME";
    private static final String VIVO_EXTRA_TARGET_NAME = "vivo.intent.extra.TARGET_NAME";
    private static final ArrayList<String> XFLIP_BGACTIVITY_WHITELIST;
    private final ActivityStarter mActivityStarter;
    private final Context mContext;
    public AbsVivoPerfManager mPerf;
    private final VivoFirewall mVivoFirewall;
    private final ActivityTaskManagerService mVivoService;
    private VivoSoftwareLock mVivoSoftwareLock;
    private final ActivityTaskSupervisor mVivoSupervisor;
    private static boolean mIsPasswordAndRotated_90 = false;
    private static boolean mIsPasswordAndRotated_270 = false;
    private static final ArrayList<String> BGSTART_WHITELIST = new ArrayList<>();
    private boolean mIsStartMinimizedVivoFreeformTask = false;
    Task preTopFullscreenTask = null;
    private final ArrayList<String> sProtocolsList = new ArrayList<String>() { // from class: com.android.server.wm.VivoActivityStarterImpl.1
        {
            add("vivoMarket://details");
            add("market://details");
            add("gomarket://details");
            add("himarket://details");
            add("mobomarket://detail/app");
            add("market://webstoreredirect");
            add("http://apps.mobomarket.com/apps");
            add("http://play.google.com/store/apps/details");
            add("https://play.google.com/store/apps/details");
            add("http://market.android.com/details");
            add("https://market.android.com/details");
        }
    };
    long preStartTime = 0;
    private final int MIN_START_DURATION = 200;
    private final String EVENT_ID = "110";
    private final String LABEL_ID = "11011";
    private ArrayList<String> mDiscardCallerAppList = new ArrayList<String>() { // from class: com.android.server.wm.VivoActivityStarterImpl.2
        {
            add(VivoPermissionUtils.OS_PKG);
        }
    };

    static {
        BGSTART_WHITELIST.add(VivoPermissionUtils.OS_PKG);
        BGSTART_WHITELIST.add("com.android");
        BGSTART_WHITELIST.add("com.google");
        BGSTART_WHITELIST.add("com.vivo.easyshare");
        BGSTART_WHITELIST.add("com.vivo.wallet");
        BGSTART_WHITELIST.add("com.vivo.bsptest");
        BGSTART_WHITELIST.add("com.vivo.setupwizard");
        BGSTART_WHITELIST.add("com.bbk.launcher2");
        BGSTART_WHITELIST.add(QoSConstants.PKG_NAME_GLOBAL_SEARCH);
        BGSTART_WHITELIST.add("com.bbk.theme");
        BGSTART_WHITELIST.add("com.iqoo.aftersale.engineermode");
        BGSTART_WHITELIST.add("com.iqoo.user.engineermode");
        BGSTART_WHITELIST.add("com.iqoo.engineermode");
        BGSTART_WHITELIST.add("com.bbk.cloud");
        BGSTART_WHITELIST.add("com.vivo.browser");
        BGSTART_WHITELIST.add("com.vivo.gallery");
        BGSTART_WHITELIST.add("com.vivo.car.networking");
        BGSTART_WHITELIST.add("com.vivo.ai.maker");
        BGSTART_WHITELIST.add("com.vos.user.vit");
        BGSTART_WHITELIST.add("com.vos.as.vit");
        BGSTART_WHITELIST.add("com.vivo.privacylauncher");
        BGSTART_WHITELIST.add("com.vivo.favorite");
        BGSTART_WHITELIST.add("com.newcall");
        BGACTIVITY_WHITELIST = new ArrayList<>();
        BGACTIVITY_WHITELIST.add("com.android.incallui/.InCallActivity");
        BGACTIVITY_WHITELIST.add("com.bbk.launcher2/.Launcher");
        BGACTIVITY_WHITELIST.add("com.bbk.launcher2/com.bbk.virtualsystem.VirtualSystemLauncher");
        BGACTIVITY_WHITELIST.add("com.vivo.privacylauncher/com.vivo.privacylauncher.VirtualSystemLauncher");
        BGACTIVITY_WHITELIST.add("com.vivo.simplelauncher/.SimpleMainLauncher");
        BGACTIVITY_WHITELIST.add("com.vivo.simplelauncher/.SimpleLauncher");
        BGACTIVITY_WHITELIST.add("com.android.settings/com.vivo.settings.secret.PasswordActivity");
        BGACTIVITY_WHITELIST.add("com.android.settings/com.vivo.settings.secret.PasswordActivityUD");
        BGACTIVITY_WHITELIST.add("com.android.settings/com.vivo.settings.secret.PasswordActivityMultiWindowUD");
        BGACTIVITY_WHITELIST.add(FingerprintIconWindow.STR_APP_ENCRYPTION_MULTI);
        BGACTIVITY_WHITELIST.add("com.vivo.browser/.pendant.PendantActivity");
        BGACTIVITY_WHITELIST.add("com.android.systemui/com.vivo.systemui.statusbar.notification.permission.activity.NotificationPermissionDialogActivity");
        BGACTIVITY_WHITELIST.add("com.android.BBKClock/.alarmclock.view.activity.AlarmAlertFullScreen");
        BGACTIVITY_WHITELIST.add("com.vivo.globalsearch/.SearchActivity");
        BGACTIVITY_WHITELIST.add("com.bbk.launcher2/com.android.quickstep.recents.RecentsNoDisplayActivity");
        BGACTIVITY_WHITELIST.add("com.vivo.wallet/com.vivo.pay.swing.activity.NewSwipeActivity");
        XFLIP_BGACTIVITY_WHITELIST = new ArrayList<>();
        XFLIP_BGACTIVITY_WHITELIST.add("com.sie.mp/com.vivo.it.videochat.activity.AVChatActivity");
        XFLIP_BGACTIVITY_WHITELIST.add("com.tencent.mobileqq/com.tencent.av.ui.VideoInviteActivity");
        XFLIP_BGACTIVITY_WHITELIST.add("com.tencent.wework/.multitalk.controller.VoipCallActivity");
        XFLIP_BGACTIVITY_WHITELIST.add("com.alibaba.android.rimet/com.alibaba.android.teleconf.mozi.activity.TeleVideoConfActivity");
        IS_OVERSEAS = "yes".equals(SystemProperties.get(ISystemPropKey.VERSION_OVERSEA, LcmProperty.DEFAULT_SYS_LOG_CTRL));
    }

    public VivoActivityStarterImpl(ActivityStarter activityStarter, ActivityTaskManagerService service, ActivityTaskSupervisor supervisor, Context ctx) {
        this.mPerf = null;
        if (activityStarter == null) {
            VSlog.i(TAG, "container is " + activityStarter);
        }
        this.mContext = ctx;
        this.mActivityStarter = activityStarter;
        this.mVivoService = service;
        this.mVivoSupervisor = supervisor;
        this.mVivoSoftwareLock = new VivoSoftwareLock();
        this.mVivoFirewall = VivoFirewall.getInstance(ctx);
        this.mPerf = VivoFrameworkFactory.getFrameworkFactoryImpl().getVivoPerfManager((Context) null);
    }

    public int startActivityCheck(WindowProcessController callerProcessController, ActivityInfo activityInfo, Intent intent, String lastStartReason, int realCallingUid, String callingPackage, int callingUid, int callingPid, int err, int userId, IBinder token, String resultWho, int requestCode, String featureId, String resolvedType) {
        int errResult = shouldPreventStartActivity(callerProcessController, activityInfo, intent, lastStartReason, realCallingUid, callingPackage, callingUid, callingPid, err, userId, token);
        if (activityInfo != null && errResult == 0) {
            noteImportantEvent(3, activityInfo.packageName);
        } else if (errResult == 402) {
            IIntentSender positiveSender = this.mVivoService.getIntentSenderLocked(2, callingPackage, featureId, callingUid, userId, token, resultWho, requestCode, new Intent[]{intent}, new String[]{resolvedType}, 1342177280, (Bundle) null);
            IIntentSender negativeSender = this.mVivoService.getIntentSenderLocked(3, callingPackage, featureId, callingUid, userId, token, resultWho, requestCode, new Intent[]{intent}, new String[]{resolvedType}, 1342177280, (Bundle) null);
            this.mVivoFirewall.showFgActivityDialog(callerProcessController.mInfo.packageName, activityInfo.packageName, positiveSender, negativeSender, userId, token, resultWho, requestCode, resolvedType);
        }
        return errResult;
    }

    public int startActivityCheckForCM(WindowProcessController callerProcessController, ActivityInfo activityInfo, Intent intent, String lastStartReason, int realCallingUid, String callingPackage, int callingUid, int callingPid, int err, int userId, String featureId, String resolvedType) {
        if (intent == null) {
            return 0;
        }
        ChildrenModeHelper helper = ChildrenModeHelper.getInstance(this.mContext, 0);
        ComponentName comp = intent.getComponent();
        if (comp == null && intent.getSelector() != null) {
            comp = intent.getSelector().getComponent();
        }
        if (comp == null || helper.filter(comp.getPackageName(), comp.getClassName(), callingPackage)) {
            return 0;
        }
        VSlog.d(TAG, "children mode forbid start : " + comp);
        return 4001;
    }

    /* JADX WARN: Removed duplicated region for block: B:39:0x00c6  */
    /* JADX WARN: Removed duplicated region for block: B:41:0x00cc  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public int startActivityJumpPromptCheck(com.android.server.wm.WindowProcessController r31, android.content.pm.ActivityInfo r32, android.content.Intent r33, java.lang.String r34, int r35, java.lang.String r36, int r37, int r38, int r39, int r40, android.os.IBinder r41, java.lang.String r42, int r43, java.lang.String r44, java.lang.String r45) {
        /*
            Method dump skipped, instructions count: 411
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.wm.VivoActivityStarterImpl.startActivityJumpPromptCheck(com.android.server.wm.WindowProcessController, android.content.pm.ActivityInfo, android.content.Intent, java.lang.String, int, java.lang.String, int, int, int, int, android.os.IBinder, java.lang.String, int, java.lang.String, java.lang.String):int");
    }

    public ActivityOptions setStartingParamsForVivoFreeform(Intent intent, ActivityOptions options, ActivityRecord startActivity, ActivityRecord sourceRecord) {
        VSlog.d(TAG, "launch in freeform mode.");
        boolean supportFreeForm = isFreeformSupportApps(startActivity);
        boolean different = !TextUtils.equals(sourceRecord != null ? sourceRecord.packageName : startActivity.launchedFromPackage, startActivity.packageName);
        List<Bundle> tasksBundle = this.mVivoService.mWindowManager.getVivoFreeformTasks();
        Task currentTask = null;
        if (tasksBundle != null) {
            Iterator<Bundle> it = tasksBundle.iterator();
            while (true) {
                if (!it.hasNext()) {
                    break;
                }
                Bundle taskBundle = it.next();
                ActivityTaskManager.RootTaskInfo info = taskBundle.getParcelable("vivo_freeform_task_info");
                if (info != null && info.realActivity != null && startActivity != null && startActivity.mActivityComponent != null && this.mVivoService != null && this.mVivoService.mTaskSupervisor != null && this.mVivoService.mTaskSupervisor.mRootWindowContainer != null && TextUtils.equals(startActivity.mActivityComponent.getClassName(), info.realActivity.getClassName())) {
                    currentTask = this.mVivoService.mTaskSupervisor.mRootWindowContainer.anyTaskForId(info.taskId, 1);
                    if (currentTask != null && currentTask.getDisplayArea() != null) {
                        this.mVivoService.mTaskSupervisor.removeTaskById(info.taskId, false, false, "repeat login freeform", Binder.getCallingUid(), Binder.getCallingPid());
                    }
                }
            }
        }
        if ((different && !supportFreeForm) || VivoFreeformActivityManager.getInstance().isDisableFreeformForPayJoy()) {
            this.mVivoService.mH.post(new Runnable() { // from class: com.android.server.wm.VivoActivityStarterImpl$$ExternalSyntheticLambda5
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$setStartingParamsForVivoFreeform$0();
                }
            });
            VSlog.d(TAG, "startActivity is not support freeform: " + startActivity);
            return null;
        }
        ActivityOptions newOptions = options != null ? options : ActivityOptions.makeBasic();
        int specialModeType = (currentTask == null || !currentTask.mBindedWithGptMaskLayer) ? 0 : 1;
        Rect bound = new Rect(this.mVivoService.mWindowManager.getFreeformDefaultBounds(false, false, -1, specialModeType));
        if (bound.isEmpty()) {
            return null;
        }
        this.mActivityStarter.mLaunchFlags |= 268435456;
        Rect displayBounds = new Rect(bound);
        this.mVivoService.mWindowManager.scaleForFreeformWindow(bound);
        Bundle startInfo = new Bundle();
        float pendingFreeformScale = this.mVivoService.mWindowManager.getPendingFreeformScale();
        startInfo.putFloat("pending_scale", pendingFreeformScale);
        startInfo.putParcelable("vivofreeform_display_bounds", displayBounds);
        startInfo.putInt("pending_type", VivoFreeformTask.Type.NORMAL.ordinal());
        startInfo.putInt(VivoFreeformUtils.SCREEN_ORIENTATION, this.mVivoService.mWindowManager.getDefaultDisplayContentLocked().getRotation());
        newOptions.setVivoFreeformStartInfo(startInfo);
        bound.offsetTo(0, 0);
        newOptions.setLaunchBounds(bound);
        newOptions.setLaunchWindowingMode(106);
        startActivity.setVivoFreeFormStartMode(1);
        VSlog.d(TAG, "setStartingParamsForVivoFreeform newOptions:" + newOptions + " displayBounds:" + displayBounds + " bound:" + bound);
        if (FtBuild.getRomVersion() >= 13.0f) {
            shareVcode(startActivity.packageName, "17");
        }
        return newOptions;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setStartingParamsForVivoFreeform$0() {
        Toast.makeText(this.mContext, 51249984, 0).show();
    }

    /* JADX WARN: Removed duplicated region for block: B:106:0x0440  */
    /* JADX WARN: Removed duplicated region for block: B:107:0x0449  */
    /* JADX WARN: Removed duplicated region for block: B:109:0x044d  */
    /* JADX WARN: Removed duplicated region for block: B:113:0x04b0  */
    /* JADX WARN: Removed duplicated region for block: B:116:0x04c6  */
    /* JADX WARN: Removed duplicated region for block: B:117:0x0509  */
    /* JADX WARN: Removed duplicated region for block: B:125:0x056c  */
    /* JADX WARN: Removed duplicated region for block: B:128:0x0576 A[ADDED_TO_REGION] */
    /* JADX WARN: Removed duplicated region for block: B:139:0x05b9  */
    /* JADX WARN: Removed duplicated region for block: B:141:0x05c5  */
    /* JADX WARN: Removed duplicated region for block: B:150:0x0647  */
    /* JADX WARN: Removed duplicated region for block: B:68:0x0346  */
    /* JADX WARN: Removed duplicated region for block: B:71:0x0357 A[ADDED_TO_REGION] */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    private int shouldPreventStartActivity(com.android.server.wm.WindowProcessController r37, android.content.pm.ActivityInfo r38, android.content.Intent r39, java.lang.String r40, int r41, java.lang.String r42, int r43, int r44, int r45, int r46, android.os.IBinder r47) {
        /*
            Method dump skipped, instructions count: 1619
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.wm.VivoActivityStarterImpl.shouldPreventStartActivity(com.android.server.wm.WindowProcessController, android.content.pm.ActivityInfo, android.content.Intent, java.lang.String, int, java.lang.String, int, int, int, int, android.os.IBinder):int");
    }

    public boolean checkBgActivityInWhiteList(ActivityInfo activityInfo, String callingPackage, int callingUid) {
        return this.mVivoFirewall.checkBgActivityInWhiteList(activityInfo, callingPackage, callingUid);
    }

    public boolean checkBgActivityInGracePeriod(String callingPackage, long activityFinishTime) {
        return this.mVivoFirewall.checkBgActivityInGracePeriod(callingPackage, activityFinishTime);
    }

    private void thirdLifeControlActivity(WindowProcessController callerProcessRecord, ActivityInfo activityInfo, int realCallingUid, Intent intent) {
        String callerPkg = null;
        int callerUid = realCallingUid;
        if (callerProcessRecord != null && callerProcessRecord.mInfo != null) {
            callerPkg = callerProcessRecord.mInfo.packageName;
            callerUid = callerProcessRecord.mInfo.uid;
        }
        if (activityInfo != null) {
            String calledPkg = activityInfo.packageName;
            String calledClassName = activityInfo.name;
            int calledUid = activityInfo.applicationInfo.uid;
            this.mVivoFirewall.sendThirdLifeControlIntent(callerPkg, callerUid, calledPkg, calledUid, calledClassName, VivoFirewall.TYPE_ACTIVITY, intent);
        }
    }

    private void noteImportantEvent(int eventType, String packageName) {
        this.mVivoFirewall.noteImportantEvent(eventType, packageName);
    }

    private boolean hasLaunchingActivity(WindowProcessController callerApp) {
        if (callerApp != null) {
            return callerApp.isInterestingToUser();
        }
        return false;
    }

    /* JADX WARN: Removed duplicated region for block: B:19:0x003c  */
    /* JADX WARN: Removed duplicated region for block: B:54:0x0091  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public void reportOverseasActivityBgstart(android.content.pm.ActivityInfo r27, android.content.Intent r28, java.lang.String r29, int r30, int r31, java.lang.String r32, com.android.server.wm.ActivityRecord r33, java.lang.String r34) {
        /*
            Method dump skipped, instructions count: 387
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.wm.VivoActivityStarterImpl.reportOverseasActivityBgstart(android.content.pm.ActivityInfo, android.content.Intent, java.lang.String, int, int, java.lang.String, com.android.server.wm.ActivityRecord, java.lang.String):void");
    }

    public boolean shouldAbortBgstart(ActivityRecord sourceRecord, ActivityRecord topActivity, Intent intent) {
        if (AmsConfigManager.getInstance().isActivityBgstartAllowed() || sourceRecord == null) {
            return false;
        }
        if ((topActivity != null && topActivity.getRootTaskId() == sourceRecord.getRootTaskId()) || sourceRecord.isVisible() || sourceRecord.isState(ActivityRecord.State.RESUMED) || (sourceRecord.info.applicationInfo.flags & 129) == 0) {
            return false;
        }
        Iterator<String> it = BGSTART_WHITELIST.iterator();
        while (it.hasNext()) {
            String prefix = it.next();
            if (sourceRecord.packageName.startsWith(prefix)) {
                return false;
            }
        }
        return (intent.getFlags() & Integer.MIN_VALUE) == 0 && !AmsConfigManager.getInstance().getBgStartAllowedActivityList().contains(sourceRecord.packageName);
    }

    public boolean shouldPreventBlackActivityStart(WindowProcessController callerProcessController, String callerPackage, ComponentName cpn, int callerPid, int callerUid, int realCallingUid) {
        ComponentInfo bringupSide = new ComponentInfo();
        if (cpn != null) {
            bringupSide.packageName = cpn.getPackageName();
            bringupSide.name = cpn.getClassName();
        }
        boolean callerVisible = hasLaunchingActivity(callerProcessController);
        VSlog.d(VivoFirewall.TAG, "movetask start " + callerPackage + ", visible:" + callerVisible);
        return this.mVivoFirewall.shouldPreventBlackActivityStart(callerVisible, callerPackage, bringupSide, -2, callerUid, realCallingUid);
    }

    public void reportActivityBgstart(Intent intent, boolean isPendingintent, int realCallingUid, String callingPackage, ActivityRecord topActivity, String allowedBgActivityReason) {
        String topComponent;
        String launchComponent;
        String launchIntent;
        String bringUpPackage;
        String launchPackage = null;
        String packageName = null;
        if (topActivity == null) {
            topComponent = null;
        } else {
            try {
                topComponent = topActivity.shortComponentName;
            } catch (Exception e) {
                VSlog.d(TAG, "reportActivityBgstart intent:" + intent, e);
                return;
            }
        }
        if (intent != null) {
            String launchIntent2 = intent.toShortString(true, true, false, false);
            String launchComponent2 = intent.getComponent() != null ? intent.getComponent().flattenToShortString() : null;
            if (intent.getPackage() != null) {
                packageName = intent.getPackage();
            } else if (intent.getComponent() != null) {
                packageName = intent.getComponent().getPackageName();
            }
            launchPackage = packageName;
            launchComponent = launchComponent2;
            launchIntent = launchIntent2;
        } else {
            launchComponent = null;
            launchIntent = null;
        }
        if (!BGACTIVITY_WHITELIST.contains(launchComponent) && realCallingUid != 0 && realCallingUid != 2000) {
            VSlog.d(TAG, "reportActivityBgstart intent:" + intent + ",isPendingintent:" + isPendingintent + ",callingPackage:" + callingPackage + ",reason:" + allowedBgActivityReason);
            if (isPendingintent) {
                bringUpPackage = AppGlobals.getPackageManager().getNameForUid(realCallingUid);
            } else {
                bringUpPackage = callingPackage;
            }
            boolean screenStatus = this.mVivoService.isSleepingLocked();
            ((SystemAutoRecoverManagerInternal) LocalServices.getService(SystemAutoRecoverManagerInternal.class)).reportActivityBgstart(bringUpPackage, launchPackage, launchComponent, topComponent, launchIntent, screenStatus, isPendingintent, allowedBgActivityReason);
        }
    }

    public ActivityRecord getInterceptedResultRecord() {
        return VivoSoftwareLock.getInterceptedResultRecord();
    }

    public ActivityRecord getInterceptedSourceRecord() {
        return VivoSoftwareLock.getInterceptedSourceRecord();
    }

    public void setInterceptedSourceRecord(ActivityRecord a) {
        VivoSoftwareLock.setInterceptedSourceRecord(a);
    }

    public IBinder getInterceptedResultTo() {
        return VivoSoftwareLock.getInterceptedResultTo();
    }

    public String getInterceptedResultWho() {
        return VivoSoftwareLock.getInterceptedResultWho();
    }

    public int getInterceptedRequestCode() {
        return VivoSoftwareLock.getInterceptedRequestCode();
    }

    public int getInterceptedCallingUid() {
        return VivoSoftwareLock.getInterceptedCallingUid();
    }

    public void setInterceptedCallingUid(int uid) {
        VivoSoftwareLock.setInterceptedCallingUid(uid);
    }

    public void setInterceptedResultValue(ActivityRecord resultRecord, IBinder resultTo, String resultWho, int requestcode) {
        if (VivoSoftwareLock.isSecureController) {
            VivoSoftwareLock.setInterceptedResultValue(resultRecord, resultTo, resultWho, requestcode);
        }
    }

    public boolean checkStartFormSoftwareLock(Intent intent, ActivityInfo aInfo) {
        if ((intent.getFlags() & Integer.MIN_VALUE) != 0) {
            return true;
        }
        return false;
    }

    public Intent getWatchIntent(Intent intent) {
        if (VivoSoftwareLock.isSecureController) {
            Intent watchIntent = (Intent) intent.clone();
            return watchIntent;
        }
        Intent watchIntent2 = intent.cloneFilter();
        return watchIntent2;
    }

    public NeededUriGrants getInterceptedNeededUriGrants() {
        return this.mVivoSoftwareLock.getInterceptedNeededUriGrants();
    }

    public void setInterceptedNeededUriGrants(NeededUriGrants neededUriGrants) {
        VivoSoftwareLock.setInterceptedNeededUriGrants(neededUriGrants);
    }

    public void setInterceptedCallingPackage(String callingPackage) {
        VivoSoftwareLock.setInterceptedCallingPackage(callingPackage);
    }

    public String getInterceptedCallingPackage() {
        return this.mVivoSoftwareLock.getInterceptedCallingPackage();
    }

    public boolean isInterceptedRecordEnable() {
        return VivoSoftwareLock.isInterceptedRecordEnable();
    }

    public void setInterceptedRecord(boolean enable) {
        VivoSoftwareLock.setInterceptedRecord(enable);
    }

    private int getSameActivityCountInTask(ActivityRecord startingActivity) {
        int count = 0;
        if (startingActivity == null || startingActivity.mActivityComponent == null || startingActivity.getTask() == null) {
            return 1;
        }
        for (int i = 0; i < startingActivity.getTask().getChildCount(); i++) {
            ActivityRecord activityRecord = startingActivity.getTask().getChildAt(i).asActivityRecord();
            if (activityRecord != null && activityRecord.mActivityComponent.equals(startingActivity.mActivityComponent)) {
                count++;
            }
        }
        return count;
    }

    private int getSameFinishingActivityCountInTask(ActivityRecord startingActivity) {
        int count = 0;
        if (startingActivity == null || startingActivity.mActivityComponent == null || startingActivity.getTask() == null) {
            if (startingActivity == null) {
                VSlog.d(TAG, "getSameFinishingActivityCountInTask startingActivity is null");
                return 1;
            }
            VSlog.d(TAG, "mActivityComponent : " + startingActivity.mActivityComponent + " task:" + startingActivity.getTask());
            return 1;
        }
        for (int i = 0; i < startingActivity.getTask().getChildCount(); i++) {
            ActivityRecord activityRecord = startingActivity.getTask().getChildAt(i).asActivityRecord();
            if (activityRecord != null && activityRecord.finishing && activityRecord.mActivityComponent.equals(startingActivity.mActivityComponent)) {
                count++;
            }
        }
        return count;
    }

    private boolean packageInWhiteList(ActivityRecord startingActivity) {
        if ("com.tencent.mm".equals(startingActivity.packageName) && !isTooManyActivitiesRestricted(startingActivity)) {
            return true;
        }
        return false;
    }

    private boolean isTooManyActivitiesRestricted(ActivityRecord startingActivity) {
        String shortComponent = startingActivity != null ? startingActivity.mActivityComponent.flattenToShortString() : null;
        if (AmsConfigManager.getInstance().getTooManyActivitiesRestrictedList().contains(shortComponent)) {
            return true;
        }
        return false;
    }

    public int shouldAbortWhenTooManyActivitiesInTask(ActivityRecord startingActivity, ActivityOptions activityOption) {
        if (!this.mVivoService.mAmInternal.isInActivityNumControl()) {
            VSlog.d(TAG, "isInActivityNumControl false ");
            return 0;
        }
        if (packageInWhiteList(startingActivity)) {
            return 0;
        }
        Task taskRecord = startingActivity.getTask();
        if (taskRecord != null && taskRecord.getChildCount() >= 20) {
            VSlog.d(TAG, "too many activities in task: " + taskRecord);
        }
        if (taskRecord == null || taskRecord.getChildCount() < this.mVivoService.mAmInternal.getMaxActiviesInTask() || getSameActivityCountInTask(startingActivity) < this.mVivoService.mAmInternal.getMaxSameActivitiesInTask()) {
            return 0;
        }
        VSlog.d(TAG, "too many activities in one task, clear task");
        taskRecord.performClearTaskForReuse(true);
        ActivityOptions.abort(activityOption);
        return 102;
    }

    /* JADX WARN: Can't wrap try/catch for region: R(9:(9:103|5|(2:98|7)(1:12)|13|(1:15)(1:17)|18|(2:22|(1:24))|25|26)|(1:100)|(2:28|(19:30|105|31|32|(2:101|34)|38|39|40|(1:58)(7:42|(1:44)(1:45)|46|(1:52)|53|(1:55)(1:56)|57)|59|(1:65)|66|(1:68)|69|(1:73)|74|107|86|97)(1:77))(1:78)|(1:80)|81|(2:83|84)(1:85)|107|86|97) */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public boolean checkVivoController(android.content.Intent r21, int r22, java.lang.String r23, android.app.ActivityOptions r24, com.android.server.wm.ActivityRecord r25, android.os.IBinder r26, java.lang.String r27, int r28, int r29, boolean r30, com.android.server.wm.ActivityRecord r31, java.lang.String r32) {
        /*
            Method dump skipped, instructions count: 440
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.wm.VivoActivityStarterImpl.checkVivoController(android.content.Intent, int, java.lang.String, android.app.ActivityOptions, com.android.server.wm.ActivityRecord, android.os.IBinder, java.lang.String, int, int, boolean, com.android.server.wm.ActivityRecord, java.lang.String):boolean");
    }

    public boolean canFlipExScreenShow(int displayId) {
        if (displayId == 1) {
            TaskDisplayArea displayArea = this.mVivoService.mRootWindowContainer.getDisplayContent(displayId).getDefaultTaskDisplayArea();
            int home_index = -1;
            int sub_index = -1;
            int index = displayArea.getChildCount() - 1;
            while (true) {
                if (index < 0) {
                    break;
                }
                WindowContainer child = displayArea.getChildAt(index);
                Task tr = child.asTask();
                if (tr != null) {
                    if (tr.isActivityTypeHome()) {
                        home_index = index;
                        break;
                    }
                    if (tr.realActivity != null && "cn.pashiguoke.subscreen".equals(tr.realActivity.getPackageName())) {
                        sub_index = index;
                        break;
                    }
                }
                index--;
            }
            if (sub_index > home_index) {
                return true;
            }
            return false;
        }
        return false;
    }

    public void overrideIntentFlagForMultiLandscape(ActivityRecord next, ActivityRecord sourceRecord, ActivityOptions options) {
        if (sourceRecord != null && VivoMultiLandsWindowService.getInstance(sourceRecord.getDisplayId()) != null) {
            VivoMultiLandsWindowService.getInstance(sourceRecord.getDisplayId()).overrideIntentFlagForMultiLandscape(next, sourceRecord, options);
        }
    }

    public void overrideIntentForMultiLandscape(ActivityRecord source, ActivityRecord topFocused, ActivityRecord next, Task reusedTask, boolean isNewTask, Task mReuseTask, ActivityOptions options) {
        VivoMultiLandsWindowService mlService;
        ActivityRecord reusedActivity;
        boolean useSource = source != null && (!source.finishing || (source.finishing && topFocused == null));
        ActivityRecord focus = useSource ? source : topFocused;
        if (focus == null || (mlService = VivoMultiLandsWindowService.getInstance(focus.getDisplayId())) == null) {
            return;
        }
        if (topFocused != null && topFocused.inVivoMagicWindowingMode() && (mlService.isUnAssociation(topFocused) || topFocused.isFullScreenActivityForMultiLandscape(topFocused))) {
            focus = topFocused;
        }
        boolean inVivoMultiTask = (reusedTask == null || reusedTask.getRootTask() == null || !reusedTask.getRootTask().inVivoMultiTaskWindowingMode()) ? false : true;
        if (inVivoMultiTask && !useSource && !isNewTask) {
            focus.getTask();
        }
        if (reusedTask == null) {
            reusedActivity = null;
        } else {
            ActivityRecord reusedActivity2 = reusedTask.getTopMostActivity();
            reusedActivity = reusedActivity2;
        }
        boolean isCreateNewTask = isNewTask && mReuseTask == null;
        mlService.overrideIntentForMultiLandscape(focus, next, reusedActivity, isCreateNewTask, options);
    }

    public boolean isStartAbortedForMultilands(ActivityRecord focus, ActivityRecord next, boolean newTask) {
        int displayId = this.mActivityStarter.mPreferredTaskDisplayArea != null ? this.mActivityStarter.mPreferredTaskDisplayArea.getDisplayId() : -1;
        if (VivoMultiLandsWindowService.getInstance(displayId) != null) {
            return VivoMultiLandsWindowService.getInstance(displayId).isStartAbortedForMultilands(focus, next, newTask);
        }
        return false;
    }

    public boolean checkTaskIntentForMultiLandscape(Task targetTask, ActivityRecord targetTaskTop, ActivityRecord startActivity) {
        if (targetTask != null && VivoMultiLandsWindowService.getInstance(targetTask.getDisplayId()) != null) {
            return VivoMultiLandsWindowService.getInstance(targetTask.getDisplayId()).checkTaskIntentForMultiLandscape(targetTask, targetTaskTop, startActivity);
        }
        return false;
    }

    private void reportActivityInVivoFreeformData(String sharePkgName, String pkgName, String shareType) {
        HashMap<String, String> params = new HashMap<>();
        params.put("uuid", UUID.randomUUID().toString());
        params.put("share_pkgname", sharePkgName);
        params.put("pkgname", pkgName);
        params.put("share_type", shareType);
        if (ActivityTaskManagerDebugConfig.DEBUG_ROOT_TASK) {
            VSlog.d(TAG, "reportActivityInVivoFreeformData:" + params);
        }
        EventTransfer.getInstance().singleEvent("F752", "F752|10001", System.currentTimeMillis(), 0L, params);
    }

    public boolean startActivityInVivoFreeform(ActivityRecord activityRecord, ActivityRecord sourceRecord, int flag) {
        String componentName = activityRecord != null ? activityRecord.intent.getComponent().flattenToShortString() : "";
        String launchedFromPackage = sourceRecord != null ? sourceRecord.packageName : activityRecord != null ? activityRecord.launchedFromPackage : "";
        String sourceComponentName = sourceRecord != null ? sourceRecord.intent.getComponent().flattenToShortString() : "";
        String sourceLaunchedFromPackage = sourceRecord != null ? sourceRecord.launchedFromPackage : "";
        boolean caller = "caller".equals(AmsConfigManager.getInstance().getAppFreeformType(launchedFromPackage));
        String type = AmsConfigManager.getInstance().getAppFreeformType(componentName);
        String data = AmsConfigManager.getInstance().getAppFreeformData(type);
        VSlog.d(TAG, "startActivityInVivoFreeform sourceComponentName:" + sourceComponentName + ", componentName:" + componentName + ", launchedFromPackage:" + launchedFromPackage + ", type=" + type + ", data=" + data + ", caller=" + caller);
        if (this.mVivoService.isAuthorizedLoginFreeFormEnable()) {
            if (caller && type != null) {
                reportActivityInVivoFreeformData(launchedFromPackage, activityRecord.packageName, data);
                return true;
            }
            if (type != null && sourceComponentName.contains("com.vivo.doubleinstance/.DoubleAppResolverActivity") && "caller".equals(AmsConfigManager.getInstance().getAppFreeformType(sourceLaunchedFromPackage))) {
                reportActivityInVivoFreeformData(launchedFromPackage, activityRecord.packageName, data);
                return true;
            }
            if ((flag & Integer.MIN_VALUE) != 0 && type != null && "caller".equals(AmsConfigManager.getInstance().getAppFreeformType(this.mVivoService.launchAppResolverPackage))) {
                reportActivityInVivoFreeformData(this.mVivoService.launchAppResolverPackage, activityRecord.packageName, data);
                return true;
            }
            if (caller && (componentName.contains("com.tencent.msdk.weixin.qrcode.WXQrCodeActivity") || componentName.contains("com.tencent.gcloud.msdk.qrcode.WXQrCodeActivity"))) {
                this.mVivoService.mH.post(new Runnable() { // from class: com.android.server.wm.VivoActivityStarterImpl$$ExternalSyntheticLambda3
                    @Override // java.lang.Runnable
                    public final void run() {
                        this.f$0.lambda$startActivityInVivoFreeform$1();
                    }
                });
                VSlog.d(TAG, "Small window mode does not support this scenario." + activityRecord);
                return false;
            }
            if (sourceComponentName.contains("com.miHoYo.Yuanshen/com.mihoyo.sdk.payplatform.cashier.view.ActivityCashierContainer")) {
                if (type == null && !componentName.contains("DoubleAppResolverActivity")) {
                    this.mVivoService.mH.post(new Runnable() { // from class: com.android.server.wm.VivoActivityStarterImpl$$ExternalSyntheticLambda4
                        @Override // java.lang.Runnable
                        public final void run() {
                            this.f$0.lambda$startActivityInVivoFreeform$2();
                        }
                    });
                    VSlog.d(TAG, "Small window mode does not support this scenario" + activityRecord);
                    return false;
                }
                if (type != null) {
                    reportActivityInVivoFreeformData(launchedFromPackage, activityRecord.packageName, data);
                    return true;
                }
            }
        } else if (("foldable".equals(FtDeviceInfo.getDeviceType()) || "tablet".equals(FtDeviceInfo.getDeviceType())) && sourceRecord != null && sourceRecord.inVivoFreeformWindowingMode() && !launchedFromPackage.equals("com.tencent.mobileqq") && "com.tencent.mobileqq/.activity.JumpActivity".equals(componentName) && (flag & 268435456) == 0) {
            return true;
        }
        if (ActivityTaskManagerDebugConfig.DEBUG_ROOT_TASK) {
            VSlog.d(TAG, "The Activity not allow in VivoFreeform. AuthorizedLoginFreeFormEnable=" + this.mVivoService.isAuthorizedLoginFreeFormEnable() + ",componentName=" + componentName + ",launchedFromPackage=" + launchedFromPackage + ",sourceComponentName=" + sourceComponentName + ",sourceLaunchedFromPackage=" + sourceLaunchedFromPackage + ",launchAppResolverPackage=" + this.mVivoService.launchAppResolverPackage + ",appFreeformWhiteMap=" + AmsConfigManager.getInstance().getAppFreeformWhiteMap() + ",appFreeformTypeWhiteMap=" + AmsConfigManager.getInstance().getAppFreeformDataMap());
        }
        return false;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$startActivityInVivoFreeform$1() {
        Toast.makeText(this.mContext, 51249224, 0).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$startActivityInVivoFreeform$2() {
        Toast.makeText(this.mContext, 51249224, 0).show();
    }

    public void setVivoActivityControllerTimeout() {
        VivoAmsUtils.setVivoActivityControllerTimeout();
    }

    public void cancelVivoActivityControllerTimeout() {
        VivoAmsUtils.cancelVivoActivityControllerTimeout();
    }

    public boolean ignoreUseActivityControllerToIntercept(ActivityOptions checkedOptions, Intent intent) {
        if (this.mVivoService.isVivoFreeformValid() && checkedOptions != null && 106 == checkedOptions.getLaunchWindowingMode()) {
            boolean ignore = false;
            if (intent != null && intent.toString().contains("SOFTWARE_LOCK_PASSWORD")) {
                if (!FtBuild.isOverSeas()) {
                    checkedOptions.setLaunchWindowingMode(0);
                    checkedOptions.setLaunchBounds(new Rect(0, 0, 0, 0));
                }
                ignore = true;
            }
            this.mVivoService.setIgnoreResetForAppLock(ignore);
            return true;
        }
        this.mVivoService.setIgnoreResetForAppLock(false);
        return false;
    }

    public void setLaunchModeForPasswordActivityInFreeform(Intent intent, ResolveInfo rInfo, ActivityInfo aInfo) {
        if (this.mVivoService.isVivoFreeformValid() && intent != null && intent.toString().contains("com.android.settings/com.vivo.settings.secret.PasswordActivity") && rInfo != null && rInfo.activityInfo != null && aInfo != null && rInfo.activityInfo.launchMode == 0) {
            rInfo.activityInfo.launchMode = 2;
            aInfo.launchMode = 2;
        }
    }

    public boolean toggleToVivoFreeformIfNeed(ActivityOptions options, ActivityRecord r) {
        boolean forceToggle;
        if (options != null && 106 == options.getLaunchWindowingMode() && options.getVivoFreeformStartInfo() != null) {
            int pendingType = options.getVivoFreeformStartInfo().getInt("pending_type", -1);
            if (pendingType != VivoFreeformTask.Type.NORMAL.ordinal()) {
                return false;
            }
            Task topFullScreenTask = VivoFreeformUtils.getTopFullScreenTask(this.mVivoService);
            if (topFullScreenTask != null && topFullScreenTask.isActivityTypeHome()) {
                VSlog.d(TAG, "topFullScreenTask is ActivityTypeHome when toggleToFreeform , we need cancel and clear options");
                return false;
            }
            ActivityRecord top = topFullScreenTask != null ? topFullScreenTask.getTopResumedActivity() : null;
            if (r == null || r.mActivityComponent == null || top == null || top.mActivityComponent == null || ((!"com.android.notes.EditWidget".equals(r.mActivityComponent.getClassName()) || !"com.android.notes.Notes".equals(top.mActivityComponent.getClassName())) && (!"com.vivo.notes.EditWidget".equals(r.mActivityComponent.getClassName()) || !"com.vivo.notes.Notes".equals(top.mActivityComponent.getClassName())))) {
                forceToggle = false;
            } else {
                forceToggle = true;
            }
            if (top == null || top.mActivityComponent == null || top.getRootTask() == null || top.getRootTask().getDisplayContent() == null || top.getRootTask().getDisplayContent().getDisplayInfo() == null || ((!top.mActivityComponent.equals(r.mActivityComponent) && (top.getTask() == null || top.getTask().getBaseIntent() == null || top.getTask().getBaseIntent().getComponent() == null || (!top.getTask().getBaseIntent().getComponent().equals(r.mActivityComponent) && ((r.intent == null || !top.getTask().getBaseIntent().getComponent().equals(r.intent.getComponent())) && !forceToggle)))) || top.mUserId != r.mUserId || top.inVivoFreeformWindowingMode() || top.getTask().inSplitScreenWindowingMode() || "com.vivo.calculator.ExchangeActivity".equals(top.mActivityComponent.getClassName()))) {
                return false;
            }
            if ((this.mActivityStarter.mLaunchFlags & VivoLcmBrightnessController.SCENE_WALLPAPER_BBQ) != 0 && r.mActivityComponent != null && "com.tencent.mm/.ui.LauncherUI".equals(r.mActivityComponent.flattenToShortString())) {
                return false;
            }
            if ("com.tencent.mm/.plugin.voip.ui.VideoActivity".equals(top.mActivityComponent.flattenToShortString())) {
                top.setIgnoreRelaunch(true);
            }
            if (top.inFoldRatioWindowingMode()) {
                top.getTask().setTogglingState(true);
            }
            top.getTask().getVivoInjectInstance().setVivoFreeformStartInfo(options.getVivoFreeformStartInfo());
            top.getTask().mLastNonFullscreenBounds = options.getLaunchBounds();
            top.setWindowingMode(0);
            IBinder token = top.appToken;
            VivoFreeformWindowManager.getInstance().toggleVivoFreeformMode(token);
            if (top.getTask().getTogglingState()) {
                top.getTask().setTogglingState(false);
            }
            if (FtBuild.isOverSeas()) {
                top.getTask().updateDimsForVivoFreeform();
            }
            TaskDisplayArea taskDisplayArea = top.getTask().getTaskDisplayArea();
            if (taskDisplayArea != null) {
                taskDisplayArea.updateVivoFreeformTaskInfo(top.getTask(), options.getVivoFreeformStartInfo());
            }
            return true;
        }
        return false;
    }

    public void verifyBoundsAndSetPasswordRotateState(ActivityOptions options, ActivityRecord r) throws Resources.NotFoundException {
        if (FtBuild.getRomVersion() >= 13.0f) {
            return;
        }
        DisplayContent displayContent = this.mVivoService.mRootWindowContainer.getTopFocusedDisplayContent();
        if (r != null && r.isPasswordActivity() && displayContent != null) {
            int orientation = this.mVivoService.getDisplayRotation(displayContent);
            if (orientation == 3) {
                mIsPasswordAndRotated_270 = true;
                mIsPasswordAndRotated_90 = false;
                return;
            } else if (orientation == 1) {
                mIsPasswordAndRotated_270 = false;
                mIsPasswordAndRotated_90 = true;
                return;
            } else {
                mIsPasswordAndRotated_270 = false;
                mIsPasswordAndRotated_90 = false;
                return;
            }
        }
        if (options != null && 106 == options.getLaunchWindowingMode()) {
            if (mIsPasswordAndRotated_270 || mIsPasswordAndRotated_90) {
                verifyFreeformBounds(options);
                return;
            }
            return;
        }
        mIsPasswordAndRotated_270 = false;
        mIsPasswordAndRotated_90 = false;
    }

    private boolean isStatusBarVisible(Context ctx) {
        return Settings.System.getInt(ctx.getContentResolver(), "vivo_fullscreen_flag", 0) == 0;
    }

    private void verifyFreeformBounds(ActivityOptions opt) throws Resources.NotFoundException {
        Rect targetFreeformTaskBounds;
        if (opt != null && (targetFreeformTaskBounds = opt.getLaunchBounds()) != null) {
            DisplayInfo displayInfo = this.mVivoService.mWindowManager.getDefaultDisplayContentLocked().getDisplayInfo();
            Rect curFreeformSize = new Rect(targetFreeformTaskBounds);
            this.mVivoService.mWindowManager.scaleToDisplayBounds(curFreeformSize, (Task) null);
            int left = curFreeformSize.left;
            int top = curFreeformSize.top;
            int middleX = (curFreeformSize.width() / 2) + left;
            int middleY = (curFreeformSize.height() / 2) + top;
            int rotatedMiddleX = 0;
            int rotatedMiddleY = 0;
            if (mIsPasswordAndRotated_270) {
                rotatedMiddleX = middleY;
                rotatedMiddleY = displayInfo.logicalHeight - middleX;
                mIsPasswordAndRotated_270 = false;
            } else if (mIsPasswordAndRotated_90) {
                rotatedMiddleX = displayInfo.logicalWidth - middleY;
                rotatedMiddleY = middleX;
                mIsPasswordAndRotated_90 = false;
            }
            if (rotatedMiddleX == 0 && rotatedMiddleY == 0) {
                return;
            }
            int rotatedLeft = rotatedMiddleX - (curFreeformSize.width() / 2);
            int rotatedTop = rotatedMiddleY - (curFreeformSize.height() / 2);
            if (rotatedLeft < 0) {
                rotatedLeft = 0;
            }
            if (curFreeformSize.width() + rotatedLeft > displayInfo.logicalWidth) {
                rotatedLeft = displayInfo.logicalWidth - curFreeformSize.width();
            }
            if (curFreeformSize.height() + rotatedTop > displayInfo.logicalHeight) {
                rotatedTop = displayInfo.logicalHeight - curFreeformSize.height();
            }
            int navHeight = 0;
            if (this.mVivoService.mWindowManager != null && VivoFreeformWindowManager.getInstance().isNavigationbarVisible()) {
                DisplayContent displayContent = this.mVivoService.mRootWindowContainer != null ? this.mVivoService.mRootWindowContainer.getTopFocusedDisplayContent() : null;
                if (displayContent != null) {
                    DisplayPolicy displayPolicy = displayContent.getDisplayPolicy();
                    displayContent.getRotation();
                    WindowState navigationBar = displayPolicy != null ? displayPolicy.getNavigationBar() : null;
                    if (navigationBar != null && this.mVivoService.mWindowManager.mPolicy != null) {
                        navHeight = navigationBar.getAttrs().height;
                    }
                }
            }
            int rotatedTop2 = rotatedTop - navHeight;
            int statusBarHeight = 0;
            if (isStatusBarVisible(this.mContext)) {
                statusBarHeight = this.mContext.getResources().getDimensionPixelSize(R.dimen.text_size_body_2_material);
            }
            if (rotatedTop2 < statusBarHeight) {
                rotatedTop2 = statusBarHeight;
            }
            curFreeformSize.set(rotatedLeft, rotatedTop2, targetFreeformTaskBounds.width() + rotatedLeft, targetFreeformTaskBounds.height() + rotatedTop2);
            opt.setLaunchBounds(curFreeformSize);
        }
    }

    public boolean preventStartHomeForVivoFreeform(ActivityRecord r, ActivityRecord sourceRecord) {
        return false;
    }

    public void startActivityUncheckedInVivoFreeform(ActivityRecord sourceRecord, ActivityRecord startActivity, Intent intent, ActivityOptions options) {
        boolean inVivoFreeform = this.mVivoService.isVivoFreeformValid() && this.mVivoService.isInVivoFreeform();
        if (!inVivoFreeform || startActivity == null) {
            return;
        }
        Task freeformTask = this.mVivoService.mRootWindowContainer.getTopVivoFreeformTask();
        TaskDisplayArea taskDisplayArea = freeformTask != null ? freeformTask.getDisplayArea() : null;
        if (freeformTask == null || taskDisplayArea == null) {
            return;
        }
        String freeformAction = intent.getStringExtra("chang_freeform_status");
        if ("exit_freeform".equals(freeformAction) && options.getLaunchDisplayId() != 0) {
            VSlog.d(TAG, "exitVivoFreeformTaskForKeyguard");
            taskDisplayArea.exitVivoFreeformTaskForKeyguard(startActivity.packageName, freeformAction);
        }
        if (this.mVivoService.mWindowManager.isKeyguardLocked()) {
            ActivityRecord freeformTopActivity = this.mVivoSupervisor.getFreeformTopActivity();
            boolean isFromKeyguard = intent.getBooleanExtra("exitVivoFreeformTaskForKeyguard", false);
            VSlog.d(TAG, "freeformTask = " + freeformTask + ", freeformTopActivity = " + freeformTopActivity + ", isFromKeyguard = " + isFromKeyguard);
            if (isFromKeyguard && startActivity.mUserId == freeformTopActivity.mUserId) {
                taskDisplayArea.exitVivoFreeformTaskForKeyguard(startActivity.packageName, (String) null);
            }
            if ((freeformTopActivity == null || !freeformTopActivity.packageName.equals(startActivity.packageName)) && !intent.hasCategory("android.intent.category.HOME") && !startActivity.isPasswordActivity()) {
                taskDisplayArea.exitAllVisibleVivoFreeformTasks(false);
            }
        }
        if (intent.hasCategory("android.intent.category.HOME") && !this.mVivoService.isMultiDisplayPhone() && taskDisplayArea.hasPipVivoFreeformTask()) {
            taskDisplayArea.exitAllPipVivoFreeformTasks(false);
        }
        ActivityRecord homeActivity = taskDisplayArea.getHomeActivity();
        ActivityRecord freeformTop = freeformTask.topRunningActivityLocked();
        int pendingType = -1;
        if (options != null && options.getVivoFreeformStartInfo() != null) {
            pendingType = options.getVivoFreeformStartInfo().getInt("pending_type", -1);
        }
        this.mVivoService.setIsStartingRecentOnHome(false);
        if (pendingType == VivoFreeformTask.Type.NORMAL.ordinal() && homeActivity != null && homeActivity.nowVisible && freeformTop != null && freeformTop.nowVisible && startActivity.isActivityTypeRecents()) {
            this.mVivoService.setIsStartingRecentOnHome(true);
        }
        if (freeformTop != null && freeformTop.nowVisible && startActivity.isActivityTypeRecents()) {
            this.mVivoService.mWindowManager.setStartingRecent(true);
        }
        if (intent.hasCategory("android.intent.category.HOME")) {
            this.mVivoService.mWindowManager.setStartingRecentBreakAdjust(false);
        }
        if (startActivity.isEmergentActivity()) {
            this.mVivoService.setIsStartingEmergent(true);
        }
    }

    public void setStartPasswordOnHomeIfNeed(ActivityRecord startActivity, ActivityOptions options) {
        int pendingType = -1;
        if (options != null && options.getVivoFreeformStartInfo() != null) {
            pendingType = options.getVivoFreeformStartInfo().getInt("pending_type", -1);
        }
        if (pendingType == VivoFreeformTask.Type.NORMAL.ordinal() && startActivity.isPasswordActivity()) {
            TaskDisplayArea taskDisplayArea = this.mVivoSupervisor.mRootWindowContainer.getDefaultTaskDisplayArea();
            ActivityRecord homeActivity = taskDisplayArea != null ? taskDisplayArea.getHomeActivity() : null;
            if (homeActivity != null && homeActivity.nowVisible) {
                this.mVivoService.setIsStartingPasswordOnHome(true);
            }
        }
    }

    public void getTopFullscreenTask() {
        Task freeformTask;
        this.preTopFullscreenTask = null;
        if (this.mVivoService.isVivoFreeformValid() && this.mVivoService.isInVivoFreeform() && (freeformTask = this.mVivoService.mRootWindowContainer.getTopVivoFreeformTask()) != null && freeformTask.getDisplayArea() != null) {
            this.preTopFullscreenTask = freeformTask.getDisplayArea().getRootTask(1, 1);
        }
    }

    public boolean ignoreResetTaskIntentFlagInVivoFreeform(ActivityRecord startActivity) {
        if (this.mVivoService.mWindowManager.isVivoFreeformFeatureSupport() && this.mVivoService.isInVivoFreeform() && startActivity.getWindowingMode() == 106) {
            VSlog.d(TAG, "ignoreResetTaskIntentFlagInVivoFreeform startActivity = " + startActivity);
            return true;
        }
        return false;
    }

    public void setLaunchFlagForPasswordInFreeform(ActivityRecord startActivity) {
        if (this.mVivoService.isVivoFreeformValid() && startActivity.isPasswordActivity() && (this.mActivityStarter.mLaunchFlags & VivoLcmBrightnessController.SCENE_WALLPAPER_BBQ) != 0) {
            this.mActivityStarter.mLaunchFlags &= -67108865;
        }
    }

    public void updateLastNonFullscreenBoundsForVivoFreeform(Task targetTask, int preferredWindowingMode, ActivityOptions options, ActivityRecord sourceRecord) {
        if (options != null && ((preferredWindowingMode == 106 || options.getLaunchWindowingMode() == 106) && targetTask != null)) {
            Rect restBounds = options.getLaunchBounds();
            if (restBounds != null && !restBounds.isEmpty()) {
                Rect requestOverrideBound = new Rect();
                targetTask.getRequestedOverrideBounds(requestOverrideBound);
                if (!requestOverrideBound.isEmpty() && !requestOverrideBound.equals(restBounds)) {
                    targetTask.getRequestedOverrideConfiguration().windowConfiguration.setBounds(restBounds);
                }
                targetTask.mLastNonFullscreenBounds = new Rect(restBounds);
            } else if (sourceRecord != null && sourceRecord.inVivoFreeformWindowingMode() && (targetTask.mLastNonFullscreenBounds == null || targetTask.mLastNonFullscreenBounds.isEmpty())) {
                targetTask.mLastNonFullscreenBounds = new Rect(sourceRecord.getBounds());
            }
        } else if ((options == null || options.getLaunchBounds() == null || options.getLaunchBounds().isEmpty()) && targetTask != null && preferredWindowingMode == 106 && sourceRecord != null && sourceRecord.inVivoFreeformWindowingMode()) {
            targetTask.mLastNonFullscreenBounds = new Rect(sourceRecord.getBounds());
        }
        Bundle freeformStartInfo = options != null ? options.getVivoFreeformStartInfo() : null;
        if (freeformStartInfo != null) {
            String entrance = freeformStartInfo.getString("entrance_way");
            float pendingScale = freeformStartInfo.getFloat("pending_scale", -1.0f);
            if (VivoFreeformTaskInfo.fromThirdCalling(entrance) && targetTask != null && targetTask.getDisplayArea() != null) {
                VivoFreeformWindowManager.getInstance().getVivoFreeformTaskController().updateVivoFreeformTaskScale(targetTask, pendingScale);
            }
        }
    }

    public void checkAndExitFreeformModeIfNeeded(Task targetRootTask, ActivityRecord startActivity) {
        boolean inVivoFreeform = this.mVivoService.mWindowManager.isVivoFreeformFeatureSupport() && this.mVivoService.isInVivoFreeform();
        Task rootTask = this.mVivoService.mRootWindowContainer != null ? this.mVivoService.mRootWindowContainer.getRootTask(106, 0) : null;
        if ((!inVivoFreeform && rootTask == null) || targetRootTask == null || startActivity == null) {
            return;
        }
        if (targetRootTask.getWindowingMode() == 1 && targetRootTask != this.preTopFullscreenTask && this.preTopFullscreenTask != null && !startActivity.isEmergentActivity()) {
            Task freeformTask = this.mVivoSupervisor.mRootWindowContainer.getTopVivoFreeformTask();
            if (freeformTask == null && (freeformTask = rootTask) != null) {
                VivoFreeformWindowManager.getInstance().getVivoFreeformTaskController().addVivoFreeformRootTask(freeformTask);
            }
            DisplayContent displayContent = targetRootTask.getDisplayContent();
            boolean targetTaskInSecondDisplay = false;
            if (this.mVivoService.isMultiDisplayPhone() && displayContent != null && displayContent.mDisplayId != 0) {
                targetTaskInSecondDisplay = true;
            }
            if (freeformTask != null && freeformTask.getDisplayArea() != null && freeformTask.getDisplayArea() == targetRootTask.getDisplayArea() && !targetTaskInSecondDisplay && freeformTask.getDisplayArea().hasPipVivoFreeformTask() && !startActivity.isPasswordActivity() && freeformTask.getVivoFreeFormTaskStartMode() == -1) {
                freeformTask.getDisplayArea().exitAllPipVivoFreeformTasks(false);
            }
        }
        if (startActivity.getVivoFreeFormStartMode() != -1 && targetRootTask == rootTask) {
            targetRootTask.setVivoFreeFormTaskStartMode(startActivity.getVivoFreeFormStartMode());
        }
    }

    public int processSpecialActivitiesInFreeform(ActivityRecord r, ActivityRecord top, ActivityRecord startActivity, ActivityOptions options) {
        boolean inVivoFreeform = this.mVivoService.isVivoFreeformValid() && this.mVivoService.isInVivoFreeform();
        if (!inVivoFreeform) {
            return -1;
        }
        String startActivityName = null;
        String topActivityName = (top == null || top.mActivityComponent == null) ? null : top.mActivityComponent.flattenToShortString();
        if (r != null && r.mActivityComponent != null) {
            startActivityName = startActivity.mActivityComponent.flattenToShortString();
        }
        if ("com.tencent.mobileqq/.activity.QQLSActivity".equals(startActivityName) && ("com.android.settings/com.vivo.settings.secret.PasswordActivity".equals(topActivityName) || "com.android.settings/com.vivo.settings.secret.PasswordActivityUD".equals(topActivityName))) {
            return 2;
        }
        if ("com.tencent.mobileqq/.activity.RegisterGuideActivity".equals(startActivityName)) {
            this.mActivityStarter.mLaunchFlags &= -67108865;
        }
        int pendingType = -1;
        if (options != null && options.getVivoFreeformStartInfo() != null) {
            pendingType = options.getVivoFreeformStartInfo().getInt("pending_type", -1);
        }
        if (pendingType == VivoFreeformTask.Type.NORMAL.ordinal() && (startActivity.isPasswordActivity() || startActivity.isPasswordAuthenActivity())) {
            this.mVivoService.setIsStartingPassword(true);
        }
        if ((startActivity.isEmergentActivity() || startActivity.isPasswordAuthenActivity()) && !this.mVivoService.isStartingEmergent()) {
            this.mVivoService.setIsStartingEmergent(true);
        }
        return -1;
    }

    public boolean isSameActivityShowInFreeform(ActivityRecord startActivity) {
        String freeformTopName;
        if (!this.mVivoService.isVivoFreeformValid() || !this.mVivoService.isInVivoFreeform()) {
            return false;
        }
        Task freeFormTask = this.mVivoSupervisor.mRootWindowContainer.getTopVivoFreeformTask();
        String startActivityName = null;
        ActivityRecord freeformTop = freeFormTask != null ? freeFormTask.getTopNonFinishingActivity() : null;
        if (freeformTop == null || freeformTop.mActivityComponent == null) {
            freeformTopName = null;
        } else {
            freeformTopName = freeformTop.mActivityComponent.flattenToShortString();
        }
        if (startActivity.mActivityComponent != null) {
            startActivityName = startActivity.mActivityComponent.flattenToShortString();
        }
        if (startActivityName == null || !startActivityName.equals(freeformTopName) || startActivity.mUserId != freeformTop.mUserId || "com.eg.android.AlipayGphone/com.alipay.mobile.nebulax.integration.mpaas.activity.NebulaActivity$Main".equals(startActivityName) || startActivityName.endsWith("com.tencent.open.agent.PublicFragmentActivityForOpenSDK")) {
            return false;
        }
        return true;
    }

    public boolean bringFoundTaskToFrontInFreeform(Task launchTask, ActivityRecord startActivity, Task intentTask, boolean noAnimation, ActivityOptions options) {
        if (!this.mVivoService.isVivoFreeformValid() || !launchTask.inVivoFreeformWindowingMode()) {
            return false;
        }
        if (launchTask.hasChild(intentTask)) {
            launchTask.moveTaskToFront(intentTask, noAnimation, options, startActivity.appTimeTracker, true, "bringingFoundTaskToFront");
        } else if (launchTask.isLeafTask()) {
            if (launchTask.getDisplayArea() != null && intentTask.getDisplayArea() != null && launchTask.getDisplayArea() == intentTask.getDisplayArea()) {
                launchTask.getDisplayArea().positionChildAt(Integer.MAX_VALUE, intentTask, false);
            }
        } else {
            intentTask.reparent(launchTask, true, 0, true, true, "reparentTaskToTargetTask");
        }
        this.mActivityStarter.mMovedToFront = true;
        return true;
    }

    public boolean removeUnuseTask(Task launchRootTask, ActivityRecord intentActivity) {
        if (this.mVivoService.isVivoFreeformValid() && intentActivity.getRootTask() != null && intentActivity.getRootTask().inVivoFreeformWindowingMode() && launchRootTask != intentActivity.getRootTask()) {
            launchRootTask.removeIfPossible();
            return true;
        }
        return false;
    }

    public void exitFreeformWhenLockTask() {
        Task freeformTask;
        if (this.mVivoService.isVivoFreeformValid() && this.mVivoService.isInVivoFreeform() && this.mVivoService.getLockTaskController().getLockTaskModeState() == 2 && (freeformTask = this.mVivoService.mRootWindowContainer.getTopVivoFreeformTask()) != null && freeformTask.getDisplayArea() != null) {
            freeformTask.getDisplayArea().exitAllVisibleVivoFreeformTasks(false);
        }
    }

    public Task getLaunchRootTaskForVivoFreeform(ActivityRecord r, ActivityOptions aOptions) {
        Task freeFormTask;
        boolean inVivoFreeform = this.mVivoService.isVivoFreeformValid() && this.mVivoService.isInVivoFreeform();
        if (!inVivoFreeform || r.isActivityTypeRecents() || r.isActivityTypeHome() || (freeFormTask = this.mVivoSupervisor.mRootWindowContainer.getTopVivoFreeformTask()) == null) {
            return null;
        }
        VSlog.d(TAG, "[getLaunchRootTaskForVivoFreeform] r.getTask() = " + r.getTask() + ", r = " + r);
        if (r.getTask() != null) {
            if (r.getTask() == freeFormTask.getTopMostTask()) {
                return freeFormTask;
            }
        } else {
            String className = r.mActivityComponent != null ? r.mActivityComponent.flattenToShortString() : null;
            if ("com.tencent.mobileqq/com.tencent.av.ui.VChatActivity".equals(className) || "com.tencent.mobileqq/cooperation.qzone.QzoneFeedsPluginProxyActivity".equals(className) || "com.facebook.orca/com.facebook.rtc.activities.InCallActivity".equals(className) || "com.facebook.katana/com.facebook.notifications.permissions.AndroidTSystemDialogActivity".equals(className) || "com.facebook.orca/com.facebook.messaging.notify.permissions.AndroidTNotificationsPermissionDialogActivity".equals(className)) {
                String pkgName = r.mActivityComponent.getPackageName();
                String freeFormPkgName = null;
                Task freeformTopTask = freeFormTask.getTopMostTask();
                if (freeformTopTask != null && freeformTopTask.realActivity != null) {
                    freeFormPkgName = freeformTopTask.realActivity.getPackageName();
                }
                if (pkgName != null && pkgName.equals(freeFormPkgName) && r.mUserId == freeformTopTask.mUserId) {
                    return freeFormTask;
                }
            }
        }
        r.isPasswordActivity();
        return null;
    }

    public void changeTaskWindowModeIfNeed(ActivityRecord source, Task intentTask, LaunchParamsController.LaunchParams launchParams) {
        if (this.mVivoService.mWindowManager.isVivoFreeformFeatureSupport() && source != null && source.inVivoFreeformWindowingMode() && intentTask != null && intentTask.getTopNonFinishingActivity() != null) {
            TaskDisplayArea displayArea = intentTask.getDisplayArea();
            Task rootTask = intentTask.getRootTask();
            if (displayArea != null && rootTask != null && launchParams.hasWindowingMode() && launchParams.mWindowingMode != rootTask.getWindowingMode() && launchParams.mWindowingMode == 106) {
                Bundle bundle = new Bundle();
                this.mVivoService.exitCurrentFreeformTaskForTransitToNext(source, intentTask, launchParams, bundle);
                if (launchParams.mWindowingMode == 106) {
                    intentTask.getRootTask().mTransitionController.collect(intentTask.getRootTask());
                    rootTask.setWindowingMode(displayArea.validateWindowingMode(launchParams.mWindowingMode, this.mActivityStarter.mStartActivity, intentTask));
                    VSlog.i(TAG, "changeTaskWindowModeIfNeed " + bundle + "  " + rootTask);
                    if (rootTask.inVivoFreeformWindowingMode()) {
                        rootTask.setBounds(launchParams.mBounds);
                        float scale = bundle.getFloat("pending_scale", 1.0f);
                        Rect displayBounds = (Rect) bundle.getParcelable("vivofreeform_display_bounds", Rect.class);
                        VivoFreeformTaskInfo info = new VivoFreeformTaskInfo();
                        info.freeformScale = scale;
                        if (displayBounds != null) {
                            info.mDisplayBounds.set(displayBounds);
                        }
                        info.mTaskId = rootTask.mTaskId;
                        displayArea.updateVivoFreeformTaskInfo(rootTask, info);
                    }
                }
            }
        }
    }

    public ActivityOptions computeLaunchParamsForVivoFreeform(ActivityRecord r, ActivityRecord sourceRecord, Task targetTask, Task sourceRootTask, ActivityOptions options) {
        ActivityOptions options2;
        Task task;
        VivoFreeformTask sourceVivoFreeformTask;
        if (!isFreeformSupportApps(r)) {
            return options;
        }
        if (this.mVivoService.mWindowManager.isVivoFreeformFeatureSupport() && ((targetTask == null || ((sourceRecord == null || sourceRecord.finishing || options == null || options.getLaunchBounds() == null) && !targetTask.isVisible() && (targetTask.getWindowingMode() == 1 || targetTask.inVivoMagicWindowingMode()))) && ((sourceRootTask != null && sourceRootTask.inVivoFreeformWindowingMode()) || (sourceRecord != null && sourceRecord.inVivoFreeformWindowingMode())))) {
            if (options != null) {
                options2 = options;
            } else {
                options2 = ActivityOptions.makeBasic();
            }
            if (options2.getLaunchBounds() == null || options2.getLaunchBounds().isEmpty()) {
                Task rTask = r != null ? r.getTask() : null;
                TaskDisplayArea rTaskDisplayArea = rTask != null ? rTask.getTaskDisplayArea() : null;
                int specialModeType = rTaskDisplayArea != null ? rTaskDisplayArea.getSpecialVivoFreeformMode(rTask) : 0;
                if (sourceRecord != null && sourceRecord.inVivoFreeformWindowingMode()) {
                    Rect bounds = new Rect(sourceRecord.getBounds());
                    Bundle startInfo = new Bundle();
                    boolean requestLandScape = isLandScapeActivity(r);
                    boolean orientationChange = (bounds.width() > bounds.height() && !requestLandScape) || (bounds.width() < bounds.height() && requestLandScape);
                    if (r != null && !bounds.isEmpty() && orientationChange) {
                        Rect targetBound = this.mVivoService.mWindowManager.getFreeformDefaultBounds(requestLandScape, false, -1, specialModeType);
                        bounds = new Rect(targetBound.left, targetBound.top, targetBound.left + bounds.height(), targetBound.top + bounds.width());
                        this.mVivoService.mWindowManager.setPendingFreeformScale((targetBound.width() * 1.0f) / bounds.width());
                        startInfo.putFloat("pending_scale", (targetBound.width() * 1.0f) / bounds.width());
                        startInfo.putParcelable("vivofreeform_display_bounds", targetBound);
                    } else if (sourceRecord.getTask() != null && (sourceVivoFreeformTask = VivoFreeformWindowManager.getInstance().getVivoFreeformTaskController().getVivoFreeformTask(sourceRecord.getTask())) != null) {
                        startInfo.putFloat("pending_scale", sourceVivoFreeformTask.getScale());
                        Parcelable targetBounds = VivoFreeformTaskBoundsUtils.adjustFreeformBoundsWhenStart(this.mVivoService.mWindowManager, new Rect(sourceVivoFreeformTask.getDisplayBounds()));
                        startInfo.putParcelable("vivofreeform_display_bounds", targetBounds);
                    }
                    options2.setVivoFreeformStartInfo(startInfo);
                    bounds.offsetTo(0, 0);
                    options2.setLaunchBounds(bounds);
                    options2.setLaunchWindowingMode(106);
                } else if (sourceRootTask != null && sourceRootTask.inVivoFreeformWindowingMode()) {
                    Rect bounds2 = new Rect(sourceRootTask.getBounds());
                    Bundle startInfo2 = new Bundle();
                    boolean requestLandScape2 = isLandScapeActivity(r);
                    boolean orientationChange2 = (bounds2.width() > bounds2.height() && !requestLandScape2) || (bounds2.width() < bounds2.height() && requestLandScape2);
                    if (r != null && !bounds2.isEmpty() && orientationChange2) {
                        Rect targetBound2 = this.mVivoService.mWindowManager.getFreeformDefaultBounds(requestLandScape2, false, -1, specialModeType);
                        int i = targetBound2.left;
                        int i2 = targetBound2.top;
                        int specialModeType2 = targetBound2.left;
                        bounds2 = new Rect(i, i2, specialModeType2 + bounds2.height(), targetBound2.top + bounds2.width());
                        this.mVivoService.mWindowManager.setPendingFreeformScale((targetBound2.width() * 1.0f) / bounds2.width());
                        startInfo2.putFloat("pending_scale", (targetBound2.width() * 1.0f) / bounds2.width());
                        startInfo2.putParcelable("vivofreeform_display_bounds", targetBound2);
                    } else {
                        VivoFreeformTask sourceVivoFreeformTask2 = VivoFreeformWindowManager.getInstance().getVivoFreeformTaskController().getVivoFreeformTask(sourceRootTask);
                        if (sourceVivoFreeformTask2 != null) {
                            startInfo2.putFloat("pending_scale", sourceVivoFreeformTask2.getScale());
                            Parcelable targetBounds2 = VivoFreeformTaskBoundsUtils.adjustFreeformBoundsWhenStart(this.mVivoService.mWindowManager, new Rect(sourceVivoFreeformTask2.getDisplayBounds()));
                            startInfo2.putParcelable("vivofreeform_display_bounds", targetBounds2);
                        }
                    }
                    options2.setVivoFreeformStartInfo(startInfo2);
                    bounds2.offsetTo(0, 0);
                    options2.setLaunchBounds(bounds2);
                    options2.setLaunchWindowingMode(106);
                }
            }
        } else {
            options2 = options;
        }
        TaskDisplayArea displayArea = this.mActivityStarter.mPreferredTaskDisplayArea != null ? this.mActivityStarter.mPreferredTaskDisplayArea : this.mVivoService.mRootWindowContainer.getDefaultTaskDisplayArea();
        Task rootTask = displayArea != null ? displayArea.getFocusedRootTask() : null;
        if (!this.mVivoService.mWindowManager.isVivoFreeformFeatureSupport() || rootTask == null || !rootTask.inVivoFreeformWindowingMode() || !rootTask.isVisible() || sourceRecord != null || sourceRootTask != null) {
            task = targetTask;
        } else {
            task = targetTask;
            if ((task == null || !targetTask.isVisible()) && ((options2 == null || options2.getLaunchWindowingMode() != 106) && rootTask.affinity != null && !TextUtils.equals(r.taskAffinity, rootTask.affinity) && rootTask.realActivity != null && rootTask.realActivity.getPackageName().equals(r.launchedFromPackage) && !this.mVivoService.getForceFullScreenActivityListFreeform().contains(r.shortComponentName))) {
                options2 = ActivityOptions.makeBasic();
                Rect bounds3 = new Rect(rootTask.getBounds());
                Bundle startInfo3 = new Bundle();
                if (!bounds3.isEmpty() && bounds3.right - bounds3.left > bounds3.bottom - bounds3.top && !isLandScapeActivity(r)) {
                    int specialModeType3 = displayArea.getSpecialVivoFreeformMode(rootTask);
                    Rect targetBound3 = this.mVivoService.mWindowManager.getFreeformDefaultBounds(false, false, -1, specialModeType3);
                    int i3 = targetBound3.left;
                    int i4 = targetBound3.top;
                    int specialModeType4 = targetBound3.left;
                    bounds3 = new Rect(i3, i4, specialModeType4 + bounds3.height(), targetBound3.top + bounds3.width());
                    this.mVivoService.mWindowManager.setPendingFreeformScale((targetBound3.width() * 1.0f) / bounds3.width());
                    startInfo3.putFloat("pending_scale", (targetBound3.width() * 1.0f) / bounds3.width());
                    startInfo3.putParcelable("vivofreeform_display_bounds", targetBound3);
                } else {
                    VivoFreeformTask sourceVivoFreeformTask3 = VivoFreeformWindowManager.getInstance().getVivoFreeformTaskController().getVivoFreeformTask(rootTask);
                    if (sourceVivoFreeformTask3 != null) {
                        startInfo3.putFloat("pending_scale", sourceVivoFreeformTask3.getScale());
                        Parcelable targetBounds3 = VivoFreeformTaskBoundsUtils.adjustFreeformBoundsWhenStart(this.mVivoService.mWindowManager, new Rect(sourceVivoFreeformTask3.getDisplayBounds()));
                        startInfo3.putParcelable("vivofreeform_display_bounds", targetBounds3);
                    }
                }
                options2.setVivoFreeformStartInfo(startInfo3);
                bounds3.offsetTo(0, 0);
                options2.setLaunchBounds(bounds3);
                options2.setLaunchWindowingMode(106);
            }
        }
        if (this.mVivoService.isVivoFreeformValid() && rootTask != null && rootTask.getTopVisibleActivity() != null && "com.whatsapp".equals(rootTask.getTopVisibleActivity().packageName) && options2 != null && options2.getLaunchWindowingMode() != 106 && rootTask.inVivoFreeformWindowingMode() && rootTask.isVisible() && sourceRecord == null && sourceRootTask == null) {
            if ((task == null || !targetTask.isVisible()) && r != null && "com.whatsapp".equals(r.packageName)) {
                options2.setLaunchBounds(new Rect(rootTask.getBounds()));
                options2.setLaunchWindowingMode(106);
            }
        }
        if (this.mVivoService.isInVivoFreeform() && task != null && targetTask.isFreeformAndMinimized() && sourceRootTask != null && sourceRootTask.inVivoFreeformWindowingMode() && "com.ss.android.lark".equals(sourceRootTask.getBasePackageName()) && sourceRootTask.getBasePackageName().equals(targetTask.getBasePackageName()) && (options2 == null || options2.getLaunchBounds() == null)) {
            if (options2 == null) {
                options2 = ActivityOptions.makeBasic();
            }
            Rect bounds4 = new Rect(sourceRootTask.getBounds());
            VivoFreeformTask sourceVivoFreeformTask4 = VivoFreeformWindowManager.getInstance().getVivoFreeformTaskController().getVivoFreeformTask(sourceRootTask);
            Bundle startInfo4 = new Bundle();
            if (sourceVivoFreeformTask4 != null) {
                startInfo4.putFloat("pending_scale", sourceVivoFreeformTask4.getScale());
                Parcelable targetBounds4 = VivoFreeformTaskBoundsUtils.adjustFreeformBoundsWhenStart(this.mVivoService.mWindowManager, new Rect(sourceVivoFreeformTask4.getDisplayBounds()));
                startInfo4.putParcelable("vivofreeform_display_bounds", targetBounds4);
            }
            options2.setVivoFreeformStartInfo(startInfo4);
            bounds4.offsetTo(0, 0);
            options2.setLaunchBounds(bounds4);
            options2.setLaunchWindowingMode(106);
        }
        if (this.mVivoService.mWindowManager.isVivoFreeformFeatureSupport() && options2 != null && options2.getLaunchWindowingMode() == 106) {
            Rect bounds5 = options2.getLaunchBounds();
            Bundle bundle = options2.getVivoFreeformStartInfo();
            VivoFreeformDebugConfig.LogVivoFreeform.d("VivoFreeform_Start_Key", "startActivity to vivofreeform mStartActivity:" + this.mActivityStarter.mStartActivity + " targetTask:" + task + " sourceRecord:" + sourceRecord + " options:" + options2);
            if (bounds5 != null && !bounds5.isEmpty() && bundle != null) {
                options2.setLaunchBounds(checkBoundsIfRotationChange(options2, bounds5, bundle, rootTask));
            }
        }
        if (task != null && targetTask.inVivoFreeformWindowingMode() && !targetTask.isVisible() && options2 == null) {
            VivoFreeformTask vivoFreeformTask = VivoFreeformWindowManager.getInstance().getVivoFreeformTaskController().getVivoFreeformTask(task);
            int state = vivoFreeformTask != null ? vivoFreeformTask.getOriginalStateOfMinimized() : -1;
            int displayRotation = targetTask.getWindowConfiguration().getDisplayRotation();
            if ((state == 1 || state == 3) && (displayRotation == 0 || displayRotation == 2)) {
                Rect displayBounds = VivoFreeformTaskBoundsUtils.getFreeformBoundsWhenUnMinimized(task, false);
                if (displayBounds.isEmpty()) {
                    return null;
                }
                Rect realBounds = new Rect(displayBounds);
                this.mVivoService.mWindowManager.scaleForFreeformWindow(realBounds);
                realBounds.offsetTo(0, 0);
                task.setBounds(realBounds);
                Bundle startInfo5 = new Bundle();
                startInfo5.putFloat("pending_scale", this.mVivoService.mWindowManager.getPendingFreeformScale());
                startInfo5.putParcelable("vivofreeform_display_bounds", displayBounds);
                startInfo5.putInt("pending_type", VivoFreeformTask.Type.NORMAL.ordinal());
                startInfo5.putInt(VivoFreeformUtils.SCREEN_ORIENTATION, displayRotation);
                targetTask.getTaskDisplayArea().updateVivoFreeformTaskInfo(task, startInfo5);
            }
        }
        return options2;
    }

    public Pair<ActivityOptions, Boolean> checkStartActivityInFreeForm(ActivityRecord sourceRecord, ActivityRecord startActivity, ActivityOptions checkedOptions) {
        int specialModeType;
        Iterator<Bundle> it;
        List<Task> topFreeForms;
        if (startActivity.taskAffinity != null && startActivity.taskAffinity.endsWith("sdkentry") && startActivity.mActivityComponent.flattenToShortString().endsWith("WXEntryActivity") && (this.mActivityStarter.mLaunchFlags & 268435456) != 0 && (this.mActivityStarter.mLaunchFlags & Dataspace.RANGE_FULL) != 0 && (topFreeForms = VivoFreeformWindowManager.getInstance().getVivoFreeformTaskController().getVisibleFreeformTasks()) != null) {
            Iterator<Task> it2 = topFreeForms.iterator();
            while (it2.hasNext()) {
                Task topFreeForm = it2.next();
                ActivityRecord activity = topFreeForm != null ? topFreeForm.getTopVisibleActivity() : null;
                if (topFreeForm != null && topFreeForm.isVisible() && topFreeForm.rootAffinity != null && topFreeForm.rootAffinity.endsWith("sdkentry") && topFreeForm.realActivity != null && ((topFreeForm.realActivity.flattenToShortString().endsWith("WXEntryActivity") || topFreeForm.realActivity.flattenToShortString().endsWith("UIEntryStub")) && activity != null)) {
                    String component = activity.mActivityComponent.flattenToShortString();
                    if (component.endsWith("SnsUploadUI") || component.endsWith("SelectConversationUI") || component.endsWith("UIEntryStub") || component.endsWith("WXEntryActivity")) {
                        VSlog.d(TAG, "We do not need repeat start: " + startActivity);
                        return new Pair<>(null, true);
                    }
                }
            }
        }
        Task rootTask = sourceRecord != null ? sourceRecord.getRootTask() : null;
        if (this.mVivoService.mWindowManager.isVivoFreeformFeatureSupport() && rootTask != null && rootTask.getVivoFreeFormTaskStartMode() != -1 && sourceRecord.inVivoFreeformWindowingMode() && (((this.mActivityStarter.mLaunchFlags & 268435456) != 0 && (this.mActivityStarter.mLaunchFlags & Dataspace.RANGE_FULL) != 0) || generateLaunchFreeFormOption(sourceRecord, startActivity))) {
            ActivityOptions newOptions = checkedOptions != null ? checkedOptions : ActivityOptions.makeBasic();
            Rect bounds = rootTask.getBounds();
            TaskDisplayArea displayArea = rootTask.getDisplayArea();
            if (displayArea != null) {
                float scale = displayArea.getVivoFreeformTaskScale(rootTask);
                Rect displayBounds = displayArea.getVivoFreeformTaskDisplayBounds(rootTask);
                Bundle startInfo = new Bundle();
                startInfo.putFloat("pending_scale", scale);
                startInfo.putParcelable("vivofreeform_display_bounds", displayBounds);
                startInfo.putInt("pending_type", VivoFreeformTask.Type.NORMAL.ordinal());
                startInfo.putString("entrance_way", "share");
                newOptions.setVivoFreeformStartInfo(startInfo);
            }
            bounds.offset(0, 0);
            newOptions.setLaunchBounds(bounds);
            newOptions.setLaunchWindowingMode(106);
            startActivity.setVivoFreeFormStartMode(rootTask.getVivoFreeFormTaskStartMode());
            VSlog.d(TAG, "We need to generate new freeform options here.");
            return new Pair<>(newOptions, false);
        }
        if (rootTask != null && rootTask.getVivoFreeFormTaskStartMode() == 1 && !TextUtils.equals(sourceRecord.launchedFromPackage, sourceRecord.packageName) && TextUtils.equals(sourceRecord.packageName, startActivity.packageName) && (this.mActivityStarter.mLaunchFlags & 268435456) != 0 && sourceRecord.launchMode == 0 && startActivity.launchMode == 0) {
            this.mActivityStarter.mLaunchFlags &= -268435457;
            VSlog.d(TAG, "We need to remove Intent.FLAG_ACTIVITY_NEW_TASK in standard launch mode.");
            return new Pair<>(checkedOptions, false);
        }
        boolean supportFreeForm = false;
        boolean different = !TextUtils.equals(sourceRecord != null ? sourceRecord.packageName : startActivity.launchedFromPackage, startActivity.packageName);
        boolean inShareMode = startActivity.intent != null && !((sourceRecord == null || sourceRecord.inSplitScreenWindowingMode()) && (startActivity.intent.getFlags() & Integer.MIN_VALUE) == 0) && (("android.intent.action.SEND".equals(startActivity.intent.getAction()) || "android.intent.action.SEND_MULTIPLE".equals(startActivity.intent.getAction())) && (startActivity.intent.getFlags() & 256) != 0 && this.mVivoService.isSystemShareFreeFormEnable() && !VivoFreeformActivityManager.getInstance().isDisableFreeformForPayJoy());
        VSlog.d(TAG, "inShareMode " + inShareMode + " sourceRecord: " + sourceRecord + ", startActivity: " + startActivity + ", checkedOptions: " + checkedOptions);
        if (inShareMode) {
            supportFreeForm = isFreeformSupportApps(startActivity);
        }
        boolean notSupportShareMode = startActivity.mActivityComponent.flattenToShortString().equals("com.qiyi.video/com.qiyi.scan.ARWrapperActivity") || startActivity.mActivityComponent.flattenToShortString().equals("com.vivo.gallery/com.vivo.quickapplymodule.view.QuickApplyActivity");
        boolean noNeedShowNotSupportFreeFormToast = startActivity.mActivityComponent.flattenToShortString().equals("com.vivo.ai.copilot/.transfer.ShareActivity");
        if (inShareMode && different && ((!supportFreeForm && !noNeedShowNotSupportFreeFormToast) || notSupportShareMode)) {
            if (!supportFreeForm) {
                this.mVivoService.mH.post(new Runnable() { // from class: com.android.server.wm.VivoActivityStarterImpl$$ExternalSyntheticLambda0
                    @Override // java.lang.Runnable
                    public final void run() {
                        this.f$0.lambda$checkStartActivityInFreeForm$3();
                    }
                });
            } else {
                this.mVivoService.mH.post(new Runnable() { // from class: com.android.server.wm.VivoActivityStarterImpl$$ExternalSyntheticLambda1
                    @Override // java.lang.Runnable
                    public final void run() {
                        this.f$0.lambda$checkStartActivityInFreeForm$4();
                    }
                });
            }
            VSlog.d(TAG, "startActivity is not support freeform: " + startActivity);
            return new Pair<>(checkedOptions, false);
        }
        if (!supportFreeForm || !different) {
            boolean inShareMode2 = false;
            return new Pair<>(checkedOptions, Boolean.valueOf(inShareMode2));
        }
        if (startActivity.mActivityComponent.flattenToShortString().endsWith("com.tencent.mm/.ui.tools.AddFavoriteUI")) {
            return new Pair<>(checkedOptions, false);
        }
        ActivityOptions newOptions2 = checkedOptions != null ? checkedOptions : ActivityOptions.makeBasic();
        Task startTask = startActivity.getTask();
        TaskDisplayArea startTaskDisplayArea = startTask != null ? startTask.getTaskDisplayArea() : null;
        int specialModeType2 = startTaskDisplayArea != null ? startTaskDisplayArea.getSpecialVivoFreeformMode(startTask) : 0;
        Rect bound = new Rect(this.mVivoService.mWindowManager.getFreeformDefaultBounds(false, false, -1, specialModeType2));
        if (bound.isEmpty()) {
            return new Pair<>(null, false);
        }
        List<Bundle> tasksBundle = this.mVivoService.mWindowManager.getVivoFreeformTasks();
        if (tasksBundle != null) {
            Iterator<Bundle> it3 = tasksBundle.iterator();
            while (it3.hasNext()) {
                Bundle taskBundle = it3.next();
                List<Bundle> tasksBundle2 = tasksBundle;
                ActivityTaskManager.RootTaskInfo info = taskBundle.getParcelable("vivo_freeform_task_info");
                if (info != null) {
                    specialModeType = specialModeType2;
                    it = it3;
                    if (TextUtils.equals(startActivity.packageName, info.realActivity.getPackageName())) {
                        this.mVivoService.mTaskSupervisor.removeTaskById(info.taskId, false, false, "repeat share freeform", Binder.getCallingUid(), Binder.getCallingPid());
                    }
                } else {
                    specialModeType = specialModeType2;
                    it = it3;
                }
                tasksBundle = tasksBundle2;
                specialModeType2 = specialModeType;
                it3 = it;
            }
        }
        this.mActivityStarter.mLaunchFlags |= 268435456;
        this.mVivoService.mWindowManager.scaleForFreeformWindow(bound);
        Bundle startInfo2 = new Bundle();
        float pendingFreeformScale = this.mVivoService.mWindowManager.getPendingFreeformScale();
        startInfo2.putFloat("pending_scale", pendingFreeformScale);
        Rect displayBounds2 = new Rect(bound);
        VivoFreeformUtils.scaleToDisplayBounds(displayBounds2, pendingFreeformScale);
        startInfo2.putParcelable("vivofreeform_display_bounds", displayBounds2);
        startInfo2.putInt("pending_type", VivoFreeformTask.Type.NORMAL.ordinal());
        startInfo2.putString("entrance_way", "share");
        newOptions2.setVivoFreeformStartInfo(startInfo2);
        bound.offsetTo(0, 0);
        newOptions2.setLaunchBounds(bound);
        newOptions2.setLaunchWindowingMode(106);
        Settings.System.putIntForUser(this.mContext.getContentResolver(), VivoFreeformUtils.VIVO_SETTINGS_IN_FREEFORM_TRANSIT, 1, this.mVivoService.mAmInternal.getCurrentUserId());
        startActivity.setVivoFreeFormStartMode(2);
        shareVcode(startActivity.packageName, "16");
        return new Pair<>(newOptions2, false);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$checkStartActivityInFreeForm$3() {
        Toast.makeText(this.mContext, 51249984, 0).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$checkStartActivityInFreeForm$4() {
        Toast.makeText(this.mContext, 51249224, 0).show();
    }

    public boolean interceptStartActivityForFreeformIfNeed(ActivityRecord sourceRecord) {
        int rotation = this.mVivoService.mWindowManager.getDefaultDisplayRotation();
        if (sourceRecord == null || !this.mVivoService.mWindowManager.hasRecentAnimation() || isLandScapeActivity(sourceRecord)) {
            return false;
        }
        if (rotation == 1 || rotation == 3) {
            Task sourceTask = sourceRecord.getTask();
            RecentsAnimationController recentsAnimationController = this.mVivoService.mWindowManager.getRecentsAnimationController();
            if (sourceTask != null && !sourceTask.isActivityTypeHome() && recentsAnimationController != null && recentsAnimationController.isAnimatingTask(sourceTask)) {
                VSlog.d(TAG, "startActivityInner sourceTask = " + sourceTask + " recent is animating task = " + recentsAnimationController.isAnimatingTask(sourceTask) + " calling pkg = ");
                return true;
            }
            return false;
        }
        return false;
    }

    private void shareVcode(String pkg, String way) {
        List<Task> visibleFreeformTask;
        int rotation = 0;
        String num = "1";
        RootWindowContainer rootWindowContainer = this.mVivoService.mRootWindowContainer;
        if (rootWindowContainer != null) {
            DisplayContent displayContent = rootWindowContainer.getTopFocusedDisplayContent();
            if (displayContent != null) {
                rotation = displayContent.getRotation();
            }
            TaskDisplayArea taskDisplayArea = rootWindowContainer.getDefaultTaskDisplayArea();
            if (taskDisplayArea != null && (visibleFreeformTask = taskDisplayArea.getVisibleFreeformTasks()) != null && !visibleFreeformTask.isEmpty()) {
                num = "2";
            }
        }
        VCD_FF_1.VCD_FF_14(way, pkg, num, "1", rotation, "", this.mContext);
    }

    private boolean generateLaunchFreeFormOption(ActivityRecord sourceRecord, ActivityRecord startActivity) {
        Task task = sourceRecord.getRootTask();
        boolean isDocument = task.intent.isDocument();
        boolean different = task.realActivity == null || task.realActivity.compareTo(startActivity.intent.getComponent()) != 0;
        if ((different && isDocument) || (sourceRecord.finishing && TextUtils.equals(sourceRecord.packageName, startActivity.packageName))) {
            return true;
        }
        return (task.rootAffinity.equals(startActivity.taskAffinity) || (this.mActivityStarter.mLaunchFlags & 268435456) == 0) ? false : true;
    }

    private boolean isFreeformEnableApps(ActivityRecord r) {
        if (this.mVivoService.mWindowManager.isVivoFreeformFeatureSupport()) {
            return this.mVivoService.isFreeformEnableApps(r);
        }
        return false;
    }

    private boolean isFreeformSupportApps(ActivityRecord r) {
        if (!this.mVivoService.mWindowManager.isVivoFreeformFeatureSupport() || r == null || r.mActivityComponent == null) {
            return false;
        }
        return VivoFreeformActivityManager.getInstance().isVivoFreeFormSupportsApp(r.mActivityComponent.getPackageName());
    }

    public void checkStartRecentActivityForVivoFreeformIfNeed(Task task, String callingPkg, String calledPkg, ActivityRecord mStartActivity, int realCallingUid, ActivityRecord sourceRecord) {
        this.mIsStartMinimizedVivoFreeformTask = task != null && task.getRootTask() != null && task.getRootTask().inVivoFreeformWindowingMode() && task.getRootTask().isFreeformAndMinimized();
        if (this.mIsStartMinimizedVivoFreeformTask && sourceRecord != null && sourceRecord.isBBKLauncher() && task.getTaskDisplayArea() != null && task.getTaskDisplayArea().hasVisibleVivoFreeformTask() && task.mTransitionController.isCollecting() && !VivoFreeformUtil.IS_TABLET && (!VivoFreeformUtil.IS_FOLD_SCREEN_DEVICE || "local:secondary".equals(this.mVivoService.mWindowManager.getDefaultDisplayContentLocked().getDisplayInfo().uniqueId))) {
            task.mTransitionController.getCollectingTransition().addFlag(16777216);
        }
        if (callingPkg != null && callingPkg.equals(calledPkg)) {
            if ("cn.wps.moffice_eng".equals(calledPkg)) {
                Task freeformTask = this.mVivoSupervisor.mRootWindowContainer.getTopVivoFreeformTask();
                ActivityRecord freeformTop = freeformTask != null ? freeformTask.getTopNonFinishingActivity() : null;
                if (freeformTask == null || freeformTop == null || freeformTop.mActivityComponent == null || !freeformTop.mActivityComponent.equals(mStartActivity.mActivityComponent)) {
                    if (freeformTask != null && freeformTop != null && freeformTop.mActivityComponent != null && !freeformTop.mActivityComponent.equals(mStartActivity.mActivityComponent)) {
                        if (!"cn.wps.moffice_eng/cn.wps.moffice.main.local.HomeRootActivity".equals(freeformTop.shortComponentName) && !"cn.wps.moffice_eng/cn.wps.moffice.main.local.home.PadHomeActivity".equals(freeformTop.shortComponentName)) {
                            return;
                        }
                    } else {
                        return;
                    }
                }
            } else if ("com.android.vending".equals(calledPkg) && mStartActivity != null && mStartActivity.shortComponentName != null && "com.android.vending/com.google.android.finsky.unauthenticated.activity.UnauthenticatedMainActivity".equals(mStartActivity.shortComponentName)) {
                VSlog.d(TAG, "[checkStartRecentActivityForVivoFreeformIfNeed] check start from vending");
            } else if (task != null && task.getWindowingMode() == 106 && this.mVivoFirewall != null && this.mVivoFirewall.isSystemUiUid(realCallingUid)) {
                VSlog.d(TAG, "[checkStartRecentActivityForVivoFreeformIfNeed] check start from system ui");
            } else if (task != null && task.getWindowingMode() == 106 && "com.tencent.mm".equals(calledPkg) && mStartActivity != null && "com.tencent.mm/.plugin.voip.ui.VideoActivity".equals(mStartActivity.shortComponentName)) {
                VSlog.d(TAG, "[checkStartRecentActivityForVivoFreeformIfNeed] check start from wechat video");
            } else {
                return;
            }
        }
        if (task != null && task.getWindowingMode() == 106 && mStartActivity != null && mStartActivity.mActivityComponent != null && VivoFreeformUtils.SPECIAL_ACTIVITY_FOR_KEEP_MINI_FREEFORM.contains(mStartActivity.mActivityComponent.flattenToShortString())) {
            VSlog.d(TAG, "[checkStartRecentActivityForVivoFreeformIfNeed] is special activity, keep mini freeform status, do not change!");
            return;
        }
        if (FtBuild.isOverSeas() && mStartActivity != null && mStartActivity.isPasswordActivity()) {
            VSlog.d(TAG, "[checkStartRecentActivityForVivoFreeformIfNeed] is password activity, do not change!");
        } else if (task != null && task.inVivoFreeformWindowingMode() && task.getRootTask() != null && task.getRootTask().getDisplayArea() != null) {
            VivoFreeformWindowManager.getInstance().getVivoFreeformTaskController().checkStartRecentActivityIfNeed(task.getRootTask(), task.getRootTask().getWindowingMode(), mStartActivity);
        }
    }

    private boolean isLandScapeActivity(ActivityRecord r) {
        if (r == null) {
            return false;
        }
        ActivityInfo info = r.info;
        return info == null || info.screenOrientation == 0 || info.screenOrientation == 8 || info.screenOrientation == 6 || info.screenOrientation == 11;
    }

    private boolean noNeedChangeBounds(int startRotation, Task rootTask, DisplayContent displayContent) {
        Task taskBelow;
        if ((displayContent.isKeyguardGoingAway() || displayContent.isKeyguardLocked()) && (startRotation == 1 || startRotation == 3)) {
            ActivityRecord activityRecord = rootTask != null ? rootTask.getTopMostActivity() : null;
            boolean isPassword = activityRecord != null && (activityRecord.isPasswordAuthenActivity() || activityRecord.isPasswordActivity());
            return isPassword && activityRecord.getOrientation() == 3 && (taskBelow = displayContent.getTaskBelow(rootTask)) != null && taskBelow.getTopMostActivity() != null && isLandScapeActivity(taskBelow.getTopMostActivity());
        }
        return false;
    }

    private Rect checkBoundsIfRotationChange(ActivityOptions options, Rect bounds, Bundle freeformStartInfo, Task rootTask) {
        if (options == null || freeformStartInfo == null || bounds == null || bounds.isEmpty()) {
            return bounds;
        }
        int startRotation = freeformStartInfo.getInt(VivoFreeformUtils.SCREEN_ORIENTATION, -1);
        DisplayContent displayContent = this.mVivoService.mWindowManager.mRoot.getTopFocusedDisplayContent();
        if (displayContent == null) {
            displayContent = this.mVivoService.mWindowManager.mRoot.getDefaultDisplay();
        }
        if (displayContent != null) {
            if (noNeedChangeBounds(startRotation, rootTask, displayContent)) {
                VSlog.d(TAG, "checkBoundsIfRotationChange in keyguard lock, not change");
                return bounds;
            }
            int nowRotation = displayContent.getRotation();
            if (startRotation != -1 && startRotation != nowRotation && Math.abs(startRotation - nowRotation) != 2) {
                boolean isLandscapeMode = this.mVivoService.mWindowManager.getPendingLandscapeFreeformMode();
                Rect newBounds = this.mVivoService.mWindowManager.getFreeformDefaultBounds(isLandscapeMode, false, -1, 0);
                VSlog.d(TAG, "checkBoundsIfRotationChange newBounds=" + newBounds + ", newRotation=" + startRotation + ", oldBounds=" + bounds + ", oldRotation=" + startRotation + " isLandscapeMode:" + isLandscapeMode);
                if (newBounds != null && !newBounds.isEmpty()) {
                    freeformStartInfo.putParcelable("vivofreeform_display_bounds", new Rect(newBounds));
                    updateFreeformBoundAndScale(newBounds, isLandscapeMode);
                    newBounds.offsetTo(0, 0);
                    freeformStartInfo.putFloat("pending_scale", this.mVivoService.mWindowManager.getPendingFreeformScale());
                    return newBounds;
                }
            }
        }
        return bounds;
    }

    private void updateFreeformBoundAndScale(Rect bounds, boolean isLandscapeMode) {
        int displayWidth;
        float finalScale;
        if (VivoFreeformUtils.isFoldDev()) {
            Point displaySize = new Point();
            this.mVivoService.mWindowManager.mContext.getDisplayNoVerify().getRealSize(displaySize);
            displayWidth = Math.min(displaySize.x, displaySize.y);
        } else {
            DisplayMetrics displayMetrics = this.mVivoService.mWindowManager.mContext.getResources().getDisplayMetrics();
            displayWidth = Math.min(displayMetrics.widthPixels, displayMetrics.heightPixels);
        }
        if (displayWidth != 0) {
            int width = bounds.width();
            int height = bounds.height();
            if (isLandscapeMode) {
                finalScale = (height * 1.0f) / displayWidth;
            } else {
                float finalScale2 = width;
                finalScale = (finalScale2 * 1.0f) / displayWidth;
            }
            this.mVivoService.mWindowManager.setPendingFreeformScale(finalScale);
            int outWidth = (int) ((width / finalScale) + 0.5f);
            int outHeight = (int) ((height / finalScale) + 0.5f);
            bounds.set(bounds.left, bounds.top, bounds.left + outWidth, bounds.top + outHeight);
        }
    }

    public void handleVivoFreeformStartResult(Transition transition, ActivityOptions options, ActivityOptions mOptions, Task startTask, int result, boolean isStarted) {
        if (transition != null || isStarted || result == 3) {
            ActivityOptions activityOptions = null;
            if (options != null && WindowConfiguration.isVivoFreeformWindowingMode(options.getLaunchWindowingMode())) {
                activityOptions = options;
            } else if (mOptions != null && WindowConfiguration.isVivoFreeformWindowingMode(mOptions.getLaunchWindowingMode())) {
                activityOptions = mOptions;
            }
            if (startTask.inVivoFreeformWindowingMode() && startTask.getVivoInjectInstance() != null && activityOptions != null) {
                VivoFreeformDebugConfig.LogVivoFreeform.d("VivoFreeform_Start_Key", "handleVivoFreeformStartResult mStartActivity:" + this.mActivityStarter.mStartActivity + " startTask:" + startTask + " result:" + result + " isStarted:" + isStarted);
                Rect launchBounds = activityOptions.getLaunchBounds();
                if (launchBounds != null && !launchBounds.isEmpty() && !launchBounds.equals(startTask.getBounds()) && WindowConfiguration.isVivoFreeformWindowingMode(activityOptions.getLaunchWindowingMode())) {
                    startTask.setBounds(launchBounds);
                }
                Bundle startInfo = activityOptions.getVivoFreeformStartInfo();
                if (startInfo != null) {
                    startTask.getVivoInjectInstance().setVivoFreeformStartInfo(startInfo);
                    TaskDisplayArea taskDisplayArea = startTask.getTaskDisplayArea();
                    if (taskDisplayArea != null) {
                        taskDisplayArea.updateVivoFreeformTaskInfo(startTask, startInfo);
                    }
                }
            }
        }
    }

    public void moveVisibleFreeFormToBackIfNeeded(Transition transition, ActivityOptions options, Task startedRootTask) {
        if (transition == null || transition.mType != 1500 || options == null || startedRootTask == null || !startedRootTask.inVivoFreeformWindowingMode() || startedRootTask.mDisplayContent == null) {
            return;
        }
        Bundle freeformStartInfo = options.getVivoFreeformStartInfo();
        String entrance = freeformStartInfo != null ? freeformStartInfo.getString("entrance_way") : "";
        boolean minimizeVisibleFreeForm = !VivoFreeformUtil.IS_TABLET && (!VivoFreeformUtil.IS_FOLD_SCREEN_DEVICE || "local:secondary".equals(startedRootTask.mDisplayContent.getDisplayInfo().uniqueId)) && "game_side_bar".equals(entrance);
        TaskDisplayArea taskDisplayArea = startedRootTask.getTaskDisplayArea();
        if (minimizeVisibleFreeForm && taskDisplayArea != null && taskDisplayArea.hasVisibleVivoFreeformTask()) {
            VSlog.d(TAG, "move visible freeform to back when start activity in: " + startedRootTask);
            startedRootTask.getTaskDisplayArea().minimizeCurrentVisibleFreeformTaskIfNeed(true, startedRootTask.getBasePackageName(), startedRootTask);
            transition.setVivoFreeformKnownChange(startedRootTask);
        }
    }

    public void checkNewTransitionForVivoFreeform(Transition newTransition, ActivityRecord startActivity, ActivityRecord sourceRecord, ActivityOptions options, Task startTask, boolean isStarted) {
        if (newTransition.mType == 1 && startTask.inVivoFreeformWindowingMode() && startActivity != null) {
            String pkgName = startActivity.packageName;
            if (pkgName != null && sourceRecord != null && pkgName.equals(sourceRecord.packageName)) {
                newTransition.addFlag(8388608);
            }
            if (sourceRecord != null && sourceRecord.isBBKLauncher() && this.mIsStartMinimizedVivoFreeformTask && ((options == null || options.getLaunchWindowingMode() != 106) && startTask.getTaskDisplayArea() != null && startTask.getTaskDisplayArea().hasVisibleVivoFreeformTask() && isStarted)) {
                VSlog.d(TAG, "minimizeCurrentVisibleFreeformTaskIfNeed start freeform from launcher, change type & minimize current freeform.");
                newTransition.mVivoFreeformRealType = 1500;
                startTask.getTaskDisplayArea().minimizeCurrentVisibleFreeformTaskIfNeed(true, startTask.getBasePackageName(), startTask);
            }
        }
        if (newTransition.mType == 1500 && startTask.inVivoFreeformWindowingMode() && !startTask.isVisible()) {
            if (startTask.getTaskDisplayArea() != null && startTask.getTaskDisplayArea().hasVisibleVivoFreeformTask()) {
                VSlog.d(TAG, "minimizeCurrentVisibleFreeformTaskIfNeed when start new activity: " + startTask);
                startTask.getTaskDisplayArea().minimizeCurrentVisibleFreeformTaskIfNeed(true, startTask.getBasePackageName(), startTask);
            }
            newTransition.setVivoFreeformKnownChange(startTask);
        }
        this.mIsStartMinimizedVivoFreeformTask = false;
    }

    public boolean forceNewTaskForFreeform(ActivityRecord startActivity, ActivityRecord sourceRecord) {
        if (!this.mVivoService.mWindowManager.isVivoFreeformFeatureSupport() || startActivity == null || sourceRecord == null || sourceRecord.getTask() == null || !sourceRecord.getTask().inVivoFreeformWindowingMode() || !((startActivity.shortComponentName.equals("com.eg.android.AlipayGphone/com.alipay.mobile.nebulax.xriver.activity.XRiverActivity") || startActivity.shortComponentName.equals("com.eg.android.AlipayGphone/com.alipay.android.phone.wallet.profileapp.profilev2.ui.ProfileActivityV2")) && sourceRecord.shortComponentName.equals("com.eg.android.AlipayGphone/com.alipay.mobile.scan.as.router.CodeRouteActivity"))) {
            return false;
        }
        VSlog.d(TAG, "computeTargetTask forceNewTaskForFreeform: " + startActivity);
        return true;
    }

    private int getPreferredLaunchDisplayId(ActivityOptions options, ActivityRecord source) {
        DisplayContent dc;
        TaskDisplayArea taskDisplayArea = null;
        WindowContainerToken optionLaunchTaskDisplayAreaToken = options != null ? options.getLaunchTaskDisplayArea() : null;
        if (optionLaunchTaskDisplayAreaToken != null) {
            taskDisplayArea = (TaskDisplayArea) WindowContainer.fromBinder(optionLaunchTaskDisplayAreaToken.asBinder());
            VSlog.i("VivoDisplay", "display-from-option=" + taskDisplayArea.getDisplayId());
        }
        if (taskDisplayArea == null) {
            int optionLaunchId = options != null ? options.getLaunchDisplayId() : -1;
            if (optionLaunchId != -1 && (dc = this.mVivoService.mRootWindowContainer.getDisplayContent(optionLaunchId)) != null) {
                taskDisplayArea = dc.getDefaultTaskDisplayArea();
                VSlog.i("VivoDisplay", "display-from-option=" + optionLaunchId);
            }
        }
        if (taskDisplayArea == null && source != null && source.noDisplay) {
            taskDisplayArea = source.mHandoverTaskDisplayArea;
            if (taskDisplayArea != null) {
                VSlog.i("VivoDisplay", "display-area-from-no-display-source=" + taskDisplayArea.getDisplayId());
            } else {
                int displayId = source.mHandoverLaunchDisplayId;
                DisplayContent dc2 = this.mVivoService.mRootWindowContainer.getDisplayContent(displayId);
                if (dc2 != null) {
                    taskDisplayArea = dc2.getDefaultTaskDisplayArea();
                    VSlog.i("VivoDisplay", "display-from-no-display-source=" + displayId);
                }
            }
        }
        if (taskDisplayArea == null && source != null) {
            TaskDisplayArea sourceDisplayArea = source.getDisplayArea();
            VSlog.i("VivoDisplay", "display-area-from-source=" + sourceDisplayArea.getDisplayId());
            taskDisplayArea = sourceDisplayArea;
        }
        if (taskDisplayArea == null && ActivityTaskManagerService.mIsXflips && this.mVivoService.mRootWindowContainer.getVivoTopFocusedDisplayContent().getDisplayId() == 1) {
            if (ActivityTaskManagerService.forcePrimaryStart) {
                DisplayContent dc3 = this.mVivoService.mRootWindowContainer.getDisplayContent(0);
                if (dc3 != null) {
                    taskDisplayArea = dc3.getDefaultTaskDisplayArea();
                    VSlog.i("VivoDisplay", "display-for-vivo-forcePrimaryStart=0");
                }
            } else {
                DisplayContent dc4 = this.mVivoService.mRootWindowContainer.getDisplayContent(1);
                if (dc4 != null) {
                    taskDisplayArea = dc4.getDefaultTaskDisplayArea();
                    VSlog.i("VivoDisplay", "display-for-vivo-policy=1");
                }
            }
        }
        if (taskDisplayArea != null && !this.mVivoService.mSupportsMultiDisplay && taskDisplayArea.getDisplayId() != 0) {
            taskDisplayArea = this.mVivoService.mRootWindowContainer.getDefaultTaskDisplayArea();
            VSlog.i("VivoDisplay", "Re-route to default display if the device didn't declare support for multi-display:" + taskDisplayArea.getDisplayId());
        }
        if (taskDisplayArea == null) {
            return 0;
        }
        return taskDisplayArea.getDisplayId();
    }

    boolean shouldForceStartOnPrimary(Intent intent, String packageName, String calling, int realCallingUid) {
        if (!this.mVivoService.mXflipBgStart || realCallingUid == 0 || realCallingUid == 2000 || realCallingUid == 1000 || XFLIP_BGACTIVITY_WHITELIST.contains(intent.getComponent().flattenToShortString())) {
            return false;
        }
        if (packageName != null && this.mVivoService.isInFlipSuperLabAppList(packageName)) {
            return false;
        }
        if (calling != null && this.mVivoService.isInFlipSuperLabAppList(calling)) {
            return false;
        }
        try {
            ApplicationInfo calledinfo = AppGlobals.getPackageManager().getApplicationInfo(packageName, 0L, 0);
            if (calledinfo != null && (calledinfo.flags & 129) != 0) {
                return false;
            }
            ApplicationInfo callinginfo = AppGlobals.getPackageManager().getApplicationInfo(calling, 0L, 0);
            if (callinginfo != null) {
                return (callinginfo.flags & 129) == 0;
            }
            return true;
        } catch (RemoteException e) {
            return true;
        }
    }

    /* JADX WARN: Multi-variable type inference failed */
    public TaskFragment dealWithEmbeddingExtras(Task task, TaskFragment taskFragment, ActivityRecord activityRecord) {
        ActivityRecord activityBelow;
        Task taskFragment2;
        Task task2 = taskFragment;
        if (task.mEmbeddingType == 1) {
            task2 = taskFragment;
            if ("com.android.permissioncontroller/.permission.ui.GrantPermissionsActivity".equals(activityRecord.shortComponentName)) {
                VSlog.i(TAG, "GrantPermissionsActivity has no need to launch to embedding, startActivity = " + activityRecord);
                task2 = task;
            }
        }
        if (this.mActivityStarter.getIntent() != null && this.mActivityStarter.getIntent().getBooleanExtra("vivo.launchTo.embedding", false) && ((!task2.isEmbedded() || task2.getAdjacentTaskFragment() == null) && (activityBelow = task.topRunningActivity(false)) != null && task.forAllLeafTaskFragments(new Predicate() { // from class: com.android.server.wm.VivoActivityStarterImpl$$ExternalSyntheticLambda2
            @Override // java.util.function.Predicate
            public final boolean test(Object obj) {
                return ((TaskFragment) obj).isEmbedded();
            }
        }))) {
            if (activityBelow.getTaskFragment() == null || activityBelow.getTaskFragment().getAdjacentTaskFragment() == null) {
                activityBelow = task.getActivityBelow(activityBelow);
            }
            if (activityBelow != null && (taskFragment2 = activityBelow.getTaskFragment()) != null && taskFragment2.isEmbedded() && ActivityStarter.canEmbedActivity(taskFragment2, activityRecord, task) == 0) {
                VSlog.i(TAG, "launchTo embedding, startActivity = " + activityRecord + ", newParent = " + taskFragment2);
                task2 = taskFragment2;
            }
        }
        if (task2 != null && task2.getTask() != null && this.mActivityStarter.getIntent() != null && this.mActivityStarter.getIntent().getBooleanExtra("vivo.multiple.taskFragmentOrganizers", false)) {
            task2.getTask().mAllowMultipleTfOrganizers = true;
        }
        return task2;
    }

    private void notifySmartWindowAppLaunch(ActivityOptions options, ActivityRecord r) {
        if (r == null || options == null) {
            return;
        }
        int mode = options.getLaunchWindowingMode();
        if (mode == 106 || mode == 6) {
            QoSInjectorImpl.getInstance().notifySmartWindowStatus(r, mode, true, r.isVisible());
        }
    }

    public int activityStartFisrtLauncheBoost(String packageName) {
        if (this.mPerf != null) {
            return this.mPerf.perfHint(4227, packageName, -1, 4);
        }
        return -1;
    }

    public boolean guideToVivoAppStoreIfNeeded(ActivityInfo aInfo, String callingPkg, Intent intent) {
        if (!IS_OVERSEAS || !this.mVivoService.isDownloadGuideOpen() || callingPkg == null || aInfo == null) {
            return false;
        }
        if (callingPkg.equals(aInfo.packageName)) {
            VSlog.w(TAG, "The caller:" + callingPkg + " try to start itself, return");
            return false;
        }
        if (VIVO_APPSTORE_PKG_NAME.equals(aInfo.packageName)) {
            return false;
        }
        ApplicationInfo appStoreInfo = this.mVivoService.getPackageManagerInternalLocked().getApplicationInfo(VIVO_APPSTORE_PKG_NAME, 0L, 1000, 0);
        if (appStoreInfo == null || (appStoreInfo.flags & 1) == 0) {
            VSlog.w(TAG, "Can not get vivo appstore!");
            return false;
        }
        ApplicationInfo info = this.mVivoService.getPackageManagerInternalLocked().getApplicationInfo(callingPkg, 0L, 1000, 0);
        if (info == null) {
            return false;
        }
        if ((info.flags & 1) != 0) {
            VSlog.i(TAG, "The calling app: " + info + " is system app, return false");
            return false;
        }
        if (intent != null && intent.getDataString() != null) {
            String dataStr = intent.getDataString();
            Iterator<String> it = this.sProtocolsList.iterator();
            while (it.hasNext()) {
                String strProtocol = it.next();
                if (dataStr.startsWith(strProtocol)) {
                    VSlog.i(TAG, "The protocol of starting intent is " + strProtocol);
                    return true;
                }
            }
        }
        return false;
    }

    public Intent handleInterceptActivity(ActivityInfo aInfo, String callingPackage, String featureId, int callingUid, int userId, Intent intent, String resolvedType, ActivityRecord resultRecord) {
        IIntentSender target = this.mVivoService.getIntentSenderLocked(2, callingPackage, featureId, callingUid, userId, (IBinder) null, (String) null, 0, new Intent[]{intent}, new String[]{resolvedType}, 1342177280, (Bundle) null);
        int flags = intent.getFlags();
        Intent newIntent = new Intent(VIVO_ACTION_INTERCEPT_REVIEW);
        newIntent.setPackage(VIVO_APPSTORE_PKG_NAME);
        newIntent.setFlags(8388608 | flags);
        newIntent.putExtra(VIVO_EXTRA_SOURCE_NAME, callingPackage);
        newIntent.putExtra(VIVO_EXTRA_TARGET_NAME, aInfo.packageName);
        newIntent.putExtra(VIVO_EXTRA_INTENT_SENDER, new IntentSender(target));
        newIntent.putExtra(VIVO_EXTRA_INTENT, intent);
        if (resultRecord != null) {
            newIntent.putExtra(VIVO_EXTRA_RESULT_NEEDED, true);
        }
        VSlog.d(TAG, "handleInterceptActivity newIntent=" + newIntent);
        return newIntent;
    }

    public void recordActivityStartSource(ActivityInfo aInfo, WindowProcessController callerApp, ActivityRecord r) {
        if (aInfo == null || callerApp == null || r == null) {
            return;
        }
        String callerPkg = null;
        if (callerApp.mInfo != null) {
            callerPkg = callerApp.mInfo.packageName;
        }
        String calledPkg = aInfo.packageName;
        String calledClassName = aInfo.name;
        if (calledPkg != null && callerPkg != null && !this.mDiscardCallerAppList.contains(callerPkg) && !calledPkg.equals(callerPkg)) {
            long nowTime = SystemClock.uptimeMillis();
            if (nowTime - this.preStartTime >= 200) {
                this.preStartTime = nowTime;
                VSlog.i(TAG, "Start " + r + " caller=" + callerPkg + " called=" + calledPkg + " calledClass=" + calledClassName);
                HashMap<String, String> params = new HashMap<>(3);
                params.put("from_app", callerPkg);
                params.put("to_app", calledPkg);
                params.put("to_activity_name", calledClassName);
                EventTransfer.getInstance().singleEvent("110", "11011", System.currentTimeMillis(), 0L, params);
            }
        }
    }

    public boolean isAvoidUserLeaving(String shortComponentName) {
        return AmsConfigManager.getInstance().isAvoidUserLeaving(shortComponentName);
    }
}

package com.android.server.wm;

import android.content.Context;
import android.content.pm.PackageManager;
import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Insets;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Point;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.Rect;
import android.graphics.RectF;
import android.os.Bundle;
import android.os.FtBuild;
import android.os.IBinder;
import android.util.SparseArray;
import android.view.InsetsState;
import android.view.SurfaceControl;
import android.view.WindowInsets;
import com.vivo.content.IconRedrawManger;
import java.util.Arrays;
import java.util.List;
import vivo.app.vivofreeform.VivoFreeFormMinimizeAnimInfo;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoFreeFormMinimizeAnimHelper {
    private static final String TAG = "VivoFreeFormMinimizeAnimHelper";
    private VivoFreeformWindowManager mVivoFreeformWindowManager;
    private WindowManagerService mWmService;
    private final SparseArray<VivoFreeFormMinimizeAnimInfo> mVivoFreeFormMinimizeAnimInfos = new SparseArray<>(2);
    private final Point mFreeFormMinimizeIconPos = new Point();
    private final Point mFreeFormMinimizeAppIconPos = new Point();
    private final Point mFreeformStoredMinimizeToPoint = new Point(-1, -1);
    private boolean mFirstApplyMinimizeFreeForm = true;

    public VivoFreeFormMinimizeAnimHelper(VivoFreeformWindowManager manager, WindowManagerService service) {
        this.mVivoFreeformWindowManager = manager;
        this.mWmService = service;
        if ((FtBuild.getRomVersion() >= 9.0d || VivoFreeformUtils.isFos14()) && !WindowManagerService.sEnableShellTransitions) {
            long start = System.currentTimeMillis();
            IconRedrawManger.getInstance(this.mWmService.mContext);
            VSlog.d(TAG, "IconRedrawManger instantiate cost " + (System.currentTimeMillis() - start) + " ms.");
        }
    }

    void resetVivoFreeFormMinimizeStatus() {
        updateMinimizeFreeFormIconPos(new Point(-1, -1));
        this.mFirstApplyMinimizeFreeForm = true;
    }

    void updateMinimizeFreeFormIconPos(Point position) {
        if (position != null) {
            VSlog.d(TAG, "update minimize freeform icon position: " + position);
            this.mFreeFormMinimizeAppIconPos.set(position.x, position.y);
        }
    }

    Point getMinimizeFreeFormIconPos() {
        return new Point(this.mFreeFormMinimizeAppIconPos);
    }

    Point getStoredMinimizeFreeformToPoint() {
        return new Point(this.mFreeformStoredMinimizeToPoint);
    }

    void updateStoredMinimizeFreeformToPoint(Point point) {
        if (point != null) {
            VSlog.d(TAG, "update minimize freeform stored position: " + point);
            this.mFreeformStoredMinimizeToPoint.set(point.x, point.y);
        }
    }

    private Bundle getMinimizeFreeFormDefaultInfo(ActivityRecord record) {
        TaskDisplayArea taskDisplayArea = record.getTaskDisplayArea();
        Task rootTask = record.getRootTask();
        Rect bound = taskDisplayArea.getVivoFreeformTaskDisplayBounds(rootTask);
        float scale = taskDisplayArea.getVivoFreeformTaskScale(rootTask);
        return VivoFreeFormMinimizeHelper.getMinimizeVivoFreeFormInfo(this.mWmService, bound, bound, scale, repetitiveHangUpOperation(), this.mWmService.isVivoFreeformMiniWindowMode(record.appToken), false);
    }

    private boolean repetitiveHangUpOperation() {
        List<Bundle> bundles = this.mVivoFreeformWindowManager.getVivoFreeformTasks();
        boolean repetitive = false;
        if (bundles != null) {
            for (Bundle bundle : bundles) {
                boolean z = bundle.getBoolean("is_minimized", false);
                repetitive = z;
                if (z) {
                    break;
                }
            }
        }
        return repetitive;
    }

    void setMinimizeFreeFormAnimInfo(IBinder windowToken, Bundle bundle) {
        Task rootTask;
        ActivityRecord record = ActivityRecord.forTokenLocked(windowToken);
        if (record == null || (rootTask = record.getRootTask()) == null || rootTask.getTaskDisplayArea() == null) {
            return;
        }
        VSlog.d(TAG, "setMinimizeFreeFormAnimInfo setFreeformMinimizing task:" + rootTask);
        boolean z = true;
        rootTask.setFreeformMinimizing(true);
        if (!rootTask.mFreeFormNeedHangUp) {
            return;
        }
        boolean changeToFold = rootTask.getTaskDisplayArea().isFoldDisplayChangeToSecondary();
        boolean hasDisPlayRotation = (rootTask.mDisplayContent == null || rootTask.mDisplayContent.getAsyncRotationController() == null) ? false : true;
        if (!record.isVisible() && !changeToFold) {
            VSlog.d(TAG, "abort setting minimize anim info process.");
            return;
        }
        ActivityRecord rootActivity = rootTask.getRootActivity();
        ActivityRecord activityRecord = rootActivity != null ? rootActivity : record;
        if (!changeToFold && !hasDisPlayRotation) {
            z = false;
        }
        parseMinimizeFreeFormInfo(bundle, activityRecord, z);
        setMinimizeFreeFormIconLayer(rootActivity != null ? rootActivity : record);
    }

    private void parseMinimizeFreeFormInfo(Bundle bundle, ActivityRecord record, boolean normalParsing) {
        Bundle bundle2 = bundle;
        VivoFreeFormMinimizeAnimInfo info = new VivoFreeFormMinimizeAnimInfo();
        Task rootTask = record.getRootTask();
        if (rootTask != null && rootTask.mDisplayContent != null) {
            Rect content = new Rect();
            InsetsState state = rootTask.mDisplayContent.getInsetsStateController() != null ? rootTask.mDisplayContent.getInsetsStateController().getRawInsetsState() : null;
            if (VivoFreeformUtils.hasImeInsets(state)) {
                int imeTarget = this.mWmService.mAtmService.mTaskOrganizerController.getImeTargetRootTaskIdForVivoFreeform(rootTask.getDisplayId());
                info.mImeTarget = imeTarget == rootTask.mTaskId;
                if (info.mImeTarget) {
                    content.set(state.getDisplayFrame());
                    Insets insets = state.calculateInsets(content, WindowInsets.Type.systemBars() | WindowInsets.Type.ime() | WindowInsets.Type.secIme(), false);
                    content.inset(insets);
                    info.mImeInset = content.bottom;
                }
            }
        }
        if (record.mTransitionController.isShellTransitionsEnabled() && !normalParsing && bundle2 != null) {
            info.setMoveOutScreen(bundle2.getBoolean("moveOutScreen"));
            int[] fromDisplayBound = bundle2.getIntArray("fromDisplayBound");
            if (fromDisplayBound != null && fromDisplayBound.length == 4) {
                info.setFromClipBound(new Rect(fromDisplayBound[0], fromDisplayBound[1], fromDisplayBound[2], fromDisplayBound[3]));
            }
            this.mVivoFreeFormMinimizeAnimInfos.put(record.getRootTaskId(), info);
            VSlog.d(TAG, "ignore normal parsing process, isMoveOutScreen: " + info.isMoveOutScreen() + ", fromDisplayBound: " + Arrays.toString(fromDisplayBound));
            return;
        }
        if (record.mTransitionController.isShellTransitionsEnabled() && !normalParsing && bundle2 == null) {
            this.mVivoFreeFormMinimizeAnimInfos.put(record.getRootTaskId(), info);
            return;
        }
        if (bundle2 == null) {
            bundle2 = getMinimizeFreeFormDefaultInfo(record);
        }
        int[] fromClipBound = bundle2.getIntArray("fromClipBound");
        if (fromClipBound != null && fromClipBound.length == 4) {
            info.setFromClipBound(new Rect(fromClipBound[0], fromClipBound[1], fromClipBound[2], fromClipBound[3]));
        }
        int[] toClipBound = bundle2.getIntArray("toClipBound");
        if (toClipBound != null && toClipBound.length == 4) {
            info.setToClipBound(new Rect(toClipBound[0], toClipBound[1], toClipBound[2], toClipBound[3]));
        }
        float[] cornerRadius = bundle2.getFloatArray("cornerRadius");
        if (cornerRadius != null && cornerRadius.length == 2) {
            info.setFromRadius(cornerRadius[0]);
            info.setToRadius(cornerRadius[1]);
        }
        int[] position = bundle2.getIntArray("position");
        if (position != null && position.length == 2 && !bundle2.getBoolean("repetitive")) {
            info.setHangUpPosition(new Point(position[0], position[1]));
            this.mFreeFormMinimizeIconPos.set(info.getHangUpPosition().x, info.getHangUpPosition().y);
            if (bundle2.getBoolean("moveOutScreen")) {
                updateStoredMinimizeFreeformToPoint(new Point(position[0], position[1]));
            }
        }
        int[] appIconPos = bundle2.getIntArray("appIconPos");
        if (appIconPos != null && appIconPos.length == 2) {
            this.mFreeFormMinimizeAppIconPos.set(appIconPos[0], appIconPos[1]);
        }
        int[] translate = bundle2.getIntArray("translate");
        if (translate != null && translate.length == 2) {
            info.setTranslate(new Point(translate[0], translate[1]));
        }
        int[] offset = bundle2.getIntArray("offset");
        if (offset != null && offset.length == 2) {
            info.setOffset(new Point(offset[0], offset[1]));
        }
        int[] freeformPos = bundle2.getIntArray("freeformPos");
        if (freeformPos != null && freeformPos.length == 2) {
            info.setFreeFormPos(new Point(freeformPos[0], freeformPos[1]));
        }
        info.setIconSize(bundle2.getInt("iconSize"));
        info.setSpringBackX(bundle2.getInt("springBack"));
        info.setRepeatAnim(bundle2.getBoolean("repetitive"));
        info.setMoveOutScreen(bundle2.getBoolean("moveOutScreen"));
        info.setFirstBoot(this.mFirstApplyMinimizeFreeForm);
        info.setBgScaled(bundle2.getBoolean("bgScaled", false));
        info.setIconOffset(bundle2.getInt("iconOffset"));
        this.mVivoFreeFormMinimizeAnimInfos.put(record.getRootTaskId(), info);
        VSlog.d(TAG, "parseMinimizeFreeFormInfo: " + record.getRootTaskId() + ", info: " + info + ", size: " + this.mVivoFreeFormMinimizeAnimInfos.size());
    }

    /* JADX WARN: Removed duplicated region for block: B:34:0x00ef A[Catch: all -> 0x0238, Exception -> 0x0241, TRY_ENTER, TryCatch #9 {Exception -> 0x0241, all -> 0x0238, blocks: (B:22:0x0099, B:24:0x00c4, B:34:0x00ef, B:36:0x00f3, B:41:0x013e, B:40:0x0133), top: B:107:0x0099 }] */
    /* JADX WARN: Removed duplicated region for block: B:55:0x0192  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    private void setMinimizeFreeFormIconLayer(com.android.server.wm.ActivityRecord r23) throws java.lang.Throwable {
        /*
            Method dump skipped, instructions count: 867
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.wm.VivoFreeFormMinimizeAnimHelper.setMinimizeFreeFormIconLayer(com.android.server.wm.ActivityRecord):void");
    }

    private void clearMinimizeFreeFormIconLayer(IBinder windowToken, final String reason) {
        final ActivityRecord record = ActivityRecord.forTokenLocked(windowToken);
        if (record == null) {
            return;
        }
        Runnable r = new Runnable() { // from class: com.android.server.wm.VivoFreeFormMinimizeAnimHelper.1
            @Override // java.lang.Runnable
            public void run() {
                WindowManagerGlobalLock windowManagerGlobalLock = VivoFreeFormMinimizeAnimHelper.this.mWmService.mGlobalLock;
                WindowManagerService.boostPriorityForLockedSection();
                synchronized (windowManagerGlobalLock) {
                    try {
                        Task root = record.getRootTask();
                        if (root == null) {
                            WindowManagerService.resetPriorityAfterLockedSection();
                            return;
                        }
                        VSlog.d(VivoFreeFormMinimizeAnimHelper.TAG, "mFreeFormIconSurfaceControl: " + root.mFreeFormIconSurfaceControl + ", reason: " + reason);
                        if (root.mFreeFormIconSurfaceControl != null && root.mFreeFormIconSurfaceControl.isValid()) {
                            SurfaceControl.Transaction transaction = root.getPendingTransaction();
                            VSlog.d(VivoFreeFormMinimizeAnimHelper.TAG, "mFreeFormIconSurfaceControl is removed.");
                            transaction.remove(root.mFreeFormIconSurfaceControl);
                        }
                        root.mNeedsZBoost = false;
                        root.mFreeFormIconSurfaceControl = null;
                        VivoFreeFormMinimizeAnimHelper.this.mVivoFreeFormMinimizeAnimInfos.remove(root.mTaskId);
                        VSlog.d(VivoFreeFormMinimizeAnimHelper.TAG, "clear freeform minimize anim info done !!!");
                        WindowManagerService.resetPriorityAfterLockedSection();
                    } catch (Throwable th) {
                        WindowManagerService.resetPriorityAfterLockedSection();
                        throw th;
                    }
                }
            }
        };
        if ("end1".equals(reason)) {
            SurfaceAnimationThread.getHandler().post(r);
        } else {
            r.run();
        }
    }

    Bundle getMinimizeFreeFormAnimInfo(IBinder windowToken, Rect outFromClipBound, Rect outToClipBound, Point outTranslate) {
        VivoFreeFormMinimizeAnimInfo info;
        ActivityRecord record = ActivityRecord.forTokenLocked(windowToken);
        if (record == null || (info = this.mVivoFreeFormMinimizeAnimInfos.get(record.getRootTaskId())) == null) {
            return null;
        }
        outFromClipBound.set(info.getFromClipBound());
        outToClipBound.set(info.getToClipBound());
        outTranslate.set(info.getTranslate().x, info.getTranslate().y);
        Bundle bundle = new Bundle();
        bundle.putInt("springBack", info.getSpringBackX());
        bundle.putBoolean("repetitive", info.getRepeatAnimStatus());
        bundle.putIntArray("freeformPos", new int[]{info.getFreeFormPos().x, info.getFreeFormPos().y});
        return bundle;
    }

    VivoFreeFormMinimizeAnimInfo getMinimizeFreeFormShellTransitionInfo(int taskId) {
        VivoFreeFormMinimizeAnimInfo info = this.mVivoFreeFormMinimizeAnimInfos.get(taskId);
        VSlog.d(TAG, "getMinimizeFreeFormShellTransitionInfo: " + info);
        if (info == null) {
            VSlog.d(TAG, "No shell freeform minimized anim info for: " + taskId);
            return null;
        }
        return info;
    }

    /* JADX WARN: Removed duplicated region for block: B:21:0x008a  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    void fillFreeFormMinimizeTransitionInfo(com.android.server.wm.Task r12, vivo.app.vivofreeform.VivoFreeformTaskInfo r13) {
        /*
            r11 = this;
            if (r12 == 0) goto Lf1
            if (r13 != 0) goto L6
            goto Lf1
        L6:
            android.os.Bundle r0 = r13.mExtra
            com.android.server.wm.VivoFreeformWindowManager r1 = r11.mVivoFreeformWindowManager
            java.util.List r1 = r1.getVivoFreeformTasks()
            r2 = 0
            int[] r3 = new int[]{r2}
            if (r1 == 0) goto Lf0
            int r4 = r1.size()
            if (r4 != 0) goto L1d
            goto Lf0
        L1d:
            com.android.server.wm.VivoFreeFormMinimizeAnimHelper$2 r4 = new com.android.server.wm.VivoFreeFormMinimizeAnimHelper$2
            r4.<init>()
            r1.forEach(r4)
            android.util.SparseArray<vivo.app.vivofreeform.VivoFreeFormMinimizeAnimInfo> r4 = r11.mVivoFreeFormMinimizeAnimInfos
            int r5 = r12.mTaskId
            java.lang.Object r4 = r4.get(r5)
            vivo.app.vivofreeform.VivoFreeFormMinimizeAnimInfo r4 = (vivo.app.vivofreeform.VivoFreeFormMinimizeAnimInfo) r4
            java.lang.StringBuilder r5 = new java.lang.StringBuilder
            r5.<init>()
            java.lang.String r6 = "get minimize freeform transition info: "
            java.lang.StringBuilder r5 = r5.append(r6)
            java.lang.StringBuilder r5 = r5.append(r4)
            java.lang.String r5 = r5.toString()
            java.lang.String r6 = "VivoFreeFormMinimizeAnimHelper"
            vivo.util.VSlog.d(r6, r5)
            if (r4 == 0) goto L80
            java.lang.String r5 = "moveOutScreen"
            boolean r7 = r4.isMoveOutScreen()
            r0.putBoolean(r5, r7)
            boolean r5 = r4.isMoveOutScreen()
            if (r5 == 0) goto L70
            android.graphics.Rect r5 = r4.getFromClipBound()
            int r7 = r5.left
            int r8 = r5.top
            int r9 = r5.right
            int r10 = r5.bottom
            int[] r7 = new int[]{r7, r8, r9, r10}
            java.lang.String r8 = "fromDisplayBound"
            r0.putIntArray(r8, r7)
        L70:
            java.lang.String r5 = "isImeTarget"
            boolean r7 = r4.mImeTarget
            r0.putBoolean(r5, r7)
            java.lang.String r5 = "imeInset"
            int r7 = r4.mImeInset
            r0.putInt(r5, r7)
        L80:
            boolean r5 = r11.mFirstApplyMinimizeFreeForm
            if (r5 != 0) goto L8a
            r5 = r3[r2]
            r7 = 1
            if (r5 <= r7) goto L8a
            goto L8b
        L8a:
            r7 = r2
        L8b:
            java.lang.String r5 = "repetitive"
            r0.putBoolean(r5, r7)
            java.lang.String r5 = "minimizeCount"
            r7 = r3[r2]
            r0.putInt(r5, r7)
            java.lang.String r5 = "firstBoot"
            boolean r7 = r11.mFirstApplyMinimizeFreeForm
            r0.putBoolean(r5, r7)
            boolean r5 = r11.mFirstApplyMinimizeFreeForm
            if (r5 == 0) goto La7
            r5 = r1
            goto Lb6
        La7:
            java.util.ArrayList r5 = new java.util.ArrayList
            java.lang.Object r7 = r1.get(r2)
            android.os.Bundle r7 = (android.os.Bundle) r7
            java.util.Set r7 = java.util.Collections.singleton(r7)
            r5.<init>(r7)
        Lb6:
            java.lang.String r7 = "VivoFreeformTasksInfo"
            r0.putParcelableList(r7, r5)
            android.util.SparseArray<vivo.app.vivofreeform.VivoFreeFormMinimizeAnimInfo> r5 = r11.mVivoFreeFormMinimizeAnimInfos
            int r7 = r12.mTaskId
            r5.remove(r7)
            boolean r5 = r11.mFirstApplyMinimizeFreeForm
            if (r5 == 0) goto Lc8
            r11.mFirstApplyMinimizeFreeForm = r2
        Lc8:
            java.lang.StringBuilder r5 = new java.lang.StringBuilder
            r5.<init>()
            java.lang.String r7 = "on transition transition start, minimize: "
            java.lang.StringBuilder r5 = r5.append(r7)
            r2 = r3[r2]
            java.lang.StringBuilder r2 = r5.append(r2)
            java.lang.String r5 = ", tasksBundle: "
            java.lang.StringBuilder r2 = r2.append(r5)
            int r5 = r1.size()
            java.lang.StringBuilder r2 = r2.append(r5)
            java.lang.String r2 = r2.toString()
            vivo.util.VSlog.d(r6, r2)
            return
        Lf0:
            return
        Lf1:
            return
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.wm.VivoFreeFormMinimizeAnimHelper.fillFreeFormMinimizeTransitionInfo(com.android.server.wm.Task, vivo.app.vivofreeform.VivoFreeformTaskInfo):void");
    }

    Bundle getMinimizeFreeFormAnimIconInfo(int taskId) {
        VivoFreeFormMinimizeAnimInfo info = this.mVivoFreeFormMinimizeAnimInfos.get(taskId);
        if (info == null) {
            VSlog.d(TAG, "No freeform minimized anim info for: " + taskId);
            return null;
        }
        Bundle bundle = new Bundle();
        bundle.putFloat("fromRadius", info.getFromRadius());
        bundle.putFloat("toRadius", info.getToRadius());
        bundle.putInt("offset", VivoDragStateImpl.VIEW_DURATION);
        bundle.putFloat("translateY", info.getTranslate().y);
        bundle.putBoolean("moveOutScreen", info.isMoveOutScreen());
        bundle.putBoolean("firstBoot", info.isFirstBoot());
        bundle.putIntArray("freeformPos", new int[]{info.getFreeFormPos().x, info.getFreeFormPos().y});
        bundle.putIntArray("mOffset", new int[]{info.getOffset().x, info.getOffset().y});
        return bundle;
    }

    /* JADX WARN: Removed duplicated region for block: B:23:0x0098  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    void notifyMinimizeFreeFormAnimStatus(android.os.IBinder r15, java.lang.String r16, long r17) {
        /*
            Method dump skipped, instructions count: 421
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.wm.VivoFreeFormMinimizeAnimHelper.notifyMinimizeFreeFormAnimStatus(android.os.IBinder, java.lang.String, long):void");
    }

    private Bitmap createAppIconBmp(ActivityRecord record, int desiredSize) throws Resources.NotFoundException, PackageManager.NameNotFoundException {
        int i;
        int i2;
        Bitmap bitmap = VivoFreeFormMinimizeHelper.createVivoFreeFormAppIconBmp(record, this.mWmService.mContext);
        if (bitmap == null) {
            VSlog.d(TAG, "Minimized freeform app icon is invalid.");
            return null;
        }
        int w = bitmap.getWidth();
        int h = bitmap.getHeight();
        Context localContext = VivoFreeFormMinimizeHelper.createDefaultConfigurationContext(this.mWmService.mContext);
        Resources resources = localContext.getResources();
        if (VivoFreeformUtils.isFos14()) {
            i = 51118278;
        } else {
            i = 51118277;
        }
        int padding = resources.getDimensionPixelSize(i);
        Bitmap newBmp = padding > 0 ? Bitmap.createBitmap(bitmap, padding, padding, w - (padding * 2), h - (padding * 2), (Matrix) null, false) : bitmap;
        Resources resources2 = localContext.getResources();
        if (VivoFreeformUtils.isFos14()) {
            i2 = 51118287;
        } else {
            i2 = 51118286;
        }
        int radius = resources2.getDimensionPixelSize(i2);
        Bitmap scaledBmp = Bitmap.createScaledBitmap(newBmp, desiredSize, desiredSize, false);
        Bitmap output = Bitmap.createBitmap(scaledBmp.getWidth(), scaledBmp.getHeight(), Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(output);
        Paint paint = new Paint();
        paint.setAntiAlias(false);
        Rect rect = new Rect(0, 0, scaledBmp.getWidth(), scaledBmp.getHeight());
        RectF rectF = new RectF(rect);
        paint.setColor(VivoFreeformUtils.isFos14() ? -1 : -394761);
        canvas.drawRoundRect(rectF, radius, radius, paint);
        paint.setXfermode(new PorterDuffXfermode(VivoFreeformUtils.isFos14() ? PorterDuff.Mode.SRC_ATOP : PorterDuff.Mode.SRC_IN));
        canvas.drawBitmap(scaledBmp, rect, rect, paint);
        return output;
    }
}

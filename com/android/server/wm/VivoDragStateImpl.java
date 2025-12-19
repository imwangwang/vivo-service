package com.android.server.wm;

import android.animation.Animator;
import android.animation.PropertyValuesHolder;
import android.animation.TimeInterpolator;
import android.animation.ValueAnimator;
import android.content.pm.PackageManager;
import android.content.res.Resources;
import android.graphics.Matrix;
import android.graphics.Point;
import android.graphics.PointF;
import android.os.Debug;
import android.os.FtBuild;
import android.os.IBinder;
import android.os.PersistableBundle;
import android.os.SystemProperties;
import android.os.UserHandle;
import android.text.TextUtils;
import android.view.DragEvent;
import android.view.IWindow;
import android.view.Surface;
import android.view.SurfaceControl;
import android.view.animation.Interpolator;
import android.view.animation.PathInterpolator;
import com.android.server.display.common.config.LcmContext;
import com.android.server.policy.InputExceptionReport;
import com.vivo.services.qos.scene.SceneConstants;
import com.vivo.services.vpivot.utils.PivotConstant;
import com.vivo.vdragdrop.manager.IDropSupportCallback;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoDragStateImpl implements IVivoDragState {
    public static final float CSD_ALPHA_FROM = 1.0f;
    public static final float CSD_ALPHA_TO = 0.0f;
    public static final int CSD_DURATION = 400;
    public static final float CSD_SCALE_FROM = 1.0f;
    public static final float CSD_SCALE_TO = 0.0f;
    private static final String DRAG_ENHANCED = "vivo.dragdrop.extra.isDragEnhanced";
    public static final int ISLAND_DURATION = 300;
    private static final String PROPERTY_ALPHA = "alpha";
    private static final String PROPERTY_SCALE = "scale";
    private static final String PROPERTY_X = "x";
    private static final String PROPERTY_Y = "y";
    static final String TAG = "VivoDragStateImpl";
    public static final int VIEW_DURATION = 350;
    private static final String mApkType = "application/vnd.android.package-archive";
    private static final String mAudioType = "audio/";
    private static final String mImageType = "image/";
    private static final String mTxtType = "text/";
    private static final String mVideoType = "video/";
    private static final String mVivoImageMimeType = "image/";
    private static final String mVivoVideoMimeType = "video/";
    private static final float newScaleFactor = 0.5f;
    private static final float scaleInFactor = 0.15f;
    private static final float scaleOutXFactor = 0.12f;
    private static final float scaleOutYFactor = 0.2f;
    ValueAnimator csdRestoreAnimator;
    ValueAnimator csdScaleAnimator;
    ValueAnimator inAnimator;
    boolean isNight;
    DragState mDragState;
    private WindowState mDragWindowState;
    private WindowManagerService mService;
    int mShadowViewInterval;
    ValueAnimator outAnimator;
    static final boolean DEBUG_GLOBALDRAG = SystemProperties.getBoolean("persist.vivo.globaldragdebug", true);
    private static final List<String> mVivoDocMimeType = new ArrayList(Arrays.asList("text/plain", "presentation", "sheet", SceneConstants.CameraModuleId.DOCUMENT_ID));
    private static final Interpolator VIEW_APPEAR_INTERPOLATOR = new PathInterpolator(0.25f, 0.1f, 0.25f, 1.0f);
    private static final List<String> mDocType = new ArrayList(Arrays.asList("pdf", ".sheet", ".document", ".presentation", "-excel"));
    private static final List<String> mRarType = new ArrayList(Arrays.asList("application/zip", "application/rar", "application/7z"));
    static final boolean DEBUG_ISLANDDRAG = SystemProperties.getBoolean("persist.vivo.islandDragDebug", false);
    private static final Interpolator ISLAND_INTERPOLATOR = new PathInterpolator(0.28f, 0.4f, 0.2f, 1.0f);
    public static float DESIRE_DP_W = 135.0f;
    public static float DESIRE_DP_H = 88.0f;
    private static final Interpolator CSD_INTERPOLATOR = new PathInterpolator(0.25f, 0.1f, 0.25f, 1.0f);
    DragStateAttachFrame mDragAttachInd = null;
    final Interpolator mPathReturnInterpolator = new PathInterpolator(0.25f, 0.1f, 0.25f, 1.0f);
    boolean mCanShare = false;
    int mShareCode = 0;
    boolean mCanDrop = false;
    Object lockDrop = new Object();
    DragCornerHint mDragHin = null;
    private String mMimeType = "";
    private final float[] sTmpFloat9 = new float[9];
    String mFileType = "";
    String mFileNum = "";
    String mSendMutiple = "";
    String mSendAppType = "2";
    String mSendPrivate = "";
    String mSendPage = "notActivity";
    String mSendScene = "";
    String mRandomId = "";
    int comsumeState = 0;
    boolean inScaleDown = false;
    boolean inScaleRestore = false;
    public float desireScale = 1.0f;

    public VivoDragStateImpl(DragState state) {
        this.isNight = false;
        this.mDragState = state;
        this.mService = this.mDragState.mService;
        if (DragDropController.OS5_ENABLE) {
            computeScale();
            DisplayContent defaultDc = this.mService.getDefaultDisplayContentLocked();
            if (defaultDc != null) {
                int uiMode = defaultDc.getConfiguration().uiMode & 48;
                this.isNight = uiMode == 32;
            }
        }
    }

    public void setDragStateAttach(DisplayContent displaycontent, WindowManagerService wms, IBinder winBinder) throws Resources.NotFoundException {
        int dimensionPixelSize;
        if (this.mDragState != null && this.mDragState.mDataDescription != null && this.mDragState.mDataDescription.getMimeTypeCount() > 0) {
            this.mMimeType = this.mDragState.mDataDescription.getMimeType(0);
            if (this.mMimeType.startsWith("image/")) {
                dimensionPixelSize = this.mService.mContext.getResources().getDimensionPixelSize(51119268);
            } else {
                dimensionPixelSize = this.mService.mContext.getResources().getDimensionPixelSize(51119269);
            }
            this.mShadowViewInterval = dimensionPixelSize;
            this.mDragAttachInd = new DragStateAttachFrame(displaycontent, wms, winBinder, this.mDragState.mData != null ? this.mDragState.mData.getItemCount() : 0);
        }
    }

    public void hideDragInd() {
        if (this.mDragState == null) {
            return;
        }
        if (this.mDragAttachInd != null && this.mDragState.mTargetWindow != null && this.mDragState.mTargetWindow.mActivityRecord == null) {
            this.mDragAttachInd.hide(this.mDragState.mTargetWindow.toString());
        } else if (this.mDragAttachInd != null && this.mDragState.mTargetWindow == null) {
            VSlog.w("WindowManager", "targetwindow is null and dragattachind is not null");
        }
    }

    public boolean isVivoSplitDragDrop() {
        return this.mService != null && VivoMultiWindowConfig.IS_VIVO_SPLIT_DRAGDROP && this.mService.mVivoSplitScreenManager.isVivoMultiWindowSupport() && (this.mService.mAtmService.isSplitScreenModeActivated() || (this.mService.isVivoFreeformValid() && this.mService.isInVivoFreeform()));
    }

    public TimeInterpolator getReturnInterpolator() {
        return this.mPathReturnInterpolator;
    }

    @Deprecated
    public void updateAttachIndAnimationByTransaction(ValueAnimator animation, SurfaceControl.Transaction transaction, String ANIMATED_PROPERTY_X, String ANIMATED_PROPERTY_Y, String ANIMATED_PROPERTY_ALPHA, String ANIMATED_PROPERTY_SCALE) {
        PointF pos;
        if (!isVivoSplitDragDrop() || this.mDragAttachInd == null || !this.mDragAttachInd.isSurfaceValid() || (pos = getCurrentIndPos(((Float) animation.getAnimatedValue(ANIMATED_PROPERTY_X)).floatValue(), ((Float) animation.getAnimatedValue(ANIMATED_PROPERTY_Y)).floatValue())) == null) {
            return;
        }
        this.mDragAttachInd.setPositionByTransaction(transaction, pos.x, pos.y);
        this.mDragAttachInd.setAlphaByTransaction(transaction, ((Float) animation.getAnimatedValue(ANIMATED_PROPERTY_ALPHA)).floatValue());
        this.mDragAttachInd.setMatrixByTransactionNotApply(transaction, ((Float) animation.getAnimatedValue(ANIMATED_PROPERTY_SCALE)).floatValue(), 0.0f, 0.0f, ((Float) animation.getAnimatedValue(ANIMATED_PROPERTY_SCALE)).floatValue());
    }

    public void destroyIndSurface(SurfaceControl.Transaction transaction) {
        if (this.mDragAttachInd != null) {
            this.mDragAttachInd.destroySurface(transaction);
        }
        if (DragDropController.N_ENABLE && this.mDragHin != null) {
            this.mDragHin.destroySurface(transaction);
        }
    }

    private String getPkgName(WindowState windowstate) {
        if (windowstate != null && windowstate.mActivityRecord != null) {
            return windowstate.mActivityRecord.packageName;
        }
        return null;
    }

    public void dragRecipientEntered(IWindow window) {
        WindowState tmp;
        WindowManagerGlobalLock windowManagerGlobalLock = this.mService.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                if (!DragDropController.N_ENABLE && this.mService.mVivoSplitScreenManager.isVivoMultiWindowSupport() && VivoMultiWindowConfig.IS_VIVO_SPLIT_DRAGDROP && this.mDragAttachInd != null && this.mDragAttachInd.isAttachEnable() && this.mDragState.mDataDescription != null && this.mDragState.mDataDescription.getMimeTypeCount() > 0 && (this.mService.mAtmService.isSplitScreenModeActivated() || (this.mService.isVivoFreeformValid() && this.mService.isInVivoFreeform() && !"cn.wps.moffice_eng".equals(getPkgName(this.mDragState.mTargetWindow))))) {
                    IBinder winBinder = window != null ? window.asBinder() : null;
                    if (WindowManagerDebugConfig.DEBUG_DRAG && this.mDragState.mSurfaceControl != null) {
                        VSlog.i(TAG, "dragstate Entered to winBinder " + winBinder + " " + window + " " + this.mDragState.mLocalWin + " w " + this.mDragState.mSurfaceControl.getWidth() + " h " + this.mDragState.mSurfaceControl.getHeight() + " x " + this.mDragState.mCurrentX + " y " + this.mDragState.mCurrentY + " targetwindow " + this.mDragState.mTargetWindow + " " + (this.mDragState.mDataDescription != null ? this.mDragState.mDataDescription : "null"));
                    }
                    PointF indPos = getCurrentIndPos();
                    if (winBinder != null && winBinder != this.mDragState.mLocalWin && indPos != null && this.mDragState.mTargetWindow != null && this.mDragState.mTargetWindow.mActivityRecord != null) {
                        boolean showDragIndex = VivoMultiWindowConfig.getInstance().isVivoAllowAllTypeDragIndMaskApp(getPkgName(this.mDragState.mTargetWindow));
                        VSlog.d(TAG, "allow showing drag index: " + showDragIndex);
                        if (this.mDragState.mDataDescription != null && showDragIndex) {
                            boolean ifSetupNew = this.mDragAttachInd.setupSurfaceAndShow(indPos.x, indPos.y, 1);
                            if (ifSetupNew) {
                                this.mDragAttachInd.vivoDrawSplitInd();
                            } else {
                                this.mDragAttachInd.show();
                            }
                        }
                    }
                }
                VSlog.i(TAG, "VivoDragStateImpl dragRecipientEntered. mDragHin=" + this.mDragHin);
                if (DragDropController.N_ENABLE && this.mDragHin != null && this.mDragHin.isAttachEnable() && this.mDragState.mDataDescription != null && this.mDragState.mDataDescription.getMimeTypeCount() > 0) {
                    IBinder winBinder2 = window != null ? window.asBinder() : null;
                    PointF indPos2 = getCurrentIndPosForHint();
                    if (WindowManagerDebugConfig.DEBUG_DRAG && this.mDragState.mSurfaceControl != null) {
                        VSlog.i(TAG, "dragstate Entered to winBinder " + winBinder2 + " " + window + " " + this.mDragState.mLocalWin + " w " + this.mDragState.mSurfaceControl.getWidth() + " h " + this.mDragState.mSurfaceControl.getHeight() + " x " + this.mDragState.mCurrentX + " y " + this.mDragState.mCurrentY + " targetwindow " + this.mDragState.mTargetWindow + " " + (this.mDragState.mDataDescription != null ? this.mDragState.mDataDescription : "null") + " indPos=" + indPos2 + " targetIsActivity=" + (this.mDragState.mTargetWindow != null ? this.mDragState.mTargetWindow.mActivityRecord : null));
                    }
                    if (winBinder2 != null && indPos2 != null && this.mDragState.mTargetWindow != null) {
                        if (winBinder2 != this.mDragState.mLocalWin && !this.mDragState.inDragWin) {
                            boolean ifSetupNew2 = this.mDragHin.setupSurfaceAndShow(indPos2.x, indPos2.y, 1);
                            VSlog.i(TAG, "VivoDragStateImpl dragRecipientEntered. ifSetupNew=" + ifSetupNew2 + " mDragHin=" + this.mDragHin + " mCanDrop=" + this.mCanDrop + ",  new inDragWin=" + this.mDragState.inDragWin);
                            this.mDragHin.updateIndContent((!this.mCanDrop || this.mService.mDragDropController.isNetPicNotSuccess()) ? DragCornerHint.TYPE_NOACCEPT : DragCornerHint.TYPE_NUM);
                            this.mDragHin.show();
                            if (!this.mCanDrop) {
                                String pkg = null;
                                WindowManagerGlobalLock windowManagerGlobalLock2 = this.mService.mGlobalLock;
                                WindowManagerService.boostPriorityForLockedSection();
                                synchronized (windowManagerGlobalLock2) {
                                    try {
                                        tmp = this.mService.windowForClientLocked((Session) null, window, false);
                                        if (tmp != null) {
                                            ActivityRecord activityRecord = tmp.mActivityRecord;
                                            pkg = tmp.mAttrs.packageName;
                                        }
                                    } finally {
                                        WindowManagerService.resetPriorityAfterLockedSection();
                                    }
                                }
                                WindowManagerService.resetPriorityAfterLockedSection();
                                VSlog.i(TAG, "VivoDragStateImpl entered.   tmp=" + tmp + " pkg=" + pkg);
                                final boolean preCanShare = this.mCanShare;
                                final int preShareCode = this.mShareCode;
                                this.mService.mDragDropController.isSupportShareOrShop(pkg, (String) null, (DragEvent) null, new IDropSupportCallback() { // from class: com.android.server.wm.VivoDragStateImpl.1
                                    public void onCallback(int resultCode) {
                                        WindowManagerGlobalLock windowManagerGlobalLock3 = VivoDragStateImpl.this.mService.mGlobalLock;
                                        WindowManagerService.boostPriorityForLockedSection();
                                        synchronized (windowManagerGlobalLock3) {
                                            try {
                                                if (10200 == resultCode) {
                                                    VivoDragStateImpl.this.mCanShare = true;
                                                    VivoDragStateImpl.this.mShareCode = 10200;
                                                } else if (10203 == resultCode) {
                                                    VivoDragStateImpl.this.mCanShare = true;
                                                    VivoDragStateImpl.this.mShareCode = 10203;
                                                } else if (10100 == resultCode) {
                                                    VivoDragStateImpl.this.mCanShare = true;
                                                    VivoDragStateImpl.this.mShareCode = 10100;
                                                } else {
                                                    VivoDragStateImpl.this.mCanShare = false;
                                                    VivoDragStateImpl.this.mShareCode = 0;
                                                }
                                                VSlog.i(VivoDragStateImpl.TAG, "VivoDragStateImpl entered supportcallback. resultCode=" + resultCode + " mCanDrop=" + VivoDragStateImpl.this.mCanDrop + " mCanShare=" + VivoDragStateImpl.this.mCanShare + " preCanShare=" + preCanShare);
                                                if (preCanShare != VivoDragStateImpl.this.mCanShare || preShareCode != preShareCode) {
                                                    VivoDragStateImpl.this.mDragHin.updateIndContent((!VivoDragStateImpl.this.mCanDrop || VivoDragStateImpl.this.mService.mDragDropController.isNetPicNotSuccess()) ? DragCornerHint.TYPE_NOACCEPT : DragCornerHint.TYPE_NUM);
                                                }
                                            } catch (Throwable th) {
                                                WindowManagerService.resetPriorityAfterLockedSection();
                                                throw th;
                                            }
                                        }
                                        WindowManagerService.resetPriorityAfterLockedSection();
                                    }
                                });
                            }
                        } else if (winBinder2 == this.mDragState.mLocalWin || this.mDragState.inDragWin) {
                            VSlog.i(TAG, "VivoDragStateImpl dragRecipientEntered.2 winBinder equals. mCanDrop=" + this.mCanDrop + ",  inDragWin=" + this.mDragState.inDragWin);
                            if (this.mDragState.inDragWin) {
                                if (this.mDragHin.mDragItemCount > 1) {
                                    this.mDragHin.updateIndContent(DragCornerHint.TYPE_NUM);
                                    this.mDragHin.show();
                                } else {
                                    this.mDragHin.hide();
                                }
                            } else {
                                this.mDragHin.setupSurfaceAndShow(indPos2.x, indPos2.y, 1);
                                this.mDragHin.updateIndContent((!this.mCanDrop || this.mService.mDragDropController.isNetPicNotSuccess()) ? DragCornerHint.TYPE_NOACCEPT : DragCornerHint.TYPE_NUM);
                                this.mDragHin.show();
                            }
                        }
                    }
                }
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
    }

    public void dragRecipientExited(IWindow window) throws Surface.OutOfResourcesException, IllegalArgumentException {
        if (!DragDropController.N_ENABLE && this.mService.mVivoSplitScreenManager.isVivoMultiWindowSupport() && VivoMultiWindowConfig.IS_VIVO_SPLIT_DRAGDROP && this.mDragAttachInd != null && this.mDragAttachInd.isAttachEnable() && (this.mService.mAtmService.isSplitScreenModeActivated() || (this.mService.isVivoFreeformValid() && this.mService.isInVivoFreeform()))) {
            IBinder winBinder = window != null ? window.asBinder() : null;
            if (WindowManagerDebugConfig.DEBUG_DRAG && this.mDragState.mSurfaceControl != null) {
                VSlog.i(TAG, "dragstate Exited from winBinder " + winBinder + " " + window + " " + this.mDragState.mLocalWin + " w " + this.mDragState.mSurfaceControl.getWidth() + " h " + this.mDragState.mSurfaceControl.getHeight() + " x " + this.mDragState.mCurrentX + " y " + this.mDragState.mCurrentY);
            }
            if (winBinder != null && winBinder != this.mDragState.mLocalWin) {
                this.mDragAttachInd.hide(LcmContext.SPS_ACTION_EXIT);
            }
        }
        if (DragDropController.N_ENABLE && this.mDragHin != null && this.mDragHin.isAttachEnable()) {
            IBinder winBinder2 = window != null ? window.asBinder() : null;
            if (WindowManagerDebugConfig.DEBUG_DRAG && this.mDragState.mSurfaceControl != null) {
                VSlog.i(TAG, "dragstate Exited from winBinder " + winBinder2 + "  " + window + "  " + this.mDragState.mLocalWin + " w " + this.mDragState.mSurfaceControl.getWidth() + " h " + this.mDragState.mSurfaceControl.getHeight() + " x " + this.mDragState.mCurrentX + " y " + this.mDragState.mCurrentY + " inDragWin=" + this.mDragState.inDragWin + " mCanDrop=" + this.mCanDrop);
            }
            if (winBinder2 != null && winBinder2 != this.mDragState.mLocalWin) {
                this.mDragHin.updateIndContent((!this.mCanDrop || this.mService.mDragDropController.isNetPicNotSuccess()) ? DragCornerHint.TYPE_NOACCEPT : DragCornerHint.TYPE_NUM);
                return;
            }
            if (winBinder2 != null && winBinder2 == this.mDragState.mLocalWin && !this.mDragState.inDragWin) {
                PointF indPos = getCurrentIndPosForHint();
                boolean ifSetupNew = this.mDragHin.setupSurfaceAndShow(indPos.x, indPos.y, 1);
                this.mDragHin.updateIndContent((!this.mCanDrop || this.mService.mDragDropController.isNetPicNotSuccess()) ? DragCornerHint.TYPE_NOACCEPT : DragCornerHint.TYPE_NUM);
                VSlog.i(TAG, "dragRecipientExited ifSetupNew=" + ifSetupNew);
                if (!ifSetupNew) {
                    this.mDragHin.show();
                }
            }
        }
    }

    public void moveDragIndPosInTransaction(SurfaceControl.Transaction transaction) {
        if (!DragDropController.N_ENABLE && this.mService.mVivoSplitScreenManager.isVivoMultiWindowSupport() && VivoMultiWindowConfig.IS_VIVO_SPLIT_DRAGDROP && this.mDragAttachInd != null && this.mDragAttachInd.isAttachEnable() && (this.mService.mAtmService.isSplitScreenModeActivated() || (this.mService.isVivoFreeformValid() && this.mService.isInVivoFreeform()))) {
            if (WindowManagerDebugConfig.DEBUG_DRAG && this.mDragState.mSurfaceControl != null) {
                VSlog.i(TAG, "dragstate move w=" + this.mDragState.mSurfaceControl.getWidth() + " h=" + this.mDragState.mSurfaceControl.getHeight() + " currentX " + this.mDragState.mCurrentX + " currentY " + this.mDragState.mCurrentY);
            }
            PointF indPos = getCurrentIndPos();
            if (indPos != null) {
                if (WindowManagerDebugConfig.DEBUG_DRAG) {
                    VSlog.i(TAG, "dragstate move indpos x = " + indPos.x + " y = " + indPos.y);
                }
                this.mDragAttachInd.setPositionInTransaction(transaction, indPos.x, indPos.y);
            }
        }
        if (DragDropController.N_ENABLE && this.mDragHin != null && this.mDragHin.isAttachEnable()) {
            if (WindowManagerDebugConfig.DEBUG_DRAG && WindowManagerDebugConfig.DEBUG_WINDOW_TRACE && this.mDragState.mSurfaceControl != null) {
                VSlog.i(TAG, "dragstate move w=" + this.mDragState.mSurfaceControl.getWidth() + " h=" + this.mDragState.mSurfaceControl.getHeight() + " currentX " + this.mDragState.mCurrentX + " currentY " + this.mDragState.mCurrentY);
            }
            PointF indPos2 = getCurrentIndPosForHint();
            if (indPos2 != null) {
                if (WindowManagerDebugConfig.DEBUG_DRAG && WindowManagerDebugConfig.DEBUG_WINDOW_TRACE) {
                    VSlog.i(TAG, "dragstate move indpos x = " + indPos2.x + " y = " + indPos2.y);
                }
                this.mDragHin.setPositionInTransaction(transaction, indPos2.x, indPos2.y);
            }
        }
    }

    public void setCornerHintAttach(DisplayContent displaycontent, WindowManagerService wms, IBinder winBinder) throws Resources.NotFoundException, Surface.OutOfResourcesException, IllegalArgumentException {
        int dimensionPixelSize;
        if (this.mDragState == null) {
            return;
        }
        int dragCount = 0;
        VSlog.i(TAG, "setCornerHintAttach mDragState.mDataDescription != null=" + (this.mDragState.mDataDescription != null) + " 2=" + (this.mDragState.mDataDescription != null && this.mDragState.mDataDescription.getMimeTypeCount() > 0));
        if (this.mDragState.mDataDescription != null && this.mDragState.mDataDescription.getMimeTypeCount() > 0) {
            int count = this.mDragState.mDataDescription.getMimeTypeCount();
            int itemCount = this.mDragState.mData != null ? this.mDragState.mData.getItemCount() : 0;
            this.mMimeType = this.mDragState.mDataDescription.getMimeType(0);
            int dragCount2 = this.mDragState.mData != null ? this.mDragState.mData.getItemCount() : 0;
            VSlog.i(TAG, "setCornerHintAttach count=" + count + " mMimeType=" + this.mMimeType + " itemCount=" + itemCount + " dragCount=" + dragCount2 + " callers=" + Debug.getCallers(5));
            if (DragDropController.OFFSET_ENABLE && !"com.vivo.gallery".equals(this.mDragState.inPkg)) {
                this.mShadowViewInterval = 0;
            } else {
                if (this.mMimeType.startsWith("image/")) {
                    dimensionPixelSize = this.mService.mContext.getResources().getDimensionPixelSize(51119268);
                } else {
                    dimensionPixelSize = this.mService.mContext.getResources().getDimensionPixelSize(51119269);
                }
                this.mShadowViewInterval = dimensionPixelSize;
            }
            this.mDragHin = new DragCornerHint(displaycontent, wms, this, winBinder, dragCount2);
            dragCount = dragCount2;
        }
        if (DragDropController.N_ENABLE && dragCount > 1 && this.mDragHin != null && this.mDragHin.isAttachEnable() && this.mDragState.mDataDescription != null && this.mDragState.mDataDescription.getMimeTypeCount() > 0) {
            PointF indPos = getCurrentIndPosForHint();
            VSlog.i(TAG, "setCornerHintAttach before first show.dragCount=" + dragCount + " winBinder=" + winBinder + " mDragState.mTargetWindow=" + this.mDragState.mTargetWindow);
            if (winBinder != null && indPos != null && this.mDragState.mTargetWindow != null) {
                boolean ifSetupNew = this.mDragHin.setupSurfaceAndShow(this.mDragHin.mIndWidthPx, this.mDragHin.mIndHeightPx, indPos.x, indPos.y, 1, false);
                if (ifSetupNew) {
                    this.mDragHin.updateIndContent(DragCornerHint.TYPE_NUM);
                } else {
                    this.mDragHin.show();
                }
            }
        }
    }

    PointF getCurrentIndPosForHint() {
        return getCurrentIndPosForHint(false, false);
    }

    PointF getCurrentIndPosForHint(boolean isCsdRestore, boolean specCase) {
        if (this.mDragState.mSurfaceControl == null || this.mDragHin == null) {
            return null;
        }
        float surfacePosX = this.mDragState.mCurrentX - this.mDragState.mThumbOffsetX;
        float surfacePosY = this.mDragState.mCurrentY - this.mDragState.mThumbOffsetY;
        Point dragIndexPoint = this.mDragHin.getDragIndexPoint();
        int surfaceWidth = this.mDragState.mSurfaceControl.getWidth();
        int surfaceHeight = this.mDragState.mSurfaceControl.getHeight();
        float surfaceRighTopX = this.mDragState.mCurrentX + (this.mDragState.mThumbOffsetX - this.mDragState.offSetHintX);
        float indPosX = ((surfaceRighTopX - (dragIndexPoint.x / 2.0f)) - this.mShadowViewInterval) - this.mDragHin.offSetToCenter;
        float indPosY = ((this.mDragState.mCurrentY - (this.mDragState.mThumbOffsetY - this.mDragState.offSetHintY)) - (dragIndexPoint.y / 2.0f)) + this.mShadowViewInterval + this.mDragHin.offSetToCenter;
        if ((isInIslandScale() && !isInIslandAnim() && !isCsdRestore) || specCase) {
            VSlog.i(TAG, "getCurrentIndPosForHint here ");
            indPosX = ((this.mDragState.mCurrentX + (((this.mDragState.mThumbOffsetX - this.mDragState.offSetHintX) - this.mShadowViewInterval) * this.desireScale)) - (dragIndexPoint.x / 2.0f)) - this.mDragHin.offSetToCenter;
            indPosY = ((this.mDragState.mCurrentY - (((this.mDragState.mThumbOffsetY - this.mDragState.offSetHintY) - this.mShadowViewInterval) * this.desireScale)) - (dragIndexPoint.y / 2.0f)) + this.mDragHin.offSetToCenter;
        }
        if (DEBUG_GLOBALDRAG) {
            VSlog.i(TAG, "getCurrentIndPosForHint mDragState.mCurrentX=" + this.mDragState.mCurrentX + " mDragState.mThumbOffsetX=" + this.mDragState.mThumbOffsetX + " mDragState.mCurrentY=" + this.mDragState.mCurrentY + " mDragState.mThumbOffsetY=" + this.mDragState.mThumbOffsetY + " surfacePosX=" + surfacePosX + " surfacePosY=" + surfacePosY + " mIndHeightPx=" + this.mDragHin.mIndHeightPx + ", mDragState.mAnimatedScale=" + this.mDragState.mAnimatedScale + " mIndWidthPx=" + this.mDragHin.mIndWidthPx + " surfaceWidth=" + surfaceWidth + " hintofftocenter=" + this.mDragHin.offSetToCenter + " surfaceHeight=" + surfaceHeight + " surfaceRighTopX=" + surfaceRighTopX + " indPosX=" + indPosX + " indPosY=" + indPosY + " mShadowViewInterval=" + this.mShadowViewInterval);
        }
        return new PointF(indPosX, indPosY);
    }

    PointF getOriginIndPosForHint() {
        if (this.mDragState.mSurfaceControl == null || this.mDragHin == null) {
            return null;
        }
        Point dragIndexPoint = this.mDragHin.getDragIndexPoint();
        float surfaceRighTopX = this.mDragState.mOriginalX + (this.mDragState.mThumbOffsetX - this.mDragState.offSetHintX);
        float indPosX = ((surfaceRighTopX - (dragIndexPoint.x / 2.0f)) - this.mShadowViewInterval) - this.mDragHin.offSetToCenter;
        float indPosY = ((this.mDragState.mOriginalY - (this.mDragState.mThumbOffsetY - this.mDragState.offSetHintY)) - (dragIndexPoint.y / 2.0f)) + this.mShadowViewInterval + this.mDragHin.offSetToCenter;
        if (DEBUG_GLOBALDRAG) {
            VSlog.i(TAG, "getOriginIndPosForHint indPosX=" + indPosX + " indPosY=" + indPosY + " mDragState.mCurrentX=" + this.mDragState.mCurrentX + " mDragState.mCurrentY=" + this.mDragState.mCurrentY + " mDragState.mOriginalX=" + this.mDragState.mOriginalX + " dragIndexPoint=" + dragIndexPoint + " mDragState.mOriginalY=" + this.mDragState.mOriginalY + " mDragState.mThumbOffsetX=" + this.mDragState.mThumbOffsetX + " mDragState.mThumbOffsetY=" + this.mDragState.mThumbOffsetY + " offSetHintX=" + this.mDragState.offSetHintX + " offSetHintY=" + this.mDragState.offSetHintY + " hintofftocenter=" + this.mDragHin.offSetToCenter);
        }
        return new PointF(indPosX, indPosY);
    }

    public void notifyVirtualDropResult(boolean result, boolean first, IWindow win) {
        synchronized (this.lockDrop) {
            VSlog.i(TAG, "notifyVirtualDropResult old=" + this.mCanDrop + ", new=" + result + " first=" + first + " callers=" + Debug.getCallers(5));
            if (this.mCanDrop != result || first) {
                this.mCanDrop = result;
                if (this.mDragHin != null) {
                    this.mDragHin.updateIndContent((!this.mCanDrop || this.mService.mDragDropController.isNetPicNotSuccess()) ? DragCornerHint.TYPE_NOACCEPT : DragCornerHint.TYPE_NUM);
                }
            }
        }
    }

    public void createHintReturnAnimator() {
        if (this.mDragHin != null) {
            this.mDragHin.createHintReturnAnimator();
        }
    }

    private class ViewInAnimationListener implements ValueAnimator.AnimatorUpdateListener, Animator.AnimatorListener {
        private ViewInAnimationListener() {
        }

        @Override // android.animation.ValueAnimator.AnimatorUpdateListener
        public void onAnimationUpdate(ValueAnimator animation) {
            try {
                SurfaceControl.Transaction transaction = (SurfaceControl.Transaction) VivoDragStateImpl.this.mService.mTransactionFactory.get();
                try {
                    transaction.setAlpha(VivoDragStateImpl.this.mDragState.mSurfaceControl, ((Float) animation.getAnimatedValue(VivoDragStateImpl.PROPERTY_ALPHA)).floatValue());
                    int width = VivoDragStateImpl.this.mDragState.mSurfaceControl.getWidth();
                    int height = VivoDragStateImpl.this.mDragState.mSurfaceControl.getHeight();
                    Matrix matrix = new Matrix();
                    float centerX = width / 2.0f;
                    float centerY = height / 2.0f;
                    float transX = VivoDragStateImpl.this.mDragState.mCurrentX - VivoDragStateImpl.this.mDragState.mThumbOffsetX;
                    float transY = VivoDragStateImpl.this.mDragState.mCurrentY - VivoDragStateImpl.this.mDragState.mThumbOffsetY;
                    matrix.setScale(((Float) animation.getAnimatedValue(VivoDragStateImpl.PROPERTY_SCALE)).floatValue(), ((Float) animation.getAnimatedValue(VivoDragStateImpl.PROPERTY_SCALE)).floatValue(), centerX, centerY);
                    matrix.postTranslate(transX, transY);
                    transaction.setMatrix(VivoDragStateImpl.this.mDragState.mSurfaceControl, matrix, VivoDragStateImpl.this.sTmpFloat9);
                    if (VivoDragStateImpl.this.mDragHin != null && VivoDragStateImpl.this.mDragHin.mShown && VivoDragStateImpl.this.mDragHin.mSurfaceControl != null) {
                        if (VivoDragStateImpl.this.inAnimator != null && VivoDragStateImpl.this.outAnimator == null && (VivoDragStateImpl.this.mDragState.mCurrentX != VivoDragStateImpl.this.mDragState.mOriginalX || VivoDragStateImpl.this.mDragState.mCurrentY != VivoDragStateImpl.this.mDragState.mOriginalY)) {
                            transaction.setPosition(VivoDragStateImpl.this.mDragHin.mSurfaceControl, (((Float) animation.getAnimatedValue(VivoDragStateImpl.PROPERTY_X)).floatValue() + VivoDragStateImpl.this.mDragState.mCurrentX) - VivoDragStateImpl.this.mDragState.mOriginalX, (((Float) animation.getAnimatedValue(VivoDragStateImpl.PROPERTY_Y)).floatValue() + VivoDragStateImpl.this.mDragState.mCurrentY) - VivoDragStateImpl.this.mDragState.mOriginalY);
                        } else {
                            transaction.setPosition(VivoDragStateImpl.this.mDragHin.mSurfaceControl, ((Float) animation.getAnimatedValue(VivoDragStateImpl.PROPERTY_X)).floatValue(), ((Float) animation.getAnimatedValue(VivoDragStateImpl.PROPERTY_Y)).floatValue());
                        }
                        transaction.setAlpha(VivoDragStateImpl.this.mDragHin.mSurfaceControl, ((Float) animation.getAnimatedValue(VivoDragStateImpl.PROPERTY_ALPHA)).floatValue());
                    }
                    transaction.apply();
                    if (transaction != null) {
                        transaction.close();
                    }
                } finally {
                }
            } catch (Exception e) {
                VSlog.e(VivoDragStateImpl.TAG, "ViewInAnimationListener. e", e);
            }
        }

        @Override // android.animation.Animator.AnimatorListener
        public void onAnimationStart(Animator animator) {
        }

        @Override // android.animation.Animator.AnimatorListener
        public void onAnimationCancel(Animator animator) {
        }

        @Override // android.animation.Animator.AnimatorListener
        public void onAnimationRepeat(Animator animator) {
        }

        @Override // android.animation.Animator.AnimatorListener
        public void onAnimationEnd(Animator animator) {
            WindowManagerGlobalLock windowManagerGlobalLock = VivoDragStateImpl.this.mService.mGlobalLock;
            WindowManagerService.boostPriorityForLockedSection();
            synchronized (windowManagerGlobalLock) {
                try {
                    VSlog.i("DragState", "ViewInAnimator end.");
                    VivoDragStateImpl.this.inAnimator = null;
                } catch (Throwable th) {
                    WindowManagerService.resetPriorityAfterLockedSection();
                    throw th;
                }
            }
            WindowManagerService.resetPriorityAfterLockedSection();
        }
    }

    private class ViewOutAnimationListener implements ValueAnimator.AnimatorUpdateListener, Animator.AnimatorListener {
        private ViewOutAnimationListener() {
        }

        @Override // android.animation.ValueAnimator.AnimatorUpdateListener
        public void onAnimationUpdate(ValueAnimator animation) {
            try {
                SurfaceControl.Transaction transaction = (SurfaceControl.Transaction) VivoDragStateImpl.this.mService.mTransactionFactory.get();
                try {
                    transaction.setAlpha(VivoDragStateImpl.this.mDragState.mSurfaceControl, ((Float) animation.getAnimatedValue(VivoDragStateImpl.PROPERTY_ALPHA)).floatValue());
                    int width = VivoDragStateImpl.this.mDragState.mSurfaceControl.getWidth();
                    int height = VivoDragStateImpl.this.mDragState.mSurfaceControl.getHeight();
                    Matrix matrix = new Matrix();
                    float centerX = width / 2.0f;
                    float centerY = height / 2.0f;
                    float transX = VivoDragStateImpl.this.mDragState.mCurrentX - VivoDragStateImpl.this.mDragState.mThumbOffsetX;
                    float transY = VivoDragStateImpl.this.mDragState.mCurrentY - VivoDragStateImpl.this.mDragState.mThumbOffsetY;
                    matrix.setScale(((Float) animation.getAnimatedValue(VivoDragStateImpl.PROPERTY_SCALE)).floatValue(), ((Float) animation.getAnimatedValue(VivoDragStateImpl.PROPERTY_SCALE)).floatValue(), centerX, centerY);
                    matrix.postTranslate(transX, transY);
                    transaction.setMatrix(VivoDragStateImpl.this.mDragState.mSurfaceControl, matrix, VivoDragStateImpl.this.sTmpFloat9);
                    if (VivoDragStateImpl.this.mDragHin != null && VivoDragStateImpl.this.mDragHin.mShown && VivoDragStateImpl.this.mDragHin.mSurfaceControl != null) {
                        if (VivoDragStateImpl.this.inAnimator != null && VivoDragStateImpl.this.outAnimator == null && (VivoDragStateImpl.this.mDragState.mCurrentX != VivoDragStateImpl.this.mDragState.mOriginalX || VivoDragStateImpl.this.mDragState.mCurrentY != VivoDragStateImpl.this.mDragState.mOriginalY)) {
                            transaction.setPosition(VivoDragStateImpl.this.mDragHin.mSurfaceControl, (((Float) animation.getAnimatedValue(VivoDragStateImpl.PROPERTY_X)).floatValue() + VivoDragStateImpl.this.mDragState.mCurrentX) - VivoDragStateImpl.this.mDragState.mOriginalX, (((Float) animation.getAnimatedValue(VivoDragStateImpl.PROPERTY_Y)).floatValue() + VivoDragStateImpl.this.mDragState.mCurrentY) - VivoDragStateImpl.this.mDragState.mOriginalY);
                        } else {
                            transaction.setPosition(VivoDragStateImpl.this.mDragHin.mSurfaceControl, ((Float) animation.getAnimatedValue(VivoDragStateImpl.PROPERTY_X)).floatValue(), ((Float) animation.getAnimatedValue(VivoDragStateImpl.PROPERTY_Y)).floatValue());
                        }
                        transaction.setAlpha(VivoDragStateImpl.this.mDragHin.mSurfaceControl, ((Float) animation.getAnimatedValue(VivoDragStateImpl.PROPERTY_ALPHA)).floatValue());
                    }
                    transaction.apply();
                    if (transaction != null) {
                        transaction.close();
                    }
                } finally {
                }
            } catch (Exception e) {
                VSlog.e(VivoDragStateImpl.TAG, "ViewOutAnimationListener. e", e);
            }
        }

        @Override // android.animation.Animator.AnimatorListener
        public void onAnimationStart(Animator animator) {
        }

        @Override // android.animation.Animator.AnimatorListener
        public void onAnimationCancel(Animator animator) {
        }

        @Override // android.animation.Animator.AnimatorListener
        public void onAnimationRepeat(Animator animator) {
        }

        @Override // android.animation.Animator.AnimatorListener
        public void onAnimationEnd(Animator animator) {
            WindowManagerGlobalLock windowManagerGlobalLock = VivoDragStateImpl.this.mService.mGlobalLock;
            WindowManagerService.boostPriorityForLockedSection();
            synchronized (windowManagerGlobalLock) {
                try {
                    VSlog.i("DragState", "ViewOutAnimator end.");
                    VivoDragStateImpl.this.mDragState.closeLocked();
                    VivoDragStateImpl.this.inAnimator = null;
                    VivoDragStateImpl.this.outAnimator = null;
                } catch (Throwable th) {
                    WindowManagerService.resetPriorityAfterLockedSection();
                    throw th;
                }
            }
            WindowManagerService.resetPriorityAfterLockedSection();
        }
    }

    public void createViewInAnimator() {
        if (this.mDragState.mSurfaceControl != null) {
            float currenViewX = this.mDragState.mCurrentX - this.mDragState.mThumbOffsetX;
            float currenViewY = this.mDragState.mCurrentY - this.mDragState.mThumbOffsetY;
            PropertyValuesHolder[] propertyValuesHolderArr = new PropertyValuesHolder[4];
            propertyValuesHolderArr[0] = PropertyValuesHolder.ofFloat(PROPERTY_X, this.mDragHin != null ? this.mDragHin.hintOriginalX + (((this.mDragState.mThumbOffsetX - this.mDragState.offSetHintX) - this.mShadowViewInterval) * 0.5f) : currenViewX, this.mDragHin != null ? this.mDragHin.hintOriginalX : currenViewX);
            propertyValuesHolderArr[1] = PropertyValuesHolder.ofFloat(PROPERTY_Y, this.mDragHin != null ? this.mDragHin.hintOriginalY - (((this.mDragState.mThumbOffsetY - this.mDragState.offSetHintX) - this.mShadowViewInterval) * 0.5f) : currenViewY, this.mDragHin != null ? this.mDragHin.hintOriginalY : currenViewY);
            propertyValuesHolderArr[2] = PropertyValuesHolder.ofFloat(PROPERTY_SCALE, 1.5f, 1.0f);
            propertyValuesHolderArr[3] = PropertyValuesHolder.ofFloat(PROPERTY_ALPHA, 0.0f, 0.9f);
            this.inAnimator = ValueAnimator.ofPropertyValuesHolder(propertyValuesHolderArr);
            this.inAnimator.setDuration(350L);
            this.inAnimator.setInterpolator(VIEW_APPEAR_INTERPOLATOR);
            ViewInAnimationListener listener = new ViewInAnimationListener();
            this.inAnimator.addListener(listener);
            this.inAnimator.addUpdateListener(listener);
            VSlog.i(TAG, "createViewInAnimator before start. mDragHin=" + this.mDragHin + " currenViewX=" + currenViewX + " currenViewY=" + currenViewY + " ?X:=" + (this.mDragHin != null ? this.mDragHin.hintOriginalX : currenViewX) + " ?Y:=" + (this.mDragHin != null ? this.mDragHin.hintOriginalY : currenViewY) + " mDragState.mCurrentY=" + this.mDragState.mCurrentY + " callers=" + Debug.getCallers(5));
            this.mService.mAnimationHandler.post(new Runnable() { // from class: com.android.server.wm.VivoDragStateImpl.2
                @Override // java.lang.Runnable
                public void run() {
                    VSlog.i(VivoDragStateImpl.TAG, "createViewInAnimator come in");
                    if (VivoDragStateImpl.this.inAnimator != null) {
                        VivoDragStateImpl.this.inAnimator.start();
                    }
                }
            });
        }
    }

    public void createViewOutAnimator() {
        if (this.mDragState.mSurfaceControl != null) {
            float f = this.mDragState.mCurrentX - this.mDragState.mThumbOffsetX;
            float f2 = this.mDragState.mCurrentY - this.mDragState.mThumbOffsetY;
            PointF p = getCurrentIndPosForHint();
            float x = p != null ? p.x : this.mDragState.mCurrentX;
            float y = p != null ? p.y : this.mDragState.mCurrentY;
            this.outAnimator = ValueAnimator.ofPropertyValuesHolder(PropertyValuesHolder.ofFloat(PROPERTY_X, x, (((this.mDragState.mThumbOffsetX - this.mDragState.offSetHintX) - this.mShadowViewInterval) * 0.5f) + x), PropertyValuesHolder.ofFloat(PROPERTY_Y, y, y - (((this.mDragState.mThumbOffsetY - this.mDragState.offSetHintY) - this.mShadowViewInterval) * 0.5f)), PropertyValuesHolder.ofFloat(PROPERTY_SCALE, 1.0f, 1.5f), PropertyValuesHolder.ofFloat(PROPERTY_ALPHA, 0.9f, 0.0f));
            this.outAnimator.setDuration(350L);
            this.outAnimator.setInterpolator(VIEW_APPEAR_INTERPOLATOR);
            ViewOutAnimationListener listener = new ViewOutAnimationListener();
            this.outAnimator.addListener(listener);
            this.outAnimator.addUpdateListener(listener);
            VSlog.i(TAG, "createViewOutAnimator before start. callers=" + Debug.getCallers(5));
            this.mService.mAnimationHandler.post(new Runnable() { // from class: com.android.server.wm.VivoDragStateImpl.3
                @Override // java.lang.Runnable
                public void run() {
                    VSlog.i(VivoDragStateImpl.TAG, "createViewOutAnimator come in");
                    if (VivoDragStateImpl.this.inAnimator != null) {
                        VivoDragStateImpl.this.inAnimator.end();
                    }
                    VivoDragStateImpl.this.outAnimator.start();
                }
            });
        }
    }

    public boolean getIfShare() {
        VSlog.i(TAG, "getIfShare:" + this.mCanShare);
        return this.mCanShare && !this.mService.mDragDropController.isNetPicNotSuccess();
    }

    public boolean isViewInAnimating() {
        boolean z;
        WindowManagerGlobalLock windowManagerGlobalLock = this.mService.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                z = this.inAnimator != null;
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
        return z;
    }

    public void endViewInAnim() {
        WindowManagerGlobalLock windowManagerGlobalLock = this.mService.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                if (this.inAnimator != null) {
                    VSlog.d(TAG, "endViewInAnim.");
                    this.inAnimator.end();
                }
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
    }

    public void dragEventRun(WindowState win) {
        String scene;
        boolean inPrivate;
        String appAdapType;
        if (win != null) {
            String appAdapType2 = "2";
            String fileType = "";
            int mode = win.getWindowingMode();
            boolean isVAssist = PivotConstant.PKG_AI_COPILOT.equals(this.mDragState.inPkg);
            if (isVAssist) {
                if (1 == win.mAttrs.type) {
                    scene = InputExceptionReport.LEVEL_VERY_LOW;
                } else if (2024 == win.mAttrs.type) {
                    scene = "4";
                } else {
                    scene = "3";
                }
            } else if (mode == 6) {
                scene = "1";
            } else if (mode == 5 || mode == 106) {
                scene = "2";
            } else if (mode == 1 || mode == 86) {
                scene = InputExceptionReport.LEVEL_VERY_LOW;
            } else {
                scene = "6";
            }
            this.mSendScene = scene;
            if (win.getActivityRecord() != null) {
                ActivityRecord ac = win.getActivityRecord();
                String activityName = ac.shortComponentName;
                this.mSendPage = activityName;
            }
            int userid = UserHandle.getUserId(win.getOwningUid());
            VSlog.i(TAG, "dragEventRun userid=" + userid + " type=" + win.mAttrs.type);
            this.mSendMutiple = 999 == userid ? "1" : "0";
            if (userid == 0 || userid == 999) {
                boolean inPrivate2 = isSpacePrivApp(this.mDragState.inPkg);
                inPrivate = inPrivate2;
            } else if (userid != 666) {
                inPrivate = false;
            } else {
                inPrivate = true;
            }
            this.mSendPrivate = inPrivate ? "2" : "1";
            int i = 0;
            if (this.mDragState.mDataDescription != null) {
                int count = this.mDragState.mDataDescription.getMimeTypeCount();
                if (count > 0) {
                    String result = "";
                    int i2 = 0;
                    while (i2 < count) {
                        String mimeType = this.mDragState.mDataDescription.getMimeType(i);
                        String res = getTypeFromMime(mimeType);
                        if (result.contains(res)) {
                            appAdapType = appAdapType2;
                        } else if (i2 == 0) {
                            result = result + res;
                            appAdapType = appAdapType2;
                        } else {
                            appAdapType = appAdapType2;
                            result = result + "_" + res;
                        }
                        i2++;
                        appAdapType2 = appAdapType;
                        i = 0;
                    }
                    fileType = result;
                }
                PersistableBundle bundle = this.mDragState.mDataDescription.getExtras();
                if (bundle != null && "true".equals(bundle.getString(DRAG_ENHANCED, "2"))) {
                    this.mSendAppType = "1";
                }
            }
            this.mFileType = fileType;
            String appAdapType3 = this.mSendAppType;
            int itemCount = this.mDragState.mData != null ? this.mDragState.mData.getItemCount() : 0;
            this.mFileNum = String.valueOf(itemCount);
            VivoDragDropReport.getInstance().dragEventRun(scene, this.mDragState.inPkg, appAdapType3, this.mSendPage, fileType);
        }
    }

    public boolean isDragEnhanced() {
        return "1".equals(this.mSendAppType);
    }

    public void dropEventRun(WindowState dropWin, boolean consumed) {
        String receive_scene;
        String receive_page;
        boolean inPrivate;
        if (dropWin != null) {
            String send_private = this.mSendPrivate;
            String send_mutiple = this.mSendMutiple;
            String send_apptype = this.mSendAppType;
            String send_page = this.mSendPage;
            String send_scene = this.mSendScene;
            String receive_app = dropWin.mAttrs.packageName;
            String id = this.mRandomId;
            int mode = dropWin.getWindowingMode();
            boolean isVAssist = PivotConstant.PKG_AI_COPILOT.equals(receive_app);
            if (isVAssist) {
                if (1 == dropWin.mAttrs.type) {
                    receive_scene = InputExceptionReport.LEVEL_VERY_LOW;
                } else if (2024 == dropWin.mAttrs.type) {
                    receive_scene = "4";
                } else {
                    receive_scene = "3";
                }
            } else if (mode == 6) {
                receive_scene = "1";
            } else if (mode == 5 || mode == 106) {
                receive_scene = "2";
            } else if (mode == 1 || mode == 86) {
                receive_scene = InputExceptionReport.LEVEL_VERY_LOW;
            } else {
                receive_scene = "6";
            }
            if (dropWin.getActivityRecord() == null) {
                receive_page = "notActivity";
            } else {
                ActivityRecord ac = dropWin.getActivityRecord();
                String receive_page2 = ac.shortComponentName;
                receive_page = receive_page2;
            }
            String send_app = this.mDragState.inPkg;
            boolean sameApp = receive_app.equals(send_app);
            int userid = UserHandle.getUserId(dropWin.getOwningUid());
            VSlog.i(TAG, "dropEventRun userid=" + userid + " type=" + dropWin.mAttrs.type);
            String receive_mutiple = 999 == userid ? "1" : "0";
            if (userid == 0 || userid == 999) {
                boolean inPrivate2 = isSpacePrivApp(receive_app);
                inPrivate = inPrivate2;
            } else if (userid != 666) {
                inPrivate = false;
            } else {
                inPrivate = true;
            }
            String id2 = inPrivate ? "2" : "1";
            String file_type = this.mFileType;
            String file_num = this.mFileNum;
            if (consumed) {
                VivoDragDropReport.getInstance().dropEventRun(send_app, send_private, send_mutiple, send_apptype, send_page, send_scene, receive_app, id2, receive_mutiple, receive_page, receive_scene, file_type, file_num, "1", id);
            } else {
                VivoDragDropReport.getInstance().dropEventBeforeCallback(send_app, send_private, send_mutiple, send_apptype, send_page, send_scene, receive_app, id2, receive_mutiple, receive_page, receive_scene, file_type, file_num, id, sameApp);
            }
        }
    }

    public void dropEventAfterCallback() {
        String result;
        if (this.comsumeState == 1) {
            result = "2";
        } else if (this.comsumeState == 2) {
            result = "3";
        } else {
            result = "4";
        }
        VivoDragDropReport.getInstance().dropEventAfterCallback(result);
    }

    private String getTypeFromMime(String mimeType) {
        String result = "";
        if (mimeType == null) {
            return "";
        }
        String[] splitMimeType = mimeType.split("/");
        if (mimeType.startsWith(mTxtType)) {
            return "1";
        }
        if (mimeType.startsWith("image/")) {
            return "2";
        }
        if (mimeType.startsWith("video/")) {
            return "3";
        }
        if (mimeType.startsWith(mAudioType)) {
            return "4";
        }
        if (mApkType.equals(mimeType)) {
            return "7";
        }
        if (mRarType.contains(mimeType)) {
            return "6";
        }
        Iterator<String> it = mDocType.iterator();
        while (true) {
            if (!it.hasNext()) {
                break;
            }
            String docMimeType = it.next();
            if (!TextUtils.isEmpty(splitMimeType[1]) && splitMimeType[1].contains(docMimeType)) {
                result = InputExceptionReport.LEVEL_VERY_LOW;
                break;
            }
        }
        if (result.isEmpty()) {
            return "8";
        }
        return result;
    }

    public void setConsumed(int state) {
        this.comsumeState = state;
    }

    public void setRandomId(String id) {
        this.mRandomId = id;
    }

    private boolean isSpacePrivApp(String packageName) {
        try {
            PackageManager pm = this.mService.mContext.getPackageManager();
            if (pm == null || TextUtils.isEmpty(packageName)) {
                return false;
            }
            boolean isPrivApp = pm.getVHiddenApplicaiton(packageName) != 1;
            return isPrivApp;
        } catch (Exception e) {
            VSlog.e(TAG, "isPrivacySpaceApplication Error:", e);
            return false;
        }
    }

    public void updateCsdDragSurface(boolean isDown) {
        if (this.desireScale < 1.0f && this.csdScaleAnimator == null && !this.inScaleDown && isDown) {
            makeScaleAnim();
        }
        if (this.desireScale < 1.0f && this.csdRestoreAnimator == null && this.inScaleDown && !isDown) {
            makeRestoreAnim();
        }
    }

    public void makeScaleAnim() {
        if (this.mDragState.mSurfaceControl != null) {
            float currenViewX = this.mDragState.mCurrentX - this.mDragState.mThumbOffsetX;
            float currenViewY = this.mDragState.mCurrentY - this.mDragState.mThumbOffsetY;
            PointF p = getCurrentIndPosForHint();
            float x = p != null ? p.x : this.mDragState.mCurrentX;
            float y = p != null ? p.y : this.mDragState.mCurrentY;
            PropertyValuesHolder[] propertyValuesHolderArr = new PropertyValuesHolder[3];
            propertyValuesHolderArr[0] = PropertyValuesHolder.ofFloat(PROPERTY_X, this.mDragHin != null ? x : currenViewX, this.mDragHin != null ? x - (((this.mDragState.mThumbOffsetX - this.mDragState.offSetHintX) - this.mShadowViewInterval) * (1.0f - this.desireScale)) : currenViewX);
            propertyValuesHolderArr[1] = PropertyValuesHolder.ofFloat(PROPERTY_Y, this.mDragHin != null ? y : currenViewY, this.mDragHin != null ? (((this.mDragState.mThumbOffsetY - this.mDragState.offSetHintX) - this.mShadowViewInterval) * (1.0f - this.desireScale)) + y : currenViewY);
            propertyValuesHolderArr[2] = PropertyValuesHolder.ofFloat(PROPERTY_SCALE, 1.0f, this.desireScale);
            this.csdScaleAnimator = ValueAnimator.ofPropertyValuesHolder(propertyValuesHolderArr);
            this.csdScaleAnimator.setDuration(300L);
            this.csdScaleAnimator.setInterpolator(ISLAND_INTERPOLATOR);
            CsdScaleAnimationListener listener = new CsdScaleAnimationListener();
            listener.setInitStart(this.mDragState.mCurrentX, this.mDragState.mCurrentY);
            this.csdScaleAnimator.addListener(listener);
            this.csdScaleAnimator.addUpdateListener(listener);
            VSlog.i(TAG, "makeScaleAnim before start.  callers=" + Debug.getCallers(5));
            this.mService.mAnimationHandler.post(new Runnable() { // from class: com.android.server.wm.VivoDragStateImpl.4
                @Override // java.lang.Runnable
                public void run() {
                    VSlog.i(VivoDragStateImpl.TAG, "makeScaleAnim come in");
                    VivoDragStateImpl.this.csdScaleAnimator.start();
                }
            });
        }
    }

    public void makeRestoreAnim() {
        if (this.mDragState.mSurfaceControl != null) {
            float f = this.mDragState.mCurrentX - this.mDragState.mThumbOffsetX;
            float f2 = this.mDragState.mCurrentY - this.mDragState.mThumbOffsetY;
            PointF p = getCurrentIndPosForHint(false, true);
            PointF p2 = getCurrentIndPosForHint(true, false);
            float x = p != null ? p.x : this.mDragState.mCurrentX;
            float y = p != null ? p.y : this.mDragState.mCurrentY;
            float x2 = p2 != null ? p2.x : this.mDragState.mCurrentX;
            float y2 = p2 != null ? p2.y : this.mDragState.mCurrentY;
            VSlog.i("VDD", "makeRestoreAnim p=" + p + " p2=" + p2);
            this.csdRestoreAnimator = ValueAnimator.ofPropertyValuesHolder(PropertyValuesHolder.ofFloat(PROPERTY_X, x, x2), PropertyValuesHolder.ofFloat(PROPERTY_Y, y, y2), PropertyValuesHolder.ofFloat(PROPERTY_SCALE, this.desireScale, 1.0f));
            this.csdRestoreAnimator.setDuration(300L);
            this.csdRestoreAnimator.setInterpolator(ISLAND_INTERPOLATOR);
            CsdRestoreAnimationListener listener = new CsdRestoreAnimationListener();
            listener.setInitStart(this.mDragState.mCurrentX, this.mDragState.mCurrentY);
            this.csdRestoreAnimator.addListener(listener);
            this.csdRestoreAnimator.addUpdateListener(listener);
            VSlog.i(TAG, "makeRestoreAnim before start. callers=" + Debug.getCallers(5));
            this.mService.mAnimationHandler.post(new Runnable() { // from class: com.android.server.wm.VivoDragStateImpl.5
                @Override // java.lang.Runnable
                public void run() {
                    VSlog.i(VivoDragStateImpl.TAG, "makeRestoreAnim come in");
                    if (VivoDragStateImpl.this.csdRestoreAnimator != null) {
                        VivoDragStateImpl.this.csdRestoreAnimator.start();
                    }
                }
            });
        }
    }

    private class CsdScaleAnimationListener implements ValueAnimator.AnimatorUpdateListener, Animator.AnimatorListener {
        float startX;
        float startY;

        private CsdScaleAnimationListener() {
            this.startX = 0.0f;
            this.startY = 0.0f;
        }

        @Override // android.animation.ValueAnimator.AnimatorUpdateListener
        public void onAnimationUpdate(ValueAnimator animation) {
            try {
                SurfaceControl.Transaction transaction = (SurfaceControl.Transaction) VivoDragStateImpl.this.mService.mTransactionFactory.get();
                try {
                    int width = VivoDragStateImpl.this.mDragState.mSurfaceControl.getWidth();
                    int height = VivoDragStateImpl.this.mDragState.mSurfaceControl.getHeight();
                    Matrix matrix = new Matrix();
                    float centerX = width / 2.0f;
                    float centerY = height / 2.0f;
                    float transX = VivoDragStateImpl.this.mDragState.mCurrentX - VivoDragStateImpl.this.mDragState.mThumbOffsetX;
                    float transY = VivoDragStateImpl.this.mDragState.mCurrentY - VivoDragStateImpl.this.mDragState.mThumbOffsetY;
                    matrix.setScale(((Float) animation.getAnimatedValue(VivoDragStateImpl.PROPERTY_SCALE)).floatValue(), ((Float) animation.getAnimatedValue(VivoDragStateImpl.PROPERTY_SCALE)).floatValue(), centerX, centerY);
                    matrix.postTranslate(transX, transY);
                    transaction.setMatrix(VivoDragStateImpl.this.mDragState.mSurfaceControl, matrix, VivoDragStateImpl.this.sTmpFloat9);
                    if (VivoDragStateImpl.DEBUG_ISLANDDRAG) {
                        VSlog.i("VDD", "CsdScaleAnimationListener centerX=" + centerX + " centerY=" + centerY + " transX=" + transX + " transY=" + transY + " startX=" + this.startX + " startY=" + this.startY + " mDragState.mCurrentX=" + VivoDragStateImpl.this.mDragState.mCurrentX + " mDragState.mCurrentY=" + VivoDragStateImpl.this.mDragState.mCurrentY + " mDragState.mThumbOffsetX=" + VivoDragStateImpl.this.mDragState.mThumbOffsetX + " mDragState.mThumbOffsetY=" + VivoDragStateImpl.this.mDragState.mThumbOffsetY + " matrix=" + matrix + " properX=" + ((Float) animation.getAnimatedValue(VivoDragStateImpl.PROPERTY_X)).floatValue() + " properY=" + ((Float) animation.getAnimatedValue(VivoDragStateImpl.PROPERTY_Y)).floatValue() + " Fx=" + ((((Float) animation.getAnimatedValue(VivoDragStateImpl.PROPERTY_X)).floatValue() + VivoDragStateImpl.this.mDragState.mCurrentX) - this.startX) + " Fy=" + ((((Float) animation.getAnimatedValue(VivoDragStateImpl.PROPERTY_Y)).floatValue() + VivoDragStateImpl.this.mDragState.mCurrentY) - this.startY));
                    }
                    if (VivoDragStateImpl.this.mDragHin != null && VivoDragStateImpl.this.mDragHin.mShown && VivoDragStateImpl.this.mDragHin.mSurfaceControl != null) {
                        transaction.setPosition(VivoDragStateImpl.this.mDragHin.mSurfaceControl, (((Float) animation.getAnimatedValue(VivoDragStateImpl.PROPERTY_X)).floatValue() + VivoDragStateImpl.this.mDragState.mCurrentX) - this.startX, (((Float) animation.getAnimatedValue(VivoDragStateImpl.PROPERTY_Y)).floatValue() + VivoDragStateImpl.this.mDragState.mCurrentY) - this.startY);
                    }
                    transaction.apply();
                    if (transaction != null) {
                        transaction.close();
                    }
                } finally {
                }
            } catch (Exception e) {
                VSlog.e(VivoDragStateImpl.TAG, "CsdScaleAnimationListener. e", e);
            }
        }

        @Override // android.animation.Animator.AnimatorListener
        public void onAnimationStart(Animator animator) {
            WindowManagerGlobalLock windowManagerGlobalLock = VivoDragStateImpl.this.mService.mGlobalLock;
            WindowManagerService.boostPriorityForLockedSection();
            synchronized (windowManagerGlobalLock) {
                try {
                    VSlog.i("DragState", "CsdScaleAnimationListener start.");
                    if (VivoDragStateImpl.this.csdRestoreAnimator != null) {
                        VivoDragStateImpl.this.csdRestoreAnimator.end();
                    }
                    VivoDragStateImpl.this.inScaleDown = true;
                } catch (Throwable th) {
                    WindowManagerService.resetPriorityAfterLockedSection();
                    throw th;
                }
            }
            WindowManagerService.resetPriorityAfterLockedSection();
        }

        @Override // android.animation.Animator.AnimatorListener
        public void onAnimationCancel(Animator animator) {
        }

        @Override // android.animation.Animator.AnimatorListener
        public void onAnimationRepeat(Animator animator) {
        }

        @Override // android.animation.Animator.AnimatorListener
        public void onAnimationEnd(Animator animator) {
            WindowManagerGlobalLock windowManagerGlobalLock = VivoDragStateImpl.this.mService.mGlobalLock;
            WindowManagerService.boostPriorityForLockedSection();
            synchronized (windowManagerGlobalLock) {
                try {
                    VSlog.i("DragState", "CsdScaleAnimationListener end.");
                    VivoDragStateImpl.this.inScaleRestore = false;
                    VivoDragStateImpl.this.csdScaleAnimator = null;
                } catch (Throwable th) {
                    WindowManagerService.resetPriorityAfterLockedSection();
                    throw th;
                }
            }
            WindowManagerService.resetPriorityAfterLockedSection();
        }

        void setInitStart(float x, float y) {
            this.startX = x;
            this.startY = y;
        }
    }

    private class CsdRestoreAnimationListener implements ValueAnimator.AnimatorUpdateListener, Animator.AnimatorListener {
        float startX;
        float startY;

        private CsdRestoreAnimationListener() {
            this.startX = 0.0f;
            this.startY = 0.0f;
        }

        @Override // android.animation.ValueAnimator.AnimatorUpdateListener
        public void onAnimationUpdate(ValueAnimator animation) {
            try {
                SurfaceControl.Transaction transaction = (SurfaceControl.Transaction) VivoDragStateImpl.this.mService.mTransactionFactory.get();
                try {
                    int width = VivoDragStateImpl.this.mDragState.mSurfaceControl.getWidth();
                    int height = VivoDragStateImpl.this.mDragState.mSurfaceControl.getHeight();
                    Matrix matrix = new Matrix();
                    float centerX = width / 2.0f;
                    float centerY = height / 2.0f;
                    float transX = VivoDragStateImpl.this.mDragState.mCurrentX - VivoDragStateImpl.this.mDragState.mThumbOffsetX;
                    float transY = VivoDragStateImpl.this.mDragState.mCurrentY - VivoDragStateImpl.this.mDragState.mThumbOffsetY;
                    matrix.setScale(((Float) animation.getAnimatedValue(VivoDragStateImpl.PROPERTY_SCALE)).floatValue(), ((Float) animation.getAnimatedValue(VivoDragStateImpl.PROPERTY_SCALE)).floatValue(), centerX, centerY);
                    matrix.postTranslate(transX, transY);
                    transaction.setMatrix(VivoDragStateImpl.this.mDragState.mSurfaceControl, matrix, VivoDragStateImpl.this.sTmpFloat9);
                    if (VivoDragStateImpl.DEBUG_ISLANDDRAG) {
                        VSlog.i("VDD", "CsdRestoreAnimationListener centerX=" + centerX + " centerY=" + centerY + " transX=" + transX + " transY=" + transY + " startX=" + this.startX + " startY=" + this.startY + " mDragState.mCurrentX=" + VivoDragStateImpl.this.mDragState.mCurrentX + " mDragState.mCurrentY=" + VivoDragStateImpl.this.mDragState.mCurrentY + " mDragState.mThumbOffsetX=" + VivoDragStateImpl.this.mDragState.mThumbOffsetX + " mDragState.mThumbOffsetY=" + VivoDragStateImpl.this.mDragState.mThumbOffsetY + " matrix=" + matrix + " properX=" + ((Float) animation.getAnimatedValue(VivoDragStateImpl.PROPERTY_X)).floatValue() + " properY=" + ((Float) animation.getAnimatedValue(VivoDragStateImpl.PROPERTY_Y)).floatValue());
                    }
                    if (VivoDragStateImpl.this.mDragHin != null && VivoDragStateImpl.this.mDragHin.mShown && VivoDragStateImpl.this.mDragHin.mSurfaceControl != null) {
                        transaction.setPosition(VivoDragStateImpl.this.mDragHin.mSurfaceControl, (((Float) animation.getAnimatedValue(VivoDragStateImpl.PROPERTY_X)).floatValue() + VivoDragStateImpl.this.mDragState.mCurrentX) - this.startX, (((Float) animation.getAnimatedValue(VivoDragStateImpl.PROPERTY_Y)).floatValue() + VivoDragStateImpl.this.mDragState.mCurrentY) - this.startY);
                    }
                    transaction.apply();
                    if (transaction != null) {
                        transaction.close();
                    }
                } finally {
                }
            } catch (Exception e) {
                VSlog.e(VivoDragStateImpl.TAG, "CsdRestoreAnimationListener. e", e);
            }
        }

        @Override // android.animation.Animator.AnimatorListener
        public void onAnimationStart(Animator animator) {
            WindowManagerGlobalLock windowManagerGlobalLock = VivoDragStateImpl.this.mService.mGlobalLock;
            WindowManagerService.boostPriorityForLockedSection();
            synchronized (windowManagerGlobalLock) {
                try {
                    VSlog.i("DragState", "CsdRestoreAnimationListener start.");
                    if (VivoDragStateImpl.this.csdScaleAnimator != null) {
                        VivoDragStateImpl.this.csdScaleAnimator.end();
                    }
                    VivoDragStateImpl.this.inScaleRestore = true;
                    if (VivoDragStateImpl.this.mDragHin != null && VivoDragStateImpl.this.mDragHin.mSurfaceControl != null) {
                        VivoDragStateImpl.this.mDragHin.endHintOutAnimIfNeed();
                    }
                } catch (Throwable th) {
                    WindowManagerService.resetPriorityAfterLockedSection();
                    throw th;
                }
            }
            WindowManagerService.resetPriorityAfterLockedSection();
        }

        @Override // android.animation.Animator.AnimatorListener
        public void onAnimationCancel(Animator animator) {
        }

        @Override // android.animation.Animator.AnimatorListener
        public void onAnimationRepeat(Animator animator) {
        }

        @Override // android.animation.Animator.AnimatorListener
        public void onAnimationEnd(Animator animator) {
            WindowManagerGlobalLock windowManagerGlobalLock = VivoDragStateImpl.this.mService.mGlobalLock;
            WindowManagerService.boostPriorityForLockedSection();
            synchronized (windowManagerGlobalLock) {
                try {
                    VSlog.i("DragState", "CsdRestoreAnimationListener end.");
                    VivoDragStateImpl.this.inScaleDown = false;
                    VivoDragStateImpl.this.csdRestoreAnimator = null;
                } catch (Throwable th) {
                    WindowManagerService.resetPriorityAfterLockedSection();
                    throw th;
                }
            }
            WindowManagerService.resetPriorityAfterLockedSection();
        }

        void setInitStart(float x, float y) {
            this.startX = x;
            this.startY = y;
        }
    }

    public boolean isInIslandScale() {
        boolean z;
        WindowManagerGlobalLock windowManagerGlobalLock = this.mService.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                z = this.inScaleDown;
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
        return z;
    }

    public boolean isInIslandAnim() {
        boolean z;
        WindowManagerGlobalLock windowManagerGlobalLock = this.mService.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                z = this.inScaleDown && this.csdScaleAnimator != null;
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
        return z;
    }

    public boolean isInOriginScale() {
        boolean z;
        WindowManagerGlobalLock windowManagerGlobalLock = this.mService.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                z = this.inScaleRestore;
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
        return z;
    }

    public boolean isInRestoreAnim() {
        boolean z;
        WindowManagerGlobalLock windowManagerGlobalLock = this.mService.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                z = this.inScaleRestore && this.csdRestoreAnimator != null;
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
        return z;
    }

    private int dp2px(float dp) {
        return (int) Math.ceil(this.mService.mContext.getResources().getDisplayMetrics().density * dp);
    }

    private void computeScale() {
        if (this.mDragState.mSurfaceControl != null) {
            float desireW = dp2px(DESIRE_DP_W);
            float desireH = dp2px(DESIRE_DP_H);
            float w = this.mDragState.mSurfaceControl.getHeight();
            float h = this.mDragState.mSurfaceControl.getWidth();
            if (w > desireW || h > desireH) {
                float tmpScaleW = desireW / w;
                float tmpScaleH = desireH / h;
                this.desireScale = Math.min(tmpScaleW, tmpScaleH);
                VSlog.i(TAG, "computeScale desireScale=" + this.desireScale + " w=" + w + " h=" + h + " desireW=" + desireW + " desireH=" + desireH);
            }
        }
    }

    public float getIslandScale() {
        return this.desireScale;
    }

    public void updateHintForNP() {
        WindowManagerGlobalLock windowManagerGlobalLock = this.mService.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                VSlog.i(TAG, "updateHintForNP mCanDrop=" + this.mCanDrop + " mCanShare=" + this.mCanShare);
                if (this.mDragHin != null && (this.mCanDrop || this.mCanShare)) {
                    this.mDragHin.updateIndContent(this.mCanDrop ? DragCornerHint.TYPE_NUM : DragCornerHint.TYPE_NOACCEPT);
                }
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
    }

    private class CSDEndAnimationListener implements ValueAnimator.AnimatorUpdateListener, Animator.AnimatorListener {
        private CSDEndAnimationListener() {
        }

        @Override // android.animation.ValueAnimator.AnimatorUpdateListener
        public void onAnimationUpdate(ValueAnimator animation) {
            try {
                SurfaceControl.Transaction transaction = (SurfaceControl.Transaction) VivoDragStateImpl.this.mService.mTransactionFactory.get();
                try {
                    transaction.setPosition(VivoDragStateImpl.this.mDragState.mSurfaceControl, ((Float) animation.getAnimatedValue(VivoDragStateImpl.PROPERTY_X)).floatValue(), ((Float) animation.getAnimatedValue(VivoDragStateImpl.PROPERTY_Y)).floatValue());
                    transaction.setAlpha(VivoDragStateImpl.this.mDragState.mSurfaceControl, ((Float) animation.getAnimatedValue(VivoDragStateImpl.PROPERTY_ALPHA)).floatValue());
                    int width = VivoDragStateImpl.this.mDragState.mSurfaceControl.getWidth();
                    int height = VivoDragStateImpl.this.mDragState.mSurfaceControl.getHeight();
                    Matrix matrix = new Matrix();
                    float centerX = width / 2.0f;
                    float centerY = height / 2.0f;
                    float f = VivoDragStateImpl.this.mDragState.mCurrentX - VivoDragStateImpl.this.mDragState.mThumbOffsetX;
                    float f2 = VivoDragStateImpl.this.mDragState.mCurrentY - VivoDragStateImpl.this.mDragState.mThumbOffsetY;
                    matrix.setScale(((Float) animation.getAnimatedValue(VivoDragStateImpl.PROPERTY_SCALE)).floatValue(), ((Float) animation.getAnimatedValue(VivoDragStateImpl.PROPERTY_SCALE)).floatValue(), centerX, centerY);
                    matrix.postTranslate(((Float) animation.getAnimatedValue(VivoDragStateImpl.PROPERTY_X)).floatValue(), ((Float) animation.getAnimatedValue(VivoDragStateImpl.PROPERTY_Y)).floatValue());
                    transaction.setMatrix(VivoDragStateImpl.this.mDragState.mSurfaceControl, matrix, VivoDragStateImpl.this.sTmpFloat9);
                    transaction.apply();
                    VSlog.i(VivoDragStateImpl.TAG, "CSDEndAnimationListener. update, positionX=" + ((Float) animation.getAnimatedValue(VivoDragStateImpl.PROPERTY_X)).floatValue() + " positiony=" + ((Float) animation.getAnimatedValue(VivoDragStateImpl.PROPERTY_Y)).floatValue());
                    if (transaction != null) {
                        transaction.close();
                    }
                } finally {
                }
            } catch (Exception e) {
                VSlog.e(VivoDragStateImpl.TAG, "CSDEndAnimationListener. e", e);
            }
        }

        @Override // android.animation.Animator.AnimatorListener
        public void onAnimationStart(Animator animator) {
        }

        @Override // android.animation.Animator.AnimatorListener
        public void onAnimationCancel(Animator animator) {
        }

        @Override // android.animation.Animator.AnimatorListener
        public void onAnimationRepeat(Animator animator) {
        }

        @Override // android.animation.Animator.AnimatorListener
        public void onAnimationEnd(Animator animator) {
            WindowManagerGlobalLock windowManagerGlobalLock = VivoDragStateImpl.this.mService.mGlobalLock;
            WindowManagerService.boostPriorityForLockedSection();
            synchronized (windowManagerGlobalLock) {
                try {
                    VSlog.i("DragState", "CSDEndAnimator end.");
                    VivoDragStateImpl.this.mDragState.closeLocked();
                } catch (Throwable th) {
                    WindowManagerService.resetPriorityAfterLockedSection();
                    throw th;
                }
            }
            WindowManagerService.resetPriorityAfterLockedSection();
        }
    }

    public void createCSDEndAnimator() {
        float f;
        float f2;
        if (this.mDragState.mSurfaceControl != null) {
            float f3 = this.mDragState.mCurrentX - this.mDragState.mThumbOffsetX;
            float f4 = this.mDragState.mCurrentY - this.mDragState.mThumbOffsetY;
            PointF p = getCurrentIndPosForHint();
            if (p != null) {
                float f5 = p.x;
            } else {
                float f6 = this.mDragState.mCurrentX;
            }
            if (p != null) {
                float f7 = p.y;
            } else {
                float f8 = this.mDragState.mCurrentY;
            }
            boolean isZero = this.mDragState.end_x == 0 && this.mDragState.end_y == 0;
            PropertyValuesHolder[] propertyValuesHolderArr = new PropertyValuesHolder[4];
            float f9 = this.mDragState.mCurrentX - this.mDragState.mThumbOffsetX;
            if (isZero) {
                f = this.mDragState.mCurrentX - this.mDragState.mThumbOffsetX;
            } else {
                f = this.mDragState.end_x - this.mDragState.mThumbOffsetX;
            }
            propertyValuesHolderArr[0] = PropertyValuesHolder.ofFloat(PROPERTY_X, f9, f);
            float f10 = this.mDragState.mCurrentY - this.mDragState.mThumbOffsetY;
            if (isZero) {
                f2 = this.mDragState.mCurrentY - this.mDragState.mThumbOffsetY;
            } else {
                f2 = this.mDragState.end_y - this.mDragState.mThumbOffsetY;
            }
            propertyValuesHolderArr[1] = PropertyValuesHolder.ofFloat(PROPERTY_Y, f10, f2);
            propertyValuesHolderArr[2] = PropertyValuesHolder.ofFloat(PROPERTY_SCALE, isInIslandScale() ? this.desireScale : 1.0f, 0.0f);
            propertyValuesHolderArr[3] = PropertyValuesHolder.ofFloat(PROPERTY_ALPHA, 1.0f, 0.0f);
            this.outAnimator = ValueAnimator.ofPropertyValuesHolder(propertyValuesHolderArr);
            this.outAnimator.setDuration(400L);
            this.outAnimator.setInterpolator(CSD_INTERPOLATOR);
            CSDEndAnimationListener listener = new CSDEndAnimationListener();
            this.outAnimator.addListener(listener);
            this.outAnimator.addUpdateListener(listener);
            if (this.mDragHin != null) {
                SurfaceControl.Transaction removeTransaction = (SurfaceControl.Transaction) this.mService.mTransactionFactory.get();
                try {
                    this.mDragHin.destroySurface(removeTransaction);
                    if (removeTransaction != null) {
                        removeTransaction.close();
                    }
                } catch (Throwable th) {
                    if (removeTransaction != null) {
                        try {
                            removeTransaction.close();
                        } catch (Throwable th2) {
                            th.addSuppressed(th2);
                        }
                    }
                    throw th;
                }
            }
            VSlog.i(TAG, "createCSDEndAnimator before start. callers=" + Debug.getCallers(5));
            this.mService.mAnimationHandler.post(new Runnable() { // from class: com.android.server.wm.VivoDragStateImpl.6
                @Override // java.lang.Runnable
                public void run() {
                    VSlog.i(VivoDragStateImpl.TAG, "createCSDEndAnimator come in");
                    if (VivoDragStateImpl.this.inAnimator != null) {
                        VivoDragStateImpl.this.inAnimator.end();
                    }
                    VivoDragStateImpl.this.outAnimator.start();
                }
            });
        }
    }

    public boolean canDragGlobalFlag() {
        return (this.mDragState.mFlags & 256) != 0;
    }

    PointF getCurrentIndPos() {
        if (this.mDragState.mSurfaceControl == null) {
            return null;
        }
        float surfacePosX = this.mDragState.mCurrentX - this.mDragState.mThumbOffsetX;
        float surfacePosY = this.mDragState.mCurrentY - this.mDragState.mThumbOffsetY;
        return getCurrentIndPos(surfacePosX, surfacePosY);
    }

    PointF getCurrentIndPos(float surfacePosX, float surfacePosY) {
        if (this.mDragState.mSurfaceControl == null || this.mDragAttachInd == null) {
            return null;
        }
        Point dragIndexPoint = this.mDragAttachInd.getDragIndexPoint();
        int surfaceWidth = this.mDragState.mSurfaceControl.getWidth();
        float surfaceRighTopX = surfaceWidth + surfacePosX;
        float indPosX = (surfaceRighTopX - (dragIndexPoint.x / 2.0f)) - this.mShadowViewInterval;
        float indPosY = (surfacePosY - (dragIndexPoint.y / 2.0f)) + this.mShadowViewInterval;
        return new PointF(indPosX, indPosY);
    }

    public void dragEventProcess(ArrayList<WindowState> notifiedWindows) {
        if (FtBuild.isOverSeas()) {
            return;
        }
        if (notifiedWindows == null || notifiedWindows.isEmpty()) {
            if (VivoMultiWindowConfig.DEBUG) {
                VSlog.w(TAG, "dragstate notifiedWindows is null or empty");
                return;
            }
            return;
        }
        WindowState dragWindow = null;
        WindowState primaryWindow = null;
        WindowState secondaryWindow = null;
        String dragPackage = null;
        String dropPackage = null;
        WindowState freeFormWindow = null;
        String dropFreeFormPkgName = null;
        Iterator<WindowState> it = notifiedWindows.iterator();
        while (it.hasNext()) {
            WindowState win = it.next();
            if (win != null && win.mActivityRecord != null && win.mAttrs.type >= 1 && win.mAttrs.type <= 99) {
                if (win.mClient.asBinder() == this.mDragState.mLocalWin) {
                    dragWindow = win;
                    this.mDragWindowState = win;
                }
                if (win.getWindowingMode() == 5 || win.getWindowingMode() == 106) {
                    freeFormWindow = win;
                } else {
                    Task mainStage = this.mService.mAtmService.getVivoSplitScreenManager().getMainStageTask();
                    Task sideStage = this.mService.mAtmService.getVivoSplitScreenManager().getSideStageTask();
                    Task task = win.mActivityRecord.getTask();
                    if (task != null) {
                        if (mainStage != null && task.isDescendantOf(mainStage)) {
                            primaryWindow = win;
                        } else if (sideStage != null && task.isDescendantOf(sideStage)) {
                            secondaryWindow = win;
                        }
                    }
                }
            }
        }
        if (primaryWindow != null && secondaryWindow != null && dragWindow != null && dragWindow.getOwningPackage() != null) {
            dragPackage = dragWindow.getOwningPackage();
            if (dragWindow.getOwningPackage().equals(primaryWindow.getOwningPackage())) {
                dropPackage = secondaryWindow.getOwningPackage();
            } else if (dragWindow.getOwningPackage().equals(secondaryWindow.getOwningPackage())) {
                dropPackage = primaryWindow.getOwningPackage();
            }
        }
        if (freeFormWindow != null && dragWindow != null && dragWindow.getOwningPackage() != null) {
            dragPackage = dragWindow.getOwningPackage();
            dropFreeFormPkgName = freeFormWindow.getOwningPackage();
        }
        if (dropPackage != null && dropFreeFormPkgName != null) {
            dropPackage = "";
        }
        if (dropPackage == null && dropFreeFormPkgName != null) {
            dropPackage = dropFreeFormPkgName;
        }
        if (VivoMultiWindowConfig.DEBUG) {
            VSlog.d(TAG, "dragPackage: " + dragPackage + ", dropPackage: " + dropPackage);
        }
        if (dragPackage == null || dropPackage == null) {
            return;
        }
        VivoMultiWindowConfig.getInstance().splitDragEventThreadRun(this.mDragState.mService.mContext, dragPackage, dropPackage, getFileTypeFromMimeType(this.mMimeType), true);
    }

    public void dropEventProcess(boolean consume, IBinder token) {
        VSlog.d(TAG, "isVivoSplitDragDrop: " + isVivoSplitDragDrop() + ", mDragState.mFlags: " + (this.mDragState.mFlags & 256) + ", consume = " + consume);
        if (!consume || !isVivoSplitDragDrop() || (this.mDragState.mFlags & 256) == 0) {
            return;
        }
        String dragPackage = null;
        String dropPackage = null;
        WindowState win = this.mService.windowForClientLocked((Session) null, token, false);
        if (win != null) {
            dropPackage = win.getOwningPackage();
        }
        if (this.mDragWindowState != null) {
            dragPackage = this.mDragWindowState.getOwningPackage();
        }
        if (VivoMultiWindowConfig.DEBUG) {
            VSlog.d(TAG, "dropPackage: " + dropPackage + ", dragPackage: " + dragPackage);
        }
        if (dragPackage == null || dropPackage == null) {
            return;
        }
        VivoMultiWindowConfig.getInstance().splitDragEventThreadRun(this.mDragState.mService.mContext, dragPackage, dropPackage, getFileTypeFromMimeType(this.mMimeType), false);
    }

    private String getFileTypeFromMimeType(String mimeType) {
        if (mimeType == null) {
            return "";
        }
        String[] splitMimeType = mimeType.split("/");
        if (VivoMultiWindowConfig.DEBUG) {
            VSlog.d(TAG, "splitMimeType: " + Arrays.toString(splitMimeType));
        }
        if (mimeType.startsWith("image/")) {
            return "0";
        }
        if (mimeType.startsWith("video/")) {
            return "1";
        }
        for (String docMimeType : mVivoDocMimeType) {
            if (!TextUtils.isEmpty(splitMimeType[0]) && docMimeType.contains(splitMimeType[0])) {
                return "2";
            }
        }
        return "";
    }
}

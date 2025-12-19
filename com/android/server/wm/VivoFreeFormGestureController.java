package com.android.server.wm;

import android.graphics.Rect;
import android.os.Bundle;
import android.provider.Settings;
import android.view.InsetsState;
import android.view.WindowInsets;
import com.android.server.wm.VivoFreeformGesturesPointerEventListener;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.function.Predicate;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoFreeFormGestureController {
    private static final float COEFF_FIX = 1.0f;
    private static final float COEFF_FIX_FACTOR_POW = 1.2f;
    private static final float COEFF_POW = 1.0f;
    private static final float COEFF_ZOOM;
    private static final String TAG = "VivoFreeFormGestureController";
    private final VivoFreeformGesturesPointerEventListener mPointerEventListener;
    private final WindowManagerService mWmService;
    private float mDampCoeffZoom = COEFF_ZOOM;
    private float mDampCoeffPow = 1.0f;
    private float mDampCoeffFix = 1.0f;
    private float mDampCoeffFactorPow = COEFF_FIX_FACTOR_POW;
    private float dampVectorRecord = 0.0f;
    private boolean mInMiniFreeformOnActionDown = false;
    public boolean mFreeformMinimizeOnce = isFreeformMinimizeOnce();

    static {
        COEFF_ZOOM = VivoFreeformUtils.isFos14() ? 12.0f : 2.5f;
    }

    public VivoFreeFormGestureController(WindowManagerService service, VivoFreeformGesturesPointerEventListener listener) {
        this.mWmService = service;
        this.mPointerEventListener = listener;
    }

    public Task getCurrentBelowFreeFormTask(TaskDisplayArea displayArea) {
        if (displayArea == null) {
            return null;
        }
        final ArrayList<Task> belowFreeFormTasks = new ArrayList<>();
        WindowManagerGlobalLock windowManagerGlobalLock = this.mWmService.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                displayArea.forAllRootTasks(new Predicate() { // from class: com.android.server.wm.VivoFreeFormGestureController$$ExternalSyntheticLambda0
                    @Override // java.util.function.Predicate
                    public final boolean test(Object obj) {
                        return VivoFreeFormGestureController.lambda$getCurrentBelowFreeFormTask$0(belowFreeFormTasks, (Task) obj);
                    }
                });
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
        if (!belowFreeFormTasks.isEmpty()) {
            Task belowFreeFormTask = belowFreeFormTasks.get(0);
            return belowFreeFormTask;
        }
        Task belowFreeFormTask2 = displayArea.getTopRootTaskInWindowingMode(1);
        return belowFreeFormTask2;
    }

    static /* synthetic */ boolean lambda$getCurrentBelowFreeFormTask$0(ArrayList belowFreeFormTasks, Task task) {
        if (task.inVivoFreeformWindowingMode() || task.inFreeformWindowingMode() || task.inPinnedWindowingMode()) {
            return false;
        }
        if (task.isVisible() || task.shouldBeVisible((ActivityRecord) null)) {
            belowFreeFormTasks.add(task);
            VSlog.d(TAG, "find full screen task: " + task);
            return true;
        }
        return false;
    }

    public void populateDisplayContentFrame(DisplayContent displayContent, Rect outDisplayFrame, Rect outDisplayContentFrame) {
        InsetsState state = displayContent.getInsetsStateController() != null ? displayContent.getInsetsStateController().getRawInsetsState() : null;
        if (state == null) {
            return;
        }
        outDisplayFrame.set(state.getDisplayFrame());
        Rect content = new Rect(outDisplayFrame);
        outDisplayContentFrame.set(outDisplayFrame);
        Rect content2 = state.calculateInsets(content, WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout(), false).toRect();
        int fullscreenLineGapPort = Math.max(Math.max(content2.top, content2.bottom), 60);
        int fullscreenLineGapLand = Math.max(Math.max(content2.left, content2.right), 60);
        outDisplayContentFrame.inset(fullscreenLineGapLand, fullscreenLineGapPort);
        VSlog.d(TAG, "mDisplayFrame: " + outDisplayFrame + ", mDisplayContentFrame: " + outDisplayContentFrame);
    }

    public Bundle getMinimizeVivoFreeFormInfo(Rect scaleRealtimeRect, Rect scaledBound, Task freeFormTask) {
        boolean repetitive;
        Rect scaleRect = new Rect(scaleRealtimeRect);
        float extraScale = scaleRect.width() / scaledBound.width();
        List<Bundle> bundles = this.mWmService.getVivoFreeformTasks();
        boolean repetitive2 = false;
        if (bundles == null) {
            repetitive = false;
        } else {
            Iterator<Bundle> it = bundles.iterator();
            while (true) {
                if (!it.hasNext()) {
                    repetitive = repetitive2;
                    break;
                }
                Bundle bundle = it.next();
                boolean z = bundle.getBoolean("is_minimized", false);
                repetitive2 = z;
                if (z) {
                    repetitive = repetitive2;
                    break;
                }
            }
        }
        return VivoFreeFormMinimizeHelper.getMinimizeVivoFreeFormInfo(this.mWmService, scaleRect, scaledBound, extraScale * ((freeFormTask == null || freeFormTask.getDisplayArea() == null) ? 1.0f : freeFormTask.getDisplayArea().getVivoFreeformTaskScale(freeFormTask.getRootTask())), repetitive, false, false);
    }

    public void damp(Rect out, float dx, float dy, VivoFreeformGesturesPointerEventListener.Direction resizeDirection, float widthHeightRatio, ActivityRecord freeformTopActivity, Rect resizedBound, Rect maxDampRect, Rect minDampRect, int rotation, float currentX, float currentY) {
        switch (resizeDirection) {
            case LEFT:
                out.left = Math.round(out.left + ((VivoFreeformUtils.sIsPadDevice || VivoFreeformUtils.isRom13() || VivoFreeformUtils.isFos14()) ? damp(dx, freeformTopActivity, resizedBound, maxDampRect, minDampRect, resizeDirection, rotation, currentX, currentY, widthHeightRatio) : dx));
                out.bottom = ((int) (((out.right - out.left) / widthHeightRatio) + 0.5f)) + out.top;
                break;
            case RIGHT:
                out.right = Math.round(out.right + ((VivoFreeformUtils.sIsPadDevice || VivoFreeformUtils.isRom13() || VivoFreeformUtils.isFos14()) ? damp(dx, freeformTopActivity, resizedBound, maxDampRect, minDampRect, resizeDirection, rotation, currentX, currentY, widthHeightRatio) : dx));
                out.bottom = ((int) (((out.right - out.left) / widthHeightRatio) + 0.5f)) + out.top;
                break;
            case BOTTOM:
                int middlePos = out.left + ((out.right - out.left) / 2);
                out.bottom = Math.round(out.bottom + ((VivoFreeformUtils.sIsPadDevice || VivoFreeformUtils.isRom13() || VivoFreeformUtils.isFos14()) ? damp(dy, freeformTopActivity, resizedBound, maxDampRect, minDampRect, resizeDirection, rotation, currentX, currentY, widthHeightRatio) : dy));
                int newWidth = (int) (((out.bottom - out.top) * widthHeightRatio) + 0.5f);
                out.left = middlePos - (newWidth / 2);
                out.right = out.left + newWidth;
                break;
            case LEFTBOTTOM:
                out.bottom = Math.round(out.bottom + ((VivoFreeformUtils.sIsPadDevice || VivoFreeformUtils.isRom13() || VivoFreeformUtils.isFos14()) ? damp(dy, freeformTopActivity, resizedBound, maxDampRect, minDampRect, resizeDirection, rotation, currentX, currentY, widthHeightRatio) : dy));
                out.left = (int) (out.right - (((out.bottom - out.top) * widthHeightRatio) - 0.5f));
                break;
            case RIGHTBOTTOM:
                out.bottom = Math.round(out.bottom + ((VivoFreeformUtils.sIsPadDevice || VivoFreeformUtils.isRom13() || VivoFreeformUtils.isFos14()) ? damp(dy, freeformTopActivity, resizedBound, maxDampRect, minDampRect, resizeDirection, rotation, currentX, currentY, widthHeightRatio) : dy));
                out.right = (int) (out.left + ((out.bottom - out.top) * widthHeightRatio) + 0.5f);
                break;
        }
    }

    private float damp(float vector, ActivityRecord freeformTopActivity, Rect resizedBound, Rect maxDampRect, Rect minDampRect, VivoFreeformGesturesPointerEventListener.Direction resizeDirection, int rotation, float currentX, float currentY, float widthHeightRatio) {
        if (VivoFreeformUtils.isLandscapeFreeformMode(freeformTopActivity)) {
            return dampInDirection(vector, this.mPointerEventListener.helper.getFreeformDragDampDistance(rotation), resizeDirection, resizedBound, maxDampRect, minDampRect, currentX, currentY, widthHeightRatio);
        }
        if (rotation == 0 || rotation == 2) {
            return dampInDirection(vector, this.mPointerEventListener.helper.getFreeformDragDampDistance(rotation), resizeDirection, resizedBound, maxDampRect, minDampRect, currentX, currentY, widthHeightRatio);
        }
        return (rotation == 1 || rotation == 3) ? dampInDirection(vector, this.mPointerEventListener.helper.getFreeformDragDampDistance(rotation), resizeDirection, resizedBound, maxDampRect, minDampRect, currentX, currentY, widthHeightRatio) : vector;
    }

    public float dampInDirection(float vector, int dragDampDistance, VivoFreeformGesturesPointerEventListener.Direction resizeDirection, Rect resizedBound, Rect maxDampRect, Rect minDampRect, float currentX, float currentY, float widthHeightRatio) {
        if (resizeDirection == VivoFreeformGesturesPointerEventListener.Direction.LEFT) {
            int dampMaxLeft = maxDampRect.left;
            int dampMinLeft = minDampRect.left;
            float dampMinTotalWidth = minDampRect.height() * widthHeightRatio * 0.2f;
            if (vector > 0.0f) {
                if (resizedBound.left >= dampMinLeft) {
                    return getDampValue(vector, resizedBound.left - dampMinLeft, dampMinTotalWidth);
                }
                if (resizedBound.left < dampMaxLeft && currentX < dampMaxLeft) {
                    return getDampValue(vector, resizedBound.left - dampMaxLeft, dragDampDistance);
                }
                return vector;
            }
            if (vector < 0.0f) {
                if (resizedBound.left <= dampMaxLeft) {
                    return getDampValue(vector, resizedBound.left - dampMaxLeft, dragDampDistance);
                }
                if (resizedBound.left > dampMinLeft && currentX > dampMinLeft) {
                    return getDampValue(vector, resizedBound.left - dampMinLeft, dampMinTotalWidth);
                }
                return vector;
            }
            return vector;
        }
        if (resizeDirection == VivoFreeformGesturesPointerEventListener.Direction.RIGHT) {
            int dampMaxRight = maxDampRect.right;
            int dampMinRight = minDampRect.right;
            float dampMinTotalWidth2 = minDampRect.height() * widthHeightRatio * 0.2f;
            if (vector < 0.0f) {
                if (resizedBound.right <= dampMinRight) {
                    return getDampValue(vector, resizedBound.right - dampMinRight, dampMinTotalWidth2);
                }
                if (resizedBound.right > dampMaxRight && currentX > dampMaxRight) {
                    return getDampValue(vector, resizedBound.right - dampMaxRight, dragDampDistance);
                }
                return vector;
            }
            if (vector > 0.0f) {
                if (resizedBound.right >= dampMaxRight) {
                    return getDampValue(vector, resizedBound.right - dampMaxRight, dragDampDistance);
                }
                if (resizedBound.right < dampMinRight && currentX < dampMinRight) {
                    return getDampValue(vector, resizedBound.right - dampMinRight, dampMinTotalWidth2);
                }
                return vector;
            }
            return vector;
        }
        if (resizeDirection == VivoFreeformGesturesPointerEventListener.Direction.BOTTOM || resizeDirection == VivoFreeformGesturesPointerEventListener.Direction.LEFTBOTTOM || resizeDirection == VivoFreeformGesturesPointerEventListener.Direction.RIGHTBOTTOM) {
            int dampMaxBottom = maxDampRect.bottom;
            int dampMinBottom = minDampRect.bottom;
            float dampMinTotalHeight = minDampRect.height() * 0.2f;
            if (vector < 0.0f) {
                if (resizedBound.bottom <= dampMinBottom) {
                    return getDampValue(vector, resizedBound.bottom - dampMinBottom, dampMinTotalHeight);
                }
                if (resizedBound.bottom > dampMaxBottom && currentY > dampMaxBottom) {
                    return getDampValue(vector, resizedBound.bottom - dampMaxBottom, dragDampDistance);
                }
                return vector;
            }
            if (vector > 0.0f) {
                if (resizedBound.bottom >= dampMaxBottom) {
                    return getDampValue(vector, resizedBound.bottom - dampMaxBottom, dragDampDistance);
                }
                if (resizedBound.bottom < dampMinBottom && currentY < dampMinBottom) {
                    return getDampValue(vector, resizedBound.bottom - dampMinBottom, dampMinTotalHeight);
                }
                return vector;
            }
            return vector;
        }
        return vector;
    }

    private float getDampValue(float vector, float curOffset, float total) {
        if (Math.abs(total) < 1.0E-6d) {
            return vector;
        }
        float result = 0.0f;
        float radio = Math.abs(curOffset / total);
        if (radio < 1.0f) {
            float coeffFixFactor = (float) Math.pow(1.0f + radio, this.mDampCoeffFactorPow);
            float damping = (float) ((this.mDampCoeffZoom * Math.pow(radio, this.mDampCoeffPow)) + (this.mDampCoeffFix * coeffFixFactor));
            result = vector / damping;
        }
        float coeffFixFactor2 = compensateVectorValue(result);
        return coeffFixFactor2;
    }

    private float compensateVectorValue(float vector) {
        if (Math.abs(vector) > 0.5f) {
            this.dampVectorRecord = 0.0f;
            return vector;
        }
        this.dampVectorRecord += vector;
        if (Math.abs(this.dampVectorRecord) > 0.5f) {
            VSlog.d(TAG, "compensateVectorValue(): vector = " + vector + ", dampVectorRecord = " + this.dampVectorRecord);
            float vector2 = Math.min(this.dampVectorRecord, 1.0f);
            this.dampVectorRecord = 0.0f;
            return vector2;
        }
        return vector;
    }

    public void dampRebound(Rect out, float reboundValue, VivoFreeformGesturesPointerEventListener.Direction resizeDirection, float widthHeightRatio) {
        switch (resizeDirection) {
            case LEFT:
                out.left = Math.round(reboundValue);
                out.bottom = ((int) ((out.width() / widthHeightRatio) + 0.5f)) + out.top;
                break;
            case RIGHT:
                out.right = Math.round(reboundValue);
                out.bottom = ((int) ((out.width() / widthHeightRatio) + 0.5f)) + out.top;
                break;
            case BOTTOM:
                out.bottom = Math.round(reboundValue);
                int newWidth = (int) ((out.height() * widthHeightRatio) + 0.5f);
                out.left = out.centerX() - (newWidth / 2);
                out.right = out.left + newWidth;
                break;
            case LEFTBOTTOM:
                out.bottom = Math.round(reboundValue);
                out.left = (int) (out.right - ((out.height() * widthHeightRatio) - 0.5f));
                break;
            case RIGHTBOTTOM:
                out.bottom = Math.round(reboundValue);
                out.right = (int) (out.left + (out.height() * widthHeightRatio) + 0.5f);
                break;
        }
    }

    public float scaleForFreeformWindow(Rect outBounds, Rect bound, boolean unFoldableState, ActivityRecord activity, boolean record, boolean outCall) {
        return VivoFreeformUtils.updateFreeformScale(this.mWmService, this.mPointerEventListener, outBounds, bound, unFoldableState, activity, record, outCall);
    }

    public void setFreeformMinimizeOnce() {
        try {
            Settings.System.putIntForUser(this.mWmService.mContext.getContentResolver(), "freeform_minimize_once", 1, this.mWmService.mCurrentUserId);
            VSlog.d(TAG, "setFreeformMinimizeOnce");
            this.mFreeformMinimizeOnce = true;
        } catch (Exception e) {
            VSlog.e(TAG, "setFreeformMinimizeOnce e:" + e.getMessage());
        }
    }

    public boolean isFreeformMinimizeOnce() {
        boolean isFreeformMinimizeOnce = false;
        try {
            isFreeformMinimizeOnce = Settings.System.getIntForUser(this.mWmService.mContext.getContentResolver(), "freeform_minimize_once", 0, this.mWmService.mCurrentUserId) == 1;
            VSlog.d(TAG, "isFreeformMinimizeOnce : " + isFreeformMinimizeOnce);
            return isFreeformMinimizeOnce;
        } catch (Exception e) {
            VSlog.e(TAG, "isFreeformMinimizeOnce e:" + e.getMessage());
            return isFreeformMinimizeOnce;
        }
    }

    public boolean isInMiniFreeformOnActionDown() {
        return this.mInMiniFreeformOnActionDown;
    }

    public void setInMiniFreeformOnActionDown(boolean inMiniFreeform) {
        this.mInMiniFreeformOnActionDown = inMiniFreeform;
    }

    public float getDampCoeffZoom() {
        return this.mDampCoeffZoom;
    }

    public void setDampCoeffZoom(float mDampCoeffZoom) {
        this.mDampCoeffZoom = mDampCoeffZoom;
    }

    public float getDampCoeffPow() {
        return this.mDampCoeffPow;
    }

    public void setDampCoeffPow(float mDampCoeffPow) {
        this.mDampCoeffPow = mDampCoeffPow;
    }

    public float getDampCoeffFix() {
        return this.mDampCoeffFix;
    }

    public void setDampCoeffFix(float mDampCoeffFix) {
        this.mDampCoeffFix = mDampCoeffFix;
    }

    public float getDampCoeffFactorPow() {
        return this.mDampCoeffFactorPow;
    }

    public void setDampCoeffFactorPow(float mDampCoeffFactorPow) {
        this.mDampCoeffFactorPow = mDampCoeffFactorPow;
    }

    public void resetDampVectorRecord() {
        this.dampVectorRecord = 0.0f;
    }
}

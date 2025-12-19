package com.android.server.gamemodeIndicator;

import android.R;
import android.content.Context;
import android.graphics.drawable.Drawable;
import android.os.Handler;
import android.os.HandlerThread;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import com.vivo.services.vboost.VBoostConstants;
import java.lang.reflect.Array;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class IndicatorController {
    private static final String TAG = "GameModeIndicatorController";
    private static Handler sHandler;
    private IndicatorAnimationHelper mAnimationHelper;
    protected Indicator mCenterIndicator;
    private Context mContext;
    private Handler mHandler;
    private IndicatorImageView mImageView;
    private final Object mLock = new Object();
    WindowManager wm;
    protected static final Drawable[][] INDICATOR_DRAWABLE = (Drawable[][]) Array.newInstance((Class<?>) Drawable.class, 3, 3);
    protected static final Drawable[][] INDICATOR_DARK_DRAWABLE = (Drawable[][]) Array.newInstance((Class<?>) Drawable.class, 2, 3);
    private static IndicatorController sInstance = null;

    public static synchronized IndicatorController getInstance() {
        if (sInstance == null) {
            sInstance = new IndicatorController();
        }
        return sInstance;
    }

    public void initIndicators(Context context) {
        this.mContext = context;
        this.mHandler = getGameModeHandlerInstance();
        this.wm = (WindowManager) this.mContext.getSystemService("window");
        loadIndicatorDrawable();
        this.mCenterIndicator = new Indicator(new Drawable[]{INDICATOR_DRAWABLE[1][0], INDICATOR_DRAWABLE[1][1], INDICATOR_DRAWABLE[1][2]});
        this.mAnimationHelper = new IndicatorAnimationHelper(this.mContext, this.mHandler, this.mCenterIndicator);
    }

    private void loadIndicatorDrawable() {
        INDICATOR_DRAWABLE[1][0] = null;
        INDICATOR_DRAWABLE[1][1] = this.mContext.getResources().getDrawable(50465913);
        INDICATOR_DRAWABLE[1][2] = null;
    }

    public void onIndicatorStateChanged(boolean show) {
        setIndicatorView(show);
        handleIndicatorStateChanged(show);
        refreshIndicatorDrawables();
    }

    void setIndicatorView(boolean show) {
        if (this.mImageView != null && show) {
            this.mImageView.setVisibility(0);
        }
        try {
            if (this.mImageView != null) {
                return;
            }
            this.mImageView = (IndicatorImageView) LayoutInflater.from(this.mContext).inflate(50528573, (ViewGroup) null, false);
            WindowManager.LayoutParams lp = new WindowManager.LayoutParams();
            lp.width = this.mContext.getResources().getDimensionPixelSize(51118938);
            lp.height = 50;
            lp.gravity = 49;
            lp.setTitle("VivoGameModeIndicator");
            lp.type = VBoostConstants.EVENT_ID_MAX;
            lp.format = -2;
            lp.flags = R.color.background_leanback_dark;
            this.mImageView.setOnTouchListener(new View.OnTouchListener() { // from class: com.android.server.gamemodeIndicator.IndicatorController.1
                @Override // android.view.View.OnTouchListener
                public boolean onTouch(View arg0, MotionEvent arg1) {
                    if (arg1.getAction() == 4) {
                        VSlog.d(IndicatorController.TAG, " will dismiss  mImageView by touch");
                        if (IndicatorController.this.mImageView.getVisibility() != 4) {
                            IndicatorController.this.mImageView.setVisibility(4);
                            return false;
                        }
                        return false;
                    }
                    return false;
                }
            });
            this.wm.addView(this.mImageView, lp);
            this.mCenterIndicator.setView(this.mImageView);
        } catch (Exception e) {
            VSlog.d(TAG, "setIndicatorView fail, e:" + e);
        }
    }

    private void refreshIndicatorDrawables() {
        if (this.mCenterIndicator != null) {
            this.mCenterIndicator.refreshDrawables(new Drawable[]{INDICATOR_DRAWABLE[0][1], INDICATOR_DRAWABLE[1][1]});
        }
    }

    private void handleIndicatorStateChanged(boolean show) {
        if (show) {
            this.mAnimationHelper.showIndicator();
        } else {
            this.mAnimationHelper.hideIndicator();
        }
    }

    void resetAlpha() {
        if (this.mAnimationHelper.isOffsetAnimationRunning()) {
            return;
        }
        this.mCenterIndicator.resetAlpha();
    }

    Handler getGameModeHandlerInstance() {
        if (sHandler == null) {
            synchronized (this.mLock) {
                if (sHandler == null) {
                    HandlerThread thread = new HandlerThread("IndicatorController");
                    thread.start();
                    sHandler = new Handler(thread.getLooper());
                }
            }
        }
        return sHandler;
    }
}

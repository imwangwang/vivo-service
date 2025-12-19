package com.android.server.display.color.colormanager;

import android.R;
import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.TypeEvaluator;
import android.animation.ValueAnimator;
import android.content.Context;
import android.opengl.Matrix;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.Message;
import android.os.Parcel;
import android.os.RemoteException;
import android.os.ServiceManager;
import android.util.MathUtils;
import android.view.animation.AnimationUtils;
import com.android.server.FgThread;
import vivo.common.IWindowBrightnessCallback;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class LayerColorTransformController {
    private static final ColorMatrixEvaluator COLOR_MATRIX_EVALUATOR = new ColorMatrixEvaluator();
    public static final int MSG_APPLY_LAYER_COLOR_TRANSFORM_ANIMATED = 2;
    public static final int MSG_APPLY_LAYER_COLOR_TRANSFORM_IMMEDIATE = 1;
    private static final String SURFACE_FLINGER = "SurfaceFlinger";
    private static final int SURFACE_FLINGER_TRANSACTION_GET_LAYER_COLOR_TRANSFORM = 31033;
    private static final int SURFACE_FLINGER_TRANSACTION_SET_LAYER_COLOR_TRANSFORM = 31032;
    static final String TAG = "LayerColorTransformController";
    private TintValueAnimator mAnimator;
    private Context mContext;
    private Handler mHandler;
    private final float[] mColorMatrix = new float[16];
    private final float[] MATRIX_IDENTITY = new float[16];

    public void setUp(Context context, boolean needsLinear) {
        this.mContext = context;
        this.mHandler = new ColorTransformHandler(FgThread.get().getLooper());
        Matrix.setIdentityM(this.MATRIX_IDENTITY, 0);
    }

    public TintValueAnimator getAnimator() {
        return this.mAnimator;
    }

    public void setAnimator(TintValueAnimator animator) {
        this.mAnimator = animator;
    }

    public void cancelAnimator() {
        if (this.mAnimator != null) {
            VSlog.d(TAG, "cancelAnimator");
            this.mAnimator.cancel();
        }
    }

    public void endAnimator() {
        if (this.mAnimator != null) {
            VSlog.d(TAG, "endAnimator");
            this.mAnimator.end();
            this.mAnimator = null;
        }
    }

    private final class ColorTransformHandler extends Handler {
        public ColorTransformHandler(Looper looper) {
            super(looper);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) {
            switch (msg.what) {
                case 1:
                    LayerColorTransformController.this.applyTint((WindowBrightnessParam) msg.obj, true);
                    break;
                case 2:
                    LayerColorTransformController.this.applyTint((WindowBrightnessParam) msg.obj, false);
                    break;
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void applyTint(final WindowBrightnessParam param, boolean immediate) {
        cancelAnimator();
        float[] from = getLayerColorTransform(param.getLayerName());
        final float[] to = param.getMatrix();
        if (from != null && to != null) {
            VSlog.d(TAG, "applyTint from: R=" + from[0] + " G=" + from[5] + " B=" + from[10]);
            VSlog.d(TAG, "applyTint to: R=" + to[0] + " G=" + to[5] + " B=" + to[10]);
        }
        if (immediate) {
            setLayerColorTransform(param.getLayerName(), to);
            return;
        }
        TintValueAnimator valueAnimator = TintValueAnimator.ofMatrix(COLOR_MATRIX_EVALUATOR, from == null ? this.MATRIX_IDENTITY : from, to);
        setAnimator(valueAnimator);
        valueAnimator.setDuration(param.getDuration());
        valueAnimator.setInterpolator(AnimationUtils.loadInterpolator(this.mContext, param.getId()));
        valueAnimator.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() { // from class: com.android.server.display.color.colormanager.LayerColorTransformController$$ExternalSyntheticLambda0
            @Override // android.animation.ValueAnimator.AnimatorUpdateListener
            public final void onAnimationUpdate(ValueAnimator valueAnimator2) {
                this.f$0.lambda$applyTint$0(param, valueAnimator2);
            }
        });
        valueAnimator.addListener(new AnimatorListenerAdapter() { // from class: com.android.server.display.color.colormanager.LayerColorTransformController.1
            private boolean mIsCancelled;

            @Override // android.animation.AnimatorListenerAdapter, android.animation.Animator.AnimatorListener
            public void onAnimationCancel(Animator animator) {
                this.mIsCancelled = true;
            }

            @Override // android.animation.AnimatorListenerAdapter, android.animation.Animator.AnimatorListener
            public void onAnimationEnd(Animator animator) {
                if (!this.mIsCancelled) {
                    LayerColorTransformController.this.setLayerColorTransform(param.getLayerName(), to);
                }
                LayerColorTransformController.this.setAnimator(null);
                if (param.getCallback() != null) {
                    try {
                        VSlog.d(LayerColorTransformController.TAG, "onWindowBrightnessAnimationEnd");
                        param.getCallback().onWindowBrightnessAnimationEnd(param.getLayerName(), LayerColorTransformController.this.getWindowBrightness(param.getLayerName()));
                    } catch (RemoteException e) {
                        VSlog.e(LayerColorTransformController.TAG, "Failed to onWindowBrightnessAnimationEnd");
                    }
                }
            }
        });
        valueAnimator.start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$applyTint$0(WindowBrightnessParam param, ValueAnimator animator) {
        float[] value = (float[]) animator.getAnimatedValue();
        setLayerColorTransform(param.getLayerName(), value);
        ((TintValueAnimator) animator).updateMinMaxComponents();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void setLayerColorTransform(String name, float[] matrix) {
        IBinder flinger = ServiceManager.getService("SurfaceFlinger");
        if (flinger != null) {
            Parcel data = Parcel.obtain();
            data.writeInterfaceToken("android.ui.ISurfaceComposer");
            data.writeString(name);
            for (int i = 0; i < 16; i++) {
                data.writeFloat(matrix[i]);
            }
            try {
                try {
                    flinger.transact(SURFACE_FLINGER_TRANSACTION_SET_LAYER_COLOR_TRANSFORM, data, null, 0);
                } catch (RemoteException | SecurityException e) {
                    VSlog.e(TAG, "Failed to setColorModeNative");
                }
            } finally {
                data.recycle();
            }
        }
    }

    private float[] getLayerColorTransform(String name) {
        Parcel data = Parcel.obtain();
        Parcel reply = Parcel.obtain();
        data.writeInterfaceToken("android.ui.ISurfaceComposer");
        data.writeString(name);
        float[] matrix = new float[16];
        Matrix.setIdentityM(matrix, 0);
        IBinder flinger = ServiceManager.getService("SurfaceFlinger");
        if (flinger != null) {
            try {
                flinger.transact(SURFACE_FLINGER_TRANSACTION_GET_LAYER_COLOR_TRANSFORM, data, reply, 0);
                for (int i = 0; i < 16; i++) {
                    matrix[i] = reply.readFloat();
                }
                return matrix;
            } catch (RemoteException | SecurityException ex) {
                VSlog.e(TAG, "Failed to query display color support", ex);
            } finally {
                data.recycle();
                reply.recycle();
            }
        }
        return this.MATRIX_IDENTITY;
    }

    public void setWindowBrightness(String name, float brightness, int duration, int animationId, IWindowBrightnessCallback callback) {
        VSlog.d(TAG, "setWindowBrightness: name=" + name + ", brightness=" + brightness + ", duration=" + duration + ", animationId=" + animationId);
        int msgId = duration > 0 ? 2 : 1;
        Message msg = this.mHandler.obtainMessage(msgId);
        msg.obj = new WindowBrightnessParam(name, brightness, duration, animationId, callback);
        this.mHandler.sendMessage(msg);
    }

    public float getWindowBrightness(String name) {
        float[] matirx = getLayerColorTransform(name);
        VSlog.d(TAG, "getWindowBrightness: " + matirx[0]);
        return matirx[0];
    }

    public void cancelWindowBrightnessAnimation(String name) {
        VSlog.d(TAG, "cancelWindowBrightnessAnimation");
        if (getAnimator() != null) {
            if (Looper.myLooper() != this.mHandler.getLooper()) {
                this.mHandler.post(new Runnable() { // from class: com.android.server.display.color.colormanager.LayerColorTransformController.2
                    @Override // java.lang.Runnable
                    public void run() {
                        LayerColorTransformController.this.cancelAnimator();
                    }
                });
            } else {
                cancelAnimator();
            }
        }
    }

    public void endWindowBrightnessAnimation(String name) {
        VSlog.d(TAG, "endWindowBrightnessAnimation");
        if (getAnimator() != null) {
            if (Looper.myLooper() != this.mHandler.getLooper()) {
                this.mHandler.post(new Runnable() { // from class: com.android.server.display.color.colormanager.LayerColorTransformController.3
                    @Override // java.lang.Runnable
                    public void run() {
                        LayerColorTransformController.this.endAnimator();
                    }
                });
            } else {
                endAnimator();
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    static class WindowBrightnessParam {
        private float mBrightness;
        private IWindowBrightnessCallback mCallback;
        private int mDuration;
        private int mId;
        private String mLayerName;
        private final float[] mMatrix = new float[16];

        public WindowBrightnessParam(String name, float brightness, int duration, int id, IWindowBrightnessCallback callback) {
            this.mLayerName = null;
            this.mBrightness = 1.0f;
            this.mDuration = 3000;
            this.mId = R.interpolator.fast_out_slow_in;
            this.mLayerName = name;
            this.mBrightness = brightness;
            this.mDuration = duration;
            this.mId = id;
            this.mCallback = callback;
            setMatrix(brightness);
        }

        public String getLayerName() {
            return this.mLayerName;
        }

        public int getDuration() {
            return this.mDuration;
        }

        public int getId() {
            return this.mId;
        }

        public IWindowBrightnessCallback getCallback() {
            return this.mCallback;
        }

        public float[] getMatrix() {
            return this.mMatrix;
        }

        public void setMatrix(float cct) {
            this.mMatrix[0] = cct;
            this.mMatrix[5] = cct;
            this.mMatrix[10] = cct;
        }
    }

    private static class TintValueAnimator extends ValueAnimator {
        private float[] max;
        private float[] min;

        private TintValueAnimator() {
        }

        public static TintValueAnimator ofMatrix(ColorMatrixEvaluator evaluator, Object... values) {
            TintValueAnimator anim = new TintValueAnimator();
            anim.setObjectValues(values);
            anim.setEvaluator(evaluator);
            if (values == null || values.length == 0) {
                return null;
            }
            float[] m = (float[]) values[0];
            anim.min = new float[m.length];
            anim.max = new float[m.length];
            for (int i = 0; i < m.length; i++) {
                anim.min[i] = Float.MAX_VALUE;
                anim.max[i] = Float.MIN_VALUE;
            }
            return anim;
        }

        public void updateMinMaxComponents() {
            float[] value = (float[]) getAnimatedValue();
            if (value == null) {
                return;
            }
            for (int i = 0; i < value.length; i++) {
                this.min[i] = Math.min(this.min[i], value[i]);
                this.max[i] = Math.max(this.max[i], value[i]);
            }
        }

        public float[] getMin() {
            return this.min;
        }

        public float[] getMax() {
            return this.max;
        }
    }

    private static class ColorMatrixEvaluator implements TypeEvaluator<float[]> {
        private final float[] mResultMatrix;

        private ColorMatrixEvaluator() {
            this.mResultMatrix = new float[16];
        }

        @Override // android.animation.TypeEvaluator
        public float[] evaluate(float fraction, float[] startValue, float[] endValue) {
            for (int i = 0; i < this.mResultMatrix.length; i++) {
                this.mResultMatrix[i] = MathUtils.lerp(startValue[i], endValue[i], fraction);
            }
            return this.mResultMatrix;
        }
    }
}

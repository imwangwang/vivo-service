package com.android.server.display;

import android.R;
import android.content.Context;
import android.opengl.GLES20;
import android.view.SurfaceControl;
import android.view.animation.PathInterpolator;
import com.android.server.LocalServices;
import com.android.server.wm.SnapshotWindow;
import com.android.server.wm.WindowManagerInternal;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoColorFadeImpl implements IVivoColorFade {
    private static final String TAG = "VivoColorFadeImpl";
    private int mAlphaLocation;
    private ColorFade mColorFade;
    private int mDiffusionLocation;
    private int mFocusPosLocation1;
    private int mFocusPosLocation2;
    private boolean mKeyguardHide;
    private boolean mKeyguardOccluded;
    private int mOvalSizeLocation;
    private int mProgressLoc;
    private int mRadiusLoc;
    private SnapshotWindow mSnapshotWin;
    private WindowManagerInternal mWindowManagerInternal;
    private int rot;
    private PathInterpolator mInterpolatorScaleOn_h = new PathInterpolator(0.17f, 0.17f, 0.67f, 1.0f);
    private PathInterpolator mInterpolatorAlphaOn_h = new PathInterpolator(0.33f, 0.0f, 0.67f, 1.0f);
    private PathInterpolator mInterpolatorScaleOff_h = new PathInterpolator(0.48f, 0.15f, 0.67f, 1.0f);
    private PathInterpolator mInterpolatorAlphaOff_h = new PathInterpolator(0.17f, 0.17f, 0.36f, 1.0f);
    private PathInterpolator mInterpolatorScaleOn_v = new PathInterpolator(0.17f, 0.17f, 0.67f, 1.0f);
    private PathInterpolator mInterpolatorAlphaOn_v = new PathInterpolator(0.33f, 0.0f, 0.6f, 1.0f);
    private PathInterpolator mInterpolatorScaleOff_v = new PathInterpolator(0.33f, 0.0f, 0.67f, 1.0f);
    private PathInterpolator mInterpolatorAlphaOff_v = new PathInterpolator(0.25f, 0.1f, 0.25f, 1.0f);
    private int mColorFadeStyle = -1;
    private boolean mIsScreenOnAnimation = true;
    private boolean mOffBecauseOfWakeKey = false;
    private boolean mKeyguardColorFadeGlobal = false;
    private boolean mIsInTransition = false;

    public VivoColorFadeImpl(ColorFade colorFade) {
        this.mColorFade = colorFade;
        float[] texMatrix = {1.0f, 0.0f, 0.0f, 0.0f, 0.0f, -1.0f, 0.0f, 0.0f, 0.0f, 0.0f, 1.0f, 0.0f, 0.0f, 1.0f, 0.0f, 1.0f};
        this.mColorFade.mTexMatrix = texMatrix;
    }

    public void setColorFadeStyle(int colorFadeStyle) {
        this.mColorFadeStyle = colorFadeStyle;
    }

    public void setIsScreenOnAnimation(boolean isScreenOnAnimation) {
        this.mIsScreenOnAnimation = isScreenOnAnimation;
    }

    public void setOffReason(int offReason) {
        if (offReason == 4 || offReason == 2 || offReason == 0) {
            this.mOffBecauseOfWakeKey = true;
        } else {
            this.mOffBecauseOfWakeKey = false;
        }
    }

    public void setRot(int rotation) {
        this.rot = rotation;
    }

    public void drawThreeFrames(int DEJANK_FRAMES) {
    }

    public int initGLfShader(Context context) {
        switch (this.mColorFadeStyle) {
            case -1:
                int fshader = this.mColorFade.loadShader(context, R.raw.fallback_categories, 35632);
                return fshader;
            case 4000:
                int fshader2 = this.mColorFade.loadShader(context, R.raw.fallback_categories, 35632);
                return fshader2;
            case 4001:
                int fshader3 = this.mColorFade.loadShader(context, R.raw.default_ringtone_vibration_effect, 35632);
                return fshader3;
            case 4002:
                int fshader4 = this.mColorFade.loadShader(context, R.raw.fallbackring, 35632);
                return fshader4;
            case 4003:
                int fshader5 = this.mColorFade.loadShader(context, R.raw.fallback_categories, 35632);
                return fshader5;
            default:
                int fshader6 = this.mColorFade.loadShader(context, R.raw.color_fade_frag, 35632);
                return fshader6;
        }
    }

    public void initGLShadersParms(int program) {
        if (this.mColorFadeStyle == 4001 || this.mColorFadeStyle == 4002) {
            this.mRadiusLoc = GLES20.glGetUniformLocation(program, "radius");
            this.mProgressLoc = GLES20.glGetUniformLocation(program, "progress");
            this.mFocusPosLocation1 = GLES20.glGetUniformLocation(program, "focusPoint1");
            this.mFocusPosLocation2 = GLES20.glGetUniformLocation(program, "focusPoint2");
            this.mOvalSizeLocation = GLES20.glGetUniformLocation(program, "ovalSize");
            this.mDiffusionLocation = GLES20.glGetUniformLocation(program, "diffusionRate");
            this.mAlphaLocation = GLES20.glGetUniformLocation(program, "alpha");
        } else if (this.mColorFadeStyle == 4003) {
            this.mProgressLoc = GLES20.glGetUniformLocation(program, "level");
        } else {
            this.mProgressLoc = GLES20.glGetUniformLocation(program, "level");
        }
        GLES20.glUseProgram(program);
    }

    public void initGLBuffers() {
    }

    public void dismissResources() {
    }

    public void draw(float level) {
        if (this.mColorFadeStyle == 4003) {
            drawFaded(level);
            return;
        }
        if (this.mColorFadeStyle != 4001) {
            if (this.mColorFadeStyle == 4002) {
                float c = (float) (Math.sqrt(90000.0d) / 2.0d);
                if (this.mIsScreenOnAnimation) {
                    float scaleProgress = this.mInterpolatorScaleOn_v.getInterpolation(level);
                    float alphaProgress = this.mInterpolatorAlphaOn_v.getInterpolation(level);
                    float scale = scaleProgress * 7.0f;
                    float focusY1 = (((250.0f - c) * scale) - 500.0f) / 2400.0f;
                    float focusY2 = (((250.0f + c) * scale) - 500.0f) / 2400.0f;
                    float ovalSizeX = scale * 400.0f;
                    float ovalSizeY = scale * 800.0f;
                    float alpha = alphaProgress * 1.0f;
                    float radius = scale + 0.01f;
                    drawFaded(radius, level, 0.5f, focusY1, 0.5f, focusY2, ovalSizeX, ovalSizeY, alpha, 0.83f);
                    return;
                }
                float scaleProgress2 = this.mInterpolatorScaleOff_v.getInterpolation(1.0f - level);
                float alphaProgress2 = this.mInterpolatorAlphaOff_v.getInterpolation(1.0f - level);
                float scale2 = ((-7.0f) * scaleProgress2) + 7.0f;
                float focusY12 = (((250.0f - c) * scale2) - 500.0f) / 2400.0f;
                float focusY22 = (((250.0f + c) * scale2) - 500.0f) / 2400.0f;
                float ovalSizeX2 = scale2 * 400.0f;
                float ovalSizeY2 = scale2 * 800.0f;
                float alpha2 = ((-1.0f) * alphaProgress2) + 1.0f;
                float radius2 = scale2 + 0.01f;
                drawFaded(radius2, level, 0.5f, focusY12, 0.5f, focusY22, ovalSizeX2, ovalSizeY2, alpha2, 0.83f);
                return;
            }
            drawFaded(level);
            return;
        }
        float c2 = (float) (Math.sqrt(1150000.0d) / 2.0d);
        float focusY13 = (1200.0f - c2) / 2400.0f;
        float focusY23 = (1200.0f + c2) / 2400.0f;
        if (this.mIsScreenOnAnimation) {
            float scaleProgress3 = this.mInterpolatorScaleOn_h.getInterpolation(level);
            float alphaProgress3 = this.mInterpolatorAlphaOn_h.getInterpolation(level);
            float alpha3 = alphaProgress3 * 1.0f;
            float radius3 = (4.0f * level * scaleProgress3 * 2.7f) + 0.01f;
            drawFaded(radius3, level, 1.4166666f, focusY13, 1.4166666f, focusY23, 900.0f, 1400.0f, alpha3, 0.667f);
            return;
        }
        float scaleProgress4 = this.mInterpolatorScaleOff_h.getInterpolation(1.0f - level);
        float alphaProgress4 = this.mInterpolatorAlphaOff_h.getInterpolation(1.0f - level);
        float alpha4 = ((-1.0f) * alphaProgress4) + 1.0f;
        float radius4 = (4.0f * level * (((-2.7f) * scaleProgress4) + 2.7f)) + 0.01f;
        drawFaded(radius4, level, 1.4166666f, focusY13, 1.4166666f, focusY23, 900.0f, 1400.0f, alpha4, 0.667f);
    }

    private void drawFaded(float radius, float progress, float focusX1, float focusY1, float focusX2, float focusY2, float ovalSizeX, float ovalSizeY, float alpha, float diffusionRate) {
        if (ColorFade.DEBUG) {
            VSlog.d(TAG, "drawFaded: radius=" + radius + ", progress = " + progress + ", alpha=" + alpha);
        }
        GLES20.glUseProgram(this.mColorFade.mProgram);
        GLES20.glUniformMatrix4fv(this.mColorFade.mProjMatrixLoc, 1, false, this.mColorFade.mProjMatrix, 0);
        GLES20.glUniformMatrix4fv(this.mColorFade.mTexMatrixLoc, 1, false, this.mColorFade.mTexMatrix, 0);
        GLES20.glUniform1f(this.mRadiusLoc, radius);
        GLES20.glUniform1f(this.mProgressLoc, progress);
        GLES20.glUniform1f(this.mAlphaLocation, alpha);
        GLES20.glUniform1f(this.mDiffusionLocation, diffusionRate);
        GLES20.glUniform2f(this.mFocusPosLocation1, focusX1, focusY1);
        GLES20.glUniform2f(this.mFocusPosLocation2, focusX2, focusY2);
        GLES20.glUniform2f(this.mOvalSizeLocation, ovalSizeX, ovalSizeY);
        GLES20.glBindBuffer(34962, this.mColorFade.mGLBuffers[0]);
        GLES20.glEnableVertexAttribArray(this.mColorFade.mVertexLoc);
        GLES20.glVertexAttribPointer(this.mColorFade.mVertexLoc, 2, 5126, false, 0, 0);
        GLES20.glBindBuffer(34962, this.mColorFade.mGLBuffers[1]);
        GLES20.glEnableVertexAttribArray(this.mColorFade.mTexCoordLoc);
        GLES20.glVertexAttribPointer(this.mColorFade.mTexCoordLoc, 2, 5126, false, 0, 0);
        GLES20.glDrawArrays(6, 0, 4);
        GLES20.glBindBuffer(34962, 0);
    }

    private void drawFaded(float level) {
        if (ColorFade.DEBUG) {
            VSlog.d(TAG, "drawFaded: level = " + level);
        }
        GLES20.glUseProgram(this.mColorFade.mProgram);
        GLES20.glUniformMatrix4fv(this.mColorFade.mProjMatrixLoc, 1, false, this.mColorFade.mProjMatrix, 0);
        GLES20.glUniformMatrix4fv(this.mColorFade.mTexMatrixLoc, 1, false, this.mColorFade.mTexMatrix, 0);
        GLES20.glUniform1f(this.mProgressLoc, level);
        GLES20.glBindBuffer(34962, this.mColorFade.mGLBuffers[0]);
        GLES20.glEnableVertexAttribArray(this.mColorFade.mVertexLoc);
        GLES20.glVertexAttribPointer(this.mColorFade.mVertexLoc, 2, 5126, false, 0, 0);
        GLES20.glBindBuffer(34962, this.mColorFade.mGLBuffers[1]);
        GLES20.glEnableVertexAttribArray(this.mColorFade.mTexCoordLoc);
        GLES20.glVertexAttribPointer(this.mColorFade.mTexCoordLoc, 2, 5126, false, 0, 0);
        GLES20.glDrawArrays(6, 0, 4);
        GLES20.glBindBuffer(34962, 0);
    }

    public void drawFadedMod1() {
    }

    public void drawFadedMod2() {
    }

    public void captureScreenshotTextureAndSetViewportMod() {
    }

    public void destroyScreenshotTextureMod() {
    }

    public void setWakeReason(String reason) {
        if (reason.equals("WakeKey")) {
            this.mColorFade.mDisplayId = 0;
        } else if (reason.equals("AiKey")) {
            this.mColorFade.mDisplayId = 4096;
        }
    }

    public void setOccluded(boolean occluded) {
        if (this.mKeyguardOccluded != occluded) {
            this.mKeyguardOccluded = occluded;
        }
    }

    public void onKeyguardLockChanged() {
        if (this.mWindowManagerInternal == null) {
            this.mWindowManagerInternal = (WindowManagerInternal) LocalServices.getService(WindowManagerInternal.class);
        }
        if (this.mWindowManagerInternal != null && !this.mWindowManagerInternal.isKeyguardShowingAndNotOccluded()) {
            this.mKeyguardHide = true;
        }
    }

    public void setKeyguardHide(boolean keyguardHide) {
        if (this.mKeyguardHide != keyguardHide) {
            this.mKeyguardHide = keyguardHide;
        }
    }

    public void setKeyguardColorFadeGlobal(boolean keyguardColorFadeGlobal) {
        if (this.mKeyguardColorFadeGlobal != keyguardColorFadeGlobal) {
            this.mKeyguardColorFadeGlobal = keyguardColorFadeGlobal;
        }
    }

    public void dummy() {
    }

    public void notifyTransitioning(boolean isInTransition) {
        this.mIsInTransition = isInTransition;
        VSlog.d(TAG, "transition changed:" + isInTransition);
    }

    public boolean setColorfadeSurface(SurfaceControl surfaceControl, Context context) {
        if (this.mSnapshotWin == null && context != null) {
            this.mSnapshotWin = SnapshotWindow.getInstance(context);
        }
        if (this.mSnapshotWin != null) {
            return this.mSnapshotWin.setColorfadeSurface(surfaceControl);
        }
        return false;
    }
}

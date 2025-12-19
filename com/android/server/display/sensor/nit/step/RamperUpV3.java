package com.android.server.display.sensor.nit.step;

import com.android.server.display.sensor.nit.animate.RampAnimatorNitImpl;
import com.android.server.wm.VivoWmsFoldUiUtil;
import com.vivo.sensor.common.SElog;

/* loaded from: classes.dex */
public class RamperUpV3 {
    private static final float SECTION_ONE_NIT = 30.0f;
    private static final float TIME_CONSTANT = 2500.0f;
    private static final float TOTAL_TIME = 5000.0f;
    private RampAnimatorNitImpl mAnimateNit;
    private final float[][] mUp30NitTimeConstant = {new float[]{4285.75f, 4285.75f}, new float[]{4285.75f, 3457.5f}, new float[]{3357.5f, 2850.0f}, new float[]{2850.0f, 2850.0f}};
    private final float[][] mDivNitScale_30Nit = {new float[]{0.0f, 2.0f}, new float[]{2.0f, 4.0f}, new float[]{4.0f, 15.0f}, new float[]{15.0f, Float.POSITIVE_INFINITY}};
    private final float[][] mUp200NitTimeConstant = {new float[]{3057.0f, 2700.5f}, new float[]{2700.5f, 2700.5f}, new float[]{2700.5f, TIME_CONSTANT}, new float[]{TIME_CONSTANT, TIME_CONSTANT}};
    private final float[][] mDivNitScale_200Nit = {new float[]{0.0f, 2.0f}, new float[]{2.0f, 3.0f}, new float[]{3.0f, 10.0f}, new float[]{10.0f, Float.POSITIVE_INFINITY}};
    private final float[][] mUpOver200NitTimeConstant = {new float[]{2700.5f, 2700.5f}, new float[]{2700.5f, 2700.5f}, new float[]{2700.5f, TIME_CONSTANT}, new float[]{TIME_CONSTANT, TIME_CONSTANT}};
    private final float[][] mDivNitScale_Over200Nit = {new float[]{0.0f, 2.0f}, new float[]{2.0f, 3.0f}, new float[]{3.0f, 5.0f}, new float[]{5.0f, Float.POSITIVE_INFINITY}};
    private float mTimeConstant = TIME_CONSTANT;
    private float mTotalTime = TOTAL_TIME;
    private float mSectionOneTime = 1500.0f;
    private float mNitConstantScale = 0.63212055f;
    private float mSectionOneNit = SECTION_ONE_NIT;
    private float mStartNit = 2.0f;
    private float mEndNit = 800.0f;
    private float mCurrentNit = 2.0f;
    private float mCurrentTime = 0.0f;
    private int mSensorDebugFlag = 0;
    private float mMaxNormalNit = 800.0f;

    public RamperUpV3(RampAnimatorNitImpl animateNit) {
        this.mAnimateNit = null;
        this.mAnimateNit = animateNit;
    }

    public float calcNitConstantScale(float startNit, float endNit, float timeConstant) {
        float constantNitScale = 1.0f;
        if (endNit < SECTION_ONE_NIT) {
            constantNitScale = 1.0f;
        } else if (endNit < 100.0f) {
            constantNitScale = 0.7f;
        } else if (endNit >= 100.0f && endNit < 200.0f) {
            constantNitScale = 0.75f;
        } else if (endNit >= 200.0f && endNit < 300.0f) {
            constantNitScale = 0.85f;
        } else if (endNit >= 300.0f && endNit < 400.0f) {
            constantNitScale = 0.88f;
        } else if (endNit >= 400.0f) {
            constantNitScale = 0.9f;
        }
        this.mNitConstantScale = constantNitScale;
        return constantNitScale;
    }

    public float calcTimeConstant(float startNit, float endNit) {
        float timeConstant = TIME_CONSTANT;
        if (startNit <= 0.0f) {
            return TIME_CONSTANT;
        }
        float divNit = endNit / startNit;
        if (endNit <= SECTION_ONE_NIT) {
            for (int i = 0; i < this.mUp30NitTimeConstant.length; i++) {
                if (divNit >= this.mDivNitScale_30Nit[i][0] && divNit < this.mDivNitScale_30Nit[i][1]) {
                    float delta_k = (this.mUp30NitTimeConstant[i][0] - this.mUp30NitTimeConstant[i][1]) / (this.mDivNitScale_30Nit[i][0] - this.mDivNitScale_30Nit[i][1]);
                    float divNit_k = divNit - this.mDivNitScale_30Nit[i][0];
                    timeConstant = this.mUp30NitTimeConstant[i][0] + (divNit_k * delta_k);
                }
            }
        } else if (endNit > SECTION_ONE_NIT && endNit < 200.0f) {
            for (int i2 = 0; i2 < this.mDivNitScale_200Nit.length; i2++) {
                if (divNit >= this.mDivNitScale_200Nit[i2][0] && divNit < this.mDivNitScale_200Nit[i2][1]) {
                    float delta_k2 = (this.mUp200NitTimeConstant[i2][0] - this.mUp200NitTimeConstant[i2][1]) / (this.mDivNitScale_200Nit[i2][0] - this.mDivNitScale_200Nit[i2][1]);
                    float divNit_k2 = divNit - this.mDivNitScale_200Nit[i2][0];
                    timeConstant = this.mUp200NitTimeConstant[i2][0] + (divNit_k2 * delta_k2);
                }
            }
        } else if (endNit >= 200.0f) {
            for (int i3 = 0; i3 < this.mDivNitScale_Over200Nit.length; i3++) {
                if (divNit >= this.mDivNitScale_Over200Nit[i3][0] && divNit < this.mDivNitScale_Over200Nit[i3][1]) {
                    float delta_k3 = (this.mUpOver200NitTimeConstant[i3][0] - this.mUpOver200NitTimeConstant[i3][1]) / (this.mDivNitScale_Over200Nit[i3][0] - this.mDivNitScale_Over200Nit[i3][1]);
                    float divNit_k3 = divNit - this.mDivNitScale_Over200Nit[i3][0];
                    timeConstant = this.mUpOver200NitTimeConstant[i3][0] + (divNit_k3 * delta_k3);
                }
            }
        } else {
            timeConstant = TIME_CONSTANT;
        }
        this.mTimeConstant = timeConstant;
        return timeConstant;
    }

    public float calcAjdjustTime(float startNit, float endNit, float timeConstant) {
        float totalTime;
        float deltaNit = endNit - (this.mNitConstantScale * endNit);
        if (endNit <= SECTION_ONE_NIT) {
            totalTime = timeConstant;
        } else if (endNit < 100.0f) {
            totalTime = timeConstant + ((deltaNit / (this.mNitConstantScale * endNit)) * timeConstant * 1.8f);
        } else if (endNit < 200.0f) {
            totalTime = timeConstant + ((deltaNit / (this.mNitConstantScale * endNit)) * timeConstant * 1.4f);
        } else if (endNit < 300.0f || endNit < 400.0f) {
            totalTime = timeConstant + ((deltaNit / (this.mNitConstantScale * endNit)) * timeConstant * 1.3f);
        } else {
            totalTime = timeConstant + ((deltaNit / (this.mNitConstantScale * endNit)) * timeConstant * 1.2f);
        }
        float totalTime2 = Math.min(TOTAL_TIME, totalTime);
        if (startNit >= this.mMaxNormalNit) {
            totalTime2 = 1000.0f;
        }
        this.mTotalTime = totalTime2;
        return totalTime2;
    }

    public float calcUpCurve(float currentTime, float currentNit) {
        if (this.mEndNit <= SECTION_ONE_NIT) {
            float targetNit = calcUpCurve30nit(this.mTimeConstant, this.mTotalTime, this.mStartNit, this.mEndNit, currentTime, currentNit);
            return targetNit;
        }
        if (this.mStartNit < this.mMaxNormalNit) {
            float targetNit2 = calcUpCurveOver30nit(this.mTimeConstant, this.mTotalTime, this.mStartNit, this.mEndNit, currentTime, currentNit);
            return targetNit2;
        }
        if (this.mStartNit < this.mMaxNormalNit) {
            return currentNit;
        }
        float targetNit3 = calcUpCurveOverMaxNormalNit(this.mTimeConstant, this.mTotalTime, this.mStartNit, this.mEndNit, currentTime, currentNit);
        return targetNit3;
    }

    public float calcUpCurve30nit(float timeConstant, float totalTime, float startNit, float endNit, float currentTime, float currentNit) {
        float deltaNit = endNit - startNit;
        float targetNit = (float) (startNit + (deltaNit * Math.pow(currentTime / totalTime, 2.0d)));
        return targetNit;
    }

    public float calcUpCurveOverMaxNormalNit(float timeConstant, float totalTime, float startNit, float endNit, float currentTime, float currentNit) {
        float deltaNit = endNit - startNit;
        float targetNit = (float) (startNit + (deltaNit * Math.pow(currentTime / totalTime, 1.0d)));
        return targetNit;
    }

    private float calcSectionOneScale(float sectionOneNit, float startNit, float endNit) {
        float scale = (((endNit - SECTION_ONE_NIT) * 0.5f) / 70.0f) + 1.0f;
        return Math.min(1.5f, scale);
    }

    public float calcSectionOneTime(float sectionOneNit, float startNit, float endNit) {
        float f = this.mTimeConstant;
        float SECTION_ONE_SACLE = calcSectionOneScale(sectionOneNit, startNit, endNit);
        if (startNit <= SECTION_ONE_NIT) {
            float sectionOneTime = Math.min(this.mTimeConstant, ((sectionOneNit - startNit) / (this.mNitConstantScale * endNit)) * this.mTimeConstant * SECTION_ONE_SACLE);
            this.mSectionOneTime = sectionOneTime;
            return sectionOneTime;
        }
        float sectionOneTime2 = ((sectionOneNit - startNit) / (this.mNitConstantScale * endNit)) * this.mTimeConstant;
        this.mSectionOneTime = sectionOneTime2;
        return sectionOneTime2;
    }

    public void setStartNit(float startNit) {
        this.mStartNit = startNit;
    }

    public void setEndNit(float endNit) {
        this.mEndNit = endNit;
    }

    public void setCurrentNit(float currentNit) {
        this.mCurrentNit = currentNit;
    }

    public void setCurrentTime(float currentTime) {
        this.mCurrentTime = currentTime;
    }

    public void setSensorDebugFlag(int debugflag) {
        this.mSensorDebugFlag = debugflag;
    }

    public void setMaxNormalNit(float nomalMaxNit) {
        this.mMaxNormalNit = nomalMaxNit;
    }

    public void RamperUpV3Log(String functionName, String tag) {
        if (this.mSensorDebugFlag == 1) {
            SElog.d(this.mAnimateNit.getTag() + "RamperUpV3", functionName + VivoWmsFoldUiUtil.COLON_SEPARATOR + tag + "timeConstant:" + this.mTimeConstant + "mTotalTime:" + this.mTotalTime + "mStartNit:" + this.mStartNit + "mEndNit" + this.mEndNit + "mCurrentNit:" + this.mCurrentNit + "mCurrentTime:" + this.mCurrentTime + "mSectionOneTime:" + this.mSectionOneTime);
        }
    }

    public float calcUpCurveOver30nit(float timeConstant, float totalTime, float startNit, float endNit, float currentTime, float currentNit) {
        float targetNit = currentNit;
        float f = endNit - startNit;
        String debugtag = "one";
        if (targetNit < SECTION_ONE_NIT) {
            setSectionOneNit(SECTION_ONE_NIT);
            calcSectionOneTime(this.mSectionOneNit, startNit, endNit);
            targetNit = Math.min(SECTION_ONE_NIT, calcUpCurve30nit(timeConstant, this.mSectionOneTime, startNit, SECTION_ONE_NIT, currentTime, currentNit));
            debugtag = "one";
        } else if (targetNit >= SECTION_ONE_NIT) {
            float deltaNit = (this.mNitConstantScale * endNit) - this.mSectionOneNit;
            if (deltaNit > 0.0f) {
                if (targetNit < this.mNitConstantScale * endNit) {
                    calcSectionOneTime(this.mSectionOneNit, startNit, endNit);
                    float deltaTime = timeConstant - this.mSectionOneTime;
                    targetNit = Math.min((float) (this.mSectionOneNit + (deltaNit * Math.pow((currentTime - this.mSectionOneTime) / deltaTime, 1.7999999523162842d))), this.mNitConstantScale * endNit);
                    debugtag = "two";
                } else if (targetNit >= this.mNitConstantScale * endNit) {
                    float deltaTime2 = totalTime - timeConstant;
                    targetNit = Math.min((float) ((this.mNitConstantScale * endNit) + ((endNit - (this.mNitConstantScale * endNit)) * Math.pow((currentTime - timeConstant) / deltaTime2, 1.600000023841858d))), endNit);
                    debugtag = "three";
                }
            } else if (deltaNit <= 0.0f) {
                calcSectionOneTime(this.mSectionOneNit, startNit, endNit);
                float deltaTime3 = totalTime - this.mSectionOneTime;
                targetNit = Math.min((float) (this.mSectionOneNit + ((endNit - this.mSectionOneNit) * Math.pow((currentTime - this.mSectionOneTime) / deltaTime3, 1.600000023841858d))), endNit);
                debugtag = "four";
            }
        }
        RamperUpV3Log("calcUpCurveOver30nit:", debugtag);
        return targetNit;
    }

    public void setSectionOneNit(float nit) {
        this.mSectionOneNit = nit;
    }
}

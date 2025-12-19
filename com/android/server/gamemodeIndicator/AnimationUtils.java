package com.android.server.gamemodeIndicator;

import android.view.animation.PathInterpolator;

/* loaded from: classes.dex */
public class AnimationUtils {
    public static final int DOWN_OFFSET_TIME = 150;
    public static final long DURATION_AUTO_SHALLOW = 2500;
    public static final int INDICATOR_ANIMATION_BOTTOM = 7;
    public static final int INDICATOR_ANIMATION_TOP = -1;
    public static final int INDICATOR_HIDE_DURATION = 250;
    public static final int INDICATOR_SHOW_ALPHA_DURATION = 365;
    public static final int INDICATOR_SHOW_DOWN_DURATION = 300;
    public static final int INDICATOR_SHOW_UP_DURATION = 300;
    public static final int INDICATOR_SWITCH_ALPHA_DURATION = 200;
    public static final int LIGHT_ALPHA_TIME = 150;
    public static final int MAX_OFFSET_DISTANCE = 2;
    public static final int SHALLOW_ALPHA_TIME = 600;
    public static final int THICK_INDICATOR_MARGIN_BOTTOM = 10;
    public static final int UP_OFFSET_TIME = 150;
    public static final PathInterpolator UP_OFFSET_INTERPOLATOR = new PathInterpolator(0.25f, 0.7f, 0.4f, 1.0f);
    public static final PathInterpolator DOWN_OFFSET_INTERPOLATOR = new PathInterpolator(0.22f, 0.1f, 0.16f, 1.0f);
    public static final PathInterpolator LIGHT_ALPHA_INTERPOLATOR = new PathInterpolator(0.25f, 0.7f, 0.4f, 1.0f);
    public static final PathInterpolator SHALLOW_ALPHA_INTERPOLATOR = new PathInterpolator(0.25f, 0.56f, 0.2f, 1.0f);
    public static final PathInterpolator INDICATOR_SHOW_UP_INTERPOLATOR = new PathInterpolator(0.42f, 0.91f, 0.78f, 1.0f);
    public static final PathInterpolator INDICATOR_SHOW_DOWN_INTERPOLATOR = new PathInterpolator(0.15f, 0.0f, 0.31f, 1.0f);
    public static final PathInterpolator INDICATOR_SHOW_ALPHA_INTERPOLATOR = new PathInterpolator(0.25f, 0.1f, 0.25f, 1.0f);
    public static final PathInterpolator INDICATOR_HIDE_DOWN_INTERPOLATOR = new PathInterpolator(0.4f, 0.0f, 0.68f, 0.06f);
    public static final PathInterpolator INDICATOR_HIDE_ALPHA_INTERPOLATOR = new PathInterpolator(0.4f, 0.0f, 0.68f, 0.22f);
}

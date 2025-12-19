package com.vivo.services.aod.graphics;

/* loaded from: classes.dex */
public class Color {
    private float a;
    private float b;
    private float g;
    private boolean opaque;
    private boolean premul;
    private float r;

    public Color(int color) {
        this(color, false);
    }

    public Color(int color, boolean bgr) {
        this.a = ((color >> 24) & 255) / 255.0f;
        this.r = ((color >> 16) & 255) / 255.0f;
        this.g = ((color >> 8) & 255) / 255.0f;
        this.b = (color & 255) / 255.0f;
        if (bgr) {
            float c = this.r;
            this.r = this.b;
            this.b = c;
        }
    }

    public float r() {
        return this.r;
    }

    public float g() {
        return this.g;
    }

    public float b() {
        return this.b;
    }

    public float a() {
        return this.a;
    }

    private float clamp(float c) {
        return Math.min(1.0f, Math.max(0.0f, c));
    }

    private void clamp() {
        this.b = clamp(this.b);
        this.g = clamp(this.g);
        this.r = clamp(this.r);
    }

    public Color decrease(Color o) {
        this.b -= o.b;
        this.g -= o.g;
        this.r -= o.r;
        clamp();
        return this;
    }

    public Color increase(Color o) {
        this.b += o.b;
        this.g += o.g;
        this.r += o.r;
        clamp();
        return this;
    }

    public Color multi(float k) {
        if (k > 0.0f && k != 1.0f) {
            this.b *= k;
            this.g *= k;
            this.r *= k;
        }
        if (k > 1.0f) {
            clamp();
        }
        return this;
    }

    public Color setOpaque(boolean opaque) {
        this.opaque = opaque;
        return this;
    }

    public Color setPremul(boolean premul) {
        this.premul = premul;
        return this;
    }

    public Color simpleNoise(int x, int y) {
        if (this.b > 0.0f || this.g > 0.0f || this.r > 0.0f) {
            double dot = Math.sin((x * 12.9898d) + (y * 78.233d));
            double noise = ((dot - Math.floor(dot)) * 43758.5453d) / 255.0d;
            this.b = (float) (this.b + noise);
            this.g = (float) (this.g + noise);
            this.r = (float) (this.r + noise);
            clamp();
        }
        return this;
    }

    public int gray() {
        float c = clamp((this.r * 0.299f) + (this.g * 0.587f) + (this.b * 0.114f));
        return (((int) (((this.opaque ? 0.0f : this.a) * 255.0f) + 0.5f)) << 24) | (((int) (((this.premul ? this.a * c : c) * 255.0f) + 0.5f)) << 16) | (((int) (((this.premul ? this.a * c : c) * 255.0f) + 0.5f)) << 8) | ((int) (((this.premul ? this.a * c : c) * 255.0f) + 0.5f));
    }

    public int value() {
        return (((int) (((this.opaque ? 0.0f : this.a) * 255.0f) + 0.5f)) << 24) | (((int) (((this.premul ? this.r * this.a : this.r) * 255.0f) + 0.5f)) << 16) | (((int) (((this.premul ? this.g * this.a : this.g) * 255.0f) + 0.5f)) << 8) | ((int) (((this.premul ? this.b * this.a : this.b) * 255.0f) + 0.5f));
    }

    public int abgr() {
        return (((int) (((this.opaque ? 0.0f : this.a) * 255.0f) + 0.5f)) << 24) | (((int) (((this.premul ? this.b * this.a : this.b) * 255.0f) + 0.5f)) << 16) | (((int) (((this.premul ? this.g * this.a : this.g) * 255.0f) + 0.5f)) << 8) | ((int) (((this.premul ? this.r * this.a : this.r) * 255.0f) + 0.5f));
    }

    public String toString() {
        return String.format("#%s%s%s(a:%s)", Integer.toHexString((((int) ((this.r * 255.0f) + 0.5f)) & 255) | (-256)).substring(6), Integer.toHexString((((int) ((this.g * 255.0f) + 0.5f)) & 255) | (-256)).substring(6), Integer.toHexString((((int) ((this.b * 255.0f) + 0.5f)) & 255) | (-256)).substring(6), Integer.toHexString((((int) ((this.a * 255.0f) + 0.5f)) & 255) | (-256)).substring(6));
    }
}

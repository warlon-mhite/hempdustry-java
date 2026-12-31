package com.warlonmhite.hempdustry.client.anim.math;

/**
 * The few operations of JOML's {@code Vector3f} the poses use, under its names: the newer lines' Minecraft brings
 * JOML, 1.16.5's has a vector class of its own whose operations neither chain nor cover these. Each changes this
 * vector and answers it, as JOML's do.
 */
public final class Vector3f {
    public float x;
    public float y;
    public float z;

    public Vector3f(float x, float y, float z) {
        this.x = x;
        this.y = y;
        this.z = z;
    }

    public Vector3f(Vector3f other) {
        this(other.x, other.y, other.z);
    }

    public Vector3f add(float x, float y, float z) {
        this.x += x;
        this.y += y;
        this.z += z;
        return this;
    }

    public Vector3f add(Vector3f other) {
        return add(other.x, other.y, other.z);
    }

    public Vector3f sub(float x, float y, float z) {
        return add(-x, -y, -z);
    }

    public Vector3f sub(Vector3f other) {
        return sub(other.x, other.y, other.z);
    }

    public Vector3f mul(float by) {
        x *= by;
        y *= by;
        z *= by;
        return this;
    }

    public Vector3f div(float by) {
        return mul(1.0F / by);
    }

    public float dot(Vector3f other) {
        return x * other.x + y * other.y + z * other.z;
    }

    /** This vector becomes {@code this × other}. */
    public Vector3f cross(Vector3f other) {
        float cx = y * other.z - z * other.y;
        float cy = z * other.x - x * other.z;
        float cz = x * other.y - y * other.x;
        x = cx;
        y = cy;
        z = cz;
        return this;
    }

    public Vector3f normalize() {
        return mul((float) (1.0 / Math.sqrt(dot(this))));
    }
}

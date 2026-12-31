package com.warlonmhite.hempdustry.client.anim.math;

/** A rotation matrix by its columns: the few operations of JOML's {@code Matrix3f} the poses use (see {@link Vector3f}). */
public final class Matrix3f {
    private float m00;
    private float m01;
    private float m02;
    private float m10;
    private float m11;
    private float m12;
    private float m20;
    private float m21;
    private float m22;

    public Matrix3f(Vector3f first, Vector3f second, Vector3f third) {
        m00 = first.x;
        m01 = first.y;
        m02 = first.z;
        m10 = second.x;
        m11 = second.y;
        m12 = second.z;
        m20 = third.x;
        m21 = third.y;
        m22 = third.z;
    }

    public Matrix3f transpose() {
        float held = m01;
        m01 = m10;
        m10 = held;
        held = m02;
        m02 = m20;
        m20 = held;
        held = m12;
        m12 = m21;
        m21 = held;
        return this;
    }

    /** This matrix becomes {@code this · right}. */
    public Matrix3f mul(Matrix3f right) {
        Vector3f first = apply(right.m00, right.m01, right.m02);
        Vector3f second = apply(right.m10, right.m11, right.m12);
        Vector3f third = apply(right.m20, right.m21, right.m22);
        m00 = first.x;
        m01 = first.y;
        m02 = first.z;
        m10 = second.x;
        m11 = second.y;
        m12 = second.z;
        m20 = third.x;
        m21 = third.y;
        m22 = third.z;
        return this;
    }

    private Vector3f apply(float x, float y, float z) {
        return new Vector3f(m00 * x + m10 * y + m20 * z, m01 * x + m11 * y + m21 * z, m02 * x + m12 * y + m22 * z);
    }

    /** The turn this matrix makes; it is one already, its columns square to each other and of length one. */
    public Quaternionf getNormalizedRotation(Quaternionf into) {
        return into.fromMatrix(m00, m01, m02, m10, m11, m12, m20, m21, m22);
    }
}

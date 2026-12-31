package com.warlonmhite.hempdustry.client.anim.math;

import com.mojang.math.Quaternion;

/** The few operations of JOML's {@code Quaternionf} the poses and the jar's lid use, under its names (see {@link Vector3f}). */
public final class Quaternionf {
    private float x;
    private float y;
    private float z;
    private float w = 1.0F;

    /** This turn followed, in its own turned axes, by {@code angle} radians about ({@code ax}, {@code ay}, {@code az}). */
    public Quaternionf rotateAxis(float angle, float ax, float ay, float az) {
        float length = (float) Math.sqrt(ax * ax + ay * ay + az * az);
        float sin = (float) Math.sin(angle / 2.0F) / length;
        return mul(ax * sin, ay * sin, az * sin, (float) Math.cos(angle / 2.0F));
    }

    /** A turn about z, then y, then x, each about the axes the ones before it left: a model part's own order. */
    public Quaternionf rotationZYX(float aroundZ, float aroundY, float aroundX) {
        x = 0.0F;
        y = 0.0F;
        z = 0.0F;
        w = 1.0F;
        return rotateAxis(aroundZ, 0.0F, 0.0F, 1.0F).rotateAxis(aroundY, 0.0F, 1.0F, 0.0F).rotateAxis(aroundX, 1.0F, 0.0F, 0.0F);
    }

    /** The turn whose rotation matrix has the columns ({@code m00}, {@code m01}, {@code m02}) and so on. */
    Quaternionf fromMatrix(float m00, float m01, float m02, float m10, float m11, float m12, float m20, float m21, float m22) {
        float trace = m00 + m11 + m22;
        if (trace >= 0.0F) {
            float s = (float) Math.sqrt(trace + 1.0F);
            w = s * 0.5F;
            s = 0.5F / s;
            x = (m12 - m21) * s;
            y = (m20 - m02) * s;
            z = (m01 - m10) * s;
        } else if (m00 >= m11 && m00 >= m22) {
            float s = (float) Math.sqrt(m00 - (m11 + m22) + 1.0F);
            x = s * 0.5F;
            s = 0.5F / s;
            y = (m10 + m01) * s;
            z = (m02 + m20) * s;
            w = (m12 - m21) * s;
        } else if (m11 > m22) {
            float s = (float) Math.sqrt(m11 - (m22 + m00) + 1.0F);
            y = s * 0.5F;
            s = 0.5F / s;
            z = (m21 + m12) * s;
            x = (m10 + m01) * s;
            w = (m20 - m02) * s;
        } else {
            float s = (float) Math.sqrt(m22 - (m00 + m11) + 1.0F);
            z = s * 0.5F;
            s = 0.5F / s;
            x = (m02 + m20) * s;
            y = (m21 + m12) * s;
            w = (m01 - m10) * s;
        }
        return this;
    }

    private Quaternionf mul(float qx, float qy, float qz, float qw) {
        float nx = w * qx + x * qw + y * qz - z * qy;
        float ny = w * qy - x * qz + y * qw + z * qx;
        float nz = w * qz + x * qy - y * qx + z * qw;
        float nw = w * qw - x * qx - y * qy - z * qz;
        x = nx;
        y = ny;
        z = nz;
        w = nw;
        return this;
    }

    /** Turns {@code vector} in place, and answers it. */
    public Vector3f transform(Vector3f vector) {
        // v + 2w(q × v) + 2(q × (q × v))
        float tx = 2.0F * (y * vector.z - z * vector.y);
        float ty = 2.0F * (z * vector.x - x * vector.z);
        float tz = 2.0F * (x * vector.y - y * vector.x);
        return vector.add(w * tx + y * tz - z * ty, w * ty + z * tx - x * tz, w * tz + x * ty - y * tx);
    }

    /** The same turn as the game's own class, for a {@code PoseStack}. */
    public Quaternion toGame() {
        return new Quaternion(x, y, z, w);
    }
}

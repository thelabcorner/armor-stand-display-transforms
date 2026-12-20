package dev.thelabcorner.display;

import org.joml.Matrix4d;
import org.joml.Quaterniond;
import org.joml.Vector3d;

/** Static, settled, normal-size armor-stand hand pose for Minecraft Java 26.3. */
public final class HandPoseConverter {
    private static final double PI = Math.PI;
    private HandPoseConverter() {}

    public enum Hand {
        RIGHT(-1, 1, "THIRD_PERSON_RIGHT_HAND"),
        LEFT(1, -1, "THIRD_PERSON_LEFT_HAND");
        private final int pivotSign, offsetSign;
        private final String context;
        Hand(int pivotSign, int offsetSign, String context) { this.pivotSign=pivotSign; this.offsetSign=offsetSign; this.context=context; }
        public String displayContext() { return context; }
    }

    /** Angles are radians, position is the stand's world-space entity anchor. */
    public record Stand(double x, double y, double z, double yaw, double armX, double armY, double armZ, Hand hand) {
        public Stand(double x,double y,double z,double yaw,double armX,double armY,double armZ) {
            this(x,y,z,yaw,armX,armY,armZ,Hand.RIGHT);
        }
        public Stand { if (hand == null) throw new IllegalArgumentException("Hand is required"); }
    }
    /** Fixed-billboard display pose at yaw/pitch zero and unit scale. Select item context with {@link Hand#displayContext()}. */
    public record Display(double x, double y, double z, double qx, double qy, double qz, double qw) {}

    /** Converts using the hand carried by the stand. */
    public static Display toDisplay(Stand s) {
        if (s == null) throw new IllegalArgumentException("Stand is required");
        return toDisplay(s, s.hand());
    }

    public static Display toDisplay(Stand s, Hand hand) {
        if (s == null) throw new IllegalArgumentException("Stand is required");
        if (hand == null) throw new IllegalArgumentException("Hand is required");
        if (!Double.isFinite(s.x()) || !Double.isFinite(s.y()) || !Double.isFinite(s.z()) ||
                !Double.isFinite(s.yaw()) || !Double.isFinite(s.armX()) || !Double.isFinite(s.armY()) || !Double.isFinite(s.armZ()))
            throw new IllegalArgumentException("Position and angles must be finite");
        Matrix4d m = new Matrix4d().translation(s.x(), s.y(), s.z())
                .rotateY(PI - s.yaw()).rotateZ(PI).translate(0, -1.501, 0)
                .translate(hand.pivotSign * 5.0 / 16, 2.0 / 16, 0)
                .rotateZYX(s.armZ(), s.armY(), s.armX())
                .rotateX(-PI / 2).rotateY(PI).translate(hand.offsetSign * 1.0 / 16, 2.0 / 16, -10.0 / 16)
                // ItemDisplayRenderer appends its own +180 degree Y rotation.
                .rotateY(-PI);
        Vector3d p = m.getTranslation(new Vector3d());
        Quaterniond q = m.getUnnormalizedRotation(new Quaterniond()).normalize();
        return new Display(p.x, p.y, p.z, q.x, q.y, q.z, q.w);
    }

    /** Inverse for a rigid display pose, defaulting to the right hand for compatibility. The caller chooses the stand yaw. */
    public static Stand toStand(Display d, double yaw) {
        return toStand(d, yaw, Hand.RIGHT);
    }

    public static Stand toStand(Display d, double yaw, Hand hand) {
        if (d == null) throw new IllegalArgumentException("Display is required");
        if (hand == null) throw new IllegalArgumentException("Hand is required");
        Quaterniond q = new Quaterniond(d.qx(), d.qy(), d.qz(), d.qw());
        if (!Double.isFinite(q.lengthSquared()) || q.lengthSquared() < 1e-20 ||
                !Double.isFinite(d.x()) || !Double.isFinite(d.y()) || !Double.isFinite(d.z()) || !Double.isFinite(yaw))
            throw new IllegalArgumentException("Position, yaw, and nonzero quaternion must be finite");
        q.normalize();
        Quaterniond arm = new Quaterniond().rotateZ(-PI).rotateY(yaw - PI).mul(q).rotateX(PI / 2).normalize();
        double sinY = 2 * (arm.w * arm.y - arm.z * arm.x);
        Vector3d angles = Math.abs(sinY) >= 1 - 1e-12
                ? new Vector3d(2 * Math.atan2(arm.x, arm.w), Math.copySign(PI / 2, sinY), 0)
                : arm.getEulerAnglesZYX(new Vector3d());
        Stand origin = new Stand(0, 0, 0, yaw, angles.x, angles.y, angles.z, hand);
        Display offset = toDisplay(origin, hand);
        return new Stand(d.x() - offset.x(), d.y() - offset.y(), d.z() - offset.z(), yaw, angles.x, angles.y, angles.z, hand);
    }
}

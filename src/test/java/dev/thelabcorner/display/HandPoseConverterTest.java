package dev.thelabcorner.display;

import org.junit.jupiter.api.Test;
import org.joml.Quaterniond;
import java.util.Random;
import static org.junit.jupiter.api.Assertions.*;

class HandPoseConverterTest {
    @Test void legacySiftPoseMatchesHandCalculatedBasis() {
        var p = HandPoseConverter.toDisplay(new HandPoseConverter.Stand(.8, -.92, .8, 0, Math.PI, 0, 0));
        assertEquals(.425, p.x(), 1e-12);
        assertEquals(1.081, p.y(), 1e-12);
        assertEquals(.675, p.z(), 1e-12);
        // q and -q represent the same rotation: this is a -90 degree X rotation.
        var q = new Quaterniond(p.qx(), p.qy(), p.qz(), p.qw());
        var y = q.transform(new org.joml.Vector3d(0, 1, 0));
        assertEquals(0, y.x, 1e-12);
        assertEquals(0, y.y, 1e-12);
        assertEquals(-1, y.z, 1e-12);
    }
    @Test void leftHandMirrorsArmPivotAndItemLayerXOffset() {
        var s = new HandPoseConverter.Stand(.8, -.92, .8, 0, Math.PI, 0, 0, HandPoseConverter.Hand.LEFT);
        var d = HandPoseConverter.toDisplay(s);
        assertEquals(1.175, d.x(), 1e-12);
        assertEquals(1.081, d.y(), 1e-12);
        assertEquals(.675, d.z(), 1e-12);
        var back = HandPoseConverter.toDisplay(HandPoseConverter.toStand(d, 0, HandPoseConverter.Hand.LEFT));
        assertEquals(d.x(), back.x(), 1e-9);
        assertEquals(d.y(), back.y(), 1e-9);
        assertEquals(d.z(), back.z(), 1e-9);
        assertEquals("THIRD_PERSON_LEFT_HAND", s.hand().displayContext());
    }
    @Test void roundTripsRigidPoses() {
        Random random = new Random(42);
        for (int i = 0; i < 2000; i++) {
            var hand = i % 2 == 0 ? HandPoseConverter.Hand.RIGHT : HandPoseConverter.Hand.LEFT;
            var s = new HandPoseConverter.Stand(random.nextDouble()*100, random.nextDouble()*100, random.nextDouble()*100,
                    random.nextDouble()*6-3, random.nextDouble()*6-3, random.nextDouble()*3-1.5, random.nextDouble()*6-3, hand);
            var display = HandPoseConverter.toDisplay(s);
            var restored = HandPoseConverter.toDisplay(HandPoseConverter.toStand(display, s.yaw(), s.hand()));
            assertEquals(display.x(), restored.x(), 1e-9);
            assertEquals(display.y(), restored.y(), 1e-9);
            assertEquals(display.z(), restored.z(), 1e-9);
            var a = new Quaterniond(display.qx(), display.qy(), display.qz(), display.qw());
            var b = new Quaterniond(restored.qx(), restored.qy(), restored.qz(), restored.qw());
            assertEquals(1, Math.abs(a.dot(b)), 1e-9);
        }
    }
    @Test void rejectsInvalidQuaternion() {
        assertThrows(IllegalArgumentException.class, () -> HandPoseConverter.toStand(new HandPoseConverter.Display(0,0,0,0,0,0,0), 0));
    }
    @Test void handlesGimbalLock() {
        for (double pitch : new double[]{Math.PI/2, -Math.PI/2}) {
            var d = HandPoseConverter.toDisplay(new HandPoseConverter.Stand(1, 2, 3, 0.5, 1.1, pitch, 0.7));
            var result = HandPoseConverter.toDisplay(HandPoseConverter.toStand(d, 0.5));
            assertEquals(d.x(), result.x(), 1e-8);
            assertEquals(d.y(), result.y(), 1e-8);
            assertEquals(d.z(), result.z(), 1e-8);
            assertEquals(1, Math.abs(new Quaterniond(d.qx(),d.qy(),d.qz(),d.qw()).dot(
                    new Quaterniond(result.qx(),result.qy(),result.qz(),result.qw()))), 1e-8);
        }
    }
}

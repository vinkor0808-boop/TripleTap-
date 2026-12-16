package de.snow.tripletap;
import net.minecraft.util.math.Vec3d;
/** Read-only chase guidance; planning is separate from the opt-in movement actuator. */
public final class TripleTapChasePlanner {
    public record Guidance(Vec3d approachPosition, Vec3d direction, double distance,
                           float forward, float strafe, boolean inPosition) {}
    private static final double ARRIVAL_RADIUS = 0.35;
    private TripleTapChasePlanner() {}
    public static Guidance plan(Vec3d playerPosition, float playerYaw, Vec3d approachPosition, boolean enabled) {
        if (!enabled || playerPosition == null || approachPosition == null
                || !finite(playerPosition) || !finite(approachPosition) || !Float.isFinite(playerYaw)) return null;
        Vec3d delta = new Vec3d(approachPosition.x-playerPosition.x,0,approachPosition.z-playerPosition.z);
        double distance=delta.horizontalLength();
        if (!Double.isFinite(distance)) return null;
        if (distance<=ARRIVAL_RADIUS) return new Guidance(approachPosition,Vec3d.ZERO,distance,0,0,true);
        Vec3d direction=delta.multiply(1.0/distance);
        double yaw=Math.toRadians(playerYaw), fx=-Math.sin(yaw), fz=Math.cos(yaw), rx=Math.cos(yaw), rz=Math.sin(yaw);
        float forward=(float)(direction.x*fx+direction.z*fz), strafe=(float)(direction.x*rx+direction.z*rz);
        double magnitude=Math.sqrt(forward*forward+strafe*strafe);
        if(magnitude>1){forward/=(float)magnitude;strafe/=(float)magnitude;}
        return new Guidance(approachPosition,direction,distance,forward,strafe,false);
    }
    private static boolean finite(Vec3d v){return Double.isFinite(v.x)&&Double.isFinite(v.y)&&Double.isFinite(v.z);}
}

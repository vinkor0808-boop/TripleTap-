package de.snow.tripletap;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
public final class TripleTapRotationController {
    private static final double TICK_SECONDS=1.0/20.0;
    private static final float ALIGNMENT_TOLERANCE=2.0f;
    private TripleTapRotationController(){}
    public static boolean tick(MinecraftClient client,TripleTapPositionPlanner.Plan plan,TripleTapConfig.Data config){
        if(config==null||client==null||client.player==null||plan==null||client.currentScreen!=null||client.world==null)return false;
        ClientPlayerEntity player=client.player;BlockPos base=plan.crystalBase();
        Vec3d aim=plan.obsidianNeeded()?Vec3d.ofCenter(base.down()).add(0,.5,0):
                (config.autoPlaceCrystal?Vec3d.ofCenter(base).add(0,.5,0):Vec3d.ofCenter(base));
        Vec3d delta=aim.subtract(player.getEyePos());if(delta.lengthSquared()<1e-8)return false;
        double horizontal=Math.sqrt(delta.x*delta.x+delta.z*delta.z);
        float yaw=(float)(Math.toDegrees(Math.atan2(delta.z,delta.x))-90);
        float pitch=MathHelper.clamp((float)-Math.toDegrees(Math.atan2(delta.y,horizontal)),-90,90);
        float yd=MathHelper.wrapDegrees(yaw-player.getYaw()),pd=pitch-player.getPitch();
        if(!config.rotate)return Math.abs(yd)<=ALIGNMENT_TOLERANCE&&Math.abs(pd)<=ALIGNMENT_TOLERANCE;
        float max=(float)Math.min(config.turnSpeed,config.viewSpeed*TICK_SECONDS);
        if(max<=0)return Math.abs(yd)<=ALIGNMENT_TOLERANCE&&Math.abs(pd)<=ALIGNMENT_TOLERANCE;
        double smooth=config.viewSmooth<=0?1:1-Math.exp(-50/config.viewSmooth);
        player.setYaw(player.getYaw()+(float)(clamp(yd,max)*smooth));
        player.setPitch(MathHelper.clamp(player.getPitch()+(float)(clamp(pd,max)*smooth),-90,90));
        return Math.abs(MathHelper.wrapDegrees(yaw-player.getYaw()))<=ALIGNMENT_TOLERANCE
                &&Math.abs(pitch-player.getPitch())<=ALIGNMENT_TOLERANCE;
    }
    private static float clamp(float v,float m){return Math.max(-m,Math.min(m,v));}
}

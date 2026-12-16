package de.snow.tripletap;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import org.lwjgl.glfw.GLFW;
import de.snow.tripletap.mixin.KeyBindingAccessor;
public final class TripleTapChaseController {
    private static boolean ownsForward,ownsBack,ownsLeft,ownsRight;
    private static final double STEP=.18;
    private TripleTapChaseController(){}
    public static void tick(MinecraftClient client,TripleTapChasePlanner.Guidance guidance,boolean enabled,boolean active){
        if(!enabled||!active||client==null||client.player==null||client.world==null||client.options==null
                ||client.currentScreen!=null||guidance==null||guidance.inPosition()||!client.player.isOnGround()
                ||client.player.hasVehicle()||client.player.isSpectator()||client.player.isTouchingWater()||client.player.isInLava()){release(client);return;}
        KeyBinding f=client.options.forwardKey,b=client.options.backKey,l=client.options.leftKey,r=client.options.rightKey;
        if(!keyboard(f)||!keyboard(b)||!keyboard(l)||!keyboard(r)){release(client);return;}
        if(down(client,f)||down(client,b)||down(client,l)||down(client,r)||down(client,client.options.jumpKey)
                ||down(client,client.options.sneakKey)||down(client,client.options.sprintKey)){release(client);return;}
        Vec3d safe=findSafe(client,guidance.direction());if(safe==null){release(client);return;}
        double yaw=Math.toRadians(client.player.getYaw()),fx=-Math.sin(yaw),fz=Math.cos(yaw),rx=Math.cos(yaw),rz=Math.sin(yaw);
        double forward=safe.x*fx+safe.z*fz,strafe=safe.x*rx+safe.z*rz;
        set(f,forward>.25);ownsForward=forward>.25;set(b,forward<-.25);ownsBack=forward<-.25;
        set(r,strafe>.25);ownsRight=strafe>.25;set(l,strafe<-.25);ownsLeft=strafe<-.25;
    }
    private static Vec3d findSafe(MinecraftClient c,Vec3d desired){
        if(desired==null||!Double.isFinite(desired.x)||!Double.isFinite(desired.z)||desired.horizontalLengthSquared()<1e-8)return null;
        Vec3d base=new Vec3d(desired.x,0,desired.z).normalize();
        double[] turns={0,.5235987756,-.5235987756,1.0471975512,-1.0471975512,1.5707963268,-1.5707963268};
        for(double a:turns){double co=Math.cos(a),si=Math.sin(a);Vec3d v=new Vec3d(base.x*co-base.z*si,0,base.x*si+base.z*co);if(safeStep(c,v))return v;}return null;
    }
    private static boolean safeStep(MinecraftClient c,Vec3d d){
        var p=c.player;Box next=p.getBoundingBox().offset(d.x*STEP,0,d.z*STEP);
        if(!c.world.isSpaceEmpty(p,next,true))return false;
        double inset=.08;double[][] samples={{next.minX+inset,next.minZ+inset},{next.minX+inset,next.maxZ-inset},{next.maxX-inset,next.minZ+inset},{next.maxX-inset,next.maxZ-inset}};
        for(double[] s:samples){BlockPos floor=BlockPos.ofFloored(s[0],p.getY()-.05,s[1]);var shape=c.world.getBlockState(floor).getCollisionShape(c.world,floor);if(shape.isEmpty())return false;
            var closest=shape.offset(floor.getX(),floor.getY(),floor.getZ()).getClosestPointTo(new Vec3d(s[0],p.getY(),s[1]));
            if(closest.isEmpty())return false;Vec3d q=closest.get();double gap=p.getY()-q.y;
            if(gap<-.05||gap>.60||(q.x-s[0])*(q.x-s[0])+(q.z-s[1])*(q.z-s[1])>.01)return false;
        }return true;
    }
    private static InputUtil.Key key(KeyBinding b){return ((KeyBindingAccessor)(Object)b).tripletap$getBoundKey();}
    private static boolean keyboard(KeyBinding b){return key(b).getCategory()==InputUtil.Type.KEYSYM;}
    private static boolean down(MinecraftClient c,KeyBinding b){int code=key(b).getCode();return code>=0&&code<=GLFW.GLFW_KEY_LAST&&InputUtil.isKeyPressed(c.getWindow(),code);}
    private static void set(KeyBinding k,boolean p){k.setPressed(p);}
    public static void stop(){release(MinecraftClient.getInstance());}
    private static void release(MinecraftClient c){
        if(c!=null&&c.options!=null){if(ownsForward&&!down(c,c.options.forwardKey))c.options.forwardKey.setPressed(false);
            if(ownsBack&&!down(c,c.options.backKey))c.options.backKey.setPressed(false);
            if(ownsLeft&&!down(c,c.options.leftKey))c.options.leftKey.setPressed(false);
            if(ownsRight&&!down(c,c.options.rightKey))c.options.rightKey.setPressed(false);}
        ownsForward=ownsBack=ownsLeft=ownsRight=false;
    }
}

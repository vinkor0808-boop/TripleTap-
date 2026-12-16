package de.snow.tripletap;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.decoration.EndCrystalEntity;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;
import net.minecraft.util.TypeFilter;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
public final class TripleTapCrystalController {
    private static final int VERIFY_TIMEOUT_TICKS=12;
    private static final double MAX_ATTACK_DISTANCE_SQUARED=9.0;
    public enum Status { DISABLED,WAITING_FOR_BASE,WAITING_FOR_ALIGNMENT,NO_CRYSTAL_ITEM,PLACING,CRYSTAL_READY,WAITING_FOR_TARGET_RANGE,OUT_OF_ATTACK_REACH,BREAKING,ATTACK_SENT,DAMAGE_OBSERVED,HIT_UNCONFIRMED,FAILED }
    private static Status status=Status.DISABLED;private static BlockPos pendingBase;private static int pendingTicks,originalSlot=-1;
    private static ClientPlayerEntity slotOwner;private static boolean placementAttempted,breakAttempted;
    private static float targetEffectiveHealthBefore;private static int verifyTicks,targetEntityId=-1;
    private static net.minecraft.entity.LivingEntity verificationTarget;private static Object verificationWorld;
    private static EndCrystalEntity activeCrystal;private static BlockPos activeBase;private static TripleTapPositionPlanner.Phase activePhase;
    private TripleTapCrystalController(){}
    public static void tick(MinecraftClient c,TripleTapPositionPlanner.Plan plan,TripleTapConfig.Data config,boolean aligned,net.minecraft.entity.LivingEntity target){
        if(c==null||c.player==null||c.world==null||config==null||(!config.autoPlaceCrystal&&!config.autoBreakCrystal)){restore(c);reset(Status.DISABLED);return;}
        ClientPlayerEntity p=c.player;if(c.interactionManager==null){restore(c);reset(Status.FAILED);return;}
        if(plan==null){restore(c);reset(Status.WAITING_FOR_BASE);return;}
        if(activePhase!=plan.phase()){restore(c);reset(Status.WAITING_FOR_BASE);activePhase=plan.phase();}
        if(activeBase==null)activeBase=plan.crystalBase().toImmutable();
        if(breakAttempted)return;
        if(pendingBase!=null){pendingTicks++;activeCrystal=findCrystal(c,pendingBase);
            if(activeCrystal!=null){restore(c);pendingBase=null;pendingTicks=0;status=Status.CRYSTAL_READY;}
            else if(pendingTicks>12){restore(c);pendingBase=null;pendingTicks=0;placementAttempted=true;status=Status.FAILED;}
            else{status=Status.PLACING;return;}}
        activeCrystal=findCrystal(c,activeBase);
        boolean baseReady=c.world.getBlockState(activeBase).isOf(Blocks.OBSIDIAN)||c.world.getBlockState(activeBase).isOf(Blocks.BEDROCK);
        if(!baseReady){status=Status.WAITING_FOR_BASE;return;}
        if(activeCrystal==null&&config.autoPlaceCrystal&&!placementAttempted){
            if(!aligned){status=Status.WAITING_FOR_ALIGNMENT;return;}
            int slot=findItem(p,Items.END_CRYSTAL);if(slot<0){status=Status.NO_CRYSTAL_ITEM;placementAttempted=true;return;}
            if(!c.world.getBlockState(activeBase.up()).isReplaceable()||!c.world.getBlockState(activeBase.up(2)).isReplaceable()){status=Status.FAILED;placementAttempted=true;return;}
            Vec3d hitPos=Vec3d.ofCenter(activeBase).add(0,.5,0);
            if(p.getEyePos().squaredDistanceTo(hitPos)>4.5*4.5){status=Status.FAILED;return;}
            slotOwner=p;originalSlot=p.getInventory().getSelectedSlot();p.getInventory().setSelectedSlot(slot);
            BlockHitResult hit=new BlockHitResult(hitPos,Direction.UP,activeBase,false);
            var result=c.interactionManager.interactBlock(p,Hand.MAIN_HAND,hit);
            if(result.isAccepted()){pendingBase=activeBase.toImmutable();pendingTicks=0;status=Status.PLACING;}
            else{restore(c);placementAttempted=true;status=Status.FAILED;}return;
        }
        if(activeCrystal==null){status=config.autoPlaceCrystal?Status.FAILED:Status.DISABLED;return;}
        status=Status.CRYSTAL_READY;
        if(!config.autoBreakCrystal||breakAttempted||target==null||!target.isAlive())return;
        if(!aligned){status=Status.WAITING_FOR_ALIGNMENT;return;}
        Vec3d pos=activeCrystal.getEntityPos();if(target.getEntityPos().squaredDistanceTo(pos)>36){status=Status.WAITING_FOR_TARGET_RANGE;return;}
        if(p.getEyePos().squaredDistanceTo(pos)>MAX_ATTACK_DISTANCE_SQUARED){status=Status.OUT_OF_ATTACK_REACH;return;}
        beginAttack(target,config);c.interactionManager.attackEntity(p,activeCrystal);
    }
    public static void onManualAttack(MinecraftClient c,EndCrystalEntity crystal,net.minecraft.entity.LivingEntity target,TripleTapConfig.Data config){
        if(c==null||c.player==null||c.world==null||crystal==null||crystal!=activeCrystal||breakAttempted||target==null||!target.isAlive()
                ||target.getEntityWorld()!=c.world||c.player.getEyePos().squaredDistanceTo(crystal.getEntityPos())>MAX_ATTACK_DISTANCE_SQUARED
                ||target.getEntityPos().squaredDistanceTo(crystal.getEntityPos())>36)return;
        beginAttack(target,config);
    }
    private static void beginAttack(net.minecraft.entity.LivingEntity target,TripleTapConfig.Data config){
        targetEffectiveHealthBefore=target.getHealth()+target.getAbsorptionAmount();targetEntityId=target.getId();
        verificationTarget=target;verificationWorld=target.getEntityWorld();breakAttempted=true;verifyTicks=0;
        status=config.verifyHit?Status.BREAKING:Status.ATTACK_SENT;
    }
    public static boolean attackIssued(){return breakAttempted;}
    public static boolean attackResolved(){return breakAttempted&&status!=Status.BREAKING;}
    public static void verify(net.minecraft.entity.LivingEntity target){
        if(status!=Status.BREAKING)return;verifyTicks++;
        if(target==null||target!=verificationTarget||target.getId()!=targetEntityId||target.getEntityWorld()!=verificationWorld)status=Status.HIT_UNCONFIRMED;
        else if(!target.isAlive()||(target.getHealth()+target.getAbsorptionAmount())<targetEffectiveHealthBefore-.001f)status=Status.DAMAGE_OBSERVED;
        else if(verifyTicks>=VERIFY_TIMEOUT_TICKS)status=Status.HIT_UNCONFIRMED;
    }
    public static void disableVerification(){if(status==Status.BREAKING)status=Status.ATTACK_SENT;}
    private static EndCrystalEntity findCrystal(MinecraftClient c,BlockPos base){
        Box area=new Box(base).expand(1,2,1);
        return c.world.getEntitiesByType(TypeFilter.instanceOf(EndCrystalEntity.class),area,
                crystal->crystal.isAlive()&&crystal.getBlockPos().getY()>=base.getY()+1).stream()
                .min(java.util.Comparator.comparingDouble(crystal->crystal.getEntityPos().squaredDistanceTo(Vec3d.ofCenter(base)))).orElse(null);
    }
    private static int findItem(ClientPlayerEntity p,net.minecraft.item.Item item){for(int i=0;i<9;i++)if(p.getInventory().getStack(i).isOf(item))return i;return -1;}
    private static void restore(MinecraftClient c){if(originalSlot>=0&&slotOwner!=null)slotOwner.getInventory().setSelectedSlot(originalSlot);originalSlot=-1;slotOwner=null;}
    public static void resetForNewTarget(MinecraftClient c){restore(c);reset(Status.DISABLED);}
    private static void reset(Status next){
        status=next;pendingBase=null;pendingTicks=0;placementAttempted=false;breakAttempted=false;targetEffectiveHealthBefore=0;
        targetEntityId=-1;verificationTarget=null;verificationWorld=null;verifyTicks=0;activeCrystal=null;activeBase=null;activePhase=null;
    }
    public static Status status(){return status;}
    public static BlockPos lockedBase(){return activeBase==null?null:activeBase.toImmutable();}
    public static TripleTapPositionPlanner.Phase lockedPhase(){return activePhase;}
}

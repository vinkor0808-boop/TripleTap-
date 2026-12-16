package de.snow.tripletap;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.Vec3d;

public final class TripleTapController {
    public enum State { IDLE, ARMED, TARGET_LOCKED, PART1_TRACKING, PART2_TRACKING, ABORTED }
    private static State state=State.IDLE;
    private static LivingEntity target;
    private static Vec3d previousPosition, velocityEstimate=Vec3d.ZERO, predictedPosition;
    private static int targetAge, airborneTicks, phaseTicks, totemPopCount, phaseResultTicks;
    private static boolean wasAirborne, rotationAligned, ticking, totemPopObserved;
    private static TripleTapPositionPlanner.Plan positionPlan;
    private static TripleTapChasePlanner.Guidance chaseGuidance;
    private static Object trackedWorld, trackedPlayer;
    private TripleTapController() {}
    public static void toggleArmed() {
        // The arm key is the primary activation control: enable the module first,
        // then arm it. Previously the default enabled=false made the key a no-op.
        if(!TripleTapConfig.data.enabled){
            TripleTapConfig.data.enabled=true;
            TripleTapConfig.save();
        }
        if(state==State.IDLE||state==State.ABORTED){clearTarget();state=State.ARMED;}else disarm();
    }
    public static void captureTarget(MinecraftClient client,LivingEntity candidate) {
        if(!TripleTapConfig.data.enabled||state==State.IDLE||state==State.ABORTED||client.player==null||client.world==null
                ||candidate==client.player||candidate.getEntityWorld()!=client.world||!candidate.isAlive())return;
        if(state!=State.ARMED&&state!=State.TARGET_LOCKED&&state!=State.PART1_TRACKING&&state!=State.PART2_TRACKING)return;
        clearTarget();target=candidate;previousPosition=candidate.getEntityPos();velocityEstimate=candidate.getVelocity();
        predictedPosition=previousPosition;targetAge=airborneTicks=phaseTicks=0;wasAirborne=!candidate.isOnGround();state=State.TARGET_LOCKED;
    }
    public static void tick(MinecraftClient client) {
        if(ticking)return;ticking=true;
        try {
            Object world=client==null?null:client.world, player=client==null?null:client.player;
            if(trackedWorld!=world||trackedPlayer!=player){
                boolean rearm=TripleTapConfig.data.enabled&&state!=State.IDLE;clearTarget();state=rearm?State.ARMED:State.IDLE;
                trackedWorld=world;trackedPlayer=player;
            }
            if(client!=null&&client.player!=null&&!client.player.isAlive()){
                boolean rearm=TripleTapConfig.data.enabled&&state!=State.IDLE;clearTarget();state=rearm?State.ARMED:State.IDLE;return;
            }
            tickInternal(client);
        } finally {ticking=false;}
    }
    private static void tickInternal(MinecraftClient client) {
        if(!TripleTapConfig.data.enabled){disarm();return;} if(target==null)return;
        if(client.player==null||client.world==null||target.getEntityWorld()!=client.world||!target.isAlive()||target.isRemoved()){
            clearTarget();state=State.ARMED;return;
        }
        targetAge++;phaseTicks++;Vec3d current=target.getEntityPos(),instant=current.subtract(previousPosition);
        if(!finite(current)||instant.lengthSquared()>64){velocityEstimate=Vec3d.ZERO;predictedPosition=current;}
        else {
            Vec3d measured=instant;if(measured.lengthSquared()>2.25)measured=measured.normalize().multiply(1.5);
            Vec3d blended=velocityEstimate.multiply(.35).add(measured.multiply(.65));
            velocityEstimate=blended.lengthSquared()>2.25?blended.normalize().multiply(1.5):blended;
            double horizon=TripleTapConfig.data.predict;
            if(measured.lengthSquared()>.04&&velocityEstimate.lengthSquared()>.04&&measured.dotProduct(velocityEstimate)<0)horizon*=.35;
            predictedPosition=current.add(velocityEstimate.multiply(horizon));
        }
        previousPosition=current;
        if(state==State.PART1_TRACKING)positionPlan=TripleTapPositionPlanner.plan(client.world,client.player.getEntityPos(),predictedPosition,TripleTapConfig.data,TripleTapPositionPlanner.Phase.PART1);
        else if(state==State.PART2_TRACKING)positionPlan=TripleTapPositionPlanner.plan(client.world,client.player.getEntityPos(),predictedPosition,TripleTapConfig.data,TripleTapPositionPlanner.Phase.PART2);
        else positionPlan=null;
        chaseGuidance=positionPlan==null?null:TripleTapChasePlanner.plan(client.player.getEntityPos(),client.player.getYaw(),positionPlan.approachPosition(),TripleTapConfig.data.chase);
        boolean tracking=state==State.PART1_TRACKING||state==State.PART2_TRACKING;
        net.minecraft.util.math.BlockPos locked=TripleTapCrystalController.lockedBase();
        if(positionPlan!=null&&locked!=null&&TripleTapCrystalController.lockedPhase()==positionPlan.phase()){
            boolean needs=!client.world.getBlockState(locked).isOf(net.minecraft.block.Blocks.OBSIDIAN)
                    &&!client.world.getBlockState(locked).isOf(net.minecraft.block.Blocks.BEDROCK);
            positionPlan=new TripleTapPositionPlanner.Plan(positionPlan.phase(),locked,positionPlan.approachPosition(),needs,positionPlan.score());
        }
        if(tracking){
            rotationAligned=positionPlan!=null&&TripleTapRotationController.tick(client,positionPlan,TripleTapConfig.data);
            TripleTapObsidianPlacer.tick(client,positionPlan,TripleTapConfig.data,rotationAligned);
            TripleTapCrystalController.tick(client,positionPlan,TripleTapConfig.data,rotationAligned,target);
            if(TripleTapConfig.data.verifyHit)TripleTapCrystalController.verify(target);else TripleTapCrystalController.disableVerification();
        } else rotationAligned=false;
        TripleTapChaseController.tick(client,chaseGuidance,TripleTapConfig.data.autoMove,tracking&&positionPlan!=null);
        boolean airborne=!target.isOnGround();if(airborne){airborneTicks++;wasAirborne=true;}
        if(state==State.TARGET_LOCKED){
            if(!TripleTapConfig.data.airHitOnly||airborne){state=State.PART1_TRACKING;phaseTicks=0;}
            else if(TripleTapConfig.data.maxWait>0&&phaseTicks>=Math.ceil(TripleTapConfig.data.maxWait)){clearTarget();state=State.ARMED;return;}
        }
        if((state==State.PART1_TRACKING||state==State.PART2_TRACKING)&&TripleTapConfig.data.phaseTimeout>0
                &&phaseTicks>=Math.ceil(TripleTapConfig.data.phaseTimeout)){clearTarget();state=State.ARMED;return;}
        if(state==State.PART1_TRACKING||state==State.PART2_TRACKING){
            if(TripleTapConfig.data.abortOnLand&&wasAirborne&&!airborne){clearTarget();state=State.ARMED;return;}
            advancePhaseSequence();
        }
    }
    private static void advancePhaseSequence(){
        if(!TripleTapCrystalController.attackResolved())return;phaseResultTicks++;
        TripleTapPhaseSequence.Decision d=TripleTapPhaseSequence.evaluate(state==State.PART1_TRACKING,true,
                TripleTapConfig.data.totemHit,TripleTapConfig.data.skipPart2IfTotemMiss,totemPopObserved,
                phaseResultTicks,TripleTapConfig.data.totemHitDelay,TripleTapConfig.data.airWait,TripleTapConfig.data.stepDelay);
        if(d==TripleTapPhaseSequence.Decision.START_PART2){state=State.PART2_TRACKING;phaseTicks=0;phaseResultTicks=0;TripleTapChaseController.stop();}
        else if(d==TripleTapPhaseSequence.Decision.FINISH)finishSequence();
    }
    private static void finishSequence(){clearTarget();state=State.ARMED;}
    public static void onTotemPop(net.minecraft.entity.Entity entity){
        if(TripleTapTotemTracker.accepts(TripleTapConfig.data.totemHit,state==State.PART1_TRACKING,
                entity!=null&&target!=null&&entity==target&&entity.getEntityWorld()==target.getEntityWorld())){totemPopObserved=true;totemPopCount++;}
    }
    public static boolean totemPopObserved(){return totemPopObserved;}
    public static int totemPopCount(){return totemPopCount;}
    public static void disarm(){clearTarget();state=State.IDLE;}
    private static void clearTarget(){
        target=null;previousPosition=null;velocityEstimate=Vec3d.ZERO;predictedPosition=null;
        targetAge=airborneTicks=phaseTicks=totemPopCount=phaseResultTicks=0;wasAirborne=false;totemPopObserved=false;
        TripleTapChaseController.stop();positionPlan=null;rotationAligned=false;chaseGuidance=null;
        TripleTapObsidianPlacer.resetForNewTarget(MinecraftClient.getInstance());
        TripleTapCrystalController.resetForNewTarget(MinecraftClient.getInstance());
    }
    private static boolean finite(Vec3d v){return Double.isFinite(v.x)&&Double.isFinite(v.y)&&Double.isFinite(v.z);}
    public static State state(){return state;}
    public static boolean isArmed(){return state!=State.IDLE&&state!=State.ABORTED;}
    public static LivingEntity target(){return target;}
    public static Vec3d predictedPosition(){return predictedPosition;}
    public static TripleTapPositionPlanner.Plan positionPlan(){return positionPlan;}
    public static boolean rotationAligned(){return rotationAligned;}
    public static TripleTapChasePlanner.Guidance chaseGuidance(){return chaseGuidance;}
    public static int targetAge(){return targetAge;}
    public static int airborneTicks(){return airborneTicks;}
    public static int phaseTicks(){return phaseTicks;}
}

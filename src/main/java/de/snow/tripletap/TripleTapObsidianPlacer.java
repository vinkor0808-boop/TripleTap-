package de.snow.tripletap;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
public final class TripleTapObsidianPlacer {
    public enum Status { DISABLED,WAITING_FOR_PLAN,WAITING_FOR_ALIGNMENT,WAITING_FOR_CONFIRMATION,BASE_READY,PLACED,NO_OBSIDIAN,INVALID_SPOT,OUT_OF_REACH,FAILED }
    private static Status status=Status.DISABLED;private static BlockPos pendingBase;private static int pendingTicks,originalSlot=-1;
    private static ClientPlayerEntity slotOwner;private static boolean attempted;private static TripleTapPositionPlanner.Phase activePhase;
    private TripleTapObsidianPlacer(){}
    public static void tick(MinecraftClient c,TripleTapPositionPlanner.Plan plan,TripleTapConfig.Data config,boolean aligned){
        if(c==null||c.player==null||c.world==null||config==null||!config.autoPlaceObsidian){restore(c);reset(Status.DISABLED);return;}
        ClientPlayerEntity p=c.player;if(c.interactionManager==null){restore(c);reset(Status.FAILED);return;}
        if(plan==null){restore(c);reset(Status.WAITING_FOR_PLAN);return;}
        if(activePhase!=null&&activePhase!=plan.phase()){restore(c);reset(Status.WAITING_FOR_PLAN);activePhase=plan.phase();}
        else if(activePhase==null)activePhase=plan.phase();
        if(pendingBase!=null){pendingTicks++;if(c.world.getBlockState(pendingBase).isOf(Blocks.OBSIDIAN)){restore(c);status=Status.PLACED;pendingBase=null;pendingTicks=0;attempted=true;return;}
            if(pendingTicks>10){restore(c);status=Status.FAILED;pendingBase=null;pendingTicks=0;attempted=true;}return;}
        if(!plan.obsidianNeeded()){status=Status.BASE_READY;return;}if(attempted)return;
        if(!aligned){status=Status.WAITING_FOR_ALIGNMENT;return;}
        BlockPos base=plan.crystalBase(),support=base.down();
        if(!c.world.getBlockState(base).isReplaceable()||!c.world.getBlockState(base.up()).isReplaceable()
                ||!c.world.getBlockState(base.up(2)).isReplaceable()||!c.world.getBlockState(support).isSolidBlock(c.world,support)){
            status=Status.INVALID_SPOT;attempted=true;return;}
        Vec3d hitPos=Vec3d.ofCenter(support).add(0,.5,0);
        if(p.getEyePos().squaredDistanceTo(hitPos)>4.5*4.5){status=Status.OUT_OF_REACH;return;}
        int slot=findObsidian(p);if(slot<0){status=Status.NO_OBSIDIAN;attempted=true;return;}
        slotOwner=p;originalSlot=p.getInventory().getSelectedSlot();p.getInventory().setSelectedSlot(slot);
        BlockHitResult hit=new BlockHitResult(hitPos,Direction.UP,support,false);
        var result=c.interactionManager.interactBlock(p,Hand.MAIN_HAND,hit);
        if(result.isAccepted()){pendingBase=base.toImmutable();pendingTicks=0;status=Status.WAITING_FOR_CONFIRMATION;}
        else{restore(c);status=Status.FAILED;attempted=true;}
    }
    private static int findObsidian(ClientPlayerEntity p){for(int i=0;i<9;i++)if(p.getInventory().getStack(i).isOf(Items.OBSIDIAN))return i;return -1;}
    private static void restore(MinecraftClient c){if(originalSlot>=0&&slotOwner!=null)slotOwner.getInventory().setSelectedSlot(originalSlot);originalSlot=-1;slotOwner=null;}
    public static void resetForNewTarget(MinecraftClient c){restore(c);reset(Status.DISABLED);}
    private static void reset(Status next){status=next;pendingBase=null;pendingTicks=0;attempted=false;activePhase=null;}
    public static Status status(){return status;}
}

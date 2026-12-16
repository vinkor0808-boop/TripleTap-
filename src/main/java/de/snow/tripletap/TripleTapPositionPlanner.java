package de.snow.tripletap;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
/** Deterministic read-only position planner; this is a heuristic, not recovered Nemesis code. */
public final class TripleTapPositionPlanner {
    public enum Phase { PART1, PART2 }
    public record Plan(Phase phase, BlockPos crystalBase, Vec3d approachPosition, boolean obsidianNeeded, double score) {}
    private TripleTapPositionPlanner() {}
    public static Plan plan(ClientWorld world,Vec3d playerPosition,Vec3d predictedTarget,TripleTapConfig.Data config,Phase phase){
        if(world==null||playerPosition==null||predictedTarget==null||config==null||phase==null||!finite(playerPosition)||!finite(predictedTarget))return null;
        config.sanitize();
        boolean enabled=phase==Phase.PART1?config.autoSpot:config.p2AutoSpot;
        if(!enabled)return null;
        Vec3d toward=new Vec3d(predictedTarget.x-playerPosition.x,0,predictedTarget.z-playerPosition.z);
        if(toward.lengthSquared()<1e-6)toward=new Vec3d(0,0,1);
        toward=toward.normalize(); Vec3d right=new Vec3d(-toward.z,0,toward.x);
        double side=config.sideRight?1:-1;
        Vec3d approach=predictedTarget.subtract(toward.multiply(config.backOffset)).add(right.multiply(config.sideDist*side));
        BlockPos center=BlockPos.ofFloored(predictedTarget);
        int radius=phase==Phase.PART1?Math.max(1,MathHelper.ceil(config.sideDist+Math.abs(config.backOffset)+1)):MathHelper.ceil(config.p2Radius);
        radius=Math.min(radius,20); Plan best=null; double bestScore=Double.POSITIVE_INFINITY;
        for(int dx=-radius;dx<=radius;dx++)for(int dz=-radius;dz<=radius;dz++)for(int dy=-1;dy<=1;dy++){
            BlockPos base=center.add(dx,dy-1,dz); if(!hasCrystalClearance(world,base))continue;
            boolean obsidianNeeded=!isCrystalBase(world.getBlockState(base));
            if(obsidianNeeded&&!canPlaceObsidian(world,base))continue;
            Vec3d bc=Vec3d.ofCenter(base);
            double td=dist2(bc,predictedTarget),ad=dist2(bc,approach),pd=dist2(bc,playerPosition);
            double max=config.maxChase;if(pd>max*max)continue;
            double score=td*2+ad*.75+pd*.05+Math.abs(dy)*.25+(obsidianNeeded?2:0);
            if(Double.isFinite(score)&&score<bestScore){bestScore=score;best=new Plan(phase,base.toImmutable(),approach,obsidianNeeded,score);}
        } return best;
    }
    private static boolean finite(Vec3d v){return Double.isFinite(v.x)&&Double.isFinite(v.y)&&Double.isFinite(v.z);}
    private static boolean hasCrystalClearance(ClientWorld w,BlockPos b){return w.getBlockState(b.up()).isReplaceable()&&w.getBlockState(b.up(2)).isReplaceable();}
    private static boolean canPlaceObsidian(ClientWorld w,BlockPos b){BlockState s=w.getBlockState(b),support=w.getBlockState(b.down());return s.isReplaceable()&&support.isSolidBlock(w,b.down());}
    private static boolean isCrystalBase(BlockState s){return s.isOf(Blocks.OBSIDIAN)||s.isOf(Blocks.BEDROCK);}
    private static double dist2(Vec3d a,Vec3d b){double x=a.x-b.x,z=a.z-b.z;return x*x+z*z;}
}

package de.snow.tripletap;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import java.util.ArrayList;
import java.util.List;
import java.util.function.DoubleConsumer;
import java.util.function.DoubleSupplier;
public final class TripleTapScreen extends Screen {
    private static final int PANEL_W=390,ROW_H=25,VISIBLE_ROWS=13;
    private int scroll,totalRows;private final List<NumberRow> numberRows=new ArrayList<>();
    public TripleTapScreen(){super(Text.literal("TripleTap"));}
    @Override protected void init(){
        numberRows.clear();totalRows=0;int left=(width-PANEL_W)/2,top=Math.max(34,(height-420)/2),firstY=top+75,row=0;
        row=toggle(left,firstY,row,"Module",()->TripleTapConfig.data.enabled,v->{TripleTapConfig.data.enabled=v;if(!v)TripleTapController.disarm();});
        row=toggle(left,firstY,row,"Auto launch spot (part 1)",()->TripleTapConfig.data.autoSpot,v->TripleTapConfig.data.autoSpot=v);
        row=toggle(left,firstY,row,"Auto obsidian spot (part 2)",()->TripleTapConfig.data.p2AutoSpot,v->TripleTapConfig.data.p2AutoSpot=v);
        row=toggle(left,firstY,row,"Turn towards placement",()->TripleTapConfig.data.rotate,v->TripleTapConfig.data.rotate=v);
        row=toggle(left,firstY,row,"Auto place obsidian (opt-in)",()->TripleTapConfig.data.autoPlaceObsidian,v->TripleTapConfig.data.autoPlaceObsidian=v);
        row=toggle(left,firstY,row,"Auto place End Crystal (opt-in)",()->TripleTapConfig.data.autoPlaceCrystal,v->TripleTapConfig.data.autoPlaceCrystal=v);
        row=toggle(left,firstY,row,"Auto detonate End Crystal (opt-in)",()->TripleTapConfig.data.autoBreakCrystal,v->TripleTapConfig.data.autoBreakCrystal=v);
        row=toggle(left,firstY,row,"Chase guidance",()->TripleTapConfig.data.chase,v->TripleTapConfig.data.chase=v);
        row=toggle(left,firstY,row,"Automatic chase movement (opt-in)",()->TripleTapConfig.data.autoMove,v->{TripleTapConfig.data.autoMove=v;if(!v)TripleTapChaseController.stop();});
        row=toggle(left,firstY,row,"Abort on land",()->TripleTapConfig.data.abortOnLand,v->TripleTapConfig.data.abortOnLand=v);
        row=toggle(left,firstY,row,"Air hit only",()->TripleTapConfig.data.airHitOnly,v->TripleTapConfig.data.airHitOnly=v);
        row=toggle(left,firstY,row,"Verify hit (damage observation)",()->TripleTapConfig.data.verifyHit,v->TripleTapConfig.data.verifyHit=v);
        row=toggle(left,firstY,row,"Right side (off = left)",()->TripleTapConfig.data.sideRight,v->TripleTapConfig.data.sideRight=v);
        row=number(left,firstY,row,"Air wait after hit (ticks)",()->TripleTapConfig.data.airWait,v->TripleTapConfig.data.airWait=v,.25,0,40);
        row=number(left,firstY,row,"Max wait (ticks)",()->TripleTapConfig.data.maxWait,v->TripleTapConfig.data.maxWait=v,.5,0,100);
        row=number(left,firstY,row,"Phase timeout (0 = off)",()->TripleTapConfig.data.phaseTimeout,v->TripleTapConfig.data.phaseTimeout=v,1,0,400);
        row=number(left,firstY,row,"Radius around target (part 2)",()->TripleTapConfig.data.p2Radius,v->TripleTapConfig.data.p2Radius=v,.25,0,20);
        row=number(left,firstY,row,"Prediction (ticks)",()->TripleTapConfig.data.predict,v->TripleTapConfig.data.predict=v,.25,0,20);
        row=number(left,firstY,row,"Side distance (part 1)",()->TripleTapConfig.data.sideDist,v->TripleTapConfig.data.sideDist=v,.1,0,10);
        row=number(left,firstY,row,"Offset behind target (part 1)",()->TripleTapConfig.data.backOffset,v->TripleTapConfig.data.backOffset=v,.1,-10,10);
        row=number(left,firstY,row,"Max chase distance (blocks)",()->TripleTapConfig.data.maxChase,v->TripleTapConfig.data.maxChase=v,.25,0,40);
        row=number(left,firstY,row,"Turn speed (deg/tick)",()->TripleTapConfig.data.turnSpeed,v->TripleTapConfig.data.turnSpeed=v,1,0,180);
        row=number(left,firstY,row,"View smoothing (ms, 0 = off)",()->TripleTapConfig.data.viewSmooth,v->TripleTapConfig.data.viewSmooth=v,5,0,1000);
        row=number(left,firstY,row,"View max speed (deg/s)",()->TripleTapConfig.data.viewSpeed,v->TripleTapConfig.data.viewSpeed=v,10,0,2000);
        totalRows=row;
        addDrawableChild(ButtonWidget.builder(Text.literal("Save"),b->TripleTapConfig.save()).dimensions(width/2-170,height-31,110,20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Defaults"),b->{TripleTapConfig.resetDefaults();rebuildScreen();}).dimensions(width/2-55,height-31,110,20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Close"),b->close()).dimensions(width/2+60,height-31,110,20).build());
    }
    private int toggle(int left,int firstY,int row,String name,BoolGetter getter,BoolSetter setter){
        int y=firstY+(row-scroll)*ROW_H;if(row>=scroll&&row<scroll+VISIBLE_ROWS)addDrawableChild(ButtonWidget.builder(toggleLabel(name,getter.get()),b->{setter.set(!getter.get());b.setMessage(toggleLabel(name,getter.get()));TripleTapConfig.save();}).dimensions(left+18,y,PANEL_W-36,20).build());return row+1;
    }
    private int number(int left,int firstY,int row,String name,DoubleSupplier getter,DoubleConsumer setter,double step,double min,double max){
        int y=firstY+(row-scroll)*ROW_H;numberRows.add(new NumberRow(row,name,getter));
        if(row>=scroll&&row<scroll+VISIBLE_ROWS){
            addDrawableChild(ButtonWidget.builder(Text.literal("−"),b->{setter.accept(clamp(getter.getAsDouble()-step,min,max));TripleTapConfig.save();rebuildScreen();}).dimensions(left+PANEL_W-100,y,28,20).build());
            addDrawableChild(ButtonWidget.builder(Text.literal("+"),b->{setter.accept(clamp(getter.getAsDouble()+step,min,max));TripleTapConfig.save();rebuildScreen();}).dimensions(left+PANEL_W-66,y,28,20).build());
        }return row+1;
    }
    private static double clamp(double v,double min,double max){return Math.max(min,Math.min(max,v));}
    private Text toggleLabel(String n,boolean on){return Text.literal(n+"     "+(on?"ON":"OFF"));}
    @Override public void render(DrawContext ctx,int mouseX,int mouseY,float delta){
        renderBackground(ctx,mouseX,mouseY,delta);int left=(width-PANEL_W)/2,top=Math.max(34,(height-420)/2);
        ctx.fill(left,top,left+PANEL_W,height-24,0xEE15171C);ctx.fill(left,top,left+PANEL_W,top+2,0xFF9B7BFF);
        ctx.drawText(textRenderer,"TRIPLETAP",left+18,top+14,0xFFFFFFFF,false);
        ctx.drawText(textRenderer,"LOCAL SETTINGS  •  ACTIVE OPTIONS",left+18,top+31,0xFF9A9DA8,false);
        ctx.drawText(textRenderer,"TOTEM: "+(TripleTapController.totemPopObserved()?"POP x"+TripleTapController.totemPopCount():"—"),left+250,top+31,TripleTapController.totemPopObserved()?0xFF79D69A:0xFF9A9DA8,false);
        ctx.drawText(textRenderer,"ARM: "+TripleTapController.state().name()+"  (Left Alt by default)",left+220,top+14,TripleTapController.isArmed()?0xFFB8A4FF:0xFF9A9DA8,false);
        TripleTapPositionPlanner.Plan plan=TripleTapController.positionPlan();
        String planText=plan==null?"PLAN: no valid candidate":"PLAN: "+plan.crystalBase().getX()+" "+plan.crystalBase().getY()+" "+plan.crystalBase().getZ()+(plan.obsidianNeeded()?" (obsidian needed)":" (crystal base)");
        ctx.drawText(textRenderer,planText,left+18,top+45,0xFFB8A4FF,false);
        String aim="AIM: "+(plan==null?"WAITING FOR PLAN":(!TripleTapConfig.data.rotate?"ROTATION DISABLED":(TripleTapController.rotationAligned()?"ALIGNED":"TURNING")));
        ctx.drawText(textRenderer,aim,left+260,top+45,TripleTapController.rotationAligned()?0xFF79D69A:0xFF9A9DA8,false);
        ctx.drawText(textRenderer,"OBSIDIAN: "+TripleTapObsidianPlacer.status().name(),left+18,top+58,0xFF9A9DA8,false);
        ctx.drawText(textRenderer,"CRYSTAL: "+TripleTapCrystalController.status().name(),left+210,top+58,0xFF9A9DA8,false);
        TripleTapChasePlanner.Guidance chase=TripleTapController.chaseGuidance();
        String chaseText=chase==null?"CHASE: NO GUIDANCE":(chase.inPosition()?"CHASE: IN POSITION":String.format(java.util.Locale.ROOT,"CHASE: %.1f blocks  F %.2f  S %.2f",chase.distance(),chase.forward(),chase.strafe()));
        ctx.drawText(textRenderer,chaseText,left+18,top+70,0xFF9A9DA8,false);
        for(NumberRow item:numberRows)if(item.row>=scroll&&item.row<scroll+VISIBLE_ROWS){
            int y=top+75+(item.row-scroll)*ROW_H+6;ctx.drawText(textRenderer,item.name,left+27,y,0xFFE7E8ED,false);
            ctx.drawText(textRenderer,String.format(java.util.Locale.ROOT,"%.2f",item.value.getAsDouble()),left+PANEL_W-151,y,0xFFB8A4FF,false);
        }
        super.render(ctx,mouseX,mouseY,delta);ctx.drawText(textRenderer,"Movement is opt-in and yields to manual keys  |  Placement/detonation opt-in",left+18,height-17,0xFF9A9DA8,false);
    }
    @Override public boolean mouseScrolled(double x,double y,double horizontal,double vertical){
        scroll=Math.max(0,Math.min(Math.max(0,totalRows-VISIBLE_ROWS),scroll-(int)Math.signum(vertical)*3));rebuildScreen();return true;
    }
    private void rebuildScreen(){clearChildren();init();}
    @Override public void close(){TripleTapConfig.save();if(client!=null)client.setScreen(null);}
    private record NumberRow(int row,String name,DoubleSupplier value){}
    @FunctionalInterface private interface BoolGetter{boolean get();}
    @FunctionalInterface private interface BoolSetter{void set(boolean value);}
}

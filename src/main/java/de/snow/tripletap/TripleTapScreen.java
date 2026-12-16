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
    private static final int PANEL_W=430, ROW_H=24, HEADER_H=94;
    private int scroll,totalRows,visibleRows;
    private final List<LabelRow> labels=new ArrayList<>();
    private final List<NumberRow> numberRows=new ArrayList<>();

    public TripleTapScreen(){super(Text.literal("TripleTap"));}

    @Override protected void init(){
        labels.clear();numberRows.clear();totalRows=0;
        int left=(width-PANEL_W)/2;
        int top=16;
        int firstY=top+HEADER_H;
        visibleRows=Math.max(4,(height-44-firstY)/ROW_H);
        int row=0;
        row=toggle(left,firstY,row,"Module enabled",()->TripleTapConfig.data.enabled,v->{TripleTapConfig.data.enabled=v;if(!v)TripleTapController.disarm();});
        row=toggle(left,firstY,row,"Part 1: find launch position",()->TripleTapConfig.data.autoSpot,v->TripleTapConfig.data.autoSpot=v);
        row=toggle(left,firstY,row,"Part 2: find obsidian position",()->TripleTapConfig.data.p2AutoSpot,v->TripleTapConfig.data.p2AutoSpot=v);
        row=toggle(left,firstY,row,"Rotate towards placement",()->TripleTapConfig.data.rotate,v->TripleTapConfig.data.rotate=v);
        row=toggle(left,firstY,row,"Place obsidian automatically",()->TripleTapConfig.data.autoPlaceObsidian,v->TripleTapConfig.data.autoPlaceObsidian=v);
        row=toggle(left,firstY,row,"Place End Crystal automatically",()->TripleTapConfig.data.autoPlaceCrystal,v->TripleTapConfig.data.autoPlaceCrystal=v);
        row=toggle(left,firstY,row,"Detonate End Crystal automatically",()->TripleTapConfig.data.autoBreakCrystal,v->TripleTapConfig.data.autoBreakCrystal=v);
        row=toggle(left,firstY,row,"Show chase guidance",()->TripleTapConfig.data.chase,v->TripleTapConfig.data.chase=v);
        row=toggle(left,firstY,row,"Automatic chase movement",()->TripleTapConfig.data.autoMove,v->{TripleTapConfig.data.autoMove=v;if(!v)TripleTapChaseController.stop();});
        row=toggle(left,firstY,row,"Abort when target lands",()->TripleTapConfig.data.abortOnLand,v->TripleTapConfig.data.abortOnLand=v);
        row=toggle(left,firstY,row,"Airborne hit only",()->TripleTapConfig.data.airHitOnly,v->TripleTapConfig.data.airHitOnly=v);
        row=toggle(left,firstY,row,"Verify hit through damage",()->TripleTapConfig.data.verifyHit,v->TripleTapConfig.data.verifyHit=v);
        row=toggle(left,firstY,row,"Use right side (off = left)",()->TripleTapConfig.data.sideRight,v->TripleTapConfig.data.sideRight=v);
        row=number(left,firstY,row,"Air wait after hit (ticks)",()->TripleTapConfig.data.airWait,v->TripleTapConfig.data.airWait=v,.25,0,40);
        row=number(left,firstY,row,"Maximum wait (ticks)",()->TripleTapConfig.data.maxWait,v->TripleTapConfig.data.maxWait=v,.5,0,100);
        row=number(left,firstY,row,"Phase timeout (0 = disabled)",()->TripleTapConfig.data.phaseTimeout,v->TripleTapConfig.data.phaseTimeout=v,1,0,400);
        row=number(left,firstY,row,"Part 2 target radius",()->TripleTapConfig.data.p2Radius,v->TripleTapConfig.data.p2Radius=v,.25,0,20);
        row=number(left,firstY,row,"Movement prediction (ticks)",()->TripleTapConfig.data.predict,v->TripleTapConfig.data.predict=v,.25,0,20);
        row=number(left,firstY,row,"Part 1 side distance",()->TripleTapConfig.data.sideDist,v->TripleTapConfig.data.sideDist=v,.1,0,10);
        row=number(left,firstY,row,"Part 1 rear offset",()->TripleTapConfig.data.backOffset,v->TripleTapConfig.data.backOffset=v,.1,-10,10);
        row=number(left,firstY,row,"Maximum chase distance",()->TripleTapConfig.data.maxChase,v->TripleTapConfig.data.maxChase=v,.25,0,40);
        row=number(left,firstY,row,"Turn speed (degrees/tick)",()->TripleTapConfig.data.turnSpeed,v->TripleTapConfig.data.turnSpeed=v,1,0,180);
        row=number(left,firstY,row,"View smoothing (ms)",()->TripleTapConfig.data.viewSmooth,v->TripleTapConfig.data.viewSmooth=v,5,0,1000);
        row=number(left,firstY,row,"Maximum view speed (deg/s)",()->TripleTapConfig.data.viewSpeed,v->TripleTapConfig.data.viewSpeed=v,10,0,2000);
        totalRows=row;
        clampScroll();
        addDrawableChild(ButtonWidget.builder(Text.literal("SAVE"),b->TripleTapConfig.save()).dimensions(width/2-166,height-27,100,20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("DEFAULTS"),b->{TripleTapConfig.resetDefaults();scroll=0;rebuildScreen();}).dimensions(width/2-50,height-27,100,20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("CLOSE"),b->close()).dimensions(width/2+66,height-27,100,20).build());
    }

    private int toggle(int left,int firstY,int row,String name,BoolGetter getter,BoolSetter setter){
        labels.add(new LabelRow(row,name));
        int y=firstY+(row-scroll)*ROW_H;
        if(row>=scroll&&row<scroll+visibleRows){
            addDrawableChild(ButtonWidget.builder(Text.literal(getter.get()?"ON":"OFF"),b->{setter.set(!getter.get());TripleTapConfig.save();rebuildScreen();})
                    .dimensions(left+PANEL_W-76,y,58,20).build());
        }
        return row+1;
    }

    private int number(int left,int firstY,int row,String name,DoubleSupplier getter,DoubleConsumer setter,double step,double min,double max){
        labels.add(new LabelRow(row,name));numberRows.add(new NumberRow(row,getter));
        int y=firstY+(row-scroll)*ROW_H;
        if(row>=scroll&&row<scroll+visibleRows){
            addDrawableChild(ButtonWidget.builder(Text.literal("−"),b->{setter.accept(clamp(getter.getAsDouble()-step,min,max));TripleTapConfig.save();rebuildScreen();}).dimensions(left+PANEL_W-104,y,26,20).build());
            addDrawableChild(ButtonWidget.builder(Text.literal("+"),b->{setter.accept(clamp(getter.getAsDouble()+step,min,max));TripleTapConfig.save();rebuildScreen();}).dimensions(left+PANEL_W-44,y,26,20).build());
        }
        return row+1;
    }

    private static double clamp(double v,double min,double max){return Math.max(min,Math.min(max,v));}
    private void clampScroll(){scroll=Math.max(0,Math.min(Math.max(0,totalRows-visibleRows),scroll));}
    private void rebuildScreen(){clearChildren();init();}

    @Override public void render(DrawContext ctx,int mouseX,int mouseY,float delta){
        renderBackground(ctx,mouseX,mouseY,delta);
        int left=(width-PANEL_W)/2,top=16;
        ctx.fill(left,top,left+PANEL_W,height-10,0xF015171D);
        ctx.fill(left,top,left+PANEL_W,top+3,0xFF9B7BFF);
        ctx.drawText(textRenderer,"TRIPLETAP",left+16,top+12,0xFFFFFFFF,false);
        ctx.drawText(textRenderer,"COMBAT ASSIST  /  SETTINGS",left+16,top+29,0xFFB8A4FF,false);
        ctx.drawText(textRenderer,"ARM: "+TripleTapController.state().name(),left+250,top+13,TripleTapController.isArmed()?0xFF79D69A:0xFF9A9DA8,false);
        ctx.drawText(textRenderer,"TOTEM: "+(TripleTapController.totemPopObserved()?"POP x"+TripleTapController.totemPopCount():"—"),left+250,top+29,TripleTapController.totemPopObserved()?0xFF79D69A:0xFF9A9DA8,false);
        TripleTapPositionPlanner.Plan plan=TripleTapController.positionPlan();
        String planText=plan==null?"PLAN: waiting for target":"PLAN: "+plan.crystalBase().getX()+" "+plan.crystalBase().getY()+" "+plan.crystalBase().getZ();
        ctx.drawText(textRenderer,textRenderer.trimToWidth(Text.literal(planText),PANEL_W-32),left+16,top+48,0xFFE7E8ED,false);
        TripleTapChasePlanner.Guidance chase=TripleTapController.chaseGuidance();
        String chaseText=chase==null?"CHASE: no guidance":(chase.inPosition()?"CHASE: in position":String.format(java.util.Locale.ROOT,"CHASE: %.1f blocks",chase.distance()));
        ctx.drawText(textRenderer,chaseText,left+16,top+64,0xFF9A9DA8,false);
        ctx.drawText(textRenderer,"SCROLL FOR ALL SETTINGS  •  ARM KEY ENABLES THE MODULE",left+16,top+79,0xFF9A9DA8,false);

        int firstY=top+HEADER_H;
        for(LabelRow item:labels){
            if(item.row<scroll||item.row>=scroll+visibleRows)continue;
            int y=firstY+(item.row-scroll)*ROW_H+6;
            String name=textRenderer.trimToWidth(Text.literal(item.name),PANEL_W-128).getString();
            ctx.drawText(textRenderer,name,left+16,y,0xFFE7E8ED,false);
        }
        for(NumberRow item:numberRows){
            if(item.row<scroll||item.row>=scroll+visibleRows)continue;
            int y=firstY+(item.row-scroll)*ROW_H+6;
            ctx.drawText(textRenderer,String.format(java.util.Locale.ROOT,"%.2f",item.value.getAsDouble()),left+PANEL_W-150,y,0xFFB8A4FF,false);
        }
        super.render(ctx,mouseX,mouseY,delta);
        ctx.drawText(textRenderer,"Movement and automatic placement are separate opt-in settings.",left+16,height-18,0xFF9A9DA8,false);
    }

    @Override public boolean mouseScrolled(double x,double y,double horizontal,double vertical){
        scroll-=((int)Math.signum(vertical))*3;clampScroll();rebuildScreen();return true;
    }
    @Override public void close(){TripleTapConfig.save();if(client!=null)client.setScreen(null);}
    private record LabelRow(int row,String name){}
    private record NumberRow(int row,DoubleSupplier value){}
    @FunctionalInterface private interface BoolGetter{boolean get();}
    @FunctionalInterface private interface BoolSetter{void set(boolean value);}
}
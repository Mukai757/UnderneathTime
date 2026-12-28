package cn.mukai.underneathtime.compat;

import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

import static mezz.jei.api.recipe.RecipeIngredientRole.INPUT;
import static mezz.jei.api.recipe.RecipeIngredientRole.OUTPUT;

/** Small north-up plans; every occupied square also has a coordinate tooltip. */
final class FrameCard extends Card<Atlas.Frame> {
    private static final int[] PAINT = {GOLD, MINT, 0xffa890f4, 0xffef8d89, 0xff99b7ff, 0xff95e5bb, WHITE};

    FrameCard(IGuiHelper gui) {
        super(gui, AbyssJei.FRAMES, Atlas.stack("star_inlay"), text("frames"), 123);
    }

    private record Grid(int left, int top, int size, int stride, int span) {
        int originX(Atlas.Frame frame, int y) { return left + (y-frame.low()) * stride; }
        static Grid of(Atlas.Frame frame) {
            int layers = frame.high()-frame.low()+1, n = 2*frame.radius()+1;
            int stride = (WIDTH-8)/layers;
            int size = Math.min(9,(stride-3)/n);
            int span = size*n;
            return new Grid((WIDTH - stride * (layers-1) - span)/2,52 - span/2,size,stride,span);
        }
    }

    @Override public ResourceLocation getRegistryName(Atlas.Frame frame) { return key(frame.key()); }

    private static int materialX(Atlas.Frame frame, int i) {
        return (WIDTH - 24 * frame.materials().size())/2 + 4 + 24*i;
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, Atlas.Frame frame, IFocusGroup group) {
        for (int i=0; i<frame.materials().size(); i++) {
            // Index the controller on R and the exact required materials on U.
            var slot = slot(builder,i==0 ? OUTPUT : INPUT,materialX(frame,i),84,frame.materials().get(i));
            hint(slot,i==0 ? "frame.control" : "frame.material");
        }
    }

    @Override
    public void draw(Atlas.Frame frame, IRecipeSlotsView slots, GuiGraphics g, double mx, double my) {
        panel(g,frame.materials().get(0).getHoverName(),text("frame.north"));
        Grid grid = Grid.of(frame);
        int focus = focus(frame,grid,mx,my);
        for (int y=frame.low(); y<=frame.high(); y++) {
            int x = grid.originX(frame, y);
            center(g,literal("Y" + (y>0?"+":"") + y),x + grid.span/2,19,grid.stride-1,y==0 ? GOLD : MUTED);
        }
        strokes(g, () -> {
            for (int y=frame.low(); y<=frame.high(); y++) {
                int x=grid.originX(frame,y);
                g.fill(x-1,grid.top-1,x+grid.span,grid.top+grid.span,0xff42577d);
                for (int dx=0; dx<grid.span; dx+=grid.size) for (int dz=0;dz<grid.span;dz+=grid.size)
                    g.fill(x+dx,grid.top+dz,x+dx+grid.size-1,grid.top+dz+grid.size-1,NAVY);
            }
            for (var point : frame.cells()) {
                int x = grid.originX(frame,point.y()) + (point.x()+frame.radius())*grid.size;
                int z = grid.top + (point.z()+frame.radius())*grid.size;
                boolean hover = mx>=x && mx<x+grid.size && my>=z && my<z+grid.size;
                tile(g,x,z,grid.size-1,point.palette(),hover);
                if (focus>=0 && point.palette()!=focus) g.fill(x,z,x+grid.size-1,z+grid.size-1,0x99080F2A);
            }
            for (int i=0;i<frame.materials().size();i++) {
                int x=materialX(frame,i)+5;
                tile(g,x,76,5,i,i==focus);
            }
        });
        for (int i=0;i<frame.materials().size();i++) well(g,materialX(frame,i),84,i==focus ? WHITE : PAINT[i]);
        center(g,text(frame.key().equals("time_altar") ? "frame.altar" : "frame.tip"),85,109,156,MUTED);
    }

    // Match a material to its exact positions without changing JEI slots or click handling.
    private static int focus(Atlas.Frame frame, Grid grid, double mx, double my) {
        if (my>=76 && my<102) for (int i=0;i<frame.materials().size();i++) {
            int x=materialX(frame,i);
            if (mx>=x-2 && mx<x+18) return i;
        }
        for (var point : frame.cells()) {
            int x = grid.originX(frame,point.y()) + (point.x()+frame.radius())*grid.size;
            int z = grid.top + (point.z()+frame.radius())*grid.size;
            if(mx>=x && mx<x+grid.size && my>=z && my<z+grid.size)return point.palette();
        }
        return -1;
    }

    // Matching engravings above each material provide a second cue besides colour.
    private static void tile(GuiGraphics g,int x,int y,int size,int index,boolean lit) {
        int cx=x+size/2, cy=y+size/2;
        g.fill(x,y,x+size,y+size,lit ? WHITE : PAINT[index]);
        if (size<4) return;
        g.fill(x,y,x+size,y+1,0x55FFFFFF);
        g.fill(x,y+size-1,x+size,y+size,0x55223355);
        switch (index) {
            case 0 -> g.fill(x+1,y+1,x+size-1,y+size-1,DARK);
            case 1 -> g.fill(cx,cy,cx+1,cy+1,DARK);
            case 2 -> g.fill(x+1,cy,x+size-1,cy+1,DARK);
            case 3 -> g.fill(cx,y+1,cx+1,y+size-1,DARK);
            case 4 -> {for (int i=1;i<size-1;i++)g.fill(x+i,y+i,x+i+1,y+i+1,NAVY);}
            default -> {
                g.fill(x+1,cy,x+size-1,cy+1,DARK);
                g.fill(cx,y+1,cx+1,y+size-1,DARK);
            }
        }
    }

    @Override
    public void getTooltip(ITooltipBuilder tip, Atlas.Frame frame, IRecipeSlotsView slots, double mx, double my) {
        Grid grid = Grid.of(frame);
        for (var point : frame.cells()) {
            int x = grid.originX(frame,point.y()) + (point.x()+frame.radius())*grid.size;
            int z = grid.top + (point.z()+frame.radius())*grid.size;
            if (mx>=x && mx<x+grid.size && my>=z && my<z+grid.size) {
                tip.add(frame.materials().get(point.palette()).getHoverName());
                tip.add(literal("ΔX " + point.x() + "   ΔY " + point.y() + "   ΔZ " + point.z()));
                tip.add(text("frame.origin"));
                return;
            }
        }
    }
}

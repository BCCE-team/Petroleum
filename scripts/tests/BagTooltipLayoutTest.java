package buildcraft.petroleum;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;

public final class BagTooltipLayoutTest {
    private static void check(boolean condition, String reason) {
        if (!condition) throw new AssertionError(reason);
    }
    private record Sprite(String name, int x, int y, int w, int h) {}
    private record Drawn(int item, int x, int y) {}
    private static final class Recorder implements BagTooltipLayout.Canvas {
        final List<Sprite> sprites = new ArrayList<>();
        final List<Drawn> items = new ArrayList<>();
        final List<String> texts = new ArrayList<>();
        int selectedName = -1;
        int lines = 0;
        public void sprite(String name, int x, int y, int w, int h) { sprites.add(new Sprite(name,x,y,w,h)); }
        public void item(ItemStack stack,int x,int y) { items.add(new Drawn(stack.index(),x,y)); }
        public void text(Component text,int x,int y,int c) { texts.add(text.getString()); }
        public void line(FormattedCharSequence text,int x,int y,int c) { lines++; }
        public void selectedName(ItemStack stack,int cx,int y,int b) {
            check(selectedName == -1,"only one independent name popup");
            selectedName = stack.index();
        }
    }

    public static void main(String[] args) {
        var font = new Font();
        for (int count = 0; count <= 256; count++) {
            var list = new ArrayList<ItemStack>();
            for (int i = 0; i < count; i++) list.add(new ItemStack(i, 2));
            int visible = Math.min(count, (count > 12 ? 11 : 12) - (4-count%4)%4);
            check(BagTooltip.shownItems(count)==visible,"vanilla visible count");
            for (int selected = -1; selected < visible; selected++) {
                int progress = count == 0 ? 0 : count >= 128 ? 94 : 47;
                var data = new BagTooltip(list, count*2, 256, progress, selected);
                var recorder = new Recorder();
                int x=10,y=30;
                BagTooltipLayout.draw(data,font,x,y,96,recorder);
                check(recorder.items.size()==visible,"exact visible items");
                check(recorder.selectedName==selected,"popup belongs to selected entry");
                for (int i=0;i<visible;i++) {
                    var item=recorder.items.get(i);
                    int cell=data.rows()*4-1-i-(count>12?1:0);
                    check(item.item()==visible-1-i,"vanilla reverse grid order");
                    check(item.x()==x+cell%4*24+4 && item.y()==y+cell/4*24+4,"native grid coordinates");
                }
                check(recorder.sprites.stream().filter(s->s.name.equals(BagTooltipLayout.SELECTED_FRONT)).count()==(selected<0?0:1),"highlight front");
                check(recorder.sprites.stream().filter(s->s.name.equals(BagTooltipLayout.SELECTED_BACK)).count()==(selected<0?0:1),"highlight back");
                check(recorder.sprites.stream().filter(s->s.name.equals(BagTooltipLayout.BAR_BASE)).count()==1,"fullness border always appears");
                check(recorder.sprites.stream().filter(s->s.name.equals(BagTooltipLayout.BAR_FILL)||s.name.equals(BagTooltipLayout.BAR_FULL)).count()==(progress==0?0:1),"proportional fill");
                if(count>12) check(recorder.texts.contains("+"+((count-visible)*2)),"surplus sum");
                if(count==0) {
                    check(recorder.lines==2,"wrapped empty description");
                    check(recorder.texts.contains("item.minecraft.bundle.empty"),"empty message");
                } else if(progress==94) check(recorder.texts.contains("item.minecraft.bundle.full"),"full message");
                else check(recorder.texts.size()==(count>12?1:0),"vanilla partial fill has no label");
                check(BagTooltipLayout.height(data,font)==(count==0?18:data.rows()*24)+21,"correct content height");
            }
        }
        check(BagTooltipLayout.nameY(80,140,200,9)==53,"name popup above contents");
        check(BagTooltipLayout.nameY(12,80,200,9)==86,"near top popup below");
        check(BagTooltipLayout.nameX(2,40,120)==5,"left edge clamp");
        check(BagTooltipLayout.nameX(118,40,120)==75,"right edge clamp");
        System.out.println("Bag tooltip layout: all 257 stack counts, all visible selections and popup bounds passed");
    }
}

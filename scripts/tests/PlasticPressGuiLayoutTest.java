package buildcraft.petroleum;

final class PlasticPressGuiLayoutTest {
    private static long checks;
    private static void check(boolean b,String why){checks++;if(!b)throw new AssertionError(why);}
    public static void main(String[] args){
        for(int count=0;count<=100;count++){
            int max=PlasticPressGuiLayout.maxRows(count);
            check(max==Math.max(0,(count+3)/4-6),"scroll rows");
            for(int row=-1;row<=max+1;row++){
                int clamp=Math.max(0,Math.min(max,row));
                int y=PlasticPressGuiLayout.thumbY(row,count);
                check(y>=17&&y+15<=125,"thumb stays in track");
                for(int cy=0;cy<108;cy++)for(int cx=0;cx<72;cx++){
                    int index=(clamp+cy/18)*4+cx/18;
                    int actual=PlasticPressGuiLayout.recipeAt(41+cx+.5,17+cy+.5,row,count);
                    check(actual==(index<count?index:-1),"exact cell index");
                }
            }
            check(PlasticPressGuiLayout.recipeAt(40.99,17,0,count)==-1,"left bound");
            check(PlasticPressGuiLayout.recipeAt(41,16.99,0,count)==-1,"top bound");
            check(PlasticPressGuiLayout.recipeAt(113,17,0,count)==-1,"right bound");
            check(PlasticPressGuiLayout.recipeAt(41,125,0,count)==-1,"bottom bound");
            check(PlasticPressGuiLayout.dragRow(-200,count)==0,"drag above");
            check(PlasticPressGuiLayout.dragRow(200,count)==max,"drag below");
            check(PlasticPressGuiLayout.wheelRow(0,100,count)==0,"wheel up clamp");
            check(PlasticPressGuiLayout.wheelRow(0,-100,count)==max,"wheel down clamp");
            if(max>0){
                check(Math.abs(PlasticPressGuiLayout.dragRow(17+7.5+46.5,count)-max/2.0)<1e-8,"drag midpoint");
                check(PlasticPressGuiLayout.thumbY(max,count)==17+93,"thumb bottom");
            }
        }
        check(PlasticPressGuiLayout.scrollbarAt(117,17),"track top left");
        check(PlasticPressGuiLayout.scrollbarAt(128.99,124.99),"track bottom right");
        check(!PlasticPressGuiLayout.scrollbarAt(129,124),"track right exclusion");
        check(!PlasticPressGuiLayout.scrollbarAt(117,125),"track bottom exclusion");
        System.out.println("PRESS_GUI_LAYOUT_PASS "+checks);
    }
}

package buildcraft.petroleum;

/** Pixel-exact recipe grid and scroll math, shared by every GUI API generation. */
final class PlasticPressGuiLayout {
    static final int GRID_X=41,GRID_Y=17,COLUMNS=4,VISIBLE_ROWS=6,CELL=18;
    static final int GRID_WIDTH=COLUMNS*CELL,GRID_HEIGHT=VISIBLE_ROWS*CELL;
    static final int SCROLL_X=117,SCROLL_Y=17,SCROLL_WIDTH=12,SCROLL_HEIGHT=108,THUMB_HEIGHT=15;
    static final int SLOT_U=238,SLOT_V=0,SLOT_SIZE=18;
    static final int SCALE_U=239,SCALE_V=216;
    static final int PROGRESS_U=0,PROGRESS_V=247;
    private PlasticPressGuiLayout(){}
    static int maxRows(int count){return Math.max(0,(Math.max(0,count)+COLUMNS-1)/COLUMNS-VISIBLE_ROWS);}
    static int clampRow(int row,int count){return Math.max(0,Math.min(maxRows(count),row));}
    static boolean inside(double x,double y,int sx,int sy,int width,int height){return x>=sx&&x<sx+width&&y>=sy&&y<sy+height;}
    static boolean gridAt(double x,double y){return inside(x,y,GRID_X,GRID_Y,GRID_WIDTH,GRID_HEIGHT);}
    static boolean scrollbarAt(double x,double y){return inside(x,y,SCROLL_X,SCROLL_Y,SCROLL_WIDTH,SCROLL_HEIGHT);}
    static int recipeAt(double x,double y,int row,int count){
        if(!gridAt(x,y))return -1;
        int index=(clampRow(row,count)+(int)((y-GRID_Y)/CELL))*COLUMNS+(int)((x-GRID_X)/CELL);
        return index<count?index:-1;
    }
    static int thumbY(int row,int count){
        int max=maxRows(count);return SCROLL_Y+(max==0?0:Math.round((float)clampRow(row,count)*(SCROLL_HEIGHT-THUMB_HEIGHT)/max));
    }
    static double dragRow(double y,int count){
        double fraction=(y-SCROLL_Y-THUMB_HEIGHT/2.0)/(SCROLL_HEIGHT-THUMB_HEIGHT);
        return Math.max(0,Math.min(1,fraction))*maxRows(count);
    }
    static double wheelRow(double current,double delta,int count){return Math.max(0,Math.min(maxRows(count),current-delta));}
    static int cellX(int visibleIndex){return GRID_X+visibleIndex%COLUMNS*CELL;}
    static int cellY(int visibleIndex){return GRID_Y+visibleIndex/COLUMNS*CELL;}
}

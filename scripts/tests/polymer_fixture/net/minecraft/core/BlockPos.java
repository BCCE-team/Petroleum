package net.minecraft.core;
public record BlockPos(int x,int y,int z) {
 public int getX(){return x;} public int getY(){return y;} public int getZ(){return z;}
 public BlockPos offset(int a,int b,int c){return new BlockPos(x+a,y+b,z+c);}
 public BlockPos offset(BlockPos p){return offset(p.x,p.y,p.z);}
}

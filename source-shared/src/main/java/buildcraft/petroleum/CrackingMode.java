package buildcraft.petroleum;

/** Stable IDs for world saves and menu data; independent of enum declaration order. */
enum CrackingMode {
    FUEL(0,16,"fuel"),
    POLYMER_FEEDSTOCK(1,0,"polymer_feedstock");

    final int id, textureX;
    final String translationKey;
    CrackingMode(int id,int textureX,String key){
        this.id=id;this.textureX=textureX;this.translationKey="gui.buildcraftpetroleum.cracking_unit.mode."+key;
    }
    static CrackingMode byId(int id){return id==POLYMER_FEEDSTOCK.id?POLYMER_FEEDSTOCK:FUEL;}
    static boolean validId(int id){return id==FUEL.id||id==POLYMER_FEEDSTOCK.id;}
    CrackingMode other(){return this==FUEL?POLYMER_FEEDSTOCK:FUEL;}
}

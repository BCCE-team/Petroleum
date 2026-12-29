package buildcraft.petroleum;

/** Optional Petroleum attachment on BCCE combustion engines. */
public interface ContaminatedEngine {
    String NBT_KEY="PetroleumContamination";
    int petroleum$getContamination();
    void petroleum$setContamination(int value);
}

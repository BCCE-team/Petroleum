package buildcraft.petroleum;
import java.util.Map;
public final class EngineContaminationTest {
    private static long checks;
    static void check(boolean yes){checks++;if(!yes)throw new AssertionError("check "+checks);}
    public static void main(String[] args){
        var rates=Map.ofEntries(
            Map.entry("petroleum_gas",100),Map.entry("ai_92",200),Map.entry("ai_95",200),Map.entry("ai_98",200),
            Map.entry("ai_92_euro_3",80),Map.entry("ai_95_euro_3",80),Map.entry("ai_98_euro_3",80),
            Map.entry("ai_92_euro_5",20),Map.entry("ai_95_euro_5",20),Map.entry("ai_98_euro_5",20),
            Map.entry("kerosene",150),Map.entry("cleaned_kerosene",60),Map.entry("deep_cleaned_kerosene",15),
            Map.entry("diesel",300),Map.entry("diesel_euro_3",120),Map.entry("diesel_euro_5",30),Map.entry("mazut",500));
        for(var e:rates.entrySet()){
            String id="buildcraftpetroleum:"+e.getKey();int rate=e.getValue();
            check(EngineContamination.ratePerMb(id)==rate);
            check(EngineContamination.accumulate(0,id,1000)==rate*1000);
            int c=0;for(int n=0;n<1000;n++)c=EngineContamination.accumulate(c,id,1);
            check(c==rate*1000);
            check(EngineContamination.accumulate(995000,id,1000)==EngineContamination.SCALE);
        }
        for(String id:new String[]{"oil","oil_heat_1","oil_heat_2"})
            check(EngineContamination.accumulate(0,"buildcraftenergy:"+id,1000)==750000);
        check(EngineContamination.accumulate(12345,"minecraft:water",500)==12345);
        check(EngineContamination.accumulate(12345,null,500)==12345);
        check(EngineContamination.accumulate(12345,"buildcraftpetroleum:ai_98",-50)==12345);
        check(EngineContamination.accumulate(Integer.MAX_VALUE,"buildcraftpetroleum:diesel",Integer.MAX_VALUE)==1000000);
        int[] dirt={0,125000,250000,375000,500000,650000,800000,900000,1000000};
        int[] eff={1000000,925000,850000,725000,600000,400000,200000,100000,0};
        for(int i=0;i<dirt.length;i++){check(EngineContamination.efficiency(dirt[i])==eff[i]);check(EngineContamination.output(8_000_000L,dirt[i])==8L*eff[i]);}
        int last=EngineContamination.SCALE;
        for(int c=0;c<=EngineContamination.SCALE;c++){
            int next=EngineContamination.efficiency(c);
            check(next>=0&&next<=last);
            check(last-next<=2);
            long power=EngineContamination.output(Long.MAX_VALUE,c);
            check(power>=0&&power<=Long.MAX_VALUE);
            last=next;
        }
        check(EngineContamination.output(Long.MAX_VALUE,0)==Long.MAX_VALUE);
        check(EngineContamination.output(Long.MAX_VALUE,1000000)==0);
        check(EngineContamination.efficiency(-1)==1000000);
        check(EngineContamination.efficiency(Integer.MAX_VALUE)==0);
        System.out.println("ENGINE_CONTAMINATION_PASS "+checks);
    }
}

package buildcraft.petroleum;

/** Fixed-point contamination and piecewise-linear efficiency, shared by every loader.
 * One percentage point is 10,000 units; all requested fuel rates are exact per mB.
 */
public final class EngineContamination {
    public static final int SCALE=1_000_000;
    private static final String PREFIX=Petroleum.ID+":";
    private EngineContamination(){}

    public static int clamp(int value){return Math.max(0,Math.min(SCALE,value));}

    /** Fixed-point increase per actually consumed mB. Unknown fuels add nothing. */
    public static int ratePerMb(String fluidId){
        if(fluidId==null)return 0;
        if(fluidId.equals("buildcraftenergy:oil")||fluidId.equals("buildcraftenergy:oil_heat_1")
                ||fluidId.equals("buildcraftenergy:oil_heat_2"))return 750;
        if(!fluidId.startsWith(PREFIX))return 0;
        return switch(fluidId.substring(PREFIX.length())){
            case "petroleum_gas" -> 100;
            case "ai_92","ai_95","ai_98" -> 200;
            case "ai_92_euro_3","ai_95_euro_3","ai_98_euro_3" -> 80;
            case "ai_92_euro_5","ai_95_euro_5","ai_98_euro_5" -> 20;
            case "kerosene" -> 150;
            case "cleaned_kerosene" -> 60;
            case "deep_cleaned_kerosene" -> 15;
            case "diesel" -> 300;
            case "diesel_euro_3" -> 120;
            case "diesel_euro_5" -> 30;
            case "mazut" -> 500;
            default -> 0;
        };
    }

    public static int accumulate(int value,String fluidId,int milliBuckets){
        return (int)Math.min(SCALE,(long)clamp(value)+(long)ratePerMb(fluidId)*Math.max(0,milliBuckets));
    }

    public static int efficiency(int value){
        int c=clamp(value);
        if(c<=250_000)return interpolate(c,0,250_000,SCALE,850_000);
        if(c<=500_000)return interpolate(c,250_000,500_000,850_000,600_000);
        if(c<=800_000)return interpolate(c,500_000,800_000,600_000,200_000);
        return interpolate(c,800_000,SCALE,200_000,0);
    }

    private static int interpolate(int value,int from,int to,int high,int low){
        return high-(int)((long)(value-from)*(high-low)/(to-from));
    }

    /** Scale micro-MJ without overflow, even for an extreme third-party fuel. */
    public static long output(long nominal,int contamination){
        if(nominal<=0)return 0;
        int e=efficiency(contamination);
        return nominal/SCALE*e+(nominal%SCALE)*e/SCALE;
    }
}

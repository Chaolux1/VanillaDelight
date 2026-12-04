package net.chaolux.vanilladelight;

import net.chaolux.vanilladelight.api.furniture.FurnitureMaterial;
import net.chaolux.vanilladelight.client.model.furniture.FurnitureRenderLayers;
import net.minecraftforge.common.ForgeConfigSpec;

import java.util.List;

public class ServerConfig {
    private static final ForgeConfigSpec.Builder BUILDER=new ForgeConfigSpec.Builder();
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> MODULAR_CABINET_BLACKLIST;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> PATTERNED_CABINET_BLACKLIST;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> MODULAR_CUTTING_BOARD_BLACKLIST;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> MODULAR_STOVE_BLACKLIST;
    public static final ForgeConfigSpec.BooleanValue ENABLE_BLOCK_FUNCTIONS;
    public static final ForgeConfigSpec.BooleanValue MOD_ENABLE_BLOCK_FUNCTIONS;
    public static final ForgeConfigSpec.BooleanValue WHITELIST_USE;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> BLACKLIST;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> WHITELIST;
    public static final List<String> DEFAULT_BLOCK_FUNCTIONS_BLACKLIST;
    public static final ForgeConfigSpec.BooleanValue ENABLE_BLOCK_BEHAVIOR;
    public static final ForgeConfigSpec SPEC;

    static {
        BUILDER.push("Furniture");
        BUILDER.push("Blacklist");
        MODULAR_CABINET_BLACKLIST=set("modularCabinetBlacklist",List.of());
        PATTERNED_CABINET_BLACKLIST=set("patternedCabinetBlacklist",List.of());
        MODULAR_CUTTING_BOARD_BLACKLIST=set("modularCuttingBoardBlacklist",List.of());
        MODULAR_STOVE_BLACKLIST=set("modularStoveBlacklist",List.of());
        DEFAULT_BLOCK_FUNCTIONS_BLACKLIST=List.of("minecraft:beacon","minecraft:anvil","minecraft:chipped_anvil","minecraft:damaged_anvil","minecraft:trapped_chest","#minecraft:shulker_boxes","minecraft:lectern");
        BUILDER.pop();
        BUILDER.push("Functional");
        ENABLE_BLOCK_FUNCTIONS=BUILDER.define("enableBlockFunctions",true);
        ENABLE_BLOCK_BEHAVIOR=BUILDER.define("enableBlockBehavior",true);
        WHITELIST_USE=BUILDER.comment("When true only whitelist is use").define("whitelistUse",false);
        BLACKLIST=set("blacklist",DEFAULT_BLOCK_FUNCTIONS_BLACKLIST);
        WHITELIST=set("whitelist",List.of());
        BUILDER.pop();
        BUILDER.push("Experimental");
        MOD_ENABLE_BLOCK_FUNCTIONS=BUILDER.comment("Mod menu and ticker may not support virtual blocks").define("enableModBlockFunctions",false);
        BUILDER.pop();
        BUILDER.pop();
        SPEC=BUILDER.build();
    }

    private static ForgeConfigSpec.ConfigValue<List<? extends String>> set(String string,List<String> stringList) {
        return BUILDER.comment("modid:blocks, #modid:blocks, modid:*").defineListAllowEmpty(string,stringList, FurnitureMaterial::set);
    }


}

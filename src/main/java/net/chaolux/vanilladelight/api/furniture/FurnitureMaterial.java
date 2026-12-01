package net.chaolux.vanilladelight.api.furniture;

import net.chaolux.vanilladelight.ServerConfig;
import net.chaolux.vanilladelight.common.furniture.FurnitureDefinitions;
import net.chaolux.vanilladelight.common.furniture.FurnitureDefintionProvider;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.ForgeConfigSpec;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

public class FurnitureMaterial {
    private static final Map<String, Pattern> MAP=new ConcurrentHashMap<>();
    public static boolean set(Object object) {
        if(!(object instanceof String string)) return false;
        if(string.startsWith("#")) return ResourceLocation.tryParse(string.substring(1)) != null && !string.substring(1).isEmpty();
        if(!string.contains("*")) return !string.isEmpty() && ResourceLocation.tryParse(string) != null;
        return string.matches("[a-z0-9_.*-]+:[a-z0-9_./*-]+") || string.equals("*");
    }

    public static boolean matches(String string, BlockState blockState) {
        if(!set(string)) return false;
        if(string.startsWith("#")) {
            ResourceLocation resourceLocation=ResourceLocation.tryParse(string.substring(1));
            return resourceLocation != null && blockState.is(TagKey.create(Registries.BLOCK,resourceLocation));
        }
        ResourceLocation resourceLocation= BuiltInRegistries.BLOCK.getKey(blockState.getBlock());
        if(!string.contains("*")) return resourceLocation.equals(ResourceLocation.tryParse(string));
        return MAP.computeIfAbsent(string,FurnitureMaterial::pattern).matcher(resourceLocation.toString()).matches();
    }

    private static Pattern pattern(String string) {
        StringBuilder stringBuilder=new StringBuilder("^");
        String[] strings=string.split("\\*",-1);
        for (int index=0;index < strings.length;index++) {
            if(index > 0) stringBuilder.append(".*");
            stringBuilder.append(Pattern.quote(strings[index]));
        }
        return Pattern.compile(stringBuilder.append('$').toString());
    }

    private static boolean is(List<? extends String> strings,BlockState blockState) {
        return strings.stream().anyMatch(string -> matches(string,blockState));
    }

    public static boolean material(ResourceLocation resourceLocation,BlockState blockState) {
        if(!ServerConfig.SPEC.isLoaded()) return true;
        ForgeConfigSpec.ConfigValue<List<? extends String>> listConfigValue;
        if(FurnitureDefinitions.MODULAR_CABINET.equals(resourceLocation)) {
            listConfigValue=ServerConfig.MODULAR_CABINET_BLACKLIST;
        } else if(FurnitureDefinitions.PATTERNED_CABINET.equals(resourceLocation)) {
            listConfigValue=ServerConfig.PATTERNED_CABINET_BLACKLIST;
        } else if(FurnitureDefinitions.MODULAR_CUTTING_BOARD.equals(resourceLocation)) {
            listConfigValue=ServerConfig.MODULAR_CUTTING_BOARD_BLACKLIST;
        } else if(FurnitureDefinitions.MODULAR_STOVE.equals(resourceLocation)) {
            listConfigValue=ServerConfig.MODULAR_STOVE_BLACKLIST;
        } else {
            return true;
        }
        return !is(listConfigValue.get(),blockState);
    }

    public static boolean functions(BlockState blockState) {
        if(blockState.isAir() || blockState.getBlock() instanceof FurnitureDefintionProvider) return false;
        if(!ServerConfig.SPEC.isLoaded()) return false;
        boolean value=BuiltInRegistries.BLOCK.getKey(blockState.getBlock()).getNamespace().equals("minecraft");
        if(!(value ? ServerConfig.ENABLE_BLOCK_FUNCTIONS.get() : ServerConfig.MOD_ENABLE_BLOCK_FUNCTIONS.get())) return false;
        return ServerConfig.WHITELIST_USE.get() ? is(ServerConfig.WHITELIST.get(),blockState) : !is(ServerConfig.BLACKLIST.get(),blockState);
    }
}

package net.chaolux.vanilladelight.api.furniture.behavior;

import net.minecraft.resources.ResourceLocation;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

public class BehaviorRegistry {
    private static final Map<ResourceLocation,ModularBehavior> MAP=new LinkedHashMap<>();
    private static volatile Map<ResourceLocation,ModularBehavior> resourceLocationModularBehaviorMap=Map.of();
    private static Map<ResourceLocation,ModularBehavior> modularBehaviorMap=Map.of();
    private static volatile long value;
    public static synchronized void register(ResourceLocation resourceLocation,ModularBehavior modularBehavior) {
        Objects.requireNonNull(resourceLocation);
        Objects.requireNonNull(modularBehavior);
        if(MAP.putIfAbsent(resourceLocation,modularBehavior) != null) throw new IllegalArgumentException("Duplicate behavior " + resourceLocation);
        update();
    }

    public static Map<ResourceLocation,ModularBehavior> modularBehaviorMap() {
        return resourceLocationModularBehaviorMap;
    }

    public static long getValue() {
        return value;
    }

    public static synchronized void load(Map<ResourceLocation,ModularBehavior> map) {
        modularBehaviorMap=Map.copyOf(map);
        update();
    }

    private static void update() {
        Map<ResourceLocation,ModularBehavior> map=new LinkedHashMap<>(MAP);
        modularBehaviorMap.entrySet().stream().sorted(Map.Entry.comparingByKey()).forEach(resourceLocationModularBehaviorEntry -> map.putIfAbsent(resourceLocationModularBehaviorEntry.getKey(),resourceLocationModularBehaviorEntry.getValue()));
        resourceLocationModularBehaviorMap=Collections.unmodifiableMap(map);
        value++;
    }
}

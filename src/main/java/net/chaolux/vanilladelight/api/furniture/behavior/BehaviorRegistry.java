package net.chaolux.vanilladelight.api.furniture.behavior;

import net.minecraft.resources.ResourceLocation;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

public class BehaviorRegistry {
    private static final Map<ResourceLocation,ModularBehavior> MAP=new LinkedHashMap<>();
    private static volatile Map<ResourceLocation,ModularBehavior> resourceLocationModularBehaviorMap=Map.of();
    public static synchronized void register(ResourceLocation resourceLocation,ModularBehavior modularBehavior) {
        Objects.requireNonNull(resourceLocation);
        Objects.requireNonNull(modularBehavior);
        if(MAP.putIfAbsent(resourceLocation,modularBehavior) != null) throw new IllegalArgumentException("Duplicate behavior " + resourceLocation);
        resourceLocationModularBehaviorMap= Collections.unmodifiableMap(new LinkedHashMap<>(MAP));
    }

    public static Map<ResourceLocation,ModularBehavior> modularBehaviorMap() {
        return resourceLocationModularBehaviorMap;
    }
}

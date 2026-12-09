package net.chaolux.vanilladelight.api.furniture.behavior;

import com.google.gson.JsonObject;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

public class VirtualBehaviorDataRegistry {
    private static final Map<ResourceLocation, Function<JsonObject,BehaviorInteraction>> MAP=new ConcurrentHashMap<>();
    private static final Map<ResourceLocation, Function<JsonObject,BehaviorCondition>> RESOURCE_LOCATION_FUNCTION_MAP=new ConcurrentHashMap<>();
    public static void registerInteraction(ResourceLocation resourceLocation,Function<JsonObject,BehaviorInteraction> jsonObjectBehaviorInteractionFunction) {
        if(MAP.putIfAbsent(resourceLocation,jsonObjectBehaviorInteractionFunction) != null) throw new IllegalArgumentException("Duplicate interaction " + resourceLocation);
    }

    public static void registerCondition(ResourceLocation resourceLocation,Function<JsonObject,BehaviorCondition> jsonObjectBehaviorConditionFunction) {
        if(RESOURCE_LOCATION_FUNCTION_MAP.putIfAbsent(resourceLocation,jsonObjectBehaviorConditionFunction) != null) throw new IllegalArgumentException("Duplicate condition " + resourceLocation);
    }

    public static BehaviorInteraction behaviorInteraction(JsonObject jsonObject) {
        ResourceLocation resourceLocation=ResourceLocation.parse(GsonHelper.getAsString(jsonObject,"type"));
        Function<JsonObject,BehaviorInteraction> jsonObjectBehaviorInteractionFunction=MAP.get(resourceLocation);
        if(jsonObjectBehaviorInteractionFunction == null) throw new IllegalArgumentException("Invalid interaction " + resourceLocation);
        return jsonObjectBehaviorInteractionFunction.apply(jsonObject);
    }

    public static BehaviorCondition behaviorCondition(JsonObject jsonObject) {
        ResourceLocation resourceLocation=ResourceLocation.parse(GsonHelper.getAsString(jsonObject,"type"));
        Function<JsonObject,BehaviorCondition> jsonObjectBehaviorConditionFunction=RESOURCE_LOCATION_FUNCTION_MAP.get(resourceLocation);
        if(jsonObjectBehaviorConditionFunction == null) throw new IllegalArgumentException("Invalid condition " + resourceLocation);
        return jsonObjectBehaviorConditionFunction.apply(jsonObject);
    }
}

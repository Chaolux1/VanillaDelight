package net.chaolux.vanilladelight.api.furniture.behavior;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.logging.LogUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.profiling.ProfilerFiller;
import org.slf4j.Logger;

import java.util.LinkedHashMap;
import java.util.Map;

public class BehaviorReloadListener extends SimpleJsonResourceReloadListener {
    private static final Logger LOGGER= LogUtils.getLogger();
    public BehaviorReloadListener() {
        super(new Gson(),"modular_behaviors");
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> resourceLocationJsonElementMap, ResourceManager resourceManager, ProfilerFiller profilerFiller) {
        Map<ResourceLocation,ModularBehavior> resourceLocationModularBehaviorMap=new LinkedHashMap<>();
        resourceLocationJsonElementMap.forEach((resourceLocation,jsonElement) -> {
            try {
                JsonObject jsonObject = jsonElement.getAsJsonObject();
                if (!GsonHelper.getAsBoolean(jsonObject, "enable", true)) return;
                resourceLocationModularBehaviorMap.put(resourceLocation, new JsonModularBehavior(jsonObject));
            } catch (RuntimeException runtimeException) {
                LOGGER.error("Invalid modular behavior {}",resourceLocation,runtimeException);
            }
        });
        BehaviorRegistry.load(resourceLocationModularBehaviorMap);
        LOGGER.info("Load {} modular behavior",resourceLocationModularBehaviorMap.size());
    }
}

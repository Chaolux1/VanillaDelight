package net.chaolux.vanilladelight.compatibility.client;

import com.mojang.logging.LogUtils;
import net.chaolux.vanilladelight.client.model.furniture.FurnitureRenderLayers;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.options.OptionsSubScreen;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.EventBusSubscriber.Bus;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import org.slf4j.Logger;

import java.lang.reflect.Field;


@EventBusSubscriber(modid = "vanilladelight", bus = Bus.GAME,value = Dist.CLIENT)
public class FurnitureRendererCompatibility {
    private static final Logger LOGGER= LogUtils.getLogger();
    private static final String STRING="net.caffeinemc.mods.sodium.client";
    private static boolean value;
    private static boolean register;

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post post) {
        if(!value) return;
        Minecraft minecraft=Minecraft.getInstance();
        if(minecraft.level == null || isSetting(minecraft.screen)) return;
        value=false;
        boolean vertex=isVertexFormat();
        boolean layer= FurnitureRenderLayers.set(vertex);
        if(!register || layer) {
            register=true;
            LOGGER.info("Renderer: {}",vertex ? "Compatibility" : "Vanilla");
        }
        if(layer) minecraft.levelRenderer.allChanged();
    }

    public static boolean isVertexFormat() {
        ModList modList=ModList.get();
        boolean vertexRenderer=modList.isLoaded("embeddium") || modList.isLoaded("rubidium") || modList.isLoaded("sodium");
        boolean shaderRenderer=modList.isLoaded("oculus") || modList.isLoaded("iris");
        if(!vertexRenderer) return shaderRenderer;
        if(Minecraft.getInstance().level != null) {
            Boolean index=isCurrentVertex(STRING);
            if(index != null) return index;
        }
        if(shaderRenderer) return true;
        Boolean index=isVertex(STRING);
        if(index != null) return index;
        return true;
    }

    @SubscribeEvent
    public static void onLoad(LevelEvent.Load load) {
        if(load.getLevel().isClientSide()) value=true;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onClosing(ScreenEvent.Closing closing) {
        if(Minecraft.getInstance().level == null) return;
        if(isSetting(closing.getScreen())) value=true;
    }

    private static boolean isSetting(Screen screen) {
        if(screen == null) return false;
        if(screen instanceof OptionsScreen || screen instanceof OptionsSubScreen) return true;
        String string=screen.getClass().getName();
        return string.startsWith("me.jellysquid.mods.sodium.") || string.startsWith("org.embeddedt.embeddium.") || string.startsWith("me.jellysquid.mods.rubidium.") || string.startsWith("net.irisshaders.iris.") || string.startsWith("net.caffeinemc.mods.sodium.");
    }

    private static Boolean isCurrentVertex(String string) {
        try {
            Class<?> renderer=Class.forName(string + ".render.SodiumWorldRenderer");
            Object object=renderer.getMethod("instanceNullable").invoke(null);
            if(object == null) return null;
            Field field=renderer.getDeclaredField("renderSectionManager");
            field.setAccessible(true);
            Object objects=field.get(object);
            if(objects == null) return null;
            Object renderObject=objects.getClass().getMethod("getVertexType").invoke(objects);
            Class<?> rendererVertex=Class.forName(string + ".render.chunk.vertex.format.ChunkMeshFormats");
            Object vanillaLike=rendererVertex.getField("VANILLA_LIKE").get(null);
            return renderObject != vanillaLike;
        } catch (Throwable throwable) {
            return null;
        }
    }

    private static Boolean isVertex(String string) {
        try {
            Class<?> renderer=Class.forName(string + ".SodiumClientMod");
            try {
                Object object=renderer.getMethod("canUseVanillaVertices").invoke(null);
                return !Boolean.TRUE.equals(object);
            } catch (NoSuchMethodException noSuchMethodException) {
                Object object=renderer.getMethod("options").invoke(null);
                Object objects=object.getClass().getField("performance").get(object);
                return objects.getClass().getField("useCompactVertexFormat").getBoolean(objects);
            }
        } catch (Throwable throwable) {
            return null;
        }
    }
}

package net.chaolux.vanilladelight.client.model.furniture;

import net.chaolux.vanilladelight.common.furniture.FurnitureRenderData;
import net.chaolux.vanilladelight.common.furniture.MaterialState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;

import java.lang.module.ResolvedModule;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public final class FurnitureMaterialResolverRegistry {
    private static final List<MaterialResolver> RESOLVERS=new CopyOnWriteArrayList<>();
    private static final DefaultMaterialResolver DEFAULT=new DefaultMaterialResolver();
    private FurnitureMaterialResolverRegistry() {

    }

    public static void register(MaterialResolver materialResolver) {
        RESOLVERS.add(0,materialResolver);
    }

    public static ResolvedFurnitureMaterial furnitureMaterial(MaterialState materialState, Direction direction) {
        for(MaterialResolver materialResolver : RESOLVERS) {
            if(materialResolver.supports(materialState)) return materialResolver.resolve(materialState,direction);
        }
        return DEFAULT.resolve(materialState,direction);
    }

    public static ResolvedFurnitureMaterial furnitureMaterial(FurnitureRenderData furnitureRenderData,String string,MaterialState materialState, Direction direction) {
        if(furnitureRenderData.stringSet().contains(string)) {
            String strings=switch (string) {
                case "top" -> "top";
                case "accent" -> "accent";
                default -> "body";
            };
            TextureAtlasSprite textureAtlasSprite= Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(new ResourceLocation("vanilladelight","block/furniture/empty_" + strings));
            return new ResolvedFurnitureMaterial(textureAtlasSprite,null,-1, RenderType.solid());
        }
        return furnitureMaterial(materialState,direction);
    }

    public static void clear() {
        RESOLVERS.forEach(MaterialResolver::clear);
        DEFAULT.clear();
    }
}

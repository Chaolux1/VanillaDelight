package net.chaolux.vanilladelight.common.furniture;

import net.chaolux.vanilladelight.common.block.CuttingBoardSurface;
import net.minecraft.client.resources.model.Material;
import net.minecraft.resources.ResourceLocation;

import java.util.Map;
import java.util.Set;

public record FurnitureRenderData(ResourceLocation id, String style, Map<String, MaterialState> materialStateMap, boolean open, CuttingBoardSurface cuttingBoardSurface, Set<String> stringSet) {
    public FurnitureRenderData {
        materialStateMap=Map.copyOf(materialStateMap);
        stringSet=Set.copyOf(stringSet);
    }

    public FurnitureRenderData(ResourceLocation resourceLocation,String string,Map<String,MaterialState> stringMaterialStateMap,boolean value) {
        this(resourceLocation,string,stringMaterialStateMap,value,CuttingBoardSurface.DEFAULT,Set.of());
    }

    public MaterialState materialState(String string,MaterialState materialState) {
        return this.materialStateMap.getOrDefault(string,materialState);
    }
}

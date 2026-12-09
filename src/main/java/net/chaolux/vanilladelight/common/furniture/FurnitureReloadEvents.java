package net.chaolux.vanilladelight.common.furniture;


import net.chaolux.vanilladelight.api.furniture.behavior.BehaviorReloadListener;
import net.neoforged.neoforge.event.AddReloadListenerEvent;

public class FurnitureReloadEvents {
    private FurnitureReloadEvents() {

    }

    public static void addReloadListener(AddReloadListenerEvent event) {
        event.addListener(new FurnitureDefintionReloadListener());
        event.addListener(new BehaviorReloadListener());
    }
}

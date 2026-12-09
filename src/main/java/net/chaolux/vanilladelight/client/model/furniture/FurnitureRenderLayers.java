package net.chaolux.vanilladelight.client.model.furniture;

import java.util.function.Supplier;

public class FurnitureRenderLayers {
    public static final float COMPATIBILITY_STEP=1.0f / 512.0f;
    public static final float VANILLA_STEP=1.0f / 8192.0f;

    public static final float LAYER_1=COMPATIBILITY_STEP;
    public static final float LAYER_2=COMPATIBILITY_STEP * 2.0f;
    public static final float LAYER_3=COMPATIBILITY_STEP * 3.0f;
    public static final float LAYER_4=COMPATIBILITY_STEP * 4.0f;
    private static volatile float value=COMPATIBILITY_STEP;
    private static final ThreadLocal<Float> THREAD_LOCAL=new ThreadLocal<>();
    public static float getValue() {
        return value;
    }

    public static boolean set(boolean data) {
        float index=data ? COMPATIBILITY_STEP : VANILLA_STEP;
        if(value == index) return false;
        value=index;
        return true;
    }

    public static <T> T get(float data, Supplier<T> supplier) {
        Float index=THREAD_LOCAL.get();
        THREAD_LOCAL.set(data);
        try {
            return supplier.get();
        } finally {
            if(index == null) {
                THREAD_LOCAL.remove();
            } else {
                THREAD_LOCAL.set(index);
            }
        }
    }

    public static float offset(float data) {
        Float index=THREAD_LOCAL.get();
        return data * ((index != null ? index : value) / COMPATIBILITY_STEP);
    }

    public static boolean isVanilla() {
        Float index=THREAD_LOCAL.get();
        return (index != null ? index : value) == VANILLA_STEP;
    }
}

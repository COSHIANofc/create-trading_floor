package com.cak.trading_floor.forge;

@SuppressWarnings("unused")
public class TFExpectPlatformImpl {
    
    private static final String PLATFORM_NAME = "Forge";
    
    public static String platformName() {
        return PLATFORM_NAME;
    }
    
    public static int animationTicks() {
        return net.createmod.catnip.utility.AnimationTickHolder.getTicks();
    }
}

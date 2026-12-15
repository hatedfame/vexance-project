package wtf.vexance;

import net.fabricmc.api.ModInitializer;
import wtf.vexance.config.ClientInfo;

public class Vexance implements ModInitializer {
    public static final boolean neuroAuraEnabled = false;

    @Override
    public void onInitialize() {
        System.out.println("[" + ClientInfo.clientName + "] " + ClientInfo.fullTitle());
    }
}

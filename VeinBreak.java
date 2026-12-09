package com.veinbreak;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

@Mod(VeinBreak.MODID)
public class VeinBreak {
    public static final String MODID = "veinbreak";

    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();
    public static final ModConfigSpec.IntValue MAX_BLOCKS = BUILDER
            .comment("Maximo de blocos quebrados de uma vez")
            .defineInRange("maxBlocks", 64, 1, 1024);
    public static final ModConfigSpec.BooleanValue KEEP_TOOL = BUILDER
            .comment("Para antes de a ferramenta quebrar")
            .define("keepTool", true);
    private static final ModConfigSpec SPEC = BUILDER.build();

    public VeinBreak(IEventBus modBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.SYNCED, SPEC);
        modBus.addListener(RegisterPayloadHandlersEvent.class, event -> event.registrar("1")
                .playToServer(KeyPayload.TYPE, KeyPayload.CODEC,
                        (payload, context) -> VeinMiner.setHeld(context.player().getUUID(), payload.held())));
        NeoForge.EVENT_BUS.register(VeinMiner.class);
    }
}

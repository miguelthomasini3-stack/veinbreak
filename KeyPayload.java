package com.veinbreak;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Cliente -> servidor: a tecla esta sendo segurada? */
public record KeyPayload(boolean held) implements CustomPacketPayload {
    public static final Type<KeyPayload> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(VeinBreak.MODID, "key"));

    public static final StreamCodec<RegistryFriendlyByteBuf, KeyPayload> CODEC = StreamCodec.of(
            (buf, payload) -> buf.writeBoolean(payload.held()),
            buf -> new KeyPayload(buf.readBoolean()));

    @Override
    public Type<KeyPayload> type() {
        return TYPE;
    }
}

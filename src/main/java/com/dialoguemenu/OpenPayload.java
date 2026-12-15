package com.dialoguemenu;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record OpenPayload(String id) implements CustomPacketPayload {
	public static final CustomPacketPayload.Type<OpenPayload> TYPE =
		new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(DialogueMenuMod.MOD_ID, "open"));

	public static final StreamCodec<RegistryFriendlyByteBuf, OpenPayload> CODEC =
		StreamCodec.composite(ByteBufCodecs.STRING_UTF8, OpenPayload::id, OpenPayload::new);

	@Override
	public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
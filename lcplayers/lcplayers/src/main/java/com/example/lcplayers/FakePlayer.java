package com.example.lcplayers;

import com.mojang.authlib.GameProfile;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.OtherClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.player.SkinTextures;
import net.minecraft.text.Text;

import java.util.function.Supplier;

/** A player that only exists on your screen. */
final class FakePlayer extends OtherClientPlayerEntity {
    private final Supplier<SkinTextures> skin;
    private final Text label;

    FakePlayer(ClientWorld world, GameProfile profile, Text label) {
        super(world, profile);
        this.label = label;
        this.skin = MinecraftClient.getInstance().getSkinProvider().supplySkinTextures(profile, false);
        dataTracker.set(PLAYER_MODE_CUSTOMIZATION_ID, (byte) 127); // hat, jacket and sleeves on
    }

    @Override
    public SkinTextures getSkin() {
        return skin.get();
    }

    @Override
    public Text getDisplayName() {
        return label;
    }
}

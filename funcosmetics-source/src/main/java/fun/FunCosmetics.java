package fun;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;

public class FunCosmetics implements ClientModInitializer {
    private static final ParticleOptions HAT = new DustParticleOptions(0xFF3355, 0.5f);
    private static final ParticleOptions WING = new DustParticleOptions(0x66CCFF, 0.6f);
    private int tick;

    @Override
    public void onInitializeClient() {
        ClientTickEvents.END_CLIENT_TICK.register(this::onTick);
    }

    private void onTick(Minecraft client) {
        LocalPlayer player = client.player;
        ClientLevel level = client.level;
        if (player == null || level == null || client.isPaused() || ++tick % 3 != 0) return;

        double x = player.getX(), y = player.getY(), z = player.getZ();

        // Particle trail, only while moving
        if (player.getDeltaMovement().horizontalDistanceSqr() > 0.001) {
            level.addParticle(ParticleTypes.END_ROD, x, y + 0.2, z, 0, 0.01, 0);
        }

        // Hat and wings would block the view in first person
        if (client.options.getCameraType().isFirstPerson()) return;

        // China hat: rings that get smaller towards the top
        double top = y + player.getBbHeight();
        for (int ring = 0; ring < 4; ring++) {
            double radius = 0.6 - ring * 0.15;
            for (int i = 0; i < 16; i++) {
                double a = Math.PI * 2 * i / 16;
                level.addParticle(HAT, x + Math.cos(a) * radius, top + ring * 0.09, z + Math.sin(a) * radius, 0, 0, 0);
            }
        }

        // Wings behind the back, flapping slowly
        double yaw = Math.toRadians(player.yBodyRot);
        double backX = Math.sin(yaw), backZ = -Math.cos(yaw);
        double sideX = Math.cos(yaw), sideZ = Math.sin(yaw);
        double flap = 0.3 + Math.sin(tick * 0.15) * 0.2;
        for (int side = -1; side <= 1; side += 2) {
            for (int i = 1; i <= 8; i++) {
                double out = i * 0.12;
                double back = 0.3 + out * flap;
                double wx = x + sideX * out * side + backX * back;
                double wz = z + sideZ * out * side + backZ * back;
                double high = y + 1.2 + Math.sin(i / 8.0 * Math.PI) * 0.4;
                double low = y + 1.0 - out * 0.4;
                level.addParticle(WING, wx, high, wz, 0, 0, 0);
                level.addParticle(WING, wx, (high + low) / 2, wz, 0, 0, 0);
                level.addParticle(WING, wx, low, wz, 0, 0, 0);
            }
        }
    }
}

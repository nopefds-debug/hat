package com.example.lcplayers;

import com.mojang.authlib.GameProfile;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.scoreboard.Team;
import net.minecraft.server.GameProfileResolver;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShape;
import org.lwjgl.glfw.GLFW;

import java.lang.reflect.RecordComponent;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

public class FakePlayers implements ClientModInitializer {
    static String name = "";
    static String status = "Type a name, then switch it on";
    static boolean on;

    private static FakePlayer entity;
    private static GameProfile profile;
    private static Text label;
    private static Vec3d spot;
    private static float yaw;
    private static boolean onFakeBase;
    private static ClientWorld world;
    private static int request;
    private static int nextId = -5_000_000;

    @Override
    public void onInitializeClient() {
        KeyBinding.Category category = KeyBinding.Category.create(Identifier.of("lcplayers", "keys"));
        KeyBinding menu = KeyBindingHelper.registerKeyBinding(
                new KeyBinding("key.lcplayers.menu", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_Y, category));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (menu.wasPressed()) client.setScreen(new PlayerScreen());
            tick(client);
        });
    }

    /** Is LC's walk mode on? Asked by reflection so LC itself is left unchanged. */
    private static boolean walking() {
        try {
            return Class.forName("com.example.schemwalk.Walker").getField("active").getBoolean(null);
        } catch (ReflectiveOperationException e) {
            return false;
        }
    }

    private static Vec3d body(MinecraftClient mc) {
        if (walking()) {
            try {
                var feet = Class.forName("com.example.schemwalk.Walker").getDeclaredMethod("feet");
                feet.setAccessible(true);
                return (Vec3d) feet.invoke(null);
            } catch (ReflectiveOperationException e) {
                // fall through to the real player
            }
        }
        return new Vec3d(mc.player.getX(), mc.player.getY(), mc.player.getZ());
    }

    /** Two blocks in front of you, standing on whatever is there, fake base included. */
    private static Vec3d standingSpot(MinecraftClient mc) {
        Vec3d me = body(mc);
        Direction ahead = mc.player.getHorizontalFacing();
        double x = me.x + ahead.getOffsetX() * 2, z = me.z + ahead.getOffsetZ() * 2;
        BlockPos start = BlockPos.ofFloored(x, me.y + 1.5, z);
        for (int i = 0; i < 8; i++) {
            BlockPos below = start.down(i + 1);
            VoxelShape shape = mc.world.getBlockState(below).getCollisionShape(mc.world, below);
            if (!shape.isEmpty() && mc.world.getBlockState(below.up()).getCollisionShape(mc.world, below.up()).isEmpty()) {
                return new Vec3d(x, below.getY() + shape.getMax(Direction.Axis.Y), z);
            }
        }
        return new Vec3d(x, me.y, z);
    }

    private static GameProfileResolver resolver(MinecraftClient mc) throws ReflectiveOperationException {
        Object services = mc.getApiServices();
        for (RecordComponent part : services.getClass().getRecordComponents()) {
            var getter = part.getAccessor();
            getter.setAccessible(true);
            if (getter.invoke(services) instanceof GameProfileResolver found) return found;
        }
        throw new ReflectiveOperationException("no profile lookup");
    }

    static void spawn(MinecraftClient mc) {
        remove();
        String wanted = name.trim();
        if (!wanted.matches("[A-Za-z0-9_]{1,16}")) {
            status = "That isn't a valid username";
            return;
        }
        int mine = ++request;
        on = true;
        status = "Looking up " + wanted + "...";
        CompletableFuture.supplyAsync(() -> {
            try {
                return resolver(mc).getProfileByName(wanted);
            } catch (ReflectiveOperationException e) {
                return Optional.<GameProfile>empty();
            }
        }).whenComplete((found, error) -> mc.execute(() -> {
            if (mine != request || !on || mc.player == null) return; // switched off or changed meanwhile
            if (error != null || found.isEmpty()) {
                on = false;
                status = "Couldn't find " + wanted;
                return;
            }
            profile = found.get();
            label = label(mc, profile.name());
            spot = standingSpot(mc);
            yaw = mc.player.getYaw() + 180; // facing you
            onFakeBase = walking();
            world = mc.world;
            status = profile.name() + " spawned";
        }));
    }

    /** The name exactly as the server's tab list shows it, so any rank is the real one. */
    private static Text label(MinecraftClient mc, String username) {
        if (mc.getNetworkHandler() != null) {
            for (PlayerListEntry entry : mc.getNetworkHandler().getPlayerList()) {
                if (!entry.getProfile().name().equalsIgnoreCase(username)) continue;
                if (entry.getDisplayName() != null) return entry.getDisplayName();
                return Team.decorateName(entry.getScoreboardTeam(), Text.literal(entry.getProfile().name()));
            }
        }
        return Text.literal(username);
    }

    static void remove() {
        request++;
        on = false;
        hide();
        profile = null;
    }

    private static void hide() {
        if (entity != null && world != null) world.removeEntity(entity.getId(), Entity.RemovalReason.DISCARDED);
        entity = null;
    }

    private static void tick(MinecraftClient mc) {
        if (profile == null) return;
        if (mc.world != world || mc.player == null) { // left the world
            entity = null;
            profile = null;
            on = false;
            status = "Type a name, then switch it on";
            return;
        }
        // one spawned on the fake base disappears with it, and comes back with it
        if (onFakeBase && !walking()) {
            hide();
        } else if (entity == null) {
            entity = new FakePlayer(world, profile, label);
            entity.setId(nextId--);
            entity.setPosition(spot.x, spot.y, spot.z);
            entity.setYaw(yaw);
            entity.setHeadYaw(yaw);
            entity.setBodyYaw(yaw);
            world.addEntity(entity);
        }
    }
}

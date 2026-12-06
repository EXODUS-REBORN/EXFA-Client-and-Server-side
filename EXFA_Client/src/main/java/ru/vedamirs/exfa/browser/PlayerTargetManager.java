package ru.vedamirs.exfa.browser;

import com.mojang.authlib.GameProfile;
import java.util.UUID;
import net.minecraft.client.Camera;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3fc;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class PlayerTargetManager {
    private static final Logger LOGGER = LoggerFactory.getLogger("vedamirs_browser");

    private PlayerTargetManager() {
    }

    /**
     * The crosshair ray comes from the camera and is not stopped by blocks.
     * The URL uses the server profile from the player list when the client has it.
     */
    public static PlayerTarget resolve(Minecraft minecraft) {
        LocalPlayer self = minecraft.player;
        if (self == null || minecraft.level == null) {
            return null;
        }

        GameProfile selfProfile = self.getGameProfile();
        refreshCamera(minecraft, self);
        Vec3 eye = self.getEyePosition(1.0F);
        Vec3 eyeLook = direction(self.getViewVector(1.0F));
        Vec3 cameraStart = eye;
        Vec3 cameraLook = eyeLook;
        Camera camera = minecraft.gameRenderer.getMainCamera();
        if (camera.isInitialized()) {
            cameraStart = camera.position();
            Vector3fc forward = camera.forwardVector();
            Vec3 cameraDirection = direction(new Vec3(forward.x(), forward.y(), forward.z()));
            if (cameraDirection != null) {
                cameraLook = cameraDirection;
            }
        }

        Hit cameraHit = pick(minecraft, self, cameraStart, cameraLook);
        if (cameraHit != null) {
            return cameraHit.target();
        }
        Hit eyeHit = pick(minecraft, self, eye, eyeLook);
        if (eyeHit != null) {
            return eyeHit.target();
        }

        LOGGER.info("Vedamirs crosshair did not hit another player; opening {}", selfProfile.name());
        return new PlayerTarget(displayName(selfProfile), selfProfile.id(), true, self.getSkin());
    }

    private static void refreshCamera(Minecraft minecraft, LocalPlayer self) {
        CameraType cameraType = minecraft.options.getCameraType();
        minecraft.gameRenderer.getMainCamera().setup(
                minecraft.level,
                self,
                !cameraType.isFirstPerson(),
                cameraType.isMirrored(),
                1.0F
        );
    }

    private static Hit pick(Minecraft minecraft, LocalPlayer self, Vec3 start, Vec3 look) {
        if (look == null) {
            return null;
        }
        Vec3 end = start.add(look.scale(ModConfig.TARGET_RANGE));
        ClientPacketListener connection = minecraft.getConnection();
        Hit best = null;
        int others = 0;
        for (AbstractClientPlayer player : minecraft.level.players()) {
            if (player == self || samePlayer(self, player)) {
                continue;
            }
            others++;
            GameProfile profile = identity(connection, player);
            if (profile == null) {
                continue;
            }
            AABB box = aimBox(player.getBoundingBox());
            double distance = rayHitDistance(
                    box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ,
                    start.x, start.y, start.z, end.x, end.y, end.z
            );
            if (Double.isNaN(distance) || (best != null && distance >= best.distance())) {
                continue;
            }
            best = new Hit(new PlayerTarget(displayName(profile), profile.id(), false, player.getSkin()), distance);
        }
        if (best != null) {
            LOGGER.info(
                    "Vedamirs crosshair hit {} ({}) at {} blocks; other players loaded: {}",
                    best.target().name(),
                    best.target().uuid(),
                    String.format(java.util.Locale.ROOT, "%.1f", best.distance()),
                    others
            );
        }
        return best;
    }

    private static boolean samePlayer(LocalPlayer self, AbstractClientPlayer player) {
        GameProfile selfProfile = self.getGameProfile();
        GameProfile otherProfile = player.getGameProfile();
        if (self.getUUID().equals(player.getUUID()) || selfProfile.id().equals(otherProfile.id())) {
            return true;
        }
        String selfName = selfProfile.name();
        String otherName = otherProfile.name();
        return selfName != null && selfName.equalsIgnoreCase(otherName);
    }

    private static GameProfile identity(ClientPacketListener connection, AbstractClientPlayer player) {
        GameProfile entityProfile = player.getGameProfile();
        if (connection == null) {
            return entityProfile;
        }
        PlayerInfo info = connection.getPlayerInfo(player.getUUID());
        if (info == null) {
            info = connection.getPlayerInfo(entityProfile.id());
        }
        if (info == null && entityProfile.name() != null && !entityProfile.name().isBlank()) {
            info = connection.getPlayerInfoIgnoreCase(entityProfile.name());
        }
        if (info != null) {
            return info.getProfile();
        }
        return entityProfile;
    }

    private static AABB aimBox(AABB box) {
        return new AABB(box.minX - 0.45, box.minY - 0.15, box.minZ - 0.45, box.maxX + 0.45, box.maxY + 0.9, box.maxZ + 0.45);
    }

    static double rayHitDistance(
            double minX, double minY, double minZ,
            double maxX, double maxY, double maxZ,
            double startX, double startY, double startZ,
            double endX, double endY, double endZ
    ) {
        double[] span = {0.0, 1.0};
        if (!slab(startX, endX - startX, minX, maxX, span)
                || !slab(startY, endY - startY, minY, maxY, span)
                || !slab(startZ, endZ - startZ, minZ, maxZ, span)) {
            return Double.NaN;
        }
        double length = Math.sqrt(
                (endX - startX) * (endX - startX)
                        + (endY - startY) * (endY - startY)
                        + (endZ - startZ) * (endZ - startZ)
        );
        return span[0] * length;
    }

    private static boolean slab(double start, double delta, double min, double max, double[] span) {
        if (Math.abs(delta) < 1.0E-8) {
            return start >= min && start <= max;
        }
        double inverse = 1.0 / delta;
        double enter = (min - start) * inverse;
        double exit = (max - start) * inverse;
        if (enter > exit) {
            double swap = enter;
            enter = exit;
            exit = swap;
        }
        span[0] = Math.max(span[0], enter);
        span[1] = Math.min(span[1], exit);
        return span[0] <= span[1];
    }

    private static Vec3 direction(Vec3 look) {
        double length = look.length();
        if (length < 1.0E-6) {
            return null;
        }
        return look.scale(1.0 / length);
    }

    private static String displayName(GameProfile profile) {
        String name = profile.name();
        if (name == null || name.isBlank()) {
            return "Player";
        }
        return name;
    }

    private record Hit(PlayerTarget target, double distance) {
    }
}

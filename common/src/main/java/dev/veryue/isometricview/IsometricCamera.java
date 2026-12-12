package dev.veryue.isometricview;

import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.systems.RenderSystem;
import dev.veryue.isometricview.config.IsometricConfig;
import net.minecraft.client.Camera;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.*;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.lwjgl.glfw.GLFW;

import java.lang.ref.WeakReference;
import java.util.Objects;
import java.util.Optional;
import java.util.function.IntPredicate;

public class IsometricCamera {

    public static final KeyMapping.Category KEY_CATEGORY = new KeyMapping.Category(
            Identifier.fromNamespaceAndPath("isometricvues", "camera")
    );
    public static final KeyMapping TOGGLE_KEY = new KeyMapping(
            "key.isometricvues.toggle_view", GLFW.GLFW_KEY_GRAVE_ACCENT, KEY_CATEGORY
    );
    public static final KeyMapping ROTATE_LEFT_KEY = new KeyMapping(
            "key.isometricvues.rotate_left", GLFW.GLFW_KEY_LEFT, KEY_CATEGORY
    );
    public static final KeyMapping ROTATE_RIGHT_KEY = new KeyMapping(
            "key.isometricvues.rotate_right", GLFW.GLFW_KEY_RIGHT, KEY_CATEGORY
    );
    public static final KeyMapping ZOOM_KEY = new KeyMapping(
            "key.isometricvues.zoom", GLFW.GLFW_KEY_LEFT_SHIFT, KEY_CATEGORY
    );
    public static final float VERTICAL_OFFSET = 0.18F;

    private static final CameraOrbit ORBIT = new CameraOrbit();
    private static final CameraZoom ZOOM = new CameraZoom();
    private static CameraType previousCameraType;
    private static Connection viewConnection;
    private static Identifier viewDimension;
    private static int nextRequestId = 1;
    private static int pendingRequestId;
    private static boolean rotateLeftWasDown;
    private static boolean rotateRightWasDown;
    private static boolean zoomKeyMigrated;
    private static boolean screenZoomPending = true;
    private static boolean menuWasOpen;
    private static WeakReference<ClientLevel> renderedLevel = new WeakReference<>(null);
    private static Vec3 renderedCameraPosition;
    private static Matrix4f clipToCameraRelative;
    private static BlockHitResult cursorBlockTarget;
    private static boolean cursorBlockOccluded;
    private static WeakReference<Entity> cursorEntityTarget = new WeakReference<>(null);

    public static boolean isActive() {
        return previousCameraType != null;
    }

    public static void applyServerView(Minecraft client, Connection connection, CameraViewStatePayload payload) {
        if (connection != currentConnection(client) || !payload.dimension().equals(currentDimension(client))) {
            return;
        }
        if (payload.requestId() != CameraViewStatePayload.SERVER_UPDATE) {
            if (payload.requestId() != pendingRequestId || connection != viewConnection
                    || !payload.dimension().equals(viewDimension)) {
                return;
            }
            if (!payload.enabled()) {
                client.player.sendOverlayMessage(Component.translatable("message.isometricvues.dimension_disallowed"));
            }
        }
        viewConnection = connection;
        viewDimension = payload.dimension();
        pendingRequestId = 0;
        setActive(client, payload.enabled());
    }

    public static void updateViewContext(Minecraft client, IntPredicate sendRequest) {
        Connection connection = currentConnection(client);
        Identifier dimension = currentDimension(client);
        if (connection == viewConnection && Objects.equals(dimension, viewDimension)) {
            return;
        }

        boolean resume = connection != null && connection == viewConnection && dimension != null
                && (isActive() || pendingRequestId != 0);
        setActive(client, false);
        viewConnection = connection;
        viewDimension = dimension;
        pendingRequestId = 0;
        if (resume) {
            requestView(client, sendRequest);
        }
    }

    private static Connection currentConnection(Minecraft client) {
        ClientPacketListener listener = client.getConnection();
        return listener == null ? null : listener.getConnection();
    }

    private static Identifier currentDimension(Minecraft client) {
        return client.level == null ? null : client.level.dimension().identifier();
    }

    private static void requestView(Minecraft client, IntPredicate sendRequest) {
        int requestId = nextRequestId++;
        if (nextRequestId == CameraViewStatePayload.SERVER_UPDATE) {
            nextRequestId++;
        }
        if (sendRequest.test(requestId)) {
            pendingRequestId = requestId;
        } else {
            setActive(client, true);
        }
    }

    public static float updateCamera() {
        long now = Util.getMillis();
        Minecraft client = Minecraft.getInstance();
        Screen screen = client.screen;
        boolean menuOpen = client.player != null && screen != null && !(screen instanceof ChatScreen);
        if (screenZoomPending || menuWasOpen != menuOpen) {
            screenZoomPending = false;
            menuWasOpen = menuOpen;
            ZOOM.setScreenZoom(menuOpen && IsometricConfig.get().zoomOnScreens().get(), now);
        }
        ZOOM.update(now);
        return ORBIT.updateYaw(now);
    }

    public static void requestScreenZoomUpdate() {
        screenZoomPending = true;
    }

    public static float verticalFov() {
        return IsometricConfig.get().fov().get();
    }

    public static float distance() {
        IsometricConfig config = IsometricConfig.get();
        return ZOOM.distance(config.distance().get(), config.fullZoomDistance().get());
    }

    public static float pitch() {
        return ZOOM.pitch();
    }

    public static float shoulderOffset() {
        IsometricConfig config = IsometricConfig.get();
        return ZOOM.shoulderOffset(config.distance().get(), config.fullZoomDistance().get());
    }

    public static boolean scrollZoom(Minecraft client, double amount) {
        if (!controlsPlayerLook(client) || !client.isWindowActive() || client.screen != null
                || client.getOverlay() != null || amount == 0.0 || !Double.isFinite(amount)
                || !(ZOOM_KEY.isDown() || (ZOOM_KEY.isDefault() && client.hasShiftDown()))) {
            return false;
        }

        ZOOM.scroll(amount, Util.getMillis());
        return true;
    }

    public static boolean controlsPlayerLook(Minecraft client) {
        return isActive() && client.player != null && client.getCameraEntity() == client.player;
    }

    public static Vec3 getSoundListenerPosition(Minecraft client, Camera camera) {
        LocalPlayer player = client.player;
        if (controlsPlayerLook(client) && camera.entity() == player && !camera.isPanoramicMode()) {
            return player.getEyePosition(camera.getCameraEntityPartialTicks(client.getDeltaTracker()));
        }

        return camera.position();
    }

    public static boolean controlsPlayerMovement(Entity entity) {
        return isActive() && entity instanceof LocalPlayer && Minecraft.getInstance().getCameraEntity() == entity;
    }

    public static float movementYaw(Entity entity, float yaw) {
        return controlsPlayerMovement(entity) ? ORBIT.getYaw() : yaw;
    }

    public static Vec3 movementDirection() {
        return Vec3.directionFromRotation(0.0F, ORBIT.getYaw());
    }

    public static boolean canSprintInAnyDirection(LocalPlayer player) {
        return controlsPlayerMovement(player) && !player.isPassenger();
    }

    public static float sprintImpulse(ClientInput input) {
        Vec2 move = input.getMoveVector();
        return Math.max(Math.abs(move.x), Math.abs(move.y));
    }

    public static float sprintJumpYaw(Entity entity) {
        if (entity instanceof LocalPlayer player && canSprintInAnyDirection(player)) {
            Vec2 input = player.input.getMoveVector();
            return ORBIT.getYaw() - (float)Math.toDegrees(Math.atan2(input.x, input.y));
        }

        return entity.getYRot();
    }

    public static boolean shouldRenderEntity(Entity entity, double cameraX, double cameraY, double cameraZ) {
        if (entity.shouldRender(cameraX, cameraY, cameraZ)) {
            return true;
        }

        Minecraft client = Minecraft.getInstance();
        if (!controlsPlayerLook(client)) {
            return false;
        }

        // Small entities close to the player can be outside their render distance from the detached camera.
        LocalPlayer player = client.player;
        return entity.shouldRender(player.getX(), player.getEyeY(), player.getZ());
    }

    public static void handleInput(Minecraft client, IntPredicate sendRequest) {
        updateViewContext(client, sendRequest);
        if (!zoomKeyMigrated) {
            IsometricConfig.get().migrateZoomKey(client.options, ZOOM_KEY);
            zoomKeyMigrated = true;
        }
        while (ZOOM_KEY.consumeClick()) {
            // Zoom only uses the held state when scrolling.
        }
        if (client.player == null || client.screen != null || client.getOverlay() != null) {
            handleRotationInput(false);
            return;
        }

        boolean wasActive = isActive();
        while (TOGGLE_KEY.consumeClick()) {
            if (isActive()) {
                setActive(client, false);
            } else if (pendingRequestId == 0) {
                requestView(client, sendRequest);
            }
        }
        handleRotationInput(controlsPlayerLook(client) && client.isWindowActive());

        if (wasActive || isActive()) {
            while (client.options.keyTogglePerspective.consumeClick()) {
                // Discard queued presses before vanilla handles the perspective key this tick.
            }
        }
    }

    private static void handleRotationInput(boolean canRotate) {
        boolean rotateLeft = consumeRotationPress(ROTATE_LEFT_KEY, rotateLeftWasDown) && canRotate;
        boolean rotateRight = consumeRotationPress(ROTATE_RIGHT_KEY, rotateRightWasDown) && canRotate;
        if (rotateLeft) {
            ORBIT.queueTurn(true);
        }
        if (rotateRight) {
            ORBIT.queueTurn(false);
        }
        rotateLeftWasDown = ROTATE_LEFT_KEY.isDown();
        rotateRightWasDown = ROTATE_RIGHT_KEY.isDown();
        if (rotateLeft || rotateRight) {
            IsometricConfig.get().setCameraRotation(ORBIT.selectedQuarterTurns());
        }
    }

    private static boolean consumeRotationPress(KeyMapping key, boolean wasDown) {
        boolean clicked = key.consumeClick();
        while (key.consumeClick()) {
            // Repeats share the same click counter as the initial press.
        }
        return clicked && !wasDown;
    }

    private static void setActive(Minecraft client, boolean enabled) {
        if (isActive() == enabled) {
            return;
        }
        CameraType currentCameraType = client.options.getCameraType();
        CameraType nextCameraType;
        if (enabled) {
            previousCameraType = currentCameraType;
            nextCameraType = CameraType.THIRD_PERSON_BACK;
        } else {
            nextCameraType = previousCameraType;
            previousCameraType = null;
        }

        ORBIT.reset(IsometricConfig.get().cameraQuarterTurns());
        ZOOM.reset();
        requestScreenZoomUpdate();
        renderedLevel.clear();
        client.options.setCameraType(nextCameraType);
        if (currentCameraType.isFirstPerson() != nextCameraType.isFirstPerson()) {
            client.gameRenderer.checkEntityPostEffect(nextCameraType.isFirstPerson() ? client.getCameraEntity() : null);
        }
        client.levelRenderer.needsUpdate();
    }

    public static void captureView(ClientLevel level, Camera camera) {
        // Input ticks reuse the world projection currently visible to the player.
        if (renderedLevel.get() != level) {
            renderedLevel = new WeakReference<>(level);
        }
        renderedCameraPosition = camera.position();
        clipToCameraRelative = camera.getViewRotationProjectionMatrix(new Matrix4f())
                .translateLocal(0.0F, VERTICAL_OFFSET, 0.0F).invert();
    }

    public static HitResult aimAtCursor(Minecraft client, float partialTick) {
        cursorBlockTarget = null;
        cursorBlockOccluded = false;
        cursorEntityTarget.clear();
        LocalPlayer player = client.player;
        if (player == null || client.level == null || client.level != renderedLevel.get() || client.screen != null
                || client.getOverlay() != null || !client.isWindowActive()) {
            return null;
        }

        Window window = client.getWindow();
        int width = window.getScreenWidth();
        int height = window.getScreenHeight();
        double x = client.mouseHandler.xpos();
        double y = client.mouseHandler.ypos();
        if (width <= 0 || height <= 0 || x < 0 || y < 0 || x >= width || y >= height) {
            return null;
        }

        float cursorX = (float)(2.0 * x / width - 1.0);
        float cursorY = (float)(1.0 - 2.0 * y / height);
        float nearDepth = RenderSystem.getDevice().isZZeroToOne() ? 0.0F : -1.0F;
        Vector3f near = clipToCameraRelative.transformProject(cursorX, cursorY, nearDepth, new Vector3f());
        Vector3f far = clipToCameraRelative.transformProject(cursorX, cursorY, 1.0F, new Vector3f());
        if (!near.isFinite() || !far.isFinite()) {
            return null;
        }

        Vec3 start = renderedCameraPosition.add(near.x, near.y, near.z);
        Vec3 end = renderedCameraPosition.add(far.x, far.y, far.z);
        HitResult target = trace(client.level, player, start, end, partialTick);
        Vec3 eye = player.getEyePosition(partialTick);
        if (target instanceof BlockHitResult block && block.getType() == HitResult.Type.BLOCK) {
            cursorBlockTarget = block;
            BlockHitResult eyeHit = client.level.clip(new ClipContext(
                    eye, block.getLocation(), ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player
            ));
            cursorBlockOccluded = eyeHit.getType() == HitResult.Type.BLOCK && !isSameBlock(block, eyeHit);
            if (cursorBlockOccluded) {
                return null;
            }
        } else if (target instanceof EntityHitResult entity) {
            cursorEntityTarget = new WeakReference<>(entity.getEntity());
        }
        lookAt(player, target.getLocation().subtract(eye));
        return target;
    }

    public static BlockHitResult getCursorBlockTarget(Minecraft client) {
        return hasCursorOutlineView(client) ? cursorBlockTarget : null;
    }

    public static boolean isCursorBlockOccluded() {
        return cursorBlockOccluded;
    }

    public static boolean isCursorEntity(Minecraft client, Entity entity) {
        Entity target = cursorEntityTarget.get();
        return target != null && target.is(entity) && hasCursorOutlineView(client);
    }

    private static boolean hasCursorOutlineView(Minecraft client) {
        return controlsPlayerLook(client) && renderedLevel.get() == client.level && !client.gameRenderer.getMainCamera().isPanoramicMode();
    }

    public static boolean isSameBlock(BlockHitResult block, HitResult hit) {
        return hit instanceof BlockHitResult other && other.getType() == HitResult.Type.BLOCK
                && block.getBlockPos().equals(other.getBlockPos());
    }

    public static HitResult keepCursorTarget(Player player, HitResult target, HitResult playerHit) {
        // The eye ray enforces reach and line of sight. An intervening target must not replace the cursor target.
        if (playerHit.getType() == HitResult.Type.MISS) {
            return playerHit;
        }
        if (target != null && target.getType() == playerHit.getType()) {
            if (target instanceof BlockHitResult block && isSameBlock(block, playerHit)) {
                return playerHit;
            }
            if (target instanceof EntityHitResult entity && playerHit instanceof EntityHitResult reachableEntity
                    && entity.getEntity() == reachableEntity.getEntity()) {
                return reachableEntity;
            }
        }
        Vec3 location = playerHit.getLocation();
        return BlockHitResult.miss(location, player.getDirection(), BlockPos.containing(location));
    }

    private static HitResult trace(Level level, Player player, Vec3 start, Vec3 end, float partialTick) {
        BlockHitResult block = level.clip(new ClipContext(start, end, ClipContext.Block.OUTLINE, ClipContext.Fluid.ANY, player));
        Vec3 blockHit = block.getLocation();
        HitResult closestHit = block;
        double closestDistance = start.distanceToSqr(blockHit);
        AABB searchBounds = new AABB(start, blockHit).inflate(1.0);
        for (Entity entity : level.getEntities(player, searchBounds, candidate ->
                !candidate.isSpectator() && !candidate.isInvisibleTo(player))) {
            AABB bounds = entity.getBoundingBox().move(
                    Mth.lerp(partialTick, entity.xOld, entity.getX()) - entity.getX(),
                    Mth.lerp(partialTick, entity.yOld, entity.getY()) - entity.getY(),
                    Mth.lerp(partialTick, entity.zOld, entity.getZ()) - entity.getZ()
            );
            if (bounds.contains(start)) {
                return new EntityHitResult(entity, start);
            }

            Optional<Vec3> entityHit = bounds.clip(start, blockHit);
            if (entityHit.isPresent()) {
                Vec3 hit = entityHit.get();
                double distance = start.distanceToSqr(hit);
                if (distance < closestDistance) {
                    closestHit = new EntityHitResult(entity, hit);
                    closestDistance = distance;
                }
            }
        }
        return closestHit;
    }

    private static void lookAt(LocalPlayer player, Vec3 direction) {
        if (direction.lengthSqr() < 1.0E-6) {
            return;
        }

        float yaw = (float)Math.toDegrees(Math.atan2(-direction.x, direction.z));
        float pitch = (float)Math.toDegrees(Math.atan2(-direction.y, direction.horizontalDistance()));
        player.setYRot(yaw);
        player.setXRot(pitch);
        player.setYHeadRot(yaw);
        player.yRotO = yaw;
        player.xRotO = pitch;
        player.yHeadRotO = yaw;
    }
}

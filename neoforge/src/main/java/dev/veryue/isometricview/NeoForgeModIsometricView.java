package dev.veryue.isometricview;

import dev.veryue.isometricview.config.NeoForgeServerCameraConfig;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.NetworkRegistry;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

@Mod("isometricvues")
public class NeoForgeModIsometricView extends ModIsometricView {
    private final NeoForgeServerCameraConfig config = new NeoForgeServerCameraConfig();
    private final ServerCameraController camera = new ServerCameraController(config, this::sendView);

    public NeoForgeModIsometricView(IEventBus modBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.SERVER, config.spec());
        modBus.addListener(this::registerPayloads);
        modBus.addListener(this::reloadConfig);
        NeoForge.EVENT_BUS.addListener(this::registerCommands);
        if (FMLEnvironment.dist == Dist.CLIENT) {
            NeoForgeClientCamera.registerEvents(modBus);
        }
    }

    private void registerPayloads(RegisterPayloadHandlersEvent event) {
        event.registrar("1").optional()
                .playToServer(CameraViewRequestPayload.TYPE, CameraViewRequestPayload.CODEC,
                        (payload, context) -> camera.handleRequest((ServerPlayer) context.player(), payload))
                .playToClient(CameraViewStatePayload.TYPE, CameraViewStatePayload.CODEC,
                        (payload, context) -> NeoForgeClientCamera.applyServerView(payload, context));
    }

    private void registerCommands(RegisterCommandsEvent event) {
        CameraPolicyCommands.register(event.getDispatcher(), config, camera);
    }

    private void reloadConfig(ModConfigEvent.Reloading event) {
        if (event.getConfig().getSpec() != config.spec()) {
            return;
        }
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        // Command saves already sync on the server thread; file watcher callbacks run off-thread.
        if (server != null && !server.isSameThread()) {
            server.execute(() -> {
                if (config.spec().isLoaded()) {
                    camera.disableDisallowedViews(server);
                }
            });
        }
    }

    private boolean sendView(ServerPlayer player, CameraViewStatePayload payload) {
        if (!NetworkRegistry.hasChannel(player.connection, CameraViewStatePayload.TYPE.id())) {
            return false;
        }
        PacketDistributor.sendToPlayer(player, payload);
        return true;
    }
}

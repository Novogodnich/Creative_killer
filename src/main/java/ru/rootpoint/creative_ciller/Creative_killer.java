package ru.rootpoint.creative_ciller;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import me.lucko.fabric.api.permissions.v0.Permissions;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.metadata.ModMetadata;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import org.jspecify.annotations.NonNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

public class Creative_killer implements ModInitializer {
    public static Config config;
    protected static Logger logger = LoggerFactory.getLogger("creative_killer");
    public static final ModMetadata metadata = FabricLoader.getInstance().getModContainer("creative_killer").get().getMetadata();

    @Override
    public void onInitialize() {
        Path configPath = FabricLoader.getInstance().getConfigDir().resolve("creative_killer.json");
        if (configPath.toFile().exists()) {
            final ObjectMapper mapper = new ObjectMapper();
            try {
                config = mapper.readValue(configPath.toFile(), Config.class);
            } catch (IOException e) {
                config = new Config(false, true);
                logger.error("Error reading config file. Using default values.", e);
            }
        }
        else {
            config = new Config(false, true);
            logger.warn("Config file not found. Using default values.");
        }

        AttackEntityCallback.EVENT.register((player, world, hand, entity, ignored) -> {
            if (config.activeAllMode()) {
                final CompletableFuture<Boolean> canKill = hasPermission((ServerPlayer) player, "creative_killer.killWithAnyItem");
                if (!world.isClientSide() && entity instanceof net.minecraft.world.entity.LivingEntity target) {
                    if (!config.permissionsForOpsNeeded()) {
                        MinecraftServer server;
                        if (world instanceof net.minecraft.server.level.ServerLevel serverLevel) {
                            server = serverLevel.getServer();
                        } else throw new RuntimeException();

                        if (server.getPlayerList().isOp(player.nameAndId()) || canKill.join()) {

                            if (target instanceof net.minecraft.world.entity.player.Player targetPlayer) {
                                targetPlayer.kill(serverLevel);
                                targetPlayer.discard();
                                logger.info("{} killed {} without Creative Killer", player.getName(), targetPlayer.getName());
                                return InteractionResult.SUCCESS;
                            } else {
                                target.kill(serverLevel);
                                logger.info("{} killed entity {} without Creative Killer", player.getName(), target.getName());
                                return InteractionResult.SUCCESS;
                            }
                        } else logger.info("{} does not have rights to kill {} without Creative Killer", player.getName(), target.getName());
                    }
                    else {
                        if (!(world instanceof ServerLevel serverLevel)) throw new RuntimeException();

                        if (canKill.join()) {

                            if (target instanceof net.minecraft.world.entity.player.Player targetPlayer) {
                                targetPlayer.kill(serverLevel);
                                targetPlayer.discard();
                                logger.info("{} killed {} without Creative Killer", player.getName(), targetPlayer.getName());
                                return InteractionResult.SUCCESS;
                            } else {
                                target.kill(serverLevel);
                                logger.info("{} killed entity {} without Creative Killer", player.getName(), target.getName());
                                return InteractionResult.SUCCESS;
                            }
                        } else logger.info("{} does not have rights to kill {} without Creative Killer", player.getName(), target.getName());
                    }
                }
            }

            if (!world.isClientSide() && entity instanceof net.minecraft.world.entity.LivingEntity target) {
                net.minecraft.world.item.ItemStack stack = player.getItemInHand(hand);

                if (stack.getItem().equals(net.minecraft.world.item.Items.NETHERITE_SWORD)) {
                    var customName = stack.get(DataComponents.CUSTOM_NAME);

                    if (customName != null && "Creative Killer".equals(customName.getString())) {
                        final CompletableFuture<Boolean> canKillAll = hasPermission((ServerPlayer) player, "creative-killer.kill");
                        final CompletableFuture<Boolean> canKillPlayer = hasPermission((ServerPlayer) player, "creative-killer.kill.player");
                        final CompletableFuture<Boolean> canKillMob = hasPermission((ServerPlayer) player, "creative-killer.kill.mob");

                        if (target instanceof net.minecraft.world.entity.player.Player targetPlayer) {
                            MinecraftServer server;

                            if (world instanceof net.minecraft.server.level.ServerLevel serverLevel) {
                                server = serverLevel.getServer();
                            } else throw new RuntimeException();

                            if (server.getPlayerList().isOp(player.nameAndId()) || canKillAll.join() || canKillPlayer.join()) {
                                targetPlayer.kill(serverLevel);
                                targetPlayer.discard();
                                logger.info("{} killed {} with Creative Killer", player.getName(), targetPlayer.getName());
                                return InteractionResult.SUCCESS;
                            } else logger.info("{} does not have rights to kill {} with Creative Killer", player.getName(), targetPlayer.getName());
                        }
                        else {
                            if (world instanceof net.minecraft.server.level.ServerLevel serverLevel) {
                                MinecraftServer server = serverLevel.getServer();
                                if (server.getPlayerList().isOp(player.nameAndId()) || canKillAll.join() || canKillMob.join()) {
                                    target.kill(serverLevel);
                                    logger.info("{} killed entity {} with Creative Killer", player.getName(), target.getName());
                                    return InteractionResult.SUCCESS;
                                } else logger.info("{} does not have rights to kill entity {} with Creative Killer", player.getName(), target.getName());
                            }
                        }
                    }
                }
            }
            return InteractionResult.PASS;
        });

        try (final HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build()) {
            final HttpRequest request = HttpRequest.newBuilder().GET().uri(URI.create("https://root-point.ru/api/latest-version?mod=CK")).build();
            final var response = client.send(request, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() != 200) {
                logger.error("Error getting latest version: Wrong response code({})", response.statusCode());
            } else {
                final ObjectMapper mapper = new ObjectMapper();
                Map<String, String> latestVersions = mapper.readValue(response.body(), new TypeReference<>() {});

                final String expectedVersion = FabricLoader.getInstance().getModContainer("minecraft").map(container -> container.getMetadata().getVersion().getFriendlyString()).orElse("unknown");

                String latest = latestVersions.get(expectedVersion);
                if (latest != null && !latest.equals(metadata.getVersion().getFriendlyString())) {
                    logger.warn("Not latest version of creative killer. Latest: {}, current: {}. Download: https://github.com/Novogodnich/Creative_killer/releases", latest, metadata.getVersion().getFriendlyString());
                }
            }
        } catch (IOException | InterruptedException e) {
            logger.error("Error getting latest version: {}", e.getMessage(), e);
        }
    }

    public CompletableFuture<Boolean> hasPermission(@NonNull ServerPlayer player, String permission) {
        return Permissions.check(player.getGameProfile(), permission, false);
    }
}

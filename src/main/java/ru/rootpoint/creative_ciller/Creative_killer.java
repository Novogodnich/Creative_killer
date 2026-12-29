package ru.rootpoint.creative_ciller;

import com.google.gson.*;
import com.google.gson.reflect.TypeToken;
import com.mojang.brigadier.Command;
import me.lucko.fabric.api.permissions.v0.Permissions;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.permission.v1.PermissionPredicates;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.metadata.ModMetadata;
import net.minecraft.commands.Commands;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.Reader;
import java.lang.reflect.Type;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

public class Creative_killer implements ModInitializer {
    public static Config config;
    protected final Gson gson = new Gson();
    protected static Logger logger = LoggerFactory.getLogger("creative_killer");
    public static final ModMetadata metadata = FabricLoader.getInstance().getModContainer("creative_killer").orElseThrow(IllegalStateException::new).getMetadata();

    @Override
    public void onInitialize() {
        Path configPath = FabricLoader.getInstance().getConfigDir().resolve("creative_killer.json");
        if (Files.exists(configPath)) {
            try (Reader reader = Files.newBufferedReader(configPath)) {
                config = gson.fromJson(reader, Config.class);
                if (config == null) {
                    config = new Config(false, Set.of(OperationType.KILL_ANY_ITEM));
                    logger.warn("Config file is empty. Using default values.");
                }
            } catch (IOException | JsonParseException e) {
                config = new Config(false, Set.of(OperationType.KILL_ANY_ITEM));
                logger.error("Error reading config file. Using default values.", e);
            }
        } else {
            config = new Config(false, Set.of(OperationType.KILL_ANY_ITEM));
            logger.warn("Config file not found. Using default values.");
        }

        AttackEntityCallback.EVENT.register((player, world, hand, entity, ignored) -> {
            if (!world.isClientSide() && entity instanceof LivingEntity target) {
                if (config.activeAllMode()) {
                    final CompletableFuture<Boolean> canKill = hasPermission((ServerPlayer) player, "creative-killer.kill.withAnyItem");
                    if (!config.permissionsForOpsNeededCategories().contains(OperationType.KILL_ANY_ITEM)) {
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
                    } else {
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
                ItemStack stack = player.getItemInHand(hand);

                if (stack.getItem().equals(Items.NETHERITE_SWORD)) {
                    var customName = stack.get(DataComponents.CUSTOM_NAME);

                    if (customName != null && "Creative Killer".equals(customName.getString())) {
                        final CompletableFuture<Boolean> canKillAll = hasPermission((ServerPlayer) player, "creative-killer.kill");
                        final CompletableFuture<Boolean> canKillPlayer = hasPermission((ServerPlayer) player, "creative-killer.kill.player");
                        final CompletableFuture<Boolean> canKillMob = hasPermission((ServerPlayer) player, "creative-killer.kill.mob");

                        if (target instanceof Player targetPlayer) {
                            MinecraftServer server;

                            if (world instanceof ServerLevel serverLevel) {
                                server = serverLevel.getServer();
                            } else throw new RuntimeException();

                            if ((server.getPlayerList().isOp(player.nameAndId()) && !config.permissionsForOpsNeededCategories().contains(OperationType.KILL_PLAYER) && !config.permissionsForOpsNeededCategories().contains(OperationType.KILL_ALL)) || canKillAll.join() || canKillPlayer.join()) {
                                targetPlayer.kill(serverLevel);
                                targetPlayer.discard();
                                logger.info("{} killed {} with Creative Killer", player.getName(), targetPlayer.getName());
                                return InteractionResult.SUCCESS;
                            } else logger.info("{} does not have rights to kill {} with Creative Killer", player.getName(), targetPlayer.getName());
                        }
                        else {
                            if (world instanceof ServerLevel serverLevel) {
                                MinecraftServer server = serverLevel.getServer();
                                if ((server.getPlayerList().isOp(player.nameAndId()) && !config.permissionsForOpsNeededCategories().contains(OperationType.KILL_MOB) && !config.permissionsForOpsNeededCategories().contains(OperationType.KILL_ALL)) || canKillAll.join() || canKillMob.join()) {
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

        CommandRegistrationCallback.EVENT.register((dispatcher, _, _) -> dispatcher.register(
                Commands.literal("ck")
                        /*.requires(source -> {
                            if (source.getPlayer() == null) return false;
                            final CompletableFuture<Boolean> hasPermission = hasPermission(source.getPlayer(), "creative-killer.getCK");
                            if (!config.permissionsForOpsNeededCategories().contains(OperationType.GET_CK) && source.getLevel().getServer().getPlayerList().isOp(source.getPlayer().nameAndId())) return true;
                            else return hasPermission.join();
                        })*/
                        .requires(PermissionPredicates.require(
                                Identifier.fromNamespaceAndPath("creative-killer", "get_ck"),
                                true))
                        .executes((context) -> {
                            if (context.getSource().getPlayer() == null) {
                                context.getSource().sendFailure(Component.literal("Player is null"));
                                return 0;
                            }
                            if (!(!config.permissionsForOpsNeededCategories().contains(OperationType.GET_CK) && context.getSource().getLevel().getServer().getPlayerList().isOp(context.getSource().getPlayer().nameAndId()) && !hasPermission(context.getSource().getPlayer(), "creative-killer.getck").join())) {
                                context.getSource().sendFailure(Component.literal("You do not have permission to perform this command"));
                                return 0;
                            }
                            else if (!context.getSource().getPlayer().isAlive()) {
                                context.getSource().sendFailure(Component.literal("Player died"));
                                return 0;
                            }
                            else {
                                ServerPlayer player = context.getSource().getPlayer();
                                ItemStack stack = new ItemStack(Items.NETHERITE_SWORD, 1);
                                stack.set(DataComponents.CUSTOM_NAME, Component.literal("Creative Killer"));
                                player.getInventory().add(stack);
                                logger.info("{} got Creative Killer", player.getName().getString());
                                context.getSource().sendSuccess(() -> Component.literal("Given Creative Killer"), false);
                                return Command.SINGLE_SUCCESS;
                            }
                        })
        ));

        try (final HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build()) {
            final String latest = getLatestVersion(client);

            if (latest != null && !latest.equals(metadata.getVersion().getFriendlyString())) {
                logger.warn("Not latest version of creative killer. Latest: {}, current: {}. Download from https://github.com/Novogodnich/Creative_killer/releases", latest, metadata.getVersion().getFriendlyString());
            }
        } catch (IOException e) {
            logger.error("Error getting latest version: {}", e.getMessage(), e);
        } catch (InterruptedException e) {
            logger.error("Interrupted: {}", e.getMessage(), e);
            Thread.currentThread().interrupt();
        }

    }

    public final CompletableFuture<Boolean> hasPermission(@NonNull ServerPlayer player, String permission) {
        return Permissions.check(player.getGameProfile(), permission, false);
    }

    protected final String getLatestVersion(@Nullable HttpClient client) throws IOException, InterruptedException {
        if (client == null) client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
        final HttpRequest request = HttpRequest.newBuilder().GET().uri(URI.create("https://root-point.ru/api/latest-version?mod=CK")).build();
        final var response = client.send(request, HttpResponse.BodyHandlers.ofString());

        if (response.statusCode() != 200) {
            throw new IOException("Wrong response code(" + response.statusCode() + ")");
        } else {
            Type mapType = new TypeToken<Map<String, String>>() {}.getType();
            Map<String, String> latestVersions = gson.fromJson(response.body(), mapType);

            final String expectedVersion = FabricLoader.getInstance().getModContainer("minecraft").map(container -> container.getMetadata().getVersion().getFriendlyString()).orElse("unknown");

            return latestVersions.get(expectedVersion);
        }
    }

}

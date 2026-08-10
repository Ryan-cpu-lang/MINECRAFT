package com.ryancmdzh;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.MinecraftServer;
import net.minecraft.text.LiteralText;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.util.Map;

public class CommandZhMod implements ModInitializer {
    public static final String MOD_ID = "commandzh";
    private final Gson gson = new Gson();

    @Override
    public void onInitialize() {
        // 注册命令时读取映射表并为每个中文别名注册命令
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            Map<String, String> mapping = loadMapping();
            if (mapping == null) return;

            mapping.forEach((zh, target) -> {
                try {
                    dispatcher.register(
                        CommandManager.literal(zh)
                            .then(CommandManager.argument("args", StringArgumentType.greedyString())
                                .executes(ctx -> {
                                    String args = StringArgumentType.getString(ctx, "args");
                                    return executeTarget(ctx.getSource(), target, args);
                                })
                            )
                            .executes(ctx -> executeTarget(ctx.getSource(), target, ""))
                    );
                } catch (Exception e) {
                    System.err.println("Failed to register alias: " + zh + " -> " + target);
                    e.printStackTrace();
                }
            });
        });
        System.out.println("CommandZH: initialized");
    }

    private int executeTarget(ServerCommandSource source, String target, String args) {
        MinecraftServer server = source.getServer();
        String cmd = target + (args == null || args.isEmpty() ? "" : " " + args);

        try {
            // 尝试常见的命令执行方法（兼容不同版本）
            try {
                server.getCommandManager().executeWithPrefix(source, cmd);
            } catch (NoSuchMethodError | NoClassDefFoundError ex) {
                server.getCommandManager().execute(source, cmd);
            }
            return 1;
        } catch (Throwable t) {
            source.sendFeedback(new LiteralText("指令执行失败: " + t.getMessage()), false);
            t.printStackTrace();
            return 0;
        }
    }

    private Map<String, String> loadMapping() {
        try (InputStream in = getClass().getResourceAsStream("/commands_zh.json")) {
            if (in == null) {
                System.err.println("commands_zh.json not found in resources.");
                return null;
            }
            Type type = new TypeToken<Map<String, String>>(){}.getType();
            return gson.fromJson(new InputStreamReader(in, StandardCharsets.UTF_8), type);
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }
}

package sk.donuthelper;

import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

public class DonutHelperClient implements ClientModInitializer {
    public static KeyBinding OPEN;

    @Override
    public void onInitializeClient() {
        Config.load();
        PayNotifier.compile();

        OPEN = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.donuthelper.open", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT,
                KeyBinding.Category.create(Identifier.of("donuthelper", "main"))));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (OPEN.wasPressed()) {
                if (client.currentScreen == null) {
                    Config.refreshDonors();
                    client.setScreen(new DonutScreen());
                }
            }
        });

        // incoming /pay messages (system messages + player chat style)
        ClientReceiveMessageEvents.GAME.register((msg, overlay) -> { if (!overlay) PayNotifier.handle(msg.getString()); });
        ClientReceiveMessageEvents.CHAT.register((msg, signed, sender, params, ts) -> PayNotifier.handle(msg.getString()));

        HudElementRegistry.addLast(Identifier.of("donuthelper", "pay_notifications"), PayNotifier::render);

        // /donuthelper test 1m  -> preview the animation without anyone paying you
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
                dispatcher.register(ClientCommandManager.literal("donuthelper")
                        .then(ClientCommandManager.literal("test")
                                .then(ClientCommandManager.argument("amount", StringArgumentType.word())
                                        .executes(ctx -> {
                                            try {
                                                PayNotifier.push("TestPlayer",
                                                        Money.parseShort(StringArgumentType.getString(ctx, "amount")));
                                            } catch (NumberFormatException e) {
                                                ctx.getSource().sendFeedback(Text.literal("Use e.g. 500k, 1m, 1b"));
                                            }
                                            return 1;
                                        })))));
    }
}

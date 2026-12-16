package de.snow.tripletap;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.EndCrystalEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.text.Text;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

public final class TripleTapClient implements ClientModInitializer {
    public static final String MOD_ID = "tripletap";
    private static KeyBinding openMenu;
    private static KeyBinding armModule;

    @Override
    public void onInitializeClient() {
        TripleTapConfig.load();
        openMenu = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.tripletap.open_menu", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT,
                KeyBinding.Category.MISC));
        armModule = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.tripletap.arm", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_LEFT_ALT,
                KeyBinding.Category.MISC));
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            if (world.isClient() && player == net.minecraft.client.MinecraftClient.getInstance().player
                    && entity instanceof LivingEntity living) {
                TripleTapController.captureTarget(net.minecraft.client.MinecraftClient.getInstance(), living);
            } else if (world.isClient() && player == net.minecraft.client.MinecraftClient.getInstance().player
                    && entity instanceof EndCrystalEntity crystal) {
                TripleTapCrystalController.onManualAttack(net.minecraft.client.MinecraftClient.getInstance(),
                        crystal, TripleTapController.target(), TripleTapConfig.data);
            }
            return ActionResult.PASS;
        });
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            TripleTapController.tick(client);
            while (openMenu.wasPressed()) {
                if (client.currentScreen == null) client.setScreen(new TripleTapScreen());
            }
            while (armModule.wasPressed()) {
                TripleTapController.toggleArmed();
                // Give immediate in-game feedback; arming alone does not select a target.
                if (client.player != null) {
                    boolean armed = TripleTapController.isArmed();
                    client.player.sendMessage(Text.literal(armed
                            ? "[TripleTap] ARMED — left-click a living target to lock it."
                            : "[TripleTap] DISARMED"), true);
                }
            }
        });
    }
}

package vaultodds;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import java.util.function.Supplier;

final class SettingsScreen extends Screen {
    private final KeyMapping showKey, menuKey;
    private KeyMapping waiting;   // the key being changed, if any
    private Button waitingButton;

    SettingsScreen(KeyMapping showKey, KeyMapping menuKey) {
        super(Component.literal("Vault Odds settings"));
        this.showKey = showKey;
        this.menuKey = menuKey;
    }

    @Override
    protected void init() {
        add(0, () -> "Show: " + Config.SHOW[Config.show], () -> Config.show = (Config.show + 1) % 3);
        add(1, () -> "Panel: " + onOff(Config.enabled), () -> Config.enabled = !Config.enabled);
        add(2, () -> "Size: " + Config.SIZE[Config.size], () -> Config.size = (Config.size + 1) % 3);
        add(3, () -> "Background: " + Config.BACK[Config.back], () -> Config.back = (Config.back + 1) % 3);
        add(4, () -> "Decorations: " + onOff(Config.decorations), () -> Config.decorations = !Config.decorations);
        add(5, () -> "Animations: " + onOff(Config.animations), () -> Config.animations = !Config.animations);
        add(6, () -> "Spawn egg icon: " + onOff(Config.egg), () -> Config.egg = !Config.egg);
        add(7, () -> Config.activation == 0 ? "Mode: toggle" : "Mode: hold key",
                () -> Config.activation = (Config.activation + 1) % 2);
        addKey(8, "Panel key", showKey);
        addKey(9, "Menu key", menuKey);
        addRenderableWidget(Button.builder(Component.literal("Done"), b -> minecraft.gui.setScreen(null))
                .bounds(width / 2 - 75, 30 + 5 * 24 + 6, 150, 20).build());
    }

    private static String onOff(boolean on) {
        return on ? "On" : "Off";
    }

    private Button place(int slot, String label, Button.OnPress press) {
        return addRenderableWidget(Button.builder(Component.literal(label), press)
                .bounds(width / 2 - 154 + slot % 2 * 158, 30 + slot / 2 * 24, 150, 20).build());
    }

    private void add(int slot, Supplier<String> label, Runnable change) {
        place(slot, label.get(), button -> {
            change.run();
            Config.save();
            button.setMessage(Component.literal(label.get()));
        });
    }

    private void addKey(int slot, String name, KeyMapping mapping) {
        place(slot, name + ": " + mapping.getTranslatedKeyMessage().getString(), button -> {
            waiting = mapping;
            waitingButton = button;
            button.setMessage(Component.literal(name + ": press a key"));
        });
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (waiting == null) return super.keyPressed(event);
        if (event.key() != InputConstants.KEY_ESCAPE) {   // Escape keeps the old key
            waiting.setKey(InputConstants.getKey(event));
            KeyMapping.resetMapping();
            minecraft.options.save();
        }
        String name = waiting == showKey ? "Panel key" : "Menu key";
        waitingButton.setMessage(Component.literal(name + ": " + waiting.getTranslatedKeyMessage().getString()));
        waiting = null;
        return true;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        super.extractRenderState(g, mouseX, mouseY, delta);
        g.text(font, title, (width - font.width(title)) / 2, 14, 0xFFFFFFFF, true);
    }
}

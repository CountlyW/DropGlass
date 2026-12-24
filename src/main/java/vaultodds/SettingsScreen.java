package vaultodds;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import java.util.function.Supplier;

final class SettingsScreen extends Screen {
    SettingsScreen() {
        super(Component.literal("Vault Odds settings"));
    }

    @Override
    protected void init() {
        add(0, () -> "Show for: " + Config.SHOW[Config.show], () -> Config.show = (Config.show + 1) % 3);
        add(1, () -> Config.ACTIVATION[Config.activation], () -> Config.activation = (Config.activation + 1) % 2);
        add(2, () -> "Panel: " + onOff(Config.enabled), () -> Config.enabled = !Config.enabled);
        add(3, () -> "Size: " + Config.SIZE[Config.size], () -> Config.size = (Config.size + 1) % 3);
        add(4, () -> "Background: " + Config.BACK[Config.back], () -> Config.back = (Config.back + 1) % 3);
        add(5, () -> "Decorations: " + onOff(Config.decorations), () -> Config.decorations = !Config.decorations);
        add(6, () -> "Animations: " + onOff(Config.animations), () -> Config.animations = !Config.animations);
        add(7, () -> "Spawn egg icon: " + onOff(Config.egg), () -> Config.egg = !Config.egg);
    }

    private static String onOff(boolean on) {
        return on ? "On" : "Off";
    }

    private void add(int row, Supplier<String> label, Runnable change) {
        addRenderableWidget(Button.builder(Component.literal(label.get()), button -> {
            change.run();
            Config.save();
            button.setMessage(Component.literal(label.get()));
        }).bounds(width / 2 - 110, 30 + row * 23, 220, 20).build());
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        super.extractRenderState(g, mouseX, mouseY, delta);
        g.text(font, title, (width - font.width(title)) / 2, 14, 0xFFFFFFFF, true);
    }
}

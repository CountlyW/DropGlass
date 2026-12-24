package vaultodds;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import java.util.function.Supplier;

final class SettingsScreen extends Screen {
    SettingsScreen() {
        super(Component.literal("Dropglass settings"));
    }

    @Override
    protected void init() {
        add(0, () -> "Show: " + Config.SHOW[Config.show], () -> Config.show = (Config.show + 1) % 3);
        add(1, () -> Config.activation == 0 ? "Mode: toggle" : "Mode: hold key",
                () -> Config.activation = (Config.activation + 1) % 2);
        add(2, () -> "Size: " + Config.SIZE[Config.size], () -> Config.size = (Config.size + 1) % 3);
        add(3, () -> "Animations: " + onOff(Config.animations), () -> Config.animations = !Config.animations);
        add(4, () -> "Decorations: " + onOff(Config.decorations), () -> Config.decorations = !Config.decorations);
        add(5, () -> "Spawn egg icon: " + onOff(Config.egg), () -> Config.egg = !Config.egg);
        add(6, () -> "\u00a7lBold\u00a7r text: " + onOff(Config.bold), () -> Config.bold = !Config.bold);
        add(7, () -> "\u00a7oItalic\u00a7r text: " + onOff(Config.italic), () -> Config.italic = !Config.italic);
        addRenderableWidget(Button.builder(Component.literal("Done"), b -> minecraft.gui.setScreen(null))
                .bounds(width / 2 - 75, 30 + 4 * 24 + 6, 150, 20).build());
    }

    private static String onOff(boolean on) {
        return on ? "On" : "Off";
    }

    private void add(int slot, Supplier<String> label, Runnable change) {
        addRenderableWidget(Button.builder(Component.literal(label.get()), button -> {
            change.run();
            Config.save();
            button.setMessage(Component.literal(label.get()));
        }).bounds(width / 2 - 154 + slot % 2 * 158, 30 + slot / 2 * 24, 150, 20).build());
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        super.extractRenderState(g, mouseX, mouseY, delta);
        g.text(font, title, (width - font.width(title)) / 2, 14, 0xFFFFFFFF, true);
        String credit = "made by CountlyW\u2122";
        g.pose().pushMatrix();
        g.pose().translate(width / 2f, height - 12);
        g.pose().scale(0.75f, 0.75f);
        g.text(font, credit, -font.width(credit) / 2, 0, 0xFFA0A0A0, true);
        g.pose().popMatrix();
    }
}

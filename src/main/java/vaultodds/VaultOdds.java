package vaultodds;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.VaultBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class VaultOdds implements ClientModInitializer {
    private record Row(String item, double chance) {}

    private static final int PER_ROW = 9, HEADER = 22;
    private static final float OPEN_SECONDS = 0.3f, CLOSE_SECONDS = 0.18f;
    private final Map<String, List<Row>> cache = new HashMap<>();
    private List<Row> shown = List.of();   // these are remembered so the panel can finish closing
    private Theme theme = Theme.of("vault");
    private ItemStack icon = ItemStack.EMPTY;
    private KeyMapping showKey, menuKey;
    private long openedAt;
    private String title = "";
    private Vec3 anchor;
    private float progress;    // 0 = hidden, 1 = fully open
    private long last = System.nanoTime();

    @Override
    public void onInitializeClient() {
        Config.load();
        KeyMapping.Category category = KeyMapping.Category.register(
                Identifier.fromNamespaceAndPath("vaultodds", "main"));
        showKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.vaultodds.show",
                InputConstants.Type.KEYBOARD, InputConstants.KEY_V, category));
        menuKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.vaultodds.settings",
                InputConstants.Type.KEYBOARD, InputConstants.KEY_N, category));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (showKey.consumeClick()) {
                if (Config.activation == 0) {
                    Config.enabled = !Config.enabled;
                    Config.save();
                }
            }
            while (menuKey.consumeClick()) client.gui.setScreen(new SettingsScreen(showKey, menuKey));
        });
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("vaultodds", "panel"), this::render);
    }

    private void render(GuiGraphicsExtractor g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        long now = System.nanoTime();
        float seconds = Math.min((now - last) / 1_000_000_000f, 0.05f);
        last = now;
        if (mc.level == null || mc.player == null) {
            progress = 0;
            return;
        }

        float partial = delta.getGameTimeDeltaPartialTick(false);
        boolean looking = false;
        boolean active = Config.activation == 0 ? Config.enabled : showKey.isDown();
        if (active && Config.show != 1
                && mc.hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK) {
            BlockState state = mc.level.getBlockState(hit.getBlockPos());
            boolean vault = state.is(Blocks.VAULT);
            String path = BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
            boolean ominous = vault && state.getValue(VaultBlock.OMINOUS);
            String table = vault
                    ? "minecraft:chests/trial_chambers/reward" + (ominous ? "_ominous" : "")
                    : "minecraft:blocks/" + path;
            List<Row> rows = rows(table, !vault);
            if (!rows.isEmpty()) {
                looking = true;
                shown = rows;
                theme = Theme.of(vault ? (ominous ? "ominous_vault" : "vault") : path);
                icon = new ItemStack(state.getBlock().asItem());
                title = ominous ? "Ominous Vault" : state.getBlock().getName().getString();
                anchor = new Vec3(hit.getBlockPos().getX() + 0.5, hit.getBlockPos().getY() + 1.2,
                        hit.getBlockPos().getZ() + 0.5);
            }
        } else if (active && Config.show != 2 && mc.hitResult instanceof EntityHitResult hit) {
            Entity entity = hit.getEntity();
            String path = BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).getPath();
            boolean barter = path.equals("piglin");
            List<Row> rows = rows(barter ? "minecraft:gameplay/piglin_bartering" : "minecraft:entities/" + path, false);
            if (!rows.isEmpty()) {
                looking = true;
                shown = rows;
                theme = Theme.of(path);
                icon = new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse("minecraft:" + path + "_spawn_egg")));
                title = barter ? "Piglin bartering" : entity.getType().getDescription().getString();
                anchor = entity.getPosition(partial).add(0, entity.getBbHeight() + 0.3, 0);
            }
        }
        if (looking && progress <= 0) openedAt = now;
        progress = looking
                ? Math.min(1, progress + seconds / OPEN_SECONDS)
                : Math.max(0, progress - seconds / CLOSE_SECONDS);
        if (!Config.animations) progress = looking ? 1 : 0;
        if (progress <= 0 || anchor == null || !mc.options.getCameraType().isFirstPerson()) return;

        // Where is the point above the vault on the screen?
        Vec3 offset = anchor.subtract(mc.player.getEyePosition(partial));
        Vec3 forward = mc.player.getViewVector(partial);
        double yaw = Math.toRadians(mc.player.getViewYRot(partial));
        Vec3 side = new Vec3(-Math.cos(yaw), 0, -Math.sin(yaw));
        Vec3 up = side.cross(forward);
        double depth = offset.dot(forward);
        if (depth < 0.1) return;
        double focal = g.guiHeight() / 2.0 / Math.tan(Math.toRadians(mc.options.fov().get()) / 2);
        float screenX = (float) (g.guiWidth() / 2.0 + offset.dot(side) / depth * focal);
        float screenY = (float) (g.guiHeight() / 2.0 - offset.dot(up) / depth * focal);

        List<Row> rows = shown;
        // A few drops get wide cells with names; long lists get a compact grid.
        boolean named = rows.size() <= 3;
        int cell = named ? 64 : 30, cellHeight = named ? 42 : 32;
        int columns = Math.min(PER_ROW, rows.size());
        int lines = Math.max(1, (rows.size() + PER_ROW - 1) / PER_ROW);
        int width = Math.max(Math.max(128, columns * cell + 10), mc.font.width(title) + 24);
        int height = HEADER + lines * cellHeight + 2;
        int below = Config.egg && !icon.isEmpty() ? 36 : 14;   // room under the panel

        // Smaller when further away, and never too big for the screen.
        float size = (float) Math.max(0.55, Math.min(1, 3 / depth));
        size *= new float[]{0.75f, 1, 1.25f}[Config.size];
        size = Math.min(size, Math.min((g.guiWidth() - 24f) / width, g.guiHeight() * 0.55f / height));
        float t = progress - 1;
        float pop = !Config.animations ? 1 : looking ? 1 + 2.7f * t * t * t + 1.7f * t * t : progress * progress;

        // Keep it on screen, then bob gently like a dropped item.
        screenX = Math.max(width * size / 2 + 4, Math.min(g.guiWidth() - width * size / 2 - 4, screenX));
        screenY = Math.max((height + below + 8) * size + 4, Math.min(g.guiHeight() - 4, screenY));
        if (Config.animations) screenY += (float) Math.sin(now / 350_000_000.0) * 1.5f;

        g.pose().pushMatrix();
        g.pose().translate(screenX, screenY);
        g.pose().scale(size * pop, size * pop);
        g.pose().translate(-width / 2f, -height - below);   // grow up out of the vault
        draw(g, mc.font, rows, width, height, cell, cellHeight, named, now);
        g.pose().popMatrix();
    }

    private void draw(GuiGraphicsExtractor g, Font font, List<Row> rows, int width, int height,
                      int cell, int cellHeight, boolean named, long now) {
        int alpha = new int[]{0x80, 0xC0, 0xF8}[Config.back] << 24;
        int accent = 0xF0000000 | theme.accent();
        int glow = 0x50000000 | theme.accent();
        boolean light = theme.light();
        int ink = light ? 0xFF202020 : 0xFFFFFFFF;
        float open = Config.animations ? (now - openedAt) / 1_000_000_000f : 10;

        // Soft shadow, dark outline, shaded body and a glowing inner frame
        g.fill(3, 4, width + 3, height + 4, 0x40000000);
        g.fill(0, -1, width, height + 1, 0xE0100010);
        g.fill(-1, 0, width + 1, height, 0xE0100010);
        g.fillGradient(0, 0, width, height, alpha | theme.back(), alpha | darker(theme.back()));
        g.fill(1, 1, width - 1, 2, accent);
        g.fill(1, height - 2, width - 1, height - 1, accent);
        g.fill(1, 2, 2, height - 2, accent);
        g.fill(width - 2, 2, width - 1, height - 2, accent);
        g.fillGradient(2, 2, width - 2, HEADER - 3, glow, 0x08000000 | theme.accent());
        g.fill(8, HEADER - 3, width - 8, HEADER - 2, accent);
        for (int x : new int[]{3, width - 6}) {   // corner studs
            g.fill(x, 3, x + 3, 6, accent);
            g.fill(x, height - 6, x + 3, height - 3, accent);
        }
        g.text(font, title, (width - font.width(title)) / 2, 7, ink, !light);

        for (int i = 0; i < rows.size(); i++) {
            float age = open - 0.08f - i * 0.035f;   // slots appear one after another
            if (age < 0) continue;
            int drop = (int) (Math.max(0, 1 - age / 0.15f) * 5);
            Row row = rows.get(i);
            int inRow = Math.min(PER_ROW, rows.size() - i / PER_ROW * PER_ROW);
            int x = (width - inRow * cell) / 2 + (i % PER_ROW) * cell;   // centre short rows
            int y = HEADER + (i / PER_ROW) * cellHeight + drop;
            int slot = x + cell / 2 - 10;

            // Rarer drops get brighter colours, and the rarest ones pulse
            int rarity = row.chance() >= 0.5 ? (light ? 0xFF404040 : 0xFFE8E8E8)
                    : row.chance() >= 0.15 ? (light ? 0xFF8A5A00 : 0xFFFFFF55)
                    : row.chance() >= 0.05 ? (light ? 0xFF006A78 : 0xFF55FFFF)
                    : (light ? 0xFF8A108A : 0xFFFF77FF);
            if (row.chance() < 0.05 && Config.animations && (now / 300_000_000) % 2 == 0) {
                g.fill(slot - 1, y - 1, slot + 21, y + 21, 0x90FF77FF);
            }
            g.fill(slot, y, slot + 20, y + 20, 0xFF202020);
            g.fill(slot + 1, y + 1, slot + 20, y + 20, 0xFFE0E0E0);
            g.fill(slot + 1, y + 1, slot + 19, y + 19, 0xFF6A6A6A);
            g.fillGradient(slot + 1, y + 1, slot + 19, y + 19, glow, 0x20000000 | theme.accent());
            ItemStack stack = new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(row.item())));
            g.item(stack, slot + 2, y + 2);

            String percent = row.chance() < 0.1
                    ? String.format("%.1f%%", row.chance() * 100)
                    : String.format("%.0f%%", row.chance() * 100);
            g.text(font, percent, x + (cell - font.width(percent)) / 2, y + 22, rarity, !light);
            if (named) {
                String name = font.plainSubstrByWidth(stack.getHoverName().getString(), cell - 2);
                g.text(font, name, x + (cell - font.width(name)) / 2, y + 32, ink, !light);
            }
        }

        // A glint sweeps across the panel now and then
        if (Config.animations) {
            int shine = (int) ((open % 4) * 260) - 10;
            if (shine >= 2 && shine < width - 10) g.fill(shine, 2, shine + 6, height - 2, 0x28FFFFFF);
        }
        if (Config.decorations) theme.decorate(g, width, height);
        if (Config.egg && !icon.isEmpty()) {
            int x = width / 2 - 11, y = height + 11;   // fully below the panel
            g.fill(width / 2 - 1, height + 3, width / 2 + 1, height + 5, accent);
            g.fill(width / 2 - 1, height + 7, width / 2 + 1, height + 9, accent);
            g.fill(x - 1, y + 1, x + 23, y + 21, 0xE0100010);
            g.fill(x + 1, y - 1, x + 21, y + 23, 0xE0100010);
            g.fill(x, y, x + 22, y + 22, accent);
            g.fillGradient(x + 2, y + 2, x + 20, y + 20, 0xFF000000 | theme.back(), 0xFF000000 | darker(theme.back()));
            g.item(icon, x + 3, y + 3);
        }
    }

    private static int darker(int rgb) {
        return (rgb >> 1) & 0x7F7F7F;
    }

    /** Empty means: show no panel. Blocks only get one when something is actually down to chance. */
    private List<Row> rows(String table, boolean block) {
        return cache.computeIfAbsent(table, id -> {
            try {
                LootOdds odds = new LootOdds();
                List<Row> rows = odds.of(id).entrySet().stream()
                        .map(e -> new Row(e.getKey(), e.getValue()))
                        .sorted((a, b) -> Double.compare(b.chance(), a.chance()))
                        .toList();
                if (block && (odds.unsure || rows.stream().allMatch(r -> r.chance() > 0.999))) return List.of();
                return rows;
            } catch (Exception e) {
                System.err.println("[Vault Odds] " + id + ": " + e);
                return List.of();
            }
        });
    }
}

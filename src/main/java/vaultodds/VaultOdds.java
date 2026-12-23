package vaultodds;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.VaultBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class VaultOdds implements ClientModInitializer {
    private record Row(String item, double chance) {}

    private static final int WIDTH = 176, ROW = 20, HEADER = 24;
    private static final float OPEN_SECONDS = 0.28f, CLOSE_SECONDS = 0.18f;
    private final Map<Boolean, List<Row>> cache = new HashMap<>();
    private boolean ominous;   // remembered so the panel can finish closing
    private float progress;    // 0 = hidden, 1 = fully open
    private long last = System.nanoTime();

    @Override
    public void onInitializeClient() {
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("vaultodds", "panel"), this::render);
    }

    private void render(GuiGraphicsExtractor g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        long now = System.nanoTime();
        float seconds = Math.min((now - last) / 1_000_000_000f, 0.05f);
        last = now;
        if (mc.level == null) {
            progress = 0;
            return;
        }

        boolean looking = false;
        if (mc.hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK) {
            BlockState state = mc.level.getBlockState(hit.getBlockPos());
            if (state.is(Blocks.VAULT)) {
                looking = true;
                ominous = state.getValue(VaultBlock.OMINOUS);
            }
        }
        progress = looking
                ? Math.min(1, progress + seconds / OPEN_SECONDS)
                : Math.max(0, progress - seconds / CLOSE_SECONDS);
        if (progress <= 0) return;

        // Opening overshoots a little and settles; closing just shrinks.
        float t = progress - 1;
        float scale = looking ? 1 + 2.7f * t * t * t + 1.7f * t * t : progress * progress;

        List<Row> rows = cache.computeIfAbsent(ominous, this::rows);
        int perColumn = Math.max(1, (g.guiHeight() - HEADER - 24) / ROW);
        int columns = Math.max(1, (rows.size() + perColumn - 1) / perColumn);
        int width = columns * WIDTH;
        int height = HEADER + Math.max(1, Math.min(rows.size(), perColumn)) * ROW + 6;

        g.pose().pushMatrix();
        g.pose().translate(g.guiWidth() - 8, 8);   // grow from the top-right corner
        g.pose().scale(scale, scale);
        g.pose().translate(-width, 0);
        draw(g, mc.font, rows, perColumn, width, height);
        g.pose().popMatrix();
    }

    private void draw(GuiGraphicsExtractor g, Font font, List<Row> rows, int perColumn, int width, int height) {
        // Inventory window: black outline, light top-left edge, dark bottom-right edge
        g.fill(0, 0, width, height, 0xFF000000);
        g.fill(1, 1, width - 1, height - 1, 0xFFFFFFFF);
        g.fill(3, 3, width - 1, height - 1, 0xFF555555);
        g.fill(3, 3, width - 3, height - 3, 0xFFC6C6C6);

        g.fill(7, 6, width - 7, 20, ominous ? 0xFF1F6F80 : 0xFF8A4B14);
        g.text(font, ominous ? "Ominous Vault" : "Vault", 11, 9, 0xFFFFFFFF, true);
        String label = rows.isEmpty() ? "See log" : "Per key";
        g.text(font, label, width - 11 - font.width(label), 9, 0xFFFFFF55, true);

        for (int i = 0; i < rows.size(); i++) {
            Row row = rows.get(i);
            int x = (i / perColumn) * WIDTH + 7;
            int y = HEADER + (i % perColumn) * ROW;
            int right = x + WIDTH - 14;

            // Item slot
            g.fill(x, y, x + 18, y + 18, 0xFF373737);
            g.fill(x + 1, y + 1, x + 18, y + 18, 0xFFFFFFFF);
            g.fill(x + 1, y + 1, x + 17, y + 17, 0xFF8B8B8B);
            ItemStack stack = new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(row.item())));
            g.item(stack, x + 1, y + 1);

            g.fill(x + 20, y, right, y + 18, 0xFF373737);
            String percent = row.chance() < 0.1
                    ? String.format("%.1f%%", row.chance() * 100)
                    : String.format("%.0f%%", row.chance() * 100);
            int nameRoom = right - x - 20 - font.width(percent) - 10;
            g.text(font, font.plainSubstrByWidth(stack.getHoverName().getString(), nameRoom),
                    x + 23, y + 4, 0xFFFFFFFF, true);
            g.text(font, percent, right - 3 - font.width(percent), y + 4, 0xFFFFFF55, true);

            // Experience-style bar
            int barRight = right - 3;
            g.fill(x + 23, y + 14, barRight, y + 16, 0xFF000000);
            g.fill(x + 23, y + 14, x + 23 + (int) Math.ceil((barRight - x - 23) * row.chance()), y + 16, 0xFF80FF20);
        }
    }

    private List<Row> rows(boolean ominous) {
        try {
            String table = "minecraft:chests/trial_chambers/reward" + (ominous ? "_ominous" : "");
            return LootOdds.of(table).entrySet().stream()
                    .map(e -> new Row(e.getKey(), e.getValue()))
                    .sorted((a, b) -> Double.compare(b.chance(), a.chance()))
                    .toList();
        } catch (Exception e) {
            System.err.println("[Vault Odds] " + e);
            return List.of();
        }
    }
}

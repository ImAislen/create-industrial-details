package com.aislen.createindustrialdetails.client.variant;

import com.aislen.createindustrialdetails.content.variant.SelectItemVariant;
import com.aislen.createindustrialdetails.content.variant.VariantItem;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.locale.Language;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.settings.KeyModifier;
import net.neoforged.neoforge.network.PacketDistributor;
import org.joml.Matrix4f;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.ArrayDeque;
import java.util.List;
import java.util.Locale;

final class VariantMenuScreen extends Screen {
    private static final int DEAD_ZONE = 14;
    private static final int SELECTED = 0xFFC6A36E;
    private static final double FULL_TURN = 2 * Math.PI;

    private final LocalPlayer player;
    private final VariantItem family;
    private final int slot;
    private final ItemStack draft;
    private final List<VariantItem.Page> pages;
    private final List<String> acknowledged;
    private final List<ArrayDeque<String>> pending;
    private final int maxOptions;
    private int pageIndex;
    private final InputConstants.Key binding;
    private final KeyModifier modifier;
    private List<Option> options;
    private List<RadialOptionLayout.Placement> layouts;
    private Language layoutLanguage;
    private double layoutGuiScale;
    private boolean cancelled;

    VariantMenuScreen(LocalPlayer player, ItemStack held, VariantItem family, InputConstants.Key binding, KeyModifier modifier) {
        super(Component.translatable("gui.create_industrial_details.variant_menu"));
        this.player = player;
        this.family = family;
        this.slot = player.getInventory().selected;
        this.draft = held.copy();
        this.pages = family.pages();
        this.maxOptions = pages.stream().mapToInt(page -> page.options().size()).max().orElse(0);
        this.acknowledged = new ArrayList<>(pages.stream().map(page -> family.selectedVariant(held, page)).toList());
        this.pending = pages.stream().map(page -> new ArrayDeque<String>()).toList();
        this.binding = binding;
        this.modifier = modifier;
        loadPage();
    }

    private VariantItem.Page page() {
        return pages.get(pageIndex);
    }

    private void loadPage() {
        layouts = null;
        updatePreviews();
    }

    private void updatePreviews() {
        options = page().options().stream().map(variant -> {
            var preview = draft.copyWithCount(1);
            family.selectVariant(preview, page(), variant.id());
            return new Option(variant.id(), Component.translatable(variant.translationKey()), preview);
        }).toList();
    }

    @Override
    protected void init() {
        layouts = null;
    }

    private List<RadialOptionLayout.Placement> layouts(float radius, double sector) {
        var language = Language.getInstance();
        double guiScale = minecraft.getWindow().getGuiScale();
        if (layouts == null || language != layoutLanguage || guiScale != layoutGuiScale) {
            layoutLanguage = language;
            layoutGuiScale = guiScale;
            var locale = Locale.forLanguageTag(minecraft.getLanguageManager().getSelected().replace('_', '-'));
            var result = new ArrayList<RadialOptionLayout.Placement>(options.size());
            for (int i = 0; i < options.size(); i++) {
                result.add(RadialOptionLayout.fit(font, options.get(i).name(), radius, DEAD_ZONE,
                        -Math.PI + i * sector, sector, locale, language));
            }
            layouts = List.copyOf(result);
        }
        return layouts;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void tick() {
        if (!minecraft.isWindowActive()) {
            cancelled = true;
        } else if (cancelled || !canSelect()) {
            onClose();
        }
    }

    private boolean canSelect() {
        return !cancelled && minecraft.screen == this && minecraft.getOverlay() == null
                && minecraft.isWindowActive() && minecraft.player == player
                && player.isAlive() && !player.isSpectator()
                && player.getInventory().selected == slot && player.getMainHandItem().is(draft.getItem())
                && selectionsMatch();
    }

    private boolean selectionsMatch() {
        for (int i = 0; i < pages.size(); i++) {
            String actual = family.selectedVariant(player.getMainHandItem(), pages.get(i));
            if (actual.equals(acknowledged.get(i))) continue;
            var queue = pending.get(i);
            if (!queue.contains(actual)) return false;
            while (!actual.equals(queue.removeFirst())) {}
            acknowledged.set(i, actual);
        }
        return true;
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        if (button != GLFW.GLFW_MOUSE_BUTTON_LEFT && button != GLFW.GLFW_MOUSE_BUTTON_RIGHT)
            return super.mouseClicked(x, y, button);
        if (!canSelect() || !modifier.isActive(null)) return true;
        boolean centre = distanceSquared(x, y) <= DEAD_ZONE * DEAD_ZONE;
        if (button == GLFW.GLFW_MOUSE_BUTTON_RIGHT || centre) {
            if (pages.size() > 1) switchPage(button == GLFW.GLFW_MOUSE_BUTTON_RIGHT ? 1 : -1);
        } else {
            int option = optionAt(x, y);
            if (option >= 0) select(options.get(option).id());
        }
        return true;
    }

    private void switchPage(int step) {
        pageIndex = Math.floorMod(pageIndex + step, pages.size());
        loadPage();
        var window = minecraft.getWindow();
        GLFW.glfwSetCursorPos(window.getWindow(), window.getScreenWidth() / 2.0,
                menuCenterY() * window.getScreenHeight() / height);
    }

    private void select(String id) {
        String previous = family.selectedVariant(draft, page());
        if (id.equals(previous) || !family.selectVariant(draft, page(), id)) return;
        pending.get(pageIndex).addLast(id);
        PacketDistributor.sendToServer(new SelectItemVariant(slot, BuiltInRegistries.ITEM.getKey(draft.getItem()),
                page().id(), previous, id));
        updatePreviews();
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        InputConstants.Key key = InputConstants.getKey(keyCode, scanCode);
        if (!key.equals(binding)) {
            if (minecraft.options.keyInventory.matches(keyCode, scanCode)) {
                onClose();
                return false;
            }
            for (KeyMapping hotbar : minecraft.options.keyHotbarSlots) {
                if (hotbar.matches(keyCode, scanCode)) {
                    onClose();
                    return false;
                }
            }
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean keyReleased(int keyCode, int scanCode, int modifiers) {
        InputConstants.Key key = InputConstants.getKey(keyCode, scanCode);
        if (key.equals(binding)) {
            onClose();
            return true;
        }
        if (!modifier.isActive(null)) {
            onClose();
            return true;
        }
        return super.keyReleased(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean mouseReleased(double x, double y, int button) {
        if (InputConstants.Type.MOUSE.getOrCreate(button).equals(binding)) {
            onClose();
            return true;
        }
        return super.mouseReleased(x, y, button);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
        onClose();
        return true;
    }

    private double distanceSquared(double x, double y) {
        double dx = x - width / 2.0;
        double dy = y - menuCenterY();
        return dx * dx + dy * dy;
    }

    private int optionAt(double x, double y) {
        double dx = x - width / 2.0;
        double dy = y - menuCenterY();
        if (dx * dx + dy * dy <= DEAD_ZONE * DEAD_ZONE || dx * dx + dy * dy > radius() * radius()) {
            return -1;
        }
        double sector = FULL_TURN / options.size();
        double offset = Math.atan2(dy, dx) + Math.PI + sector / 2;
        return (int) (offset / sector) % options.size();
    }

    private float menuCenterY() {
        // Balance space for the heading and lower rim when dense pages need a larger wheel.
        float centre = height / 2f;
        if (pages.size() > 1 && maxOptions > 5) centre += Math.min(10, Math.max(0, 132 - centre));
        return centre;
    }

    private float radius() {
        float centerY = menuCenterY();
        float preferredRadius = 96 + Math.max(0, options.size() - 5) * 3;
        float radius = Math.min(preferredRadius, Math.min(width, height) * 0.46F);
        return pages.size() == 1 ? radius : Math.min(radius,
                maxOptions > 5 ? Math.min(centerY - 24, height - centerY - 4) : centerY - 28);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        float centerX = width / 2.0F;
        float centerY = menuCenterY();
        float radius = radius();
        double sector = FULL_TURN / options.size();
        int hovered = optionAt(mouseX, mouseY);
        String selectedId = family.selectedVariant(draft, page());
        if (pages.size() > 1) {
            var title = Component.translatable("gui.create_industrial_details.variant_page",
                    Component.translatable(page().title()), pageIndex + 1, pages.size());
            int heading = Math.max(4, Math.round(centerY - radius) - 23);
            graphics.drawCenteredString(font, title, Math.round(centerX), heading, 0xFFF1F1EC);
            graphics.drawCenteredString(font, Component.translatable("gui.create_industrial_details.variant_page_hint"),
                    Math.round(centerX), heading + 10, 0xFFC6C8C5);
        }

        graphics.flush();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
        Matrix4f matrix = graphics.pose().last().pose();
        if (pages.size() > 1) band(buffer, matrix, centerX, centerY, 0, DEAD_ZONE - 1, 0, FULL_TURN,
                distanceSquared(mouseX, mouseY) <= DEAD_ZONE * DEAD_ZONE ? 0xEA53534A : 0xDF26292C);
        for (int i = 0; i < options.size(); i++) {
            double angle = -Math.PI + i * sector;
            double start = angle - sector / 2 + 0.012;
            double end = angle + sector / 2 - 0.012;
            boolean selected = options.get(i).id().equals(selectedId);
            band(buffer, matrix, centerX, centerY, DEAD_ZONE, radius - 2, start, end,
                    i == hovered ? 0xEA53534A : 0xDF26292C);
            band(buffer, matrix, centerX, centerY, radius - 2, radius, start, end,
                    selected ? SELECTED : 0xFF65696B);
        }
        BufferUploader.drawWithShader(buffer.buildOrThrow());
        RenderSystem.disableBlend();
        if (pages.size() > 1)
            graphics.drawCenteredString(font, "‹", Math.round(centerX), Math.round(centerY) - font.lineHeight / 2, 0xFFF1F1EC);

        var positions = layouts(radius, sector);
        for (int i = 0; i < options.size(); i++) {
            Option option = options.get(i);
            var placement = positions.get(i);
            float x = centerX + placement.x();
            var poses = graphics.pose();
            if (placement.iconSize() > 0) {
                poses.pushPose();
                poses.translate(x, centerY + placement.iconTop(), 0);
                float iconScale = placement.iconSize() / 16f;
                poses.scale(iconScale, iconScale, 1);
                graphics.renderItem(option.preview(), -8, 0);
                poses.popPose();
            }

            poses.pushPose();
            poses.translate(centerX + placement.labelX(), centerY + placement.labelTop(), 0);
            poses.scale(placement.textScale(), placement.textScale(), 1);
            int color = option.id().equals(selectedId) ? SELECTED : 0xFFF1F1EC;
            int y = 0;
            for (var line : placement.lines()) {
                graphics.drawCenteredString(font, line.glyphs(), 0, y, color);
                y += font.lineHeight;
            }
            poses.popPose();
        }
        if (hovered >= 0 && positions.get(hovered).lines().isEmpty()) {
            graphics.renderTooltip(font, options.get(hovered).name(), mouseX, mouseY);
        }
    }

    private static void band(BufferBuilder buffer, Matrix4f matrix, float x, float y,
                             float inner, float outer, double start, double end, int color) {
        int segments = (int) Math.ceil((end - start) * 12);
        for (int i = 0; i < segments; i++) {
            double a = start + (end - start) * i / segments;
            double b = start + (end - start) * (i + 1) / segments;
            float ax = (float) Math.cos(a);
            float ay = (float) Math.sin(a);
            float bx = (float) Math.cos(b);
            float by = (float) Math.sin(b);
            buffer.addVertex(matrix, x + inner * ax, y + inner * ay, 0).setColor(color);
            buffer.addVertex(matrix, x + inner * bx, y + inner * by, 0).setColor(color);
            buffer.addVertex(matrix, x + outer * bx, y + outer * by, 0).setColor(color);
            buffer.addVertex(matrix, x + inner * ax, y + inner * ay, 0).setColor(color);
            buffer.addVertex(matrix, x + outer * bx, y + outer * by, 0).setColor(color);
            buffer.addVertex(matrix, x + outer * ax, y + outer * ay, 0).setColor(color);
        }
    }

    private record Option(String id, Component name, ItemStack preview) {}
}

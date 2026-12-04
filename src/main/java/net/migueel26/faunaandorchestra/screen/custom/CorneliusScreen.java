package net.migueel26.faunaandorchestra.screen.custom;

import com.mojang.blaze3d.systems.RenderSystem;
import net.migueel26.faunaandorchestra.entity.custom.village_trotters.Cornelius;
import net.migueel26.faunaandorchestra.networking.RateCorneliusSongC2SPayload;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.neoforge.network.PacketDistributor;

public class CorneliusScreen extends AbstractContainerScreen<CorneliusMenu> {
    private static final int RATING_COUNT = 5;
    private static final int RATING_BUTTON_SIZE = 14;
    private static final int RATING_BUTTON_GAP = 2;
    // Relative to the GUI: the rating area goes from x = 87 to x = 165
    private static final int RATING_X = 87;
    private static final int RATING_WIDTH = RATING_COUNT * RATING_BUTTON_SIZE + (RATING_COUNT - 1) * RATING_BUTTON_GAP;
    private static final int RATING_LABEL_Y = 50;
    private static final int RATING_BUTTONS_Y = 60;
    private static final Component RATING_LABEL = Component.translatable("screen.faunaandorchestra.cornelius_rate");
    private static final String RATING_TOOLTIP = "screen.faunaandorchestra.cornelius_rate_tooltip";

    private final Cornelius cornelius;
    private float xMouse;
    private float yMouse;

    public CorneliusScreen(CorneliusMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.cornelius = menu.cornelius;
    }

    @Override
    protected void init() {
        super.init();

        int x = (width - imageWidth) / 2;
        int y = (height - imageHeight) / 2;

        // Same area the Conductor's volume slider uses, a bit lower to fit the label above
        int startX = x + RATING_X;
        int startY = y + RATING_BUTTONS_Y;

        for (int i = 0; i < RATING_COUNT; i++) {
            int rating = i + 1;
            this.addRenderableWidget(Button.builder(Component.literal(String.valueOf(rating)), button -> rate(rating))
                    .bounds(startX + i * (RATING_BUTTON_SIZE + RATING_BUTTON_GAP), startY, RATING_BUTTON_SIZE, RATING_BUTTON_SIZE)
                    .tooltip(Tooltip.create(Component.translatable(RATING_TOOLTIP + rating)))
                    .build());
        }
    }

    private void rate(int rating) {
        PacketDistributor.sendToServer(new RateCorneliusSongC2SPayload(cornelius.getUUID(), rating));
    }

    @Override
    protected void renderLabels(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        super.renderLabels(guiGraphics, mouseX, mouseY);

        // Centered above the rating buttons
        int labelX = RATING_X + (RATING_WIDTH - font.width(RATING_LABEL)) / 2;
        guiGraphics.drawString(font, RATING_LABEL, labelX, RATING_LABEL_Y, 4210752, false);
    }

    @Override
    protected void renderBg(GuiGraphics guiGraphics, float partialTick, int mouseX, int mouseY) {
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.setShaderTexture(0, ConductorScreen.TEXTURE);

        int x = (width - imageWidth) / 2;
        int y = (height - imageHeight) / 2;

        guiGraphics.blit(ConductorScreen.TEXTURE, x, y, 0, 0, imageWidth, imageHeight);

        InventoryScreen.renderEntityInInventoryFollowsMouse(guiGraphics, x + 26, y + 22, x + 78, y + 70, 30, 0.25F,
                this.xMouse, this.yMouse, this.cornelius);
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        this.xMouse = (float) mouseX;
        this.yMouse = (float) mouseY;

        renderBackground(guiGraphics, mouseX, mouseY, partialTick);
        super.render(guiGraphics, mouseX, mouseY, partialTick);
        renderTooltip(guiGraphics, mouseX, mouseY);
    }
}

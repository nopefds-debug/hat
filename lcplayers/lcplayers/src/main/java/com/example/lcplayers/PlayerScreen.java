package com.example.lcplayers;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

/** Name box and on/off switch. */
public class PlayerScreen extends Screen {
    private ButtonWidget toggle;

    public PlayerScreen() {
        super(Text.literal("Fake player"));
    }

    @Override
    protected void init() {
        TextFieldWidget field = new TextFieldWidget(textRenderer, width / 2 - 100, height / 2 - 24, 200, 20, Text.literal("Username"));
        field.setMaxLength(16);
        field.setText(FakePlayers.name);
        field.setChangedListener(text -> FakePlayers.name = text);
        addDrawableChild(field);
        toggle = addDrawableChild(ButtonWidget.builder(label(), button -> {
            if (FakePlayers.on) {
                FakePlayers.remove();
                FakePlayers.status = "Removed";
            } else {
                FakePlayers.spawn(client);
            }
        }).dimensions(width / 2 - 100, height / 2 + 4, 200, 20).build());
    }

    private static Text label() {
        return Text.literal("Fake player: " + (FakePlayers.on ? "ON" : "OFF"));
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        toggle.setMessage(label());
        super.render(context, mouseX, mouseY, delta);
        context.drawCenteredTextWithShadow(textRenderer, title, width / 2, height / 2 - 44, 0xFFFFFFFF);
        context.drawCenteredTextWithShadow(textRenderer, Text.literal(FakePlayers.status), width / 2, height / 2 + 34, 0xFFC8D8E8);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}

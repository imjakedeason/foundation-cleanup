package io.github.imjakedeason.foundation.cleanup.fabric;

import io.github.imjakedeason.foundation.cleanup.core.message.StyledText;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;

import java.util.Locale;

/** Turns message text with colour tags into Minecraft chat components. */
final class Texts {

    private Texts() { }

    static Component toComponent(String text) {
        MutableComponent result = Component.empty();
        for (StyledText.Segment segment : StyledText.parse(text)) {
            Style style = Style.EMPTY;
            if (segment.color() != null) {
                style = style.withColor(ChatFormatting.valueOf(segment.color().toUpperCase(Locale.ROOT)));
            }
            if (segment.bold()) {
                style = style.withBold(true);
            }
            if (segment.italic()) {
                style = style.withItalic(true);
            }
            if (segment.underlined()) {
                style = style.withUnderlined(true);
            }
            if (segment.strikethrough()) {
                style = style.withStrikethrough(true);
            }
            result.append(Component.literal(segment.text()).setStyle(style));
        }
        return result;
    }
}

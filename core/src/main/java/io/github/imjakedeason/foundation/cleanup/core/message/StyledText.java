package io.github.imjakedeason.foundation.cleanup.core.message;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Reads the small MiniMessage subset used by the message texts: the sixteen colour tags plus
 * {@code bold}, {@code italic}, {@code underlined} and {@code strikethrough}. Platforms without
 * MiniMessage (Fabric) turn the result into their own styled text.
 *
 * <p>{@code \<} and {@code \\} give a literal {@code <} and {@code \}. Tags that are not known
 * are kept as plain text. Unclosed tags are tolerated; closing a tag that is not open is ignored.</p>
 */
public final class StyledText {

    /** The legacy colour names, in the order Minecraft lists them. */
    public static final Set<String> COLORS = Set.of(
            "black", "dark_blue", "dark_green", "dark_aqua", "dark_red", "dark_purple", "gold", "gray",
            "dark_gray", "blue", "green", "aqua", "red", "light_purple", "yellow", "white");

    private static final Set<String> DECORATIONS = Set.of("bold", "italic", "underlined", "strikethrough");

    /**
     * A run of text with one style.
     *
     * @param color colour name from {@link #COLORS}, or {@code null} for the default colour
     */
    public record Segment(String text, String color, boolean bold, boolean italic,
                          boolean underlined, boolean strikethrough) { }

    private StyledText() { }

    public static List<Segment> parse(String input) {
        List<Segment> segments = new ArrayList<>();
        List<String> open = new ArrayList<>();
        StringBuilder buffer = new StringBuilder();

        int i = 0;
        while (i < input.length()) {
            char c = input.charAt(i);
            if (c == '\\' && i + 1 < input.length() && (input.charAt(i + 1) == '<' || input.charAt(i + 1) == '\\')) {
                buffer.append(input.charAt(i + 1));
                i += 2;
            } else if (c == '<') {
                int end = input.indexOf('>', i);
                String tag = end < 0 ? null : input.substring(i + 1, end);
                boolean closing = tag != null && tag.startsWith("/");
                String name = tag == null ? null : (closing ? tag.substring(1) : tag);
                if (name != null && isKnown(name)) {
                    if (closing) {
                        int index = open.lastIndexOf(name);
                        if (index >= 0) {
                            flush(segments, buffer, open);
                            open.remove(index);
                        }
                    } else {
                        flush(segments, buffer, open);
                        open.add(name);
                    }
                    i = end + 1;
                } else {
                    buffer.append(c);
                    i++;
                }
            } else {
                buffer.append(c);
                i++;
            }
        }
        flush(segments, buffer, open);
        return segments;
    }

    private static boolean isKnown(String name) {
        return COLORS.contains(name) || DECORATIONS.contains(name);
    }

    private static void flush(List<Segment> out, StringBuilder buffer, List<String> open) {
        if (buffer.isEmpty()) {
            return;
        }
        String color = null;
        for (String tag : open) {
            if (COLORS.contains(tag)) {
                color = tag;
            }
        }
        out.add(new Segment(buffer.toString(), color, open.contains("bold"), open.contains("italic"),
                open.contains("underlined"), open.contains("strikethrough")));
        buffer.setLength(0);
    }
}

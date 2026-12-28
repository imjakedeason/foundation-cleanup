package io.github.imjakedeason.foundation.cleanup.core.message;

import io.github.imjakedeason.foundation.cleanup.core.message.StyledText.Segment;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StyledTextTest {

    private static Segment plain(String text, String color) {
        return new Segment(text, color, false, false, false, false);
    }

    @Test
    void plainTextIsOneUnstyledSegment() {
        assertEquals(List.of(plain("hello", null)), StyledText.parse("hello"));
    }

    @Test
    void emptyTextGivesNoSegments() {
        assertEquals(List.of(), StyledText.parse(""));
    }

    @Test
    void colourTagsStyleTheTextInside() {
        assertEquals(List.of(plain("a ", null), plain("red", "red"), plain(" b", null)),
                StyledText.parse("a <red>red</red> b"));
    }

    @Test
    void closingAnInnerTagRestoresTheOuterColour() {
        assertEquals(List.of(plain("x", "yellow"), plain("30", "white"), plain(" y", "yellow")),
                StyledText.parse("<yellow>x<white>30</white> y</yellow>"));
    }

    @Test
    void boldCombinesWithColour() {
        List<Segment> segments = StyledText.parse("<aqua><bold>Title</bold></aqua> rest");

        assertEquals(new Segment("Title", "aqua", true, false, false, false), segments.get(0));
        assertEquals(plain(" rest", null), segments.get(1));
    }

    @Test
    void unclosedTagsStayOpenToTheEnd() {
        assertEquals(List.of(plain("all green", "green")), StyledText.parse("<green>all green"));
    }

    @Test
    void closingATagThatIsNotOpenIsIgnored() {
        assertEquals(List.of(plain("ab", null)), StyledText.parse("a</red>b"));
    }

    @Test
    void escapedAngleBracketsAreLiteral() {
        List<Segment> segments = StyledText.parse("<gray>name: \\<red>Hacked\\\\</gray>");

        assertEquals(List.of(plain("name: <red>Hacked\\", "gray")), segments);
    }

    @Test
    void unknownTagsAndStrayBracketsStayAsText() {
        assertEquals(List.of(plain("1 < 2 and <blink>x", null)), StyledText.parse("1 < 2 and <blink>x"));
    }

    @Test
    void everyDefaultMessageParsesWithoutLeavingTagsBehind() {
        for (Message m : Message.values()) {
            for (Segment s : StyledText.parse(m.defaultText())) {
                assertEquals(false, s.text().contains("</"), m.key());
            }
        }
        assertTrue(StyledText.parse("x").get(0).color() == null);
    }
}

package me.rexsystems.rexNpcs.action;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NpcActionTest {

    @Test
    void parsesClickAndType() {
        NpcAction action = NpcAction.parse("right: [console] give {player} diamond 1");
        assertEquals(ClickType.RIGHT, action.click());
        assertEquals(ActionType.CONSOLE, action.type());
        assertEquals("give {player} diamond 1", action.value());
    }

    @Test
    void missingClickMeansAny() {
        NpcAction action = NpcAction.parse("[message] <green>Hi {player}: welcome");
        assertEquals(ClickType.ANY, action.click());
        assertEquals(ActionType.MESSAGE, action.type());
        assertEquals("<green>Hi {player}: welcome", action.value());
    }

    @Test
    void stripsLeadingSlashFromCommands() {
        assertEquals("spawn", NpcAction.parse("left: [player] /spawn").value());
    }

    @Test
    void roundTrips() {
        NpcAction action = new NpcAction(ClickType.LEFT, ActionType.SERVER, "lobby");
        assertEquals(action, NpcAction.parse(action.serialize()));
    }

    @Test
    void rejectsBadLines() {
        assertNull(NpcAction.parse(""));
        assertNull(NpcAction.parse("right: say hi"));
        assertNull(NpcAction.parse("[nope] value"));
        assertNull(NpcAction.parse("[console]   "));
    }

    @Test
    void clickMatching() {
        assertTrue(ClickType.ANY.matches(ClickType.LEFT));
        assertTrue(ClickType.RIGHT.matches(ClickType.RIGHT));
        assertFalse(ClickType.RIGHT.matches(ClickType.LEFT));
    }

    @Test
    void fillsCommandPlaceholdersWithoutEscaping() {
        assertEquals("give Steve_1 <x>", ActionRunner.fill("give {player} <x>", java.util.Map.of("player", "Steve_1")));
    }
}

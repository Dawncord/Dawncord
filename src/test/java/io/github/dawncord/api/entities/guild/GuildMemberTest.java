package io.github.dawncord.api.entities.guild;

import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.Test;

import java.time.ZonedDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GuildMemberTest {
    private final ObjectNode data = JsonNodeFactory.instance.objectNode();

    @Test
    void boostStartsAtTheTimestampInTheMemberPayload() {
        String start = "2025-07-09T10:11:12.345678+00:00";
        data.put("premium_since", start);
        GuildMember member = new GuildMember(data, null);

        assertTrue(member.isBoosting());
        assertEquals(ZonedDateTime.parse(start), member.getPremiumSince());
    }

    @Test
    void missingProfileFieldsDoNotImplyABoost() {
        ObjectNode user = data.putObject("user");
        user.put("banner", "global");
        user.putObject("avatar_decoration_data").put("asset", "global_asset");
        assertNoProfile(new GuildMember(data, null));
    }

    @Test
    void nullProfileFieldsDoNotImplyABoost() {
        data.putNull("premium_since");
        data.putNull("communication_disabled_until");
        data.putNull("banner");
        data.putNull("avatar_decoration_data");

        assertNoProfile(new GuildMember(data, null));
    }

    private static void assertNoProfile(GuildMember member) {
        assertFalse(member.isBoosting());
        assertNull(member.getPremiumSince());
        assertNull(member.getCommunicationDisabledUntil());
        assertNull(member.getBanner());
        assertNull(member.getAvatarDecorationData());
    }

    @Test
    void keepsTheReportedTimeoutEvenIfItHasElapsed() {
        String end = "2024-01-02T03:04:05-05:00";
        data.put("communication_disabled_until", end);
        GuildMember member = new GuildMember(data, null);

        ZonedDateTime timeout = member.getCommunicationDisabledUntil();
        assertEquals(ZonedDateTime.parse(end), timeout);
        assertSame(timeout, member.getCommunicationDisabledUntil());
    }

    @Test
    void usesTheGuildProfileAndKeepsSnowflakesAsStrings() {
        data.putObject("user").put("banner", "global");
        data.put("banner", "guild");
        data.putObject("avatar_decoration_data")
                .put("asset", "a_example")
                .put("sku_id", "1234567890123456789");
        GuildMember member = new GuildMember(data, null);

        assertEquals("guild", member.getBanner());
        var decoration = member.getAvatarDecorationData();
        assertNotNull(decoration);
        assertEquals("a_example", decoration.getAsset());
        assertEquals("1234567890123456789", decoration.getSkuId());
        assertSame(decoration, member.getAvatarDecorationData());
    }

    @Test
    void readsDecorationFieldsLazily() {
        ObjectNode decoration = data.putObject("avatar_decoration_data");
        GuildMember member = new GuildMember(data, null);
        var profile = member.getAvatarDecorationData();

        decoration.put("asset", "first");
        assertEquals("first", profile.getAsset());
        decoration.put("asset", "second");
        assertEquals("first", profile.getAsset());
    }
}

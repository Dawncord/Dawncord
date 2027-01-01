package io.github.dawncord.api.entities.guild;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.NullNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import io.github.dawncord.api.ApiClient;
import io.github.dawncord.api.Routes;
import io.github.dawncord.api.action.GuildMemberModifyAction;
import io.github.dawncord.api.entities.User;
import io.github.dawncord.api.entities.guild.role.GuildRole;
import io.github.dawncord.api.entities.image.Avatar;
import io.github.dawncord.api.entities.image.AvatarDecorationData;
import io.github.dawncord.api.event.ModifyEvent;
import io.github.dawncord.api.types.GuildMemberFlag;
import io.github.dawncord.api.types.PermissionType;
import io.github.dawncord.api.utils.ActionExecutor;
import io.github.dawncord.api.utils.EnumUtils;
import io.github.dawncord.api.utils.LazyLoader;
import io.github.dawncord.api.utils.TimeUtils;

import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

/**
 * Represents a member of a guild.
 */
public class GuildMember {
    private final JsonNode member;
    private final Guild guild;
    private final LazyLoader loader;
    private String banner;
    private AvatarDecorationData avatarDecorationData;
    private ZonedDateTime premiumSince;
    private ZonedDateTime communicationDisabledUntil;
    private Boolean isPending;
    private Boolean isMuted;
    private Boolean isDeafened;

    /**
     * Constructs a new GuildMember with the provided member data and guild.
     *
     * @param member The JSON data representing the guild member.
     * @param guild  The guild to which the member belongs.
     */
    public GuildMember(JsonNode member, Guild guild) {
        this.member = member;
        this.guild = guild;
        this.loader = new LazyLoader(member);
    }

    public User getUser() {
        return new User(member.get("user"));
    }

    public String getNickname() {
        return member.has("nick") && member.hasNonNull("nick")
                ? member.get("nick").asText()
                : null;
    }

    public Avatar getAvatar() {
        return member.has("avatar") && member.hasNonNull("avatar")
                ? new Avatar(guild.getId(), getUser().getId(), member.get("avatar").asText())
                : new Avatar(getUser().getId(), member.get("user").get("avatar").asText());
    }

    /**
     * Returns the banner for this guild profile, without falling back to the user's global banner.
     *
     * @return the guild banner hash, or {@code null} if absent
     */
    public String getBanner() {
        banner = loader.loadString(banner, "banner");
        return banner;
    }

    /**
     * Returns the avatar decoration for this guild profile.
     *
     * @return the guild-specific decoration data, or {@code null} if absent
     */
    public AvatarDecorationData getAvatarDecorationData() {
        avatarDecorationData = loader.loadIfExists(avatarDecorationData, "avatar_decoration_data", AvatarDecorationData::new);
        return avatarDecorationData;
    }

    public List<GuildMemberFlag> getFlags() {
        return EnumUtils.getEnumListFromLong(member, "flags", GuildMemberFlag.class);
    }

    public ZonedDateTime getTimeJoined() {
        return TimeUtils.getZonedDateTime(member, "joined_at");
    }

    /**
     * Returns when this member started boosting the guild.
     *
     * @return the start of the boost, or {@code null} if no boost is reported
     */
    public ZonedDateTime getPremiumSince() {
        premiumSince = loader.loadZonedDateTime(premiumSince, "premium_since");
        return premiumSince;
    }

    /**
     * Returns the timeout end reported by Discord. A past time indicates an expired timeout.
     *
     * @return the end of the timeout, or {@code null} if absent
     */
    public ZonedDateTime getCommunicationDisabledUntil() {
        communicationDisabledUntil = loader.loadZonedDateTime(communicationDisabledUntil, "communication_disabled_until");
        return communicationDisabledUntil;
    }

    public Set<PermissionType> getPermissions() {
        Set<PermissionType> permissions = new HashSet<>();
        if (isOwner()) {
            permissions.addAll(List.of(PermissionType.values()));
        } else {
            permissions.addAll(guild.getPublicRole().getPermissions());
            getRoles().forEach(role -> permissions.addAll(role.getPermissions()));
        }
        return permissions;
    }

    public boolean hasPermission(PermissionType permission) {
        return getPermissions().contains(permission);
    }

    public List<GuildRole> getRoles() {
        List<GuildRole> roles = new ArrayList<>();
        if (!member.get("roles").isEmpty()) {
            for (String guildRole : guild.getRoles().stream().map(GuildRole::getId).toList()) {
                for (JsonNode memberRole : member.get("roles")) {
                    if (memberRole.asText().equals(guildRole)) {
                        roles.add(guild.getRoleById(guildRole));
                    }
                }
            }
        }
        return roles;
    }

    public List<GuildRole> getRolesByName(String roleName) {
        return getRoles().stream().filter(role -> role.getName().equals(roleName)).toList();
    }

    public void deleteRoleById(String roleId) {
        ApiClient.delete(Routes.Guild.Member.Role(guild.getId(), getUser().getId(), roleId));
    }

    public void deleteRoleById(long roleId) {
        deleteRoleById(String.valueOf(roleId));
    }

    public boolean isPending() {
        if (member.has("pending")) {
            isPending = member.get("pending").asBoolean();
        }
        return isPending != null && isPending;
    }

    public boolean isOwner() {
        return getUser().getId().equals(guild.getOwner().getId());
    }

    /**
     * Checks whether this member is boosting the guild.
     *
     * @return {@code true} if Discord supplied a boost start time
     */
    public boolean isBoosting() {
        return getPremiumSince() != null;
    }

    public boolean isMuted() {
        if (member.has("mute")) {
            isMuted = member.get("mute").asBoolean();
        }
        return isMuted != null && isMuted;
    }

    public boolean isDeafened() {
        if (member.has("deaf")) {
            isDeafened = member.get("deaf").asBoolean();
        }
        return isDeafened != null && isDeafened;
    }

    public Guild getGuild() {
        return guild;
    }

    public void addToGuild(String guildId) {
        ApiClient.put(null, Routes.Guild.Member.Get(guildId, getUser().getId()));
    }

    public void addToGuild(long guildId) {
        addToGuild(String.valueOf(guildId));
    }

    public void addRole(String roleId) {
        ApiClient.put(null, Routes.Guild.Member.Role(getGuild().getId(), getUser().getId(), roleId));
    }

    public void addRole(long roleId) {
        addRole(String.valueOf(roleId));
    }

    public void removeRole(String roleId) {
        ApiClient.delete(Routes.Guild.Member.Role(getGuild().getId(), getUser().getId(), roleId));
    }

    public void removeRole(long roleId) {
        removeRole(String.valueOf(roleId));
    }

    public ModifyEvent<GuildMember> modify(Consumer<GuildMemberModifyAction> handler) {
        ActionExecutor.modifyGuildMember(handler, getGuild().getId(), getUser().getId());
        return new ModifyEvent<>(guild.getMemberById(getUser().getId()));
    }

    public void setTimeout(ZonedDateTime timeout) {
        ObjectNode jsonObject = JsonNodeFactory.instance.objectNode();
        jsonObject.put("communication_disabled_until", timeout.format(DateTimeFormatter.ISO_OFFSET_DATE_TIME));
        ApiClient.patch(jsonObject, Routes.Guild.Member.Get(guild.getId(), getUser().getId()));
    }

    public void removeTimeout() {
        ObjectNode jsonObject = JsonNodeFactory.instance.objectNode();
        jsonObject.set("communication_disabled_until", NullNode.instance);
        ApiClient.patch(jsonObject, Routes.Guild.Member.Get(guild.getId(), getUser().getId()));
    }

    public String getAsMention() {
        return "<@" + getUser().getId() + ">";
    }
}

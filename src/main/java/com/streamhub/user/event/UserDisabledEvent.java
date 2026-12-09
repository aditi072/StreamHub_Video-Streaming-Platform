package com.streamhub.user.event;

/**
 * Published by the user module when an admin disables someone.
 * The auth module listens and revokes that user's refresh tokens.
 * An event keeps "user" from depending on "auth" (auth already depends on user).
 */
public record UserDisabledEvent(Long userId) {
}

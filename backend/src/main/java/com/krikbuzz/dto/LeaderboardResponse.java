
package com.krikbuzz.dto;

public record LeaderboardResponse(
        int rank,
        Long fanId,
        String fanEmail,
        Long totalPoints
) {
}


package com.krikbuzz.repository;

import com.krikbuzz.entity.Prediction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface PredictionRepository
        extends JpaRepository<Prediction, Long> {

    // Match-specific prediction leaderboard
    @Query("""
        SELECT p.fan.id, p.fan.email, SUM(p.points)
        FROM Prediction p
        WHERE p.points IS NOT NULL
          AND p.innings.match.id = :matchId
        GROUP BY p.fan.id, p.fan.email
        ORDER BY SUM(p.points) DESC, p.fan.email ASC
        """)
    List<Object[]> findLeaderboardByMatchId(
            @Param("matchId") Long matchId
    );

    boolean existsByFanIdAndInningsIdAndOverNumber(
            Long fanId,
            Long inningsId,
            Integer overNumber
    );

    Optional<Prediction> findByFanIdAndInningsIdAndOverNumber(
            Long fanId,
            Long inningsId,
            Integer overNumber
    );
    List<Prediction> findByInningsIdAndOverNumber(
            Long inningsId,
            Integer overNumber
    );
    List<Prediction> findByFanIdOrderByCreatedAtDesc(
            Long fanId
    );
    List<Prediction> findByInningsIdOrderByOverNumberAsc(
            Long inningsId
    );
}

package mk.ukim.finki.wp.lab1.repository;

import mk.ukim.finki.wp.lab1.model.Player;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PlayerRepository extends JpaRepository<Player, Long> {
    Optional<Player> findByPlayerId(Long playerId);
}

package mk.ukim.finki.wp.lab1.repository;

import mk.ukim.finki.wp.lab1.model.League;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface LeagueRepository extends JpaRepository<League, Long> {
    Optional<League> findByManagerUsername(String managerUsername);
}

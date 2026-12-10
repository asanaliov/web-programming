package mk.ukim.finki.wp.lab1.repository;

import mk.ukim.finki.wp.lab1.model.League;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LeagueRepository extends JpaRepository<League, Long> {
}

package mk.ukim.finki.wp.lab1.repository;

import mk.ukim.finki.wp.lab1.model.Team;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

// @EntityGraph loads the players and league together with the team. Without it the servlets
// throw LazyInitializationException, because they run outside of Spring MVC's open session.
public interface TeamRepository extends JpaRepository<Team, Long> {
    @Override
    @EntityGraph(attributePaths = {"players", "league"})
    List<Team> findAll();

    @Override
    @EntityGraph(attributePaths = {"players", "league"})
    Optional<Team> findById(Long id);

    @EntityGraph(attributePaths = {"players", "league"})
    List<Team> findAllByLeague_Id(Long leagueId);
}

package mk.ukim.finki.wp.lab1.service;

import jakarta.servlet.http.HttpServletRequest;
import mk.ukim.finki.wp.lab1.model.Team;

import java.util.List;

public interface TeamService {
    List<Team> listTeams();
    List<Team> findAllByLeague(Long leagueId);
    Team findById(Long id);
    Team addPlayerToTeam(Long teamId, Long playerId);
    Team create(String name, String city, Long leagueId);
    Team update(Long id, String name, String city, Long leagueId);
    void deleteById(Long id);
    List<Team> findAllByCityAndName(String city, String name);
    List<Team> findAllByLeagueManager(String managerUsername);
    // true if the user is ADMIN, or if the team's league is managed by username
    boolean canEdit(Long teamId, HttpServletRequest request);
}

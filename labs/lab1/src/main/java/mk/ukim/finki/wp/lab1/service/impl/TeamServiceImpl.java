package mk.ukim.finki.wp.lab1.service.impl;

import jakarta.servlet.http.HttpServletRequest;
import mk.ukim.finki.wp.lab1.model.League;
import mk.ukim.finki.wp.lab1.model.Player;
import mk.ukim.finki.wp.lab1.model.Team;
import mk.ukim.finki.wp.lab1.repository.FavoriteTeamRepository;
import mk.ukim.finki.wp.lab1.repository.LeagueRepository;
import mk.ukim.finki.wp.lab1.repository.PlayerRepository;
import mk.ukim.finki.wp.lab1.repository.TeamRepository;
import mk.ukim.finki.wp.lab1.service.TeamService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
public class TeamServiceImpl implements TeamService {
    private final TeamRepository teamRepository;
    private final PlayerRepository playerRepository;
    private final LeagueRepository leagueRepository;
    private final FavoriteTeamRepository favoriteTeamRepository;

    public TeamServiceImpl(TeamRepository teamRepository, PlayerRepository playerRepository, LeagueRepository leagueRepository, FavoriteTeamRepository favoriteTeamRepository) {
        this.teamRepository = teamRepository;
        this.playerRepository = playerRepository;
        this.leagueRepository = leagueRepository;
        this.favoriteTeamRepository = favoriteTeamRepository;
    }

    @Override
    public List<Team> listTeams() {
        return teamRepository.findAll();
    }

    @Override
    public List<Team> findAllByLeague(Long leagueId) {
        return teamRepository.findAllByLeague_Id(leagueId);
    }

    @Override
    public Team findById(Long id) {
        return teamRepository.findById(id).orElseThrow(() -> new IllegalArgumentException("Team not found"));
    }

    @Override
    @Transactional
    public Team addPlayerToTeam(Long teamId, Long playerId) {
        if (playerId == null) {
            throw new IllegalArgumentException("Please select a player");
        }
        Team team = findById(teamId);
        Player player = playerRepository.findByPlayerId(playerId).orElseThrow(() -> new IllegalArgumentException("Player not found"));

        if (player.getTeam() != null) {
            throw new IllegalArgumentException("Player already plays for " + player.getTeam().getName());
        }
        boolean jerseyTaken = team.getPlayers().stream()
                .anyMatch(p -> p.getJerseyNumber() == player.getJerseyNumber());

        if (jerseyTaken){
            throw new IllegalArgumentException("Jersey number " + player.getJerseyNumber() + " is already taken in this team");
        }

        player.setTeam(team);
        team.getPlayers().add(player);
        playerRepository.save(player);
        return teamRepository.save(team);
    }

    @Override
    public Team create(String name, String city, Long leagueId) {
        League league = validate(name, city, leagueId);
        return teamRepository.save(new Team(name, city, new ArrayList<>(), league));
    }

    @Override
    public Team update(Long id, String name, String city, Long leagueId) {
        League league = validate(name, city, leagueId);
        Team team = findById(id);
        team.setName(name);
        team.setCity(city);
        team.setLeague(league);
        return teamRepository.save(team);
    }

    @Override
    @Transactional
    public void deleteById(Long id) {
        teamRepository.findById(id).ifPresent(team -> {
            team.getPlayers().forEach(player -> player.setTeam(null));
            playerRepository.saveAll(team.getPlayers());
            favoriteTeamRepository.deleteAll(favoriteTeamRepository.findAllByTeam_Id(id));
            teamRepository.delete(team);
        });
    }

    @Override
    public List<Team> findAllByCityAndName(String city, String name) {
        return teamRepository.findAllByCityContainingIgnoreCaseAndNameContainingIgnoreCase(city, name);
    }

    @Override
    public List<Team> findAllByLeagueManager(String managerUsername) {
        return teamRepository.findAllByLeague_ManagerUsername(managerUsername);
    }

    @Override
    public boolean canEdit(Long teamId, HttpServletRequest request) {
        if (request.isUserInRole("ADMIN") || request.isUserInRole("MAINTAINER")) {
            return true;
        }
        String username = request.getRemoteUser();
        Team team = findById(teamId);
        return username != null && team.getLeague() != null
                && username.equals(team.getLeague().getManagerUsername());
    }
    private League validate(String name, String city, Long leagueId) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Name must not be empty");
        }
        if (city == null || city.isBlank()) {
            throw new IllegalArgumentException("City must not be empty");
        }
        if (leagueId == null) {
            throw new IllegalArgumentException("Please select a league");
        }
        return leagueRepository.findById(leagueId).orElseThrow(() -> new IllegalArgumentException("League not found"));
    }
}

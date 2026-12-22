package mk.ukim.finki.wp.lab1.service.impl;

import mk.ukim.finki.wp.lab1.model.FavoriteTeam;
import mk.ukim.finki.wp.lab1.model.Team;
import mk.ukim.finki.wp.lab1.repository.FavoriteTeamRepository;
import mk.ukim.finki.wp.lab1.service.FavoriteTeamService;
import mk.ukim.finki.wp.lab1.service.TeamService;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class FavoriteTeamServiceImpl implements FavoriteTeamService {
    private final FavoriteTeamRepository favoriteTeamRepository;
    private final TeamService teamService;

    public FavoriteTeamServiceImpl(FavoriteTeamRepository favoriteTeamRepository, TeamService teamService) {
        this.favoriteTeamRepository = favoriteTeamRepository;
        this.teamService = teamService;
    }

    @Override
    public FavoriteTeam add(Long teamId, String username) {
        Team team = teamService.findById(teamId);
        if (favoriteTeamRepository.existsByUsernameAndTeam_Id(username, teamId)) {
            throw new IllegalArgumentException("Team already in favorites");
        }
        return favoriteTeamRepository.save(new FavoriteTeam(username, team));
    }

    @Override
    public List<FavoriteTeam> findAllByUsername(String username) {
        return favoriteTeamRepository.findAllByUsername(username);
    }

    @Override
    public List<FavoriteTeam> findAllByTeam(Long teamId) {
        return favoriteTeamRepository.findAllByTeam_Id(teamId);
    }

    @Override
    public void remove(Long favoriteId, String username) {
        FavoriteTeam favorite = favoriteTeamRepository.findById(favoriteId)
                .orElseThrow(() -> new IllegalArgumentException("Favorite not found"));
        if (!favorite.getUsername().equals(username)) {
            throw new AccessDeniedException("This favorite belongs to another user");
        }
        favoriteTeamRepository.delete(favorite);
    }
}

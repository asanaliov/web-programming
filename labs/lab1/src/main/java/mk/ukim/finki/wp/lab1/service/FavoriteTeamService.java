package mk.ukim.finki.wp.lab1.service;

import mk.ukim.finki.wp.lab1.model.FavoriteTeam;

import java.util.List;

public interface FavoriteTeamService {
    FavoriteTeam add(Long teamId, String username);
    List<FavoriteTeam> findAllByUsername(String username);
    List<FavoriteTeam> findAllByTeam(Long teamId);
    void remove(Long favoriteId, String username);
}

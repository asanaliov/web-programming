package mk.ukim.finki.wp.lab1.service;

import mk.ukim.finki.wp.lab1.model.League;

import java.util.List;

public interface LeagueService {
    List<League> listLeagues();
    League findByManagerUsername(String managerUsername);
}

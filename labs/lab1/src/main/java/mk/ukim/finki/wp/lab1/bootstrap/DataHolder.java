package mk.ukim.finki.wp.lab1.bootstrap;

import jakarta.annotation.PostConstruct;
import mk.ukim.finki.wp.lab1.model.League;
import mk.ukim.finki.wp.lab1.model.Player;
import mk.ukim.finki.wp.lab1.model.Team;
import mk.ukim.finki.wp.lab1.repository.LeagueRepository;
import mk.ukim.finki.wp.lab1.repository.PlayerRepository;
import mk.ukim.finki.wp.lab1.repository.TeamRepository;
import org.springframework.stereotype.Component;

import java.util.ArrayList;

@Component
public class DataHolder {
    private final LeagueRepository leagueRepository;
    private final TeamRepository teamRepository;
    private final PlayerRepository playerRepository;

    public DataHolder(LeagueRepository leagueRepository, TeamRepository teamRepository, PlayerRepository playerRepository) {
        this.leagueRepository = leagueRepository;
        this.teamRepository = teamRepository;
        this.playerRepository = playerRepository;
    }

    @PostConstruct
    public void init(){
        if (leagueRepository.count() == 0) {
            leagueRepository.save(new League("NBA", "USA", "National Basketball Association", "phil.jackson"));
            leagueRepository.save(new League("EuroLeague", "Europe", "Top-tier European club competition", "zeljko.obradovic"));
            leagueRepository.save(new League("ABA League", "Balkans", "Adriatic Basketball Association", "dusko.vujosevic"));
        }

        if (teamRepository.count() == 0) {
            League nba = leagueRepository.findAll().stream()
                    .filter(league -> league.getName().equals("NBA"))
                    .findFirst()
                    .orElseThrow();
            teamRepository.save(new Team("Chicago Bulls", "Chicago", new ArrayList<>(), nba));
            teamRepository.save(new Team("Los Angeles Lakers", "Los Angeles", new ArrayList<>(), nba));
            teamRepository.save(new Team("Golden State Warriors", "San Francisco", new ArrayList<>(), nba));
            teamRepository.save(new Team("Boston Celtics", "Boston", new ArrayList<>(), nba));
            teamRepository.save(new Team("Dallas Mavericks", "Dallas", new ArrayList<>(), nba));
        }

        for(League league : leagueRepository.findAll()){
            if (league.getName().equals("NBA")){
                league.setManagerUsername("phil.jackson");
            } else if(league.getName().equals("EuroLeague")){
                league.setManagerUsername("zeljko.obradovic");
            } else if (league.getName().equals("ABA League")) {
                league.setManagerUsername("dusko.vujosevic");
            }
            leagueRepository.save(league);
        }

        if (playerRepository.count() == 0) {
            playerRepository.save(new Player("Michael", "Jordan", "Shooting Guard", 23));
            playerRepository.save(new Player("LeBron", "James", "Small Forward", 23));
            playerRepository.save(new Player("Stephen", "Curry", "Point Guard", 30));
            playerRepository.save(new Player("Kevin", "Durant", "Small Forward", 7));
            playerRepository.save(new Player("Luka", "Doncic", "Point Guard", 77));
            playerRepository.save(new Player("Nikola", "Jokic", "Center", 15));
            playerRepository.save(new Player("Giannis", "Antetokounmpo", "Power Forward", 34));
            playerRepository.save(new Player("Kobe", "Bryant", "Shooting Guard", 24));
            playerRepository.save(new Player("Kyrie", "Irving", "Point Guard", 11));
            playerRepository.save(new Player("Kevin", "Garnett", "Power Forward", 5));
        }
    }
}

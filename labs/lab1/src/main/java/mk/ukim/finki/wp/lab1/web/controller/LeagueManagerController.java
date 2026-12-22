package mk.ukim.finki.wp.lab1.web.controller;

import jakarta.servlet.http.HttpServletRequest;
import mk.ukim.finki.wp.lab1.model.FavoriteTeam;
import mk.ukim.finki.wp.lab1.model.Team;
import mk.ukim.finki.wp.lab1.service.FavoriteTeamService;
import mk.ukim.finki.wp.lab1.service.LeagueService;
import mk.ukim.finki.wp.lab1.service.TeamService;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/my-league")
public class LeagueManagerController {
    private final LeagueService leagueService;
    private final TeamService teamService;
    private final FavoriteTeamService favoriteTeamService;

    public LeagueManagerController(LeagueService leagueService, TeamService teamService, FavoriteTeamService favoriteTeamService) {
        this.leagueService = leagueService;
        this.teamService = teamService;
        this.favoriteTeamService = favoriteTeamService;
    }

    @GetMapping
    public String getMyLeaguePage(HttpServletRequest request, Model model) {
        String username = request.getRemoteUser();
        List<Team> teams = teamService.findAllByLeagueManager(username);

        Map<Long, Integer> fanCounts = new HashMap<>();
        for (Team team : teams) {
            fanCounts.put(team.getId(), favoriteTeamService.findAllByTeam(team.getId()).size());
        }

        model.addAttribute("league", leagueService.findByManagerUsername(username));
        model.addAttribute("teams", teams);
        model.addAttribute("fanCounts", fanCounts);
        return "myLeague";
    }

    @GetMapping("/teams/{id}/fans")
    public String getFansPage(@PathVariable Long id, HttpServletRequest request, Model model) {
        if (!teamService.canEdit(id, request.getRemoteUser(), request.isUserInRole("ADMIN"))) {
            throw new AccessDeniedException("This team is not in your league");
        }
        List<String> fans = favoriteTeamService.findAllByTeam(id).stream()
                .map(FavoriteTeam::getUsername)
                .toList();
        model.addAttribute("team", teamService.findById(id));
        model.addAttribute("fans", fans);
        return "fans";
    }
}

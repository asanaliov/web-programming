package mk.ukim.finki.wp.lab1.web.controller;

import jakarta.servlet.http.HttpServletRequest;
import mk.ukim.finki.wp.lab1.model.Team;
import mk.ukim.finki.wp.lab1.service.LeagueService;
import mk.ukim.finki.wp.lab1.service.TeamService;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;

@Controller
public class TeamController {
    private final TeamService teamService;
    private final LeagueService leagueService;

    public TeamController(TeamService teamService, LeagueService leagueService) {
        this.teamService = teamService;
        this.leagueService = leagueService;
    }

    @GetMapping("/")
    public String index() {
        return "redirect:/teams";
    }

    @GetMapping("/teams")
    public String getTeamsPage(@RequestParam(required = false) String errorMessage,
                               @RequestParam(required = false) Long leagueId,
                               @RequestParam(required = false, defaultValue = "") String name,
                               @RequestParam(required = false, defaultValue = "") String city,
                               HttpServletRequest request,
                               Model model) {
        List<Team> teams = leagueId != null
                ? teamService.findAllByLeague(leagueId)
                : teamService.findAllByCityAndName(city, name);
        model.addAttribute("teams", teams);
        model.addAttribute("leagues", leagueService.listLeagues());
        model.addAttribute("selectedLeagueId", leagueId);
        model.addAttribute("errorMessage", errorMessage);
        model.addAttribute("currentUsername", request.getRemoteUser());
        return "listTeams";
    }

    @GetMapping("/teams/team-form")
    public String getAddTeamPage(HttpServletRequest request, Model model) {
        addLeaguesToModel(request, model);
        return "team-form";
    }

    @GetMapping("/teams/team-form/{id}")
    public String getEditTeamForm(@PathVariable Long id, HttpServletRequest request, Model model) {
        Team team;
        try {
            team = teamService.findById(id);
            if (!teamService.canEdit(id, request.getRemoteUser(), request.isUserInRole("ADMIN"))) {
                throw new AccessDeniedException("You can only edit teams from your league");
            }
        } catch (IllegalArgumentException e) {
            return "redirect:/teams?errorMessage=TeamNotFound";
        }
        model.addAttribute("team", team);
        addLeaguesToModel(request, model);
        return "team-form";
    }

    @PostMapping("/teams/add")
    public String saveTeam(@RequestParam String name,
                           @RequestParam String city,
                           @RequestParam(required = false) Long leagueId,
                           HttpServletRequest request) {
        try {
            teamService.create(name, city, resolveLeagueId(leagueId, request));
            return "redirect:/teams";
        } catch (IllegalArgumentException e) {
            return "redirect:/teams?errorMessage=" + URLEncoder.encode(e.getMessage(), StandardCharsets.UTF_8);
        }
    }

    @PostMapping("/teams/edit/{teamId}")
    public String editTeam(@PathVariable Long teamId,
                           @RequestParam String name,
                           @RequestParam String city,
                           @RequestParam(required = false) Long leagueId,
                           HttpServletRequest request) {
        try {
            if (!teamService.canEdit(teamId, request.getRemoteUser(), request.isUserInRole("ADMIN"))) {
                throw new AccessDeniedException("You can only edit teams from your league");
            }
            teamService.update(teamId, name, city, resolveLeagueId(leagueId, request));
            return "redirect:/teams";
        } catch (IllegalArgumentException e) {
            return "redirect:/teams?errorMessage=" + URLEncoder.encode(e.getMessage(), StandardCharsets.UTF_8);
        }
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/teams/delete/{id}")
    public String deleteTeam(@PathVariable Long id) {
        teamService.deleteById(id);
        return "redirect:/teams";
    }

    // A manager always uses their own league, whatever the form sent
    private Long resolveLeagueId(Long leagueId, HttpServletRequest request) {
        if (request.isUserInRole("MANAGER")) {
            return leagueService.findByManagerUsername(request.getRemoteUser()).getId();
        }
        return leagueId;
    }

    // ADMIN picks from all leagues, MANAGER only sees their own
    private void addLeaguesToModel(HttpServletRequest request, Model model) {
        if (request.isUserInRole("MANAGER")) {
            model.addAttribute("managerLeague", leagueService.findByManagerUsername(request.getRemoteUser()));
        } else {
            model.addAttribute("leagues", leagueService.listLeagues());
        }
    }
}

package mk.ukim.finki.wp.lab1.web.controller;

import jakarta.servlet.http.HttpServletRequest;
import mk.ukim.finki.wp.lab1.service.FavoriteTeamService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

@Controller
@RequestMapping("/favorites")
public class FavoriteTeamController {
    private final FavoriteTeamService favoriteTeamService;

    public FavoriteTeamController(FavoriteTeamService favoriteTeamService) {
        this.favoriteTeamService = favoriteTeamService;
    }

    @GetMapping
    public String getFavoritesPage(@RequestParam(required = false) String errorMessage,
                                   HttpServletRequest request,
                                   Model model) {
        model.addAttribute("favorites", favoriteTeamService.findAllByUsername(request.getRemoteUser()));
        model.addAttribute("errorMessage", errorMessage);
        return "favorites";
    }

    @PostMapping("/add")
    public String addFavorite(@RequestParam Long teamId, HttpServletRequest request) {
        try {
            favoriteTeamService.add(teamId, request.getRemoteUser());
            return "redirect:/favorites";
        } catch (IllegalArgumentException e) {
            return "redirect:/teams?errorMessage=" + URLEncoder.encode(e.getMessage(), StandardCharsets.UTF_8);
        }
    }

    @PostMapping("/{id}/remove")
    public String removeFavorite(@PathVariable Long id, HttpServletRequest request) {
        try {
            favoriteTeamService.remove(id, request.getRemoteUser());
            return "redirect:/favorites";
        } catch (IllegalArgumentException e) {
            return "redirect:/favorites?errorMessage=" + URLEncoder.encode(e.getMessage(), StandardCharsets.UTF_8);
        }
    }
}

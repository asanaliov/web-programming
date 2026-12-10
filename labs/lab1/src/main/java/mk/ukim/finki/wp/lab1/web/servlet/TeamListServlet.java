package mk.ukim.finki.wp.lab1.web.servlet;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import mk.ukim.finki.wp.lab1.service.LeagueService;
import mk.ukim.finki.wp.lab1.service.TeamService;
import org.thymeleaf.context.WebContext;
import org.thymeleaf.spring6.SpringTemplateEngine;
import org.thymeleaf.web.IWebExchange;
import org.thymeleaf.web.servlet.JakartaServletWebApplication;

import java.io.IOException;

@WebServlet(name = "TeamListServlet", urlPatterns = "/servlet/teams")
public class TeamListServlet extends HttpServlet {
    private final TeamService teamService;
    private final LeagueService leagueService;
    private final SpringTemplateEngine springTemplateEngine;

    public TeamListServlet(TeamService teamService, LeagueService leagueService, SpringTemplateEngine springTemplateEngine) {
        this.teamService = teamService;
        this.leagueService = leagueService;
        this.springTemplateEngine = springTemplateEngine;
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        IWebExchange webExchange = JakartaServletWebApplication
                .buildApplication(getServletContext())
                .buildExchange(req, resp);
        WebContext context = new WebContext(webExchange);
        context.setVariable("teams", teamService.listTeams());
        context.setVariable("leagues", leagueService.listLeagues());

        resp.setContentType("text/html; charset=UTF-8");
        springTemplateEngine.process("listTeams.html", context, resp.getWriter());
    }
}

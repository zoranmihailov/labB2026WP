package mk.ukim.finki.wp.labbwp.web.servlet;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import mk.ukim.finki.wp.labbwp.model.Team;
import mk.ukim.finki.wp.labbwp.service.PlayerService;
import mk.ukim.finki.wp.labbwp.service.TeamService;
import org.thymeleaf.context.WebContext;
import org.thymeleaf.spring6.SpringTemplateEngine;
import org.thymeleaf.web.IWebExchange;
import org.thymeleaf.web.servlet.JakartaServletWebApplication;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

@WebServlet(name = "PlayerServlet", urlPatterns = {"/servlet/players"})
public class PlayerServlet extends HttpServlet {
    private final TeamService teamService;
    private final PlayerService playerService;
    private final SpringTemplateEngine templateEngine;
    public PlayerServlet(TeamService teamService, PlayerService playerService, SpringTemplateEngine templateEngine) {
        this.teamService = teamService;
        this.playerService = playerService;
        this.templateEngine = templateEngine;
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        IWebExchange webExchange = JakartaServletWebApplication
                .buildApplication(getServletContext())
                .buildExchange(req, resp);
        WebContext context = new WebContext(webExchange);

        String teamId = req.getParameter("teamId");
        if (teamId == null || teamId.isBlank()) {
            resp.sendRedirect("/servlet/teams?errorMessage=" + URLEncoder.encode("Field is empty", StandardCharsets.UTF_8));
            return;
        }

        Team team;
        try {
            team = teamService.findById(Long.parseLong(teamId));
        } catch (NumberFormatException e) {
            resp.sendRedirect("/servlet/teams?errorMessage=" + URLEncoder.encode("Invalid team id", StandardCharsets.UTF_8));
            return;
        } catch (IllegalArgumentException e) {
            resp.sendRedirect("/servlet/teams?errorMessage=" + URLEncoder.encode(e.getMessage(), StandardCharsets.UTF_8));
            return;
        }
        context.setVariable("players", playerService.listPlayers());
        context.setVariable("team", team);
        context.setVariable("errorMessage", req.getParameter("errorMessage"));
        context.setVariable("teamId", teamId);
        templateEngine.process("playersList", context, resp.getWriter());
    }
}

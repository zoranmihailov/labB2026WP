package mk.ukim.finki.wp.labbwp.web.servlet;


import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import mk.ukim.finki.wp.labbwp.model.Team;
import mk.ukim.finki.wp.labbwp.service.TeamService;
import org.thymeleaf.context.WebContext;
import org.thymeleaf.spring6.SpringTemplateEngine;
import org.thymeleaf.web.IWebExchange;
import org.thymeleaf.web.servlet.JakartaServletWebApplication;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

@WebServlet(name = "TeamDetailsServlet", urlPatterns = {"/servlet/teamDetails"})
public class TeamDetailsServlet extends HttpServlet {
    private final TeamService teamService;
    private final SpringTemplateEngine templateEngine;

    public TeamDetailsServlet(TeamService teamService, SpringTemplateEngine templateEngine) {
        this.teamService = teamService;
        this.templateEngine = templateEngine;
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String teamId = req.getParameter("teamId");
        String playerId = req.getParameter("playerId");

        try {
            teamService.addPlayerToTeam(Long.parseLong(teamId), Long.parseLong(playerId));
        } catch (NumberFormatException e) {
            resp.sendRedirect("/servlet/teams?errorMessage=" + URLEncoder.encode("Invalid team id", StandardCharsets.UTF_8));
            return;
        } catch (IllegalArgumentException e) {
            resp.sendRedirect("/servlet/players?teamId=" + teamId + "&errorMessage="
                    + URLEncoder.encode(e.getMessage(), StandardCharsets.UTF_8));
            return;
        }
        resp.sendRedirect("/servlet/teamDetails?teamId=" + teamId);
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        IWebExchange webExchange = JakartaServletWebApplication
                .buildApplication(getServletContext())
                .buildExchange(req, resp);
        WebContext context = new WebContext(webExchange);

        String rawTeamId = req.getParameter("teamId");
        Team team;
        try {
            team = teamService.findById(Long.parseLong(rawTeamId));
        } catch (NumberFormatException e) {
            resp.sendRedirect("/servlet/teams?errorMessage=" + URLEncoder.encode("Invalid team id", StandardCharsets.UTF_8));
            return;
        } catch (IllegalArgumentException e) {
            resp.sendRedirect("/servlet/teams?errorMessage=" + URLEncoder.encode(e.getMessage(), StandardCharsets.UTF_8));
            return;
        }
        context.setVariable("team", team);
        context.setVariable("players", team.getPlayers());
        context.setVariable("errorMessage", req.getParameter("errorMessage"));
        templateEngine.process("teamDetails", context, resp.getWriter());
    }
}

package mk.ukim.finki.wp.lab.web.servlet;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import mk.ukim.finki.wp.lab.model.Team;
import mk.ukim.finki.wp.lab.service.TeamService;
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
        String rawPlayerId = req.getParameter("playerId");

        Long parsedTeamId;
        try {
            parsedTeamId = Long.parseLong(teamId);
        } catch (NumberFormatException e) {
            resp.sendRedirect("/servlet/teams?errorMessage=" + URLEncoder.encode("Invalid team id", StandardCharsets.UTF_8));
            return;
        }

        try {
            // fix: an unselected radio button is not sent at all -> playerId == null.
            // Long.parseLong(null) threw NumberFormatException and the user got "Invalid team id"
            // on the teams page; now null goes to the service, which says "Please select a player".
            Long playerId = (rawPlayerId == null || rawPlayerId.isBlank()) ? null : Long.parseLong(rawPlayerId);
            teamService.addPlayerToTeam(parsedTeamId, playerId);
        } catch (IllegalArgumentException e) {
            // NumberFormatException is a subclass of IllegalArgumentException - a bad playerId lands here too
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

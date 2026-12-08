package mk.ukim.finki.wp.lab.web.controller;

import mk.ukim.finki.wp.lab.model.Team;
import mk.ukim.finki.wp.lab.service.TeamService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

@Controller
public class TeamDetailsController {
    private final TeamService teamService;
    public TeamDetailsController(TeamService teamService) {
        this.teamService = teamService;
    }

    @PostMapping("/teamDetails")
    public String addPlayerToTeam(@RequestParam Long teamId,
                                  @RequestParam(required = false) Long playerId) {
        try {
            teamService.addPlayerToTeam(teamId, playerId);
        } catch (IllegalArgumentException e) {
            return "redirect:/players?teamId=" + teamId + "&errorMessage="
                    + URLEncoder.encode(e.getMessage(), StandardCharsets.UTF_8);
        }
        // POST-Redirect-GET: F5 on the details page repeats the GET, not the POST
        return "redirect:/teamDetails?teamId=" + teamId;
    }

    @GetMapping("/teamDetails")
    public String getTeamDetailsPage(@RequestParam(required = false) Long teamId, Model model) {
        if (teamId == null) {
            return "redirect:/teams";
        }
        Team team;
        try {
            team = teamService.findById(teamId);
        } catch (IllegalArgumentException e) {
            return "redirect:/teams";
        }
        model.addAttribute("team", team);
        return "teamDetails";
    }
}

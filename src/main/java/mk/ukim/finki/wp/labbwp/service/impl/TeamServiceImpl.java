package mk.ukim.finki.wp.labbwp.service.impl;

import mk.ukim.finki.wp.labbwp.model.League;
import mk.ukim.finki.wp.labbwp.model.Player;
import mk.ukim.finki.wp.labbwp.model.Team;
import mk.ukim.finki.wp.labbwp.repository.LeagueRepository;
import mk.ukim.finki.wp.labbwp.repository.PlayerRepository;
import mk.ukim.finki.wp.labbwp.repository.TeamRepository;
import mk.ukim.finki.wp.labbwp.service.TeamService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
public class TeamServiceImpl implements TeamService {

    private final TeamRepository teamRepository;
    private final PlayerRepository playerRepository;
    private final LeagueRepository leagueRepository;
    public TeamServiceImpl(TeamRepository teamRepository, PlayerRepository playerRepository, LeagueRepository leagueRepository) {
        this.teamRepository = teamRepository;
        this.playerRepository = playerRepository;
        this.leagueRepository = leagueRepository;
    }


    @Override
    public List<Team> listTeams() {
        return teamRepository.findAll();
    }

    @Override
    public Team findById(Long id) {
        return teamRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Team not found"));
    }

    @Override
    @Transactional
    public Team addPlayerToTeam(Long teamId, Long playerId) {
        if (playerId == null) {
            throw new IllegalArgumentException("Player not selected");
        }
        Team team = findById(teamId);
        Player player = playerRepository.findByPlayerId(playerId)
                .orElseThrow(() -> new IllegalArgumentException("Player not found"));


        teamRepository.findAll().stream()
                .filter(t -> t.getPlayers().stream()
                        .anyMatch(p -> p.getPlayerId().equals(player.getPlayerId())))
                .findFirst()
                .ifPresent(t -> {
                    throw new IllegalArgumentException("Player already plays for " + t.getName());
                });

        if (team.getPlayers().stream().anyMatch(p -> p.getJerseyNumber() == player.getJerseyNumber())) {
            throw new IllegalArgumentException(
                    "Jersey number " + player.getJerseyNumber() + " is already taken in this team");
        }

        team.getPlayers().add(player);
        player.setTeam(team);
        playerRepository.save(player);
        return teamRepository.save(team);
    }

    @Override
    public Team create(String name, String city, Long leagueId) {
        if(name==null || city==null || name.isEmpty() || city.isEmpty() || leagueId==null) {
            throw new IllegalArgumentException("Team name and city and leagueId are mandatory");
        }
        League l = leagueRepository.findById(leagueId).orElseThrow(() -> new IllegalArgumentException("League not found"));
        return teamRepository.save(new Team(name, city, l));
    }

    @Override
    public Team update(Long id, String name, String city, Long leagueId) {
        if(name==null || city==null || name.isEmpty() || city.isEmpty() || leagueId==null || id==null) {
            throw new IllegalArgumentException("Id, team name, city and leagueId are mandatory");
        }
        League l = leagueRepository.findById(leagueId).orElseThrow(() -> new IllegalArgumentException("League not found"));
        Team t =  teamRepository.findById(id).orElseThrow(() -> new IllegalArgumentException("Team not found"));
        t.setName(name);
        t.setCity(city);
        t.setLeague(l);
        return teamRepository.save(t);
    }

    @Override
    @Transactional
    public void deleteById(Long id) {
        Team team = findById(id);
        for (Player p : team.getPlayers()) {
            p.setTeam(null);
            playerRepository.save(p);
        }
        team.getPlayers().clear();
        teamRepository.deleteById(id);
    }

    @Override
    public List<Team> findAllByLeague(Long leagueId) {
        return teamRepository.findAllByLeague_Id(leagueId);
    }
}

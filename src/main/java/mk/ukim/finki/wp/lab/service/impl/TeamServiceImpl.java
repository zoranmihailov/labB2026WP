package mk.ukim.finki.wp.lab.service.impl;

import mk.ukim.finki.wp.lab.model.League;
import mk.ukim.finki.wp.lab.model.Player;
import mk.ukim.finki.wp.lab.model.Team;
import mk.ukim.finki.wp.lab.repository.LeagueRepository;
import mk.ukim.finki.wp.lab.repository.PlayerRepository;
import mk.ukim.finki.wp.lab.repository.TeamRepository;
import mk.ukim.finki.wp.lab.service.TeamService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class TeamServiceImpl implements TeamService {

    private final TeamRepository teamRepository;
    private final PlayerRepository playerRepository;
    private final LeagueRepository leagueRepository;

    public TeamServiceImpl(TeamRepository teamRepository, PlayerRepository playerRepository,
                           LeagueRepository leagueRepository) {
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
        // fix: findById(null) in Spring Data throws InvalidDataAccessApiUsageException,
        // which is NOT an IllegalArgumentException -> the controllers would not catch it (500)
        if (id == null) {
            throw new IllegalArgumentException("Team not selected");
        }
        return teamRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Team with id " + id + " does not exist"));
    }

    @Override
    @Transactional
    public Team addPlayerToTeam(Long teamId, Long playerId) {
        if (playerId == null) {
            throw new IllegalArgumentException("Please select a player");
        }
        Team team = findById(teamId);
        Player player = playerRepository.findByPlayerId(playerId)
                .orElseThrow(() -> new IllegalArgumentException("Player with id " + playerId + " does not exist"));

        // fix: the spec says this check is based on player.team (the owner of the relation),
        // instead of loading every team and every player list
        if (player.getTeam() != null) {
            throw new IllegalArgumentException("Player already plays for " + player.getTeam().getName());
        }

        if (team.getPlayers().stream().anyMatch(p -> p.getJerseyNumber() == player.getJerseyNumber())) {
            throw new IllegalArgumentException(
                    "Jersey number " + player.getJerseyNumber() + " is already taken in this team");
        }

        player.setTeam(team);
        team.getPlayers().add(player);
        playerRepository.save(player);
        return teamRepository.save(team);
    }

    @Override
    public Team create(String name, String city, Long leagueId) {
        validate(name, city);
        League league = findLeague(leagueId);
        return teamRepository.save(new Team(name.trim(), city.trim(), league));
    }

    @Override
    public Team update(Long id, String name, String city, Long leagueId) {
        Team team = findById(id);
        validate(name, city);
        League league = findLeague(leagueId);

        // only name, city and league change - the players stay (they point to the team, not the other way)
        team.setName(name.trim());
        team.setCity(city.trim());
        team.setLeague(league);
        return teamRepository.save(team);
    }

    @Override
    @Transactional
    public void deleteById(Long id) {
        Team team = findById(id);
        // the players point to the team with a foreign key - release them first,
        // otherwise the database rejects the delete. After this they can join another team.
        for (Player p : team.getPlayers()) {
            p.setTeam(null);
            playerRepository.save(p);
        }
        team.getPlayers().clear();
        teamRepository.delete(team);
    }

    @Override
    public List<Team> findAllByLeague(Long leagueId) {
        return teamRepository.findAllByLeague_Id(leagueId);
    }

    // fix: isBlank instead of isEmpty - "   " is not a valid name either; one place for create and update
    private void validate(String name, String city) {
        if (name == null || name.isBlank() || city == null || city.isBlank()) {
            throw new IllegalArgumentException("Team name and city are required");
        }
    }

    private League findLeague(Long leagueId) {
        if (leagueId == null) {
            throw new IllegalArgumentException("Please select a league");
        }
        return leagueRepository.findById(leagueId)
                .orElseThrow(() -> new IllegalArgumentException("League with id " + leagueId + " does not exist"));
    }
}

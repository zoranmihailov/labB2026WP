package mk.ukim.finki.wp.lab.bootstrap;

import jakarta.annotation.PostConstruct;
import mk.ukim.finki.wp.lab.model.League;
import mk.ukim.finki.wp.lab.model.Player;
import mk.ukim.finki.wp.lab.model.Team;
import mk.ukim.finki.wp.lab.repository.LeagueRepository;
import mk.ukim.finki.wp.lab.repository.PlayerRepository;
import mk.ukim.finki.wp.lab.repository.TeamRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class DataHolder {
    private final LeagueRepository leagueRepository;
    private final TeamRepository teamRepository;
    private final PlayerRepository playerRepository;

    public DataHolder(LeagueRepository leagueRepository, TeamRepository teamRepository,
                      PlayerRepository playerRepository) {
        this.leagueRepository = leagueRepository;
        this.teamRepository = teamRepository;
        this.playerRepository = playerRepository;
    }

    @PostConstruct
    public void init() {
        // 1) leagues first - the teams point to them
        if (leagueRepository.count() == 0) {
            leagueRepository.save(new League("La Liga", "Spain", "Top Spanish football league"));
            leagueRepository.save(new League("Premier League", "England", "Top English football league"));
            leagueRepository.save(new League("Bundesliga", "Germany", "Top German football league"));
        }

        // 2) then the teams (each with a saved league, without players)
        if (teamRepository.count() == 0) {
            // fix: findAll() without ORDER BY has no guaranteed order - sort by id
            List<League> leagues = leagueRepository.findAll(Sort.by("id"));
            League laLiga = leagues.get(0);
            League premierLeague = leagues.get(1);
            League bundesliga = leagues.get(2);

            teamRepository.save(new Team("Real Madrid", "Madrid", laLiga));
            teamRepository.save(new Team("Barcelona", "Barcelona", laLiga));
            teamRepository.save(new Team("Manchester City", "Manchester", premierLeague));
            teamRepository.save(new Team("Bayern Munich", "Munich", bundesliga));
            teamRepository.save(new Team("Borussia Dortmund", "Dortmund", bundesliga));
        }

        // 3) players last - fix: all of them WITHOUT a team ("тимовите без играчи" in the spec),
        //    so the whole flow (add player -> already plays for / jersey taken) can be tested.
        //    Jersey number 9 three times and 5 twice.
        if (playerRepository.count() == 0) {
            playerRepository.save(new Player("Jude", "Bellingham", "Midfielder", 5));
            playerRepository.save(new Player("Vinicius", "Junior", "Forward", 7));
            playerRepository.save(new Player("Erling", "Haaland", "Forward", 9));
            playerRepository.save(new Player("Kevin", "De Bruyne", "Midfielder", 17));
            playerRepository.save(new Player("Harry", "Kane", "Forward", 9));
            playerRepository.save(new Player("Jamal", "Musiala", "Midfielder", 42));
            playerRepository.save(new Player("Dusan", "Vlahovic", "Forward", 9));
            playerRepository.save(new Player("Ousmane", "Dembele", "Winger", 10));
            playerRepository.save(new Player("Federico", "Chiesa", "Winger", 14));
            playerRepository.save(new Player("Marquinhos", "Correa", "Defender", 5));
        }
    }
}

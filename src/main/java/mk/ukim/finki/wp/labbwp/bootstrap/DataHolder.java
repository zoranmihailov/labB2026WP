package mk.ukim.finki.wp.labbwp.bootstrap;

import jakarta.annotation.PostConstruct;
import mk.ukim.finki.wp.labbwp.model.League;
import mk.ukim.finki.wp.labbwp.model.Player;
import mk.ukim.finki.wp.labbwp.model.Team;
import mk.ukim.finki.wp.labbwp.repository.LeagueRepository;
import mk.ukim.finki.wp.labbwp.repository.PlayerRepository;
import mk.ukim.finki.wp.labbwp.repository.TeamRepository;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class DataHolder {
    private final LeagueRepository leagueRepository;
    private final TeamRepository teamRepository;
    private final PlayerRepository playerRepository;

    public DataHolder(LeagueRepository leagueRepository,TeamRepository teamRepository,PlayerRepository playerRepository) {
        this.leagueRepository = leagueRepository;
        this.teamRepository = teamRepository;
        this.playerRepository = playerRepository;
    }

    @PostConstruct
    public void init() {
        // 1) прво лигите
        if (leagueRepository.count() == 0) {
            leagueRepository.save(new League("La Liga", "Spain", "Top Spanish football league"));
            leagueRepository.save(new League("Premier League", "England", "Top English football league"));
            leagueRepository.save(new League("Bundesliga", "Germany", "Top German football league"));
        }

        // 2) потоа тимовите (секој со зачувана лига, без играчи)
        if (teamRepository.count() == 0) {
            List<League> leagues = leagueRepository.findAll();
            League laLiga = leagues.get(0);
            League premierLeague = leagues.get(1);
            League bundesliga = leagues.get(2);

            teamRepository.save(new Team("Real Madrid", "Madrid", laLiga));
            teamRepository.save(new Team("Barcelona", "Barcelona", laLiga));
            teamRepository.save(new Team("Manchester City", "Manchester", premierLeague));
            teamRepository.save(new Team("Bayern Munich", "Munich", bundesliga));
            teamRepository.save(new Team("Borussia Dortmund", "Dortmund", bundesliga));
        }

        // 3) на крај играчите (број 9 x3, број 5 x2, двајца без тим)
        if (playerRepository.count() == 0) {
            List<Team> teams = teamRepository.findAll();
            Team realMadrid = teams.get(0);
            Team barcelona = teams.get(1);
            Team manCity = teams.get(2);
            Team bayern = teams.get(3);
            Team dortmund = teams.get(4);

            playerRepository.save(new Player("Jude", "Bellingham", "Midfielder", 5, realMadrid));
            playerRepository.save(new Player("Vinicius", "Junior", "Forward", 7, realMadrid));
            playerRepository.save(new Player("Erling", "Haaland", "Forward", 9, manCity));
            playerRepository.save(new Player("Kevin", "De Bruyne", "Midfielder", 17, manCity));
            playerRepository.save(new Player("Harry", "Kane", "Forward", 9, bayern));
            playerRepository.save(new Player("Jamal", "Musiala", "Midfielder", 42, bayern));
            playerRepository.save(new Player("Dusan", "Vlahovic", "Forward", 9, dortmund));
            playerRepository.save(new Player("Ousmane", "Dembele", "Winger", 10, barcelona));
            playerRepository.save(new Player("Federico", "Chiesa", "Winger", 14, null));
            playerRepository.save(new Player("Marquinhos", "Correa", "Defender", 5, null));
        }
    }
}
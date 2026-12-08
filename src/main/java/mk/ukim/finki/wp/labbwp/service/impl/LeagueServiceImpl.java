package mk.ukim.finki.wp.labbwp.service.impl;

import mk.ukim.finki.wp.labbwp.model.League;
import mk.ukim.finki.wp.labbwp.repository.LeagueRepository;
import mk.ukim.finki.wp.labbwp.service.LeagueService;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class LeagueServiceImpl implements LeagueService {
    private final LeagueRepository leagueRepository;
    public LeagueServiceImpl(LeagueRepository leagueRepository) {
        this.leagueRepository = leagueRepository;
    }

    @Override
    public List<League> listLeagues() {
        return leagueRepository.findAll();
    }
}

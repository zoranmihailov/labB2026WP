package mk.ukim.finki.wp.labbwp.repository;

import mk.ukim.finki.wp.labbwp.model.League;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface LeagueRepository extends JpaRepository<League, Long> { }

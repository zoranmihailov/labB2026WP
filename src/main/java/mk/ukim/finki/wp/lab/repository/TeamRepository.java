package mk.ukim.finki.wp.lab.repository;

import mk.ukim.finki.wp.lab.model.Team;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TeamRepository extends JpaRepository<Team, Long> {
    List<Team> findAllByLeague_Id(Long leagueId);
}

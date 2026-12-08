package mk.ukim.finki.wp.labbwp.repository;

import mk.ukim.finki.wp.labbwp.model.Team;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface TeamRepository extends JpaRepository<Team,Long> {
    List<Team> findAllByLeague_Id(Long leagueId);
}
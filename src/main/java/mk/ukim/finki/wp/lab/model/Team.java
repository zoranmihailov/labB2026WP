package mk.ukim.finki.wp.lab.model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
@Entity
public class Team {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String name;
    private String city;

    @ManyToOne
    private League league;

    // fix: = new ArrayList<>() - a team created with "new Team(...)" has an empty list instead of null,
    // so team.getPlayers().size() / .add(...) never throw NullPointerException
    @OneToMany(mappedBy = "team")
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private List<Player> players = new ArrayList<>();

    public Team(String name, String city, League league) {
        this.name = name;
        this.city = city;
        this.league = league;
    }
}

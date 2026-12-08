package mk.ukim.finki.wp.lab.model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@Entity
public class Player {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long playerId;
    private String firstName;
    private String lastName;
    private String position;
    private int jerseyNumber;

    // owner of the relation: the foreign key team_id is in the player table; null = no team
    @ManyToOne
    private Team team;

    // fix: no team parameter - the spec says the initial teams have no players,
    // a player gets a team only through addPlayerToTeam
    public Player(String firstName, String lastName, String position, int jerseyNumber) {
        this.firstName = firstName;
        this.lastName = lastName;
        this.position = position;
        this.jerseyNumber = jerseyNumber;
    }
}

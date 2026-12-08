package mk.ukim.finki.wp.labbwp.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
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

    @ManyToOne
    private Team team;

    public Player(String firstName, String lastName, String position, int jerseyNumber,  Team team) {
        this.firstName = firstName;
        this.lastName = lastName;
        this.position = position;
        this.jerseyNumber = jerseyNumber;
        this.team = team;
    }
}

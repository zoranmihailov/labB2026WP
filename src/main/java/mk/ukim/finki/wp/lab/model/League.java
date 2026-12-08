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
public class League {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String name;
    private String country;
    private String description;

    @OneToMany(mappedBy = "league")
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private List<Team> teams = new ArrayList<>();

    public League(String name, String country, String description) {
        this.name = name;
        this.country = country;
        this.description = description;
    }
}

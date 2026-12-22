package mk.ukim.finki.wp.lab1.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.util.ArrayList;
import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Entity
public class League {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String name;
    private String country;
    private String description;
    @Column(unique = true)
    private String managerUsername;
    @OneToMany(mappedBy = "league")
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private List<Team> teams;

    public League(String name, String country, String description) {
        this.name = name;
        this.country = country;
        this.description = description;
        this.teams = new ArrayList<>();
    }

    public League(String name, String country, String description, String managerUsername) {
        this.name = name;
        this.country = country;
        this.description = description;
        this.managerUsername = managerUsername;
        this.teams = new ArrayList<>();
    }
}

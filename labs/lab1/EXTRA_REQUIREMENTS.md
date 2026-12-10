# Lab 3 – guide for extra requirements

Every change goes through the same layers. Work bottom-up and compile after each step:

```
entity → repository → service → controller → template
```

| Requirement sounds like...                   | Section |
|----------------------------------------------|---------|
| "add attribute X to team/player"             | 1       |
| "search / filter / sort"                     | 2       |
| "don't allow X" / "show error when X"        | 3       |
| "remove player from team"                    | 4       |
| "transfer player to another team"            | 5       |
| "show only players without a team"           | 6       |
| "page that shows league and its teams"       | 7       |
| "add / edit / delete leagues"                | 8       |
| "add a new entity" (coach, stadium, sponsor) | 9       |
| something breaks                             | 10      |
| questions they may ask                       | 11      |
| likes, player form, captain, games, pages, dates | 12 |

**Three rules to remember**

1. The relationship is saved through the side that has the column: `player.setTeam(...)`. Changing only `team.getPlayers()` saves nothing.
2. A repository method needs no implementation. Spring writes the query from the method name.
3. `DataHolder` skips tables that already have rows, so new starting data doesn't show up in Postgres. To start over, stop the app, run this in the IntelliJ database console, and start it again (**deletes all data**):
   ```sql
   drop table player, team, league;
   ```

---

## 1. Add a field (example: `foundedYear` on `Team`)

1. **`Team.java`**: Hibernate adds the column by itself (`ddl-auto=update`).
   ```java
   private Integer foundedYear;
   ```
   Use `Integer`, **not `int`**. `int` makes the column `not null`, Postgres refuses to add it because the existing teams have no value, and the app breaks.
2. **`TeamService` + `TeamServiceImpl`**: add the parameter to `create` and `update`, and set it.
   ```java
   Team team = new Team(name, city, new ArrayList<>(), league);
   team.setFoundedYear(foundedYear);
   return teamRepository.save(team);
   ```
3. **`TeamController`**: add it to `saveTeam` and `editTeam`, and pass it on.
   ```java
   @RequestParam(required = false) Integer foundedYear
   ```
4. **`team-form.html`**: `name` must match the `@RequestParam` name.
   ```html
   <label for="foundedYear">Founded year</label>
   <input type="number" id="foundedYear" name="foundedYear" th:value="${team?.foundedYear}">
   ```
5. **`listTeams.html`**: add `<th>Founded</th>` and `<td th:text="${t.foundedYear}"></td>`.

---

## 2. Search / filter / sort

Pick the method name and put it in the repository:

| Need                        | Repository method |
|-----------------------------|-------------------|
| name contains text          | `List<Team> findAllByNameContainingIgnoreCase(String text);` |
| teams in a league           | `List<Team> findAllByLeague_Id(Long leagueId);` (already there) |
| league **and** name         | `List<Team> findAllByLeague_IdAndNameContainingIgnoreCase(Long leagueId, String text);` |
| greater than                | `List<Team> findAllByFoundedYearGreaterThan(Integer year);` |
| sorted A → Z                | `List<Team> findAllByOrderByNameAsc();` |
| players by position         | `List<Player> findAllByPosition(String position);` |
| count players in a team     | `long countByTeam_Id(Long teamId);` |
| does it exist               | `boolean existsByNameIgnoreCase(String name);` |

If the name gets too long or can't express it, write the query. It uses class and field names, not table names:
```java
@Query("select t from Team t order by size(t.players) desc")
List<Team> findAllByMostPlayers();
```

Methods in `TeamRepository` that return teams **for a servlet** also need this line above them:
```java
@EntityGraph(attributePaths = {"players", "league"})
```

### Full example: search by name

**`TeamService` + `TeamServiceImpl`**
```java
@Override
public List<Team> searchByName(String text) {
    return teamRepository.findAllByNameContainingIgnoreCase(text);
}
```

**`TeamController.getTeamsPage`**: add `@RequestParam(required = false) String search`, then:
```java
List<Team> teams;
if (leagueId != null) {
    teams = teamService.findAllByLeague(leagueId);
} else if (search != null && !search.isBlank()) {
    teams = teamService.searchByName(search);
} else {
    teams = teamService.listTeams();
}
model.addAttribute("search", search);
```

**`listTeams.html`**: next to the league filter
```html
<form class="filter" action="/teams" method="GET">
    <label for="search">Name:</label>
    <input type="text" id="search" name="search" th:value="${search}">
    <input type="submit" value="Search">
</form>
```

---

## 3. Business rule ("don't allow X")

Throw an `IllegalArgumentException` **in the service**. The controllers for adding and editing already catch it and show the message.

```java
// max 5 players per team (in addPlayerToTeam)
if (team.getPlayers().size() >= 5) {
    throw new IllegalArgumentException("Team " + team.getName() + " already has 5 players");
}

// unique team name (in create)
if (teamRepository.existsByNameIgnoreCase(name)) {
    throw new IllegalArgumentException("Team " + name + " already exists");
}

// unique team name (in update), ignoring the team being edited
if (teamRepository.existsByNameIgnoreCaseAndIdNot(name, id)) {
    throw new IllegalArgumentException("Team " + name + " already exists");
}
```

`deleteTeam` in `TeamController` doesn't catch anything yet. If the rule is about deleting, wrap it:
```java
try {
    teamService.deleteById(id);
    return "redirect:/teams";
} catch (IllegalArgumentException e) {
    return "redirect:/teams?errorMessage=" + URLEncoder.encode(e.getMessage(), StandardCharsets.UTF_8);
}
```

---

## 4. Remove a player from a team

**`TeamService` + `TeamServiceImpl`**
```java
@Override
@Transactional
public void removePlayerFromTeam(Long teamId, Long playerId) {
    Player player = playerRepository.findByPlayerId(playerId)
            .orElseThrow(() -> new IllegalArgumentException("Player not found"));
    if (player.getTeam() == null || !player.getTeam().getId().equals(teamId)) {
        throw new IllegalArgumentException("Player is not in this team");
    }
    player.setTeam(null);
    playerRepository.save(player);
}
```

**`TeamDetailsController`**
```java
@PostMapping("/teamDetails/remove")
public String removePlayer(@RequestParam Long teamId, @RequestParam Long playerId) {
    teamService.removePlayerFromTeam(teamId, playerId);
    return "redirect:/teamDetails?teamId=" + teamId;
}
```

**`teamDetails.html`**: at the end of the `<li>`
```html
<form th:action="@{/teamDetails/remove}" method="POST">
    <input type="hidden" name="teamId" th:value="${team.id}">
    <input type="hidden" name="playerId" th:value="${p.playerId}">
    <input class="delete" type="submit" value="Remove">
</form>
```

---

## 5. Transfer a player to another team

**`TeamService` + `TeamServiceImpl`**
```java
@Override
@Transactional
public void transferPlayer(Long playerId, Long newTeamId) {
    Player player = playerRepository.findByPlayerId(playerId)
            .orElseThrow(() -> new IllegalArgumentException("Player not found"));
    Team newTeam = findById(newTeamId);
    if (newTeam.equals(player.getTeam())) {
        throw new IllegalArgumentException("Player already plays for " + newTeam.getName());
    }
    if (newTeam.getPlayers().stream().anyMatch(p -> p.getJerseyNumber() == player.getJerseyNumber())) {
        throw new IllegalArgumentException("Jersey number " + player.getJerseyNumber() + " is already taken in this team");
    }
    player.setTeam(newTeam);
    playerRepository.save(player);
}
```

**`TeamDetailsController`**: also add `model.addAttribute("teams", teamService.listTeams());` to `getTeamDetailsPage`.
```java
@PostMapping("/teamDetails/transfer")
public String transferPlayer(@RequestParam Long playerId, @RequestParam Long newTeamId) {
    try {
        teamService.transferPlayer(playerId, newTeamId);
        return "redirect:/teamDetails?teamId=" + newTeamId;
    } catch (IllegalArgumentException e) {
        return "redirect:/teams?errorMessage=" + URLEncoder.encode(e.getMessage(), StandardCharsets.UTF_8);
    }
}
```

**`teamDetails.html`**: at the end of the `<li>`
```html
<form th:action="@{/teamDetails/transfer}" method="POST">
    <input type="hidden" name="playerId" th:value="${p.playerId}">
    <select name="newTeamId">
        <option th:each="t : ${teams}" th:unless="${t.id == team.id}"
                th:value="${t.id}" th:text="${t.name}"></option>
    </select>
    <input type="submit" value="Transfer">
</form>
```

---

## 6. Show only players without a team

```java
// PlayerRepository
List<Player> findAllByTeamIsNull();

// PlayerService + PlayerServiceImpl
@Override
public List<Player> listFreePlayers() {
    return playerRepository.findAllByTeamIsNull();
}
```
In `PlayerController`, use `playerService.listFreePlayers()` instead of `listPlayers()`.

Only do this if they ask. The lab wants the message `Player already plays for ...`, and you can't trigger it from the page when those players are hidden.

---

## 7. League page with its teams

`League` already has the `teams` list, so no new query is needed. `LeagueService` needs `findById`:
```java
@Override
public League findById(Long id) {
    return leagueRepository.findById(id).orElseThrow(() -> new IllegalArgumentException("League not found"));
}
```

**New `LeagueController`**
```java
@GetMapping("/leagues/{id}")
public String getLeagueDetails(@PathVariable Long id, Model model) {
    League league;
    try {
        league = leagueService.findById(id);
    } catch (IllegalArgumentException e) {
        return "redirect:/teams?errorMessage=LeagueNotFound";
    }
    model.addAttribute("league", league);
    return "leagueDetails";
}
```

**New `leagueDetails.html`**: copy `teamDetails.html` and replace what's inside `<header>` and `<main>`
```html
<h1 th:text="${league.name}"></h1>

<h2>Teams in this league:</h2>
<ul>
    <li th:each="t : ${league.teams}" th:text="${t.name}"></li>
</ul>
<p th:if="${#lists.isEmpty(league.teams)}">No teams yet</p>
```

Link to it from `listTeams.html`: `<a th:href="@{/leagues/{id}(id=${t.league.id})}" th:text="${t.league.name}"></a>`

---

## 8. Add / edit / delete leagues

Copy the Team pattern and rename. `save` and `deleteById` already come from `JpaRepository`.

**`LeagueService` + `LeagueServiceImpl`** (plus `findById` from section 7)
```java
@Override
public League create(String name, String country, String description) {
    validate(name);
    return leagueRepository.save(new League(name, country, description));
}

@Override
public League update(Long id, String name, String country, String description) {
    validate(name);
    League league = findById(id);
    league.setName(name);
    league.setCountry(country);
    league.setDescription(description);
    return leagueRepository.save(league);
}

@Override
public void deleteById(Long id) {
    if (teamRepository.existsByLeague_Id(id)) {
        throw new IllegalArgumentException("League has teams and cannot be deleted");
    }
    leagueRepository.deleteById(id);
}

private void validate(String name) {
    if (name == null || name.isBlank()) {
        throw new IllegalArgumentException("Name must not be empty");
    }
}
```
Inject `TeamRepository` into `LeagueServiceImpl`, and add `boolean existsByLeague_Id(Long leagueId);` to it. Without that check, the database refuses to delete a league that has teams and you get a 500.

**`LeagueController`**: the same methods as `TeamController`, with the same `try/catch`

| Method | Path                        | Returns             |
|--------|-----------------------------|---------------------|
| GET    | `/leagues`                  | `listLeagues`       |
| GET    | `/leagues/league-form`      | `league-form`       |
| GET    | `/leagues/league-form/{id}` | `league-form`       |
| POST   | `/leagues/add`              | `redirect:/leagues` |
| POST   | `/leagues/edit/{id}`        | `redirect:/leagues` |
| POST   | `/leagues/delete/{id}`      | `redirect:/leagues` |

**Templates**: copy `listTeams.html` → `listLeagues.html` and `team-form.html` → `league-form.html`.

---

## 9. New entity (example: `Coach`, one per team)

**`model/Coach.java`**
```java
@Data
@NoArgsConstructor
@Entity
public class Coach {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String name;
    @OneToOne
    private Team team;

    public Coach(String name, Team team) {
        this.name = name;
        this.team = team;
    }
}
```

**`repository/CoachRepository.java`**
```java
public interface CoachRepository extends JpaRepository<Coach, Long> {
    Optional<Coach> findByTeam_Id(Long teamId);
}
```

**`TeamServiceImpl.deleteById`**: free the coach before `teamRepository.delete(team)`, the same way the players are freed. Otherwise the database refuses to delete the team.
```java
coachRepository.findByTeam_Id(id).ifPresent(coach -> coach.setTeam(null));
```

Then add a service, controller and template like in section 8.

**Which annotation?** Read it from the class you're in: "many **players** to one **team**".

| Sentence                                        | Annotation    | Where |
|-------------------------------------------------|---------------|-------|
| a player has one team, a team has many players  | `@ManyToOne`  | on `Player.team` |
| the other side of that                          | `@OneToMany(mappedBy = "team")` | on `Team.players` |
| a coach has one team, a team has one coach      | `@OneToOne`   | on `Coach.team` |
| a sponsor has many teams, a team has many sponsors | `@ManyToMany` | on one side, the other gets `mappedBy` |

If both classes point to each other, put `@ToString.Exclude` and `@EqualsAndHashCode.Exclude` on one side.

---

## 10. Something breaks

| You see                                              | Usual cause |
|------------------------------------------------------|-------------|
| **Connection to localhost:5432 refused**             | Postgres isn't running: `sudo systemctl start postgresql` |
| **password authentication failed**                   | wrong password in `application-prod.properties` |
| **LazyInitializationException**                      | a list is read after the session closed. Add `@EntityGraph` to the repository method |
| **StackOverflowError**                               | missing `@ToString.Exclude` / `@EqualsAndHashCode.Exclude` on a list |
| **No default constructor for entity**                | missing `@NoArgsConstructor` |
| **No property 'x' found for type 'Team'**            | typo in a repository method name |
| **violates foreign key constraint**                  | deleting something other rows still point to |
| **column ... does not exist**                        | you added an `int` field to a table with data. Use `Integer` |
| change isn't saved, but there's no error             | you changed the `mappedBy` list instead of `player.setTeam(...)` |
| new `DataHolder` data doesn't show up                | the table already has rows (rule 3 at the top) |
| **400 Bad Request**                                  | required `@RequestParam` missing, or text sent to a `Long` |
| **405 Method Not Allowed**                           | form says GET but the controller has `@PostMapping` (or the reverse) |
| **500 "template might not exist"**                   | returned name ≠ file name in `templates/` |
| design doesn't update                                | browser cache: `Ctrl+Shift+R` |

---

## 11. Questions they may ask

- **What's the difference between JPA, Hibernate and Spring Data JPA?** JPA is the specification (the annotations), Hibernate implements it and writes the SQL, and Spring Data JPA generates the repositories.
- **What does `mappedBy` mean?** "The relationship is stored on the other side, in that field." The `player` table has `team_id`, and the `team` table has nothing about players.
- **Why `@Transactional` on `deleteById`?** It frees the players and deletes the team. Either both happen or neither does.
- **Why does JPA need a constructor without arguments?** It creates an empty object first, then fills in the fields from the row.
- **What does `ddl-auto` do?** `update` changes the tables to match the entities and keeps the data. `create-drop` creates them on start and deletes them on stop.
- **What does `@EntityGraph` do here?** It loads players and league together with the team. `@OneToMany` is lazy, and the servlets read the list after the session is closed.
- **Why two profiles?** The same code runs on H2 (`dev`) or Postgres (`prod`) by changing one word.

---

## 12. More things they could give

**Like button / counter**: `private Integer likes;` on `Team`. Old teams have `null`, so check for it. Call it from `@PostMapping("/teams/like/{id}")`, with a form like the Delete one.
```java
@Transactional
public void like(Long id) {
    Team team = findById(id);
    team.setLikes(team.getLikes() == null ? 1 : team.getLikes() + 1);
    teamRepository.save(team);
}
```

**Add a player**: copy the `team-form` page and the `saveTeam` method. In `PlayerServiceImpl`:
```java
public Player create(String firstName, String lastName, String position, Integer jerseyNumber) {
    if (jerseyNumber == null || jerseyNumber < 0 || jerseyNumber > 99) {
        throw new IllegalArgumentException("Jersey number must be between 0 and 99");
    }
    return playerRepository.save(new Player(firstName, lastName, position, jerseyNumber));
}
```

**Delete a player**: `playerRepository.deleteById(playerId);`. Nothing has to be freed first, because the player holds the `team_id`.

**League and name filter together**: put both inputs in one form. An empty text matches every name.
```java
String text = search == null ? "" : search;
return leagueId == null
        ? teamRepository.findAllByNameContainingIgnoreCase(text)
        : teamRepository.findAllByLeague_IdAndNameContainingIgnoreCase(leagueId, text);
```

**Team captain**: on `Team`. Without the two `Exclude` lines you get a `StackOverflowError`. Check that the player is in the team, and set the captain to `null` before removing, transferring or deleting that player.
```java
@OneToOne
@ToString.Exclude
@EqualsAndHashCode.Exclude
private Player captain;
```

**Games between teams**: an entity with two relationships to `Team`. Call it `Game`, because `match` is a reserved word in some databases. Don't allow a team to play itself, and delete its games before deleting the team.
```java
@ManyToOne
private Team homeTeam;
@ManyToOne
private Team awayTeam;

// GameRepository: all games of one team, pass the same id twice
List<Game> findAllByHomeTeam_IdOrAwayTeam_Id(Long homeTeamId, Long awayTeamId);
```

**Pages (3 teams per page)**: `page` starts from 0. Use `.getContent()` for the teams and `.getTotalPages()` for the links.
```java
Page<Team> result = teamRepository.findAll(PageRequest.of(page, 3, Sort.by("name")));
```

**Date field**: `private LocalDate foundedOn;`
```java
@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate foundedOn
```
```html
<input type="date" name="foundedOn" th:value="${team?.foundedOn}">
```

**Fixed choices (enum)**: always `STRING`, otherwise the database stores numbers. Send `Conference.values()` to the template for the `<select>`.
```java
@Enumerated(EnumType.STRING)
private Conference conference;
```

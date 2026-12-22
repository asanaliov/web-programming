# Lab 4 – Spring Security, step by step

How the Team Manager got login, roles and access control. Every step says **what** to do, **where**, and **why**.

---

## Logins

| Username | Password | Role | After login |
|---|---|---|---|
| `admin` | `admin` | ADMIN | `/teams` |
| `phil.jackson` | `phil` | MANAGER (NBA) | `/my-league` |
| `zeljko.obradovic` | `zeljko` | MANAGER (EuroLeague) | `/my-league` |
| `dusko.vujosevic` | `dusko` | MANAGER (ABA League) | `/my-league` |
| `user1` | `user1` | USER | `/teams` |
| `user2` | `user2` | USER | `/teams` |

---

## Step 1 – Dependencies (`pom.xml`)

```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-security</artifactId>
</dependency>
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-security-test</artifactId>
    <scope>test</scope>
</dependency>
<dependency>
    <groupId>org.thymeleaf.extras</groupId>
    <artifactId>thymeleaf-extras-springsecurity6</artifactId>
</dependency>
```

- `spring-boot-starter-security` is the real library (default scope `compile`).
- `-test` is only for tests, so it gets `<scope>test</scope>`.
- `thymeleaf-extras-springsecurity6` adds `sec:authorize` to templates.

**Why:** as soon as Spring Security is on the classpath, Boot auto-configures it. Every page then needs a login, and there's one user `user` with a generated password printed in the console.

**Maven scopes:** `compile` = everywhere; `runtime` = only when running, not when compiling; `test` = only in tests.

**Mistake I made:** making the `-test` artifact `runtime`. It "worked" because it pulls in security transitively, but `@EnableWebSecurity` etc. wouldn't compile and test code would ship to production.

---

## Step 2 – Users and roles

### 2.1 PasswordEncoder bean (`Lab1Application.java`)

```java
@Bean
public PasswordEncoder passwordEncoder() {
    return new BCryptPasswordEncoder(10);
}
```

**Why:** passwords are never stored as plain text, only as hashes. This bean is the hasher.

### 2.2 `config/WebSecurityConfig.java`

```java
@Configuration
@EnableWebSecurity
@EnableMethodSecurity      // turns on @PreAuthorize
public class WebSecurityConfig {
    private final PasswordEncoder passwordEncoder;

    public WebSecurityConfig(PasswordEncoder passwordEncoder) {
        this.passwordEncoder = passwordEncoder;
    }
}
```

- It must be in `mk.ukim.finki.wp.lab1.config`, under the package of the `@SpringBootApplication` class, or Spring never finds it.
- Constructor injection: Spring sees the `PasswordEncoder` parameter and passes in the bean from 2.1.

### 2.3 Users (`UserDetailsService` bean)

```java
@Bean
public UserDetailsService userDetailsService() {
    UserDetails admin = User.builder()
            .username("admin")
            .password(this.passwordEncoder.encode("admin"))
            .roles("ADMIN")
            .build();
    // ... same for the 3 managers (MANAGER), user1, user2 (USER)
    return new InMemoryUserDetailsManager(admin, philJackson, zeljkoObradovic, duskoVujosevic, user1, user2);
}
```

- Import **Spring's** `User`: `org.springframework.security.core.userdetails.User`.
- Always `passwordEncoder.encode(...)`. A plain string won't work.
- `.roles("ADMIN")` stores `ROLE_ADMIN` (Spring adds the prefix). So `hasRole('ADMIN')` leaves the prefix out, but `getAuthority().equals("ROLE_MANAGER")` includes it.
- Don't forget to pass every user to `InMemoryUserDetailsManager`, or that user can't log in.

### 2.4 Link manager ↔ league

`League.java`:
```java
@Column(unique = true)
private String managerUsername;
```
`LeagueRepository.java`:
```java
Optional<League> findByManagerUsername(String managerUsername);
```

- `unique = true`: one manager has exactly one league, and the database enforces it.
- `Optional`: a non-manager username (`user1`) has no league, so you're forced to handle "not found".

### 2.5 Fill `managerUsername` in `DataHolder`

- Add a 4-argument `League` constructor and use it when creating the leagues.
- **PostgreSQL trap:** the leagues already exist, so `if (leagueRepository.count() == 0)` is skipped and the new column stays `NULL`. The fix is a loop that runs on every start:

```java
for (League league : leagueRepository.findAll()) {
    if (league.getName().equals("NBA")) {
        league.setManagerUsername("phil.jackson");
    } else if (league.getName().equals("EuroLeague")) {
        league.setManagerUsername("zeljko.obradovic");
    } else if (league.getName().equals("ABA League")) {
        league.setManagerUsername("dusko.vujosevic");
    }
    leagueRepository.save(league);   // without this nothing is written
}
```

**Why `save` is needed:** `@PostConstruct` doesn't run in a transaction, so the entities are *detached*. Changing them only changes the Java object. Think of a photocopy: you have to hand it back.

---

## Step 3 – Access rules (`SecurityFilterChain`)

```java
@Bean
public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
    http
        .csrf(csrf -> csrf.ignoringRequestMatchers("/h2/**", "/servlet/**"))
        .headers(headers -> headers.frameOptions(HeadersConfigurer.FrameOptionsConfig::sameOrigin))
        .authorizeHttpRequests(requests -> requests
            .requestMatchers("/", "/login", "/error", "/access-denied", "/css/**", "/images/**").permitAll()
            .requestMatchers(HttpMethod.GET, "/teams", "/teamDetails").permitAll()
            .requestMatchers("/teams/team-form", "/teams/add").hasAnyRole("ADMIN", "MANAGER")
            .requestMatchers("/teams/team-form/{id}", "/teams/edit/{id}", "/players").hasAnyRole("ADMIN", "MANAGER")
            .requestMatchers(HttpMethod.POST, "/teamDetails").hasAnyRole("ADMIN", "MANAGER")
            .requestMatchers("/teams/delete/{id}").hasRole("ADMIN")
            .requestMatchers("/favorites/**").hasRole("USER")
            .requestMatchers("/my-league/**").hasRole("MANAGER")
            .requestMatchers("/h2/**", "/servlet/**").hasRole("ADMIN")
            .anyRequest().authenticated()
        )
        // formLogin, logout, exceptionHandling → steps 4 and 9
        ;
    return http.build();
}
```

- **Order matters:** rules are checked top to bottom and the first match wins. `anyRequest()` always goes last.
- `HttpMethod.GET` on `/teams` and `/teamDetails`: viewing is public, but `POST /teamDetails` (adding a player) is not.
- `/images/**` is allowed so the header picture loads for anonymous visitors.
- **CSRF stays on.** Thymeleaf adds a hidden `_csrf` field to every form that uses **`th:action`**. A form with a plain `action="..."` gets no token, so the POST gets a 403. That's why `playerList.html` had to change to `th:action="@{/teamDetails}"`.
- H2 console: `spring.h2.console.path=/h2` in `application-dev.properties` (the default is `/h2-console`). `frameOptions(sameOrigin)` is needed because the console uses frames.

---

## Step 4 – Login and logout

### Login page

`LoginController`:
```java
@GetMapping("/login")
public String getLoginPage() { return "login"; }
```
Only the GET. Spring Security itself handles `POST /login`.

`login.html`: a form with `th:action="@{/login}" method="post"` and fields `username` and `password`. Messages:
```html
<p class="error" th:if="${param.error}">Wrong username or password.</p>
<p class="info" th:if="${param.logout}">You have been logged out.</p>
```

### Config

```java
.formLogin(form -> form
    .loginPage("/login")
    .permitAll()
    .failureUrl("/login?error")
    .successHandler((request, response, authentication) -> {
        boolean isManager = authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_MANAGER"));
        response.sendRedirect(isManager ? "/my-league" : "/teams");
    })
)
.logout(logout -> logout
    .logoutUrl("/logout")
    .clearAuthentication(true)
    .invalidateHttpSession(true)
    .deleteCookies("JSESSIONID")
    .logoutSuccessUrl("/login?logout")
)
```

**Logout must be a POST** because CSRF is on. It's a small form, not a link:
```html
<form th:action="@{/logout}" method="post">
    <input type="submit" value="Logout">
</form>
```

---

## Step 5 – Security in the views

Add the namespace to the `<html>` tag:
```html
xmlns:sec="http://www.thymeleaf.org/extras/spring-security"
```

### Top bar (`templates/fragments/userbar.html`)

Included at the top of every page:
```html
<nav th:replace="~{fragments/userbar :: userbar}"></nav>
```
- `sec:authorize="isAnonymous()"` → "Login" link
- `sec:authorize="isAuthenticated()"` → `sec:authentication="name"`, the role, Favorites (USER) or My league (MANAGER), and the Logout form

### `listTeams.html`

| Element | Condition |
|---|---|
| Add new team | `sec:authorize="hasAnyRole('ADMIN', 'MANAGER')"` |
| Delete | `sec:authorize="hasRole('ADMIN')"` |
| Edit (admin) | `sec:authorize="hasRole('ADMIN')"` |
| Edit (manager) | `sec:authorize="hasRole('MANAGER')"` **and** `th:if="${t.league?.managerUsername == currentUsername}"` |
| Choose-a-team form | `sec:authorize="hasAnyRole('ADMIN', 'MANAGER')"` |
| Details link | `sec:authorize="!hasAnyRole('ADMIN', 'MANAGER')"` (anonymous and USER) |
| Add to favorites | `sec:authorize="hasRole('USER')"` |

`currentUsername` comes from the controller:
```java
model.addAttribute("currentUsername", request.getRemoteUser());   // null if not logged in
```

**Important:** hiding a button is **not** protection. Anyone can type the URL. The real protection is steps 3 and 6.

---

## Step 6 – Managers change only their own league

### `canEdit` in the service layer

```java
// TeamService
boolean canEdit(Long teamId, String username, boolean isAdmin);

// TeamServiceImpl
public boolean canEdit(Long teamId, String username, boolean isAdmin) {
    if (isAdmin) return true;
    Team team = findById(teamId);
    return username != null && team.getLeague() != null
            && username.equals(team.getLeague().getManagerUsername());
}
```

### Call it before showing or saving

In `getEditTeamForm`, `editTeam`, `getPlayersPage` (PlayerController) and `addPlayerToTeam` (TeamDetailsController):
```java
if (!teamService.canEdit(teamId, request.getRemoteUser(), request.isUserInRole("ADMIN"))) {
    throw new AccessDeniedException("You can only edit teams from your league");
}
```

- Use `org.springframework.security.access.AccessDeniedException`.
- It is **not** an `IllegalArgumentException`, so the existing `catch (IllegalArgumentException e)` lets it through to Spring Security, which shows `/access-denied`. Never catch it with `catch (Exception e)`.

### Delete: admin only

```java
@PreAuthorize("hasRole('ADMIN')")
@PostMapping("/teams/delete/{id}")
public String deleteTeam(@PathVariable Long id) { ... }
```
This works because of `@EnableMethodSecurity`.

### Adding or editing a team as a manager

- `leagueId` becomes `@RequestParam(required = false)`.
- A MANAGER's league **always** comes from the server, whatever the form sent:
```java
private Long resolveLeagueId(Long leagueId, HttpServletRequest request) {
    if (request.isUserInRole("MANAGER")) {
        return leagueService.findByManagerUsername(request.getRemoteUser()).getId();
    }
    return leagueId;
}
```
- The form shows a MANAGER only their league name (`managerLeague`). ADMIN still gets the select with all leagues.
- `validate()` got `if (leagueId == null) throw new IllegalArgumentException("Please select a league");`

**Getting the logged-in user:** `request.getRemoteUser()` is the same as `authentication.getName()` or `principal.getName()`. Any of the three is fine.

---

## Step 7 – Favorite teams (USER)

### Model and repository

```java
@Entity
public class FavoriteTeam {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String username;
    @ManyToOne
    private Team team;
}
```
```java
public interface FavoriteTeamRepository extends JpaRepository<FavoriteTeam, Long> {
    List<FavoriteTeam> findAllByUsername(String username);
    List<FavoriteTeam> findAllByTeam_Id(Long teamId);
    boolean existsByUsernameAndTeam_Id(String username, Long teamId);
}
```

### Service

- `add(teamId, username)`: team not found → `IllegalArgumentException`; already in favorites → `IllegalArgumentException("Team already in favorites")`.
- `remove(favoriteId, username)`: not found → `IllegalArgumentException`; not this user's → `AccessDeniedException`; otherwise delete.
- `TeamServiceImpl.deleteById` first deletes the team's favorites:
  ```java
  favoriteTeamRepository.deleteAll(favoriteTeamRepository.findAllByTeam_Id(id));
  ```
  **Why:** `favorite_team.team_id` is a foreign key. PostgreSQL refuses to delete a team that's still referenced.

### Controller (`/favorites`)

- `POST /favorites/add`: the username comes from `request.getRemoteUser()`, **never** from the form, otherwise someone could add favorites for another user. On error: `redirect:/teams?errorMessage=...`
- `GET /favorites`: a table with name, city, league, number of players and Remove, or a message if it's empty.
- `POST /favorites/{id}/remove`: then `redirect:/favorites`.

---

## Step 8 – My league (MANAGER)

`TeamRepository`:
```java
List<Team> findAllByLeague_ManagerUsername(String managerUsername);
```

`LeagueManagerController`:
- `GET /my-league`: league name and country, plus the teams with players, fan count, Edit, Add player and Fans. Fan counts go in a `Map<Long, Integer>`, read in the template as `${fanCounts[t.id]}`.
- `GET /my-league/teams/{id}/fans`: the list of usernames. If `canEdit` returns false → `AccessDeniedException`.

---

## Step 9 – Access denied page

```java
.exceptionHandling(ex -> ex.accessDeniedPage("/access-denied"))
```
```java
@RequestMapping("/access-denied")     // NOT @GetMapping
public String getAccessDeniedPage() { return "access-denied"; }
```

**Why `@RequestMapping`:** a denied POST (like a delete) is *forwarded* to this page as a POST. `@GetMapping` would answer 405.

`access-denied.html`: a message, `sec:authentication="name"`, and a link back to `/teams`.

---

## Step 10 – Test checklist

| Scenario | Anonymous | USER | MANAGER | ADMIN |
|---|---|---|---|---|
| Teams list and details | ✅ | ✅ | ✅ | ✅ |
| Add player | ❌ login | ❌ 403 | own league only | ✅ |
| Add to favorites | ❌ | ✅ | ❌ | ❌ |
| Same team twice | – | error message | – | – |
| Favorites and remove | ❌ | own only | ❌ | ❌ |
| Add team | ❌ | ❌ | own league only | ✅ |
| Edit team | ❌ | ❌ | own league only | ✅ |
| Delete team | ❌ | ❌ | ❌ | ✅ |
| My league and fans | ❌ | ❌ | own only | ❌ |
| H2 and servlets | ❌ | ❌ | ❌ | ✅ |

Demo ideas:
- Log in as `zeljko.obradovic` and open `/teams/team-form/1` (an NBA team) → access denied.
- Log in as `user1` and open `/teams/team-form/1` → access denied.
- As `user1`, add a team to favorites, then as `admin` delete that team → it works (no foreign key error).
- View the page source → forms contain `<input type="hidden" name="_csrf" ...>`.
- To test H2, run with the `dev` profile and open `/h2` as admin.

---

## Bonus fix from lab 3

Plain `/teams` showed **no teams**: `name` and `city` were `null`, and `...ContainingIgnoreCase(null)` matches nothing. Fixed with:
```java
@RequestParam(required = false, defaultValue = "") String name,
@RequestParam(required = false, defaultValue = "") String city,
```

---

## Possible extra requirements – where to start

1. **Manager can delete their own league's teams.** Create a `@Component("teamSecurity")` bean (like `ProductSecurity` in the auditory exercises):
   `@PreAuthorize("hasRole('ADMIN') or @teamSecurity.canEdit(#id, authentication.name)")`
   Also update the URL rule for `/teams/delete/{id}` and the Delete button condition.
2. **A new role** (e.g. MODERATOR): a new user in `userDetailsService`, a `requestMatchers` rule above `anyRequest()`, and `sec:authorize` in the views.
3. **A limit or marker on favorites** (max N, a ★ on favorites): one more check in `FavoriteTeamService.add` that throws `IllegalArgumentException`, or a set of favorite team ids in the model.
4. **Users from the database** (auditory exercise 9): a `User` entity and repository, a `UserDetailsService` that reads from it, and a register page.
5. **Small view or controller changes:** league name in the top bar, sorting on `/my-league`, a "favorites count" column on `/teams`.

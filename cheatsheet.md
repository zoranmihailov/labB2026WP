# Cheatsheet за лабораториски (недели 4–7: контролери + база)

Примерите се со `Team` / `League` / `Player` (лаб Б). Кај А е исто, само `Workshop` / `Instructor` / `Registration`.
Изворите во курсот: `wp-2026/src/main/java/mk/ukim/finki/wp2026/...`

**Содржина:**
1. Редослед на пишување
2. Конфигурација
3. Ентитети
4. Repository
5. Service
6. Controller
7. Thymeleaf
8. Master template
9. **Specification + пагинација**
10. Soft delete
11. Симптом → причина

---

## 1. Редослед на пишување (кога почнуваш од нула)

```
pom.xml (зависности) → properties (dev/prod) → docker-compose.yml
→ model (@Entity)              ← сè зависи од ентитетите
→ repository (JpaRepository)   ← зависи од ентитетот
→ DataHolder (@PostConstruct)  ← зависи од repository
→ service интерфејс → service impl  ← зависи од repository
→ controller                   ← зависи од service
→ templates (.html)            ← читаат што ставил контролерот во Model
```

Пакети:
- `model`, `model.exceptions`
- `repository`
- `service`, `service.impl`
- `web.controller`
- `bootstrap`

Основен пакет: **`mk.ukim.finki.wp.lab`**. `artifactId` е `lab`.

---

## 2. Конфигурација

**pom.xml** (недела 6): `spring-boot-starter-data-jpa`, `spring-boot-h2console`, `h2` (runtime), `postgresql` (runtime).

| Датотека | Содржина |
|---|---|
| `application.properties` | `spring.profiles.active=prod` (активен е тој со PostgreSQL) |
| `application-dev.properties` | `spring.datasource.url=jdbc:h2:mem:test`, `username=sa`, `password=`<br>`spring.h2.console.enabled=true`, `spring.h2.console.path=/h2`<br>`spring.jpa.hibernate.ddl-auto=create-drop` |
| `application-prod.properties` | `spring.datasource.url=jdbc:postgresql://localhost:5432/teams`<br>`username=wp`, `password=wp`<br>`spring.jpa.hibernate.ddl-auto=update` |

`ddl-auto`:
- `create-drop`: табелите се креираат при старт и се бришат при гасење (за dev).
- `update`: само додава што недостига, податоците остануваат (за prod).

**docker-compose.yml:** `image: postgres:18`, `POSTGRES_DB/USER/PASSWORD`, `ports: "5432:5432"`, volume `/var/lib/postgresql`.
- Стартување: `docker compose up -d`.
- **Чиста база** (кога сакаш DataHolder пак да ги внесе податоците): `docker compose down -v`.

---

## 3. Ентитети

```java
@Data
@NoArgsConstructor              // ЗАДОЛЖИТЕЛНО: JPA креира објект со празен конструктор
@Entity
public class Team {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)   // базата го дава id-то, НЕ рачно
    private Long id;
    private String name;

    @ManyToOne                  // многу тимови → една лига; колона league_id во табелата team
    private League league;

    @OneToMany(mappedBy = "team")        // "team" = ИМЕТО НА ПОЛЕТО во Player
    @ToString.Exclude                    // инаку toString/hashCode се викаат во круг → StackOverflowError
    @EqualsAndHashCode.Exclude
    private List<Player> players = new ArrayList<>();

    public Team(String name, String city, League league) { ... }   // без id и без листата
}
```

| Правило | Зошто |
|---|---|
| `@ManyToOne` е **сопственикот** (го има надворешниот клуч) | Промените се зачувуваат преку таа страна: `player.setTeam(team)` + `save(player)` |
| `@OneToMany(mappedBy=...)` е само огледало | Додавање само во листата **не** се запишува во базата |
| `@Table(name = "users")` за `User` | `user` е резервиран збор во PostgreSQL |
| `@Enumerated(EnumType.STRING)` за enum | Без тоа се чува бројот (0, 1, 2), кој се крши ако го смениш редоследот |
| `@JsonIgnore` на `@OneToMany` (кај REST) | Инаку JSON-от е бесконечен |
| Се користи `jakarta.persistence.*` | Не `javax` |

---

## 4. Repository

```java
public interface TeamRepository extends JpaRepository<Team, Long> {   // <Ентитет, тип на id>
    Optional<Team> findByName(String name);
    List<Team> findAllByLeague_Id(Long leagueId);    // _ = влези во поле на поврзан ентитет
}
```

**Добиени бесплатно:**
- `findAll()`, `findAll(Sort.by("id"))`
- `findById(id)`, кој враќа `Optional`
- `save(e)`, кој прави insert ако id е `null`, а update ако не е
- `deleteById(id)`, `delete(e)`
- `count()`, `existsById(id)`

**Query методи: името е прашањето**

| Име | SQL |
|---|---|
| `findByName(n)` | `where name = ?` |
| `findAllByNameContaining(t)` | `where name like %t%` |
| `findAllByNameContainingIgnoreCase(t)` | `where lower(name) like lower(%t%)` |
| `findAllByNameContainingIgnoreCaseOrCityContainingIgnoreCase(a, b)` | Секое поле бара свој `IgnoreCase` |
| `findAllByPriceLessThanEqual(p)` | `price <= ?` |
| `findAllByLeague_Id(id)` | `where league_id = ?` |
| `existsByMovie_Id(id)` | Враќа `boolean` (дали има нарачки за филмот) |
| `deleteAllByWorkshop_Id(id)` | Брише; бара `@Transactional` во сервисот |
| `countByLeague_Id(id)` | Враќа `long` |

**`@Query`** (JPQL зборува за **класи и полиња**, не за табели):

```java
@Query("select u from User u where lower(u.username) = lower(:username) and u.password = :password")
Optional<User> findByUsernameIgnoreCaseAndPassword(@Param("username") String username,
                                                   @Param("password") String password);
```

Параметарот `:username` ја штити од SQL injection. Никогаш не лепи текст во прашањето со `+`.

---

## 5. Service

**Правила:**
1. Интерфејсот е во `service`, а `Impl` е во `service.impl` со `@Service`. Зависностите се внесуваат **преку конструктор**.
2. Сервисот зависи од **repository**, не од друг сервис кога може. Така нема кружни зависности.
3. **Секој исклучок има порака.** Контролерот прави `URLEncoder.encode(e.getMessage())`, а `encode(null)` фрла NPE и се добива 500.
4. Валидацијата е **во сервисот**, не во контролерот. Едно `private void validate(...)` го користат и create и update.
5. `findById` во сервисот **фрла** исклучок, не враќа `null`: `repo.findById(id).orElseThrow(() -> new IllegalArgumentException("..."))`.
   - Ако може `id == null`, провери го прво. `repo.findById(null)` фрла исклучок што не е `IllegalArgumentException`.
6. `@Transactional` се користи **од Spring**: `org.springframework.transaction.annotation.Transactional`. Се става кога методот прави повеќе записи што мора да успеат заедно.
7. Сервисот е **singleton**: во полињата нема податоци за корисникот, само зависности.

```java
@Override
public Team create(String name, String city, Long leagueId) {
    validate(name, city);                                        // фрла IllegalArgumentException со порака
    League league = leagueRepository.findById(leagueId)
            .orElseThrow(() -> new IllegalArgumentException("League does not exist"));
    return teamRepository.save(new Team(name, city, league));
}

@Override
public Team update(Long id, String name, String city, Long leagueId) {
    Team team = findById(id);              // ВЧИТАЈ од база → смени полиња → save
    validate(name, city);
    team.setName(name); team.setCity(city); team.setLeague(findLeague(leagueId));
    return teamRepository.save(team);      // листата players не ја допираш, па останува
}
```

**Бришење кога други редови покажуваат кон ентитетот** (надворешен клуч). Без ова базата одбива да брише и добиваш 500.

| Ситуација | Решение |
|---|---|
| Децата можат да живеат без родител (играч без тим) | `@Transactional`: за секое дете `setTeam(null)` + `save`, па `delete(team)` |
| Децата немаат смисла без родител (регистрации) | `@Transactional`: `registrationRepository.deleteAllByWorkshop_Id(id)`, па `deleteById(id)` |
| Децата се историја (нарачки) | Не бриши: фрли исклучок „деактивирај наместо тоа“ (soft delete) |

**Пример за `@Transactional`: регистрација** (читај, провери, смени, зачувај):

```java
@Transactional
public Registration register(String title, String name, String email, int seats) {
    // проверки → фрлај IllegalArgumentException("...")
    Workshop w = workshopRepository.findByTitle(title).orElseThrow(...);
    if (seats > w.getCapacity()) throw new IllegalArgumentException("Not enough free seats");
    w.setCapacity(w.getCapacity() - seats);
    workshopRepository.save(w);
    return registrationRepository.save(new Registration(name, email, seats, w));
}
```

**DataHolder** (`@Component`, `@PostConstruct init()`):
- Редоследот е: прво родителите (лиги), па децата (тимови).
- Внесувај само ако табелата е празна: `if (repo.count() == 0) { ... }`. Без тоа, во prod податоците се дуплираат при секој старт.
- Зачуваните родители ги земај со `repo.findAll(Sort.by("id"))`, не со `findAll()`, кој нема гарантиран редослед.

---

## 6. Controller

```java
@Controller
@RequestMapping("/teams")     // опционално: заеднички префикс
public class TeamController {
    private final TeamService teamService;               // конструкторска инјекција
    ...
    @GetMapping                                          // GET /teams → страница
    public String getTeamsPage(@RequestParam(required = false) String errorMessage,
                               @RequestParam(required = false) Long leagueId,
                               Model model) {
        model.addAttribute("teams", leagueId == null ? teamService.listTeams()
                                                     : teamService.findAllByLeague(leagueId));
        model.addAttribute("leagues", leagueService.listLeagues());
        model.addAttribute("leagueId", leagueId);       // за th:selected во шаблонот!
        model.addAttribute("errorMessage", errorMessage);
        return "listTeams";                              // име на .html без екстензија
    }

    @PostMapping("/add")                                 // POST за промени
    public String saveTeam(@RequestParam String name, @RequestParam String city,
                           @RequestParam Long leagueId) {
        try {
            teamService.create(name, city, leagueId);
        } catch (IllegalArgumentException e) {
            return "redirect:/teams?errorMessage=" + URLEncoder.encode(e.getMessage(), StandardCharsets.UTF_8);
        }
        return "redirect:/teams";                        // POST-Redirect-GET
    }

    @GetMapping("/team-form/{id}")                       // форма за уредување
    public String getEditForm(@PathVariable Long id, Model model) {
        try { model.addAttribute("team", teamService.findById(id)); }
        catch (IllegalArgumentException e) { return "redirect:/teams?errorMessage=TeamNotFound"; }
        model.addAttribute("leagues", leagueService.listLeagues());
        return "team-form";
    }
}
```

| Анотација / техника | Кога |
|---|---|
| `@GetMapping` | Прикажување страница или форма |
| `@PostMapping` | add, edit, delete (никогаш бришење преку GET) |
| `@RequestParam String x` | Параметар од `?x=` или од поле во формата. Ако недостига, добиваш **400** |
| `@RequestParam(required = false) Long x` | Опционален параметар; доаѓа `null`. Користи **wrapper** (`Long`, `Integer`, `Double`), не `long` |
| `@RequestParam(defaultValue = "1") Integer pageNum` | Ако го нема параметарот, се користи стандардната вредност |
| `@PathVariable Long id` | Дел од патеката `/edit/{id}` |
| `return "redirect:/x"` | По секој POST, за F5 да не повтори акција |
| `URLEncoder.encode(msg, StandardCharsets.UTF_8)` | Секогаш кога пораката оди во URL |
| `RedirectAttributes.addFlashAttribute("msg", ...)` | Порака што преживува **еден** redirect и не е видлива во URL |
| `@GetMapping("/")` → `"redirect:/teams"` | Почетната страница |

**Правило:** шаблонот гледа **само** тоа што е ставено со `model.addAttribute`. Ако `th:selected` или `th:if` не работи, најчесто нешто не е ставено во моделот.

**Радио копче што не е избрано не се праќа воопшто.** Затоа таквиот параметар е `required = false`, а грешката ја фрла сервисот.

---

## 7. Thymeleaf (`xmlns:th="http://www.thymeleaf.org"`)

| Цел | Код |
|---|---|
| Порака само ако постои | `<p th:if="${errorMessage != null}" th:text="${errorMessage}" style="color:red"></p>` |
| Јамка | `<tr th:each="t : ${teams}">` … `<td th:text="${t.name}"></td>` |
| Спојување текст | `th:text="'Name: ' + ${t.name} + ', City: ' + ${t.city}"` |
| Големина на листа | `${t.players.size()}` или `${#lists.isEmpty(t.players)}` |
| Ако е `null`, не паѓај | `${team?.name}`, `${team?.league?.id}` |
| Radio | `<label><input type="radio" name="teamId" th:value="${t.id}" th:disabled="${t.capacity == 0}"><span th:text="..."></span></label>` |
| Select со избрана вредност | `<option th:each="l : ${leagues}" th:value="${l.id}" th:text="${l.name}" th:selected="${l.id == leagueId}">` |
| „Сите“ опција | `<option value="">All leagues</option>`. Празниот стринг станува `null` за `Long` |
| Скриено поле | `<input type="hidden" name="teamId" th:value="${team.id}">` |
| Линк со id | `th:href="@{/teams/team-form/{id}(id=${t.id})}"` |
| Линк со параметар | `th:href="@{/players(teamId=${team.id})}"` → `/players?teamId=3` |
| Иста форма за add и edit | `th:action="${team != null} ? @{/teams/edit/{id}(id=${team.id})} : @{/teams/add}"` |
| Пополнета вредност | `<input name="name" th:value="${team?.name}">` |
| Бришење | `<form th:action="@{/teams/delete/{id}(id=${t.id})}" method="post"><button>Delete</button></form>` |

Форма во форма **не смее**. Копчињата за edit и delete се во посебна табела, надвор од radio формата.
Ако спецификацијата дава точен формат на текст, тој се пишува **буквално**, без додатоци.

---

## 8. Master template (недела 7)

- `fragments/header.html` → `<header th:fragment="header">...</header>`, и исто за footer.
- `master-template.html` е **единствениот** со `<html>`/`<head>`:

```html
<header th:replace="~{fragments/header :: header}"></header>
<main   th:replace="~{${bodyContent}}"></main>        <!-- името на страницата од моделот -->
<footer th:replace="~{fragments/footer :: footer}"></footer>
```

- Секоја страница е само `<main xmlns:th="...">...</main>`.
- Во контролерот, наместо `return "listTeams"`:
  `model.addAttribute("bodyContent", "listTeams"); return "master-template";`
- Redirect-ите остануваат исти.

---

## 9. Specification + пагинација (недела 7)

### 9.1 Што добиваш со `FieldFilterSpecification`

Проблем: 4 опционални филтри значат 2⁴ = 16 комбинации, па 16 query методи.
`FieldFilterSpecification` дава **парчиња од WHERE** што ги спојуваш. **Празен филтер (`null` или `""`) се прескокнува сам**, со `Specification.unrestricted()`. Затоа нема `if` во сервисот.

Класата се **копира**: од `wp-2026/src/main/java/mk/ukim/finki/wp2026/service/FieldFilterSpecification.java` во твојот `service` пакет. Потоа смени го `package`.

| Метод | SQL | Пример |
|---|---|---|
| `filterContainsText(T.class, "name", v)` | `lower(name) like '%v%'` | Пребарување текст |
| `filterContainsTextInAny(T.class, v, "title", "category")` | `title like … OR category like …` | Едно поле за пребарување по повеќе колони |
| `filterStartsWith(T.class, "name", v)` | `like 'v%'` | |
| `filterEqualsIgnoreCase(T.class, "city", v)` | `lower(city) = lower(v)` | Точен текст |
| `filterEquals(T.class, "league.id", id)` | `league_id = ?` | id, enum, boolean |
| `filterNotEquals(...)` | `<>` | |
| `filterIn(T.class, "status", list)` | `in (...)` | Повеќе избрани |
| `filterBetween(T.class, "price", min, max)` | `between`. Само min значи `>=`, само max значи `<=` | Опсег на цена |
| `greaterThanOrEqual` / `lessThanOrEqual` | `>=` / `<=` | Една граница |
| `filterIsNull` / `filterIsNotNull` | `is null` | **Секогаш** се применува, па стави го условно |

`"league.id"` значи „влези во полето `league`, па во `id`“. Точката е исто што `_` кај query методите.
Имињата се **полиња во Java класата**, не колони во базата (`ticketPrice`, а не `ticket_price`).

### 9.2 Чекори

**1. Repository:**

```java
public interface TeamRepository extends JpaRepository<Team, Long>, JpaSpecificationExecutor<Team> { }
// JpaSpecificationExecutor го дава: Page<Team> findAll(Specification<Team> spec, Pageable pageable)
```

**2. Service** (интерфејс + impl):

```java
import static mk.ukim.finki.wp.lab.service.FieldFilterSpecification.*;

Page<Team> find(String name, String city, Long leagueId, Integer pageNum, Integer pageSize);

@Override
public Page<Team> find(String name, String city, Long leagueId, Integer pageNum, Integer pageSize) {
    Specification<Team> spec = Specification.allOf(          // AND меѓу сите; празните се прескокнуваат
            filterContainsText(Team.class, "name", name),
            filterContainsText(Team.class, "city", city),
            filterEquals(Team.class, "league.id", leagueId)
    );
    return teamRepository.findAll(spec,
            PageRequest.of(pageNum, pageSize, Sort.by(Sort.Direction.ASC, "name")));
}
```

- `PageRequest.of(страна, големина, сортирање)`: **страната брои од 0**.
- **Секогаш сортирај.** Без `ORDER BY` базата може да врати различен редослед за секоја страна, па ист ред се појавува на две страни.
- Никогаш не враќај `null` како Specification. Во Spring Boot 4 се користи `Specification.unrestricted()`.
- `Specification.anyOf(...)` е OR, ако некогаш ти треба.

**3. Controller:**

```java
@GetMapping
public String getTeamsPage(@RequestParam(required = false) String name,
                           @RequestParam(required = false) String city,
                           @RequestParam(required = false) Long leagueId,
                           @RequestParam(defaultValue = "1") Integer pageNum,   // корисникот брои од 1
                           @RequestParam(defaultValue = "5") Integer pageSize,
                           Model model) {
    Page<Team> page = teamService.find(name, city, leagueId,
            Math.max(pageNum, 1) - 1, Math.max(pageSize, 1));                   // → од 0, без негативни
    model.addAttribute("page", page);
    model.addAttribute("name", name);          // филтрите назад, за формата да ги покаже
    model.addAttribute("city", city);
    model.addAttribute("leagueId", leagueId);
    model.addAttribute("leagues", leagueService.listLeagues());
    return "listTeams";
}
```

**4. Шаблон:**

```html
<form th:action="@{/teams}" method="get">                      <!-- GET, па филтрите се во URL -->
    <input name="name" th:value="${name}">
    <select name="leagueId">
        <option value="">All</option>
        <option th:each="l : ${leagues}" th:value="${l.id}" th:text="${l.name}"
                th:selected="${l.id == leagueId}"></option>
    </select>
    <input type="hidden" name="pageSize" th:value="${page.size}">   <!-- ја чува големината -->
    <button type="submit">Filter</button>                           <!-- нема pageNum → страна 1 -->
</form>

<tr th:each="t : ${page.content}"> ... </tr>                         <!-- page.content, НЕ teams -->

<div th:replace="~{fragments/paging :: pageSection(${page})}"></div>
```

**5. `fragments/paging.html`** се копира од `wp-2026/src/main/resources/templates/fragments/paging.html`.
- Прима `Page` како параметар.
- Црта First / Previous / броеви / Next / Last и select за големина.
- JS-от со `updateQueryParameter` го менува **само** `pageNum` (или `pageSize`) во URL-то. Затоа филтрите остануваат при менување страна.
- При менување на големината, `pageNum` се враќа на 1.

### 9.3 `Page<T>`: што има внатре

| Во Java | Во шаблон | Значење |
|---|---|---|
| `getContent()` | `${page.content}` | Редовите на оваа страна |
| `getNumber()` | `${page.number}` | Тековна страна, **од 0** (затоа `+ 1` за приказ) |
| `getSize()` | `${page.size}` | Колку редови по страна |
| `getTotalElements()` | `${page.totalElements}` | Вкупно редови што одговараат на филтерот |
| `getTotalPages()` | `${page.totalPages}` | Вкупно страни |
| `isFirst()` / `isLast()` | `${page.first}` / `${page.last}` | |
| `hasNext()` / `hasPrevious()` | `${page.hasNext()}` | |

Еден `findAll(spec, pageable)` прави **2 SQL прашања**: едно за редовите (`... offset N fetch first M`) и едно `count(*)` за вкупниот број.

### 9.4 Тек на едно барање

```
GET /teams?name=re&leagueId=1&pageNum=2&pageSize=5
→ контролер: pageNum 2 → 1 (од 0)
→ сервис: allOf(name like %re%, [city прескокнато], league.id = 1) + PageRequest.of(1, 5, name ASC)
→ repo.findAll(spec, pageable) → SQL select + SQL count → Page
→ model: page + филтри → шаблон: page.content + paging фрагмент
```

### 9.5 Чести грешки

| Симптом | Причина |
|---|---|
| Прва страна е празна, или почнува од втората | Заборавено `pageNum - 1` |
| 500 при `?pageNum=0` | `PageRequest.of(-1, …)`. Решение: `Math.max(pageNum, 1) - 1` |
| Филтерот се губи при клик на страна | Формата не е GET, или не се користи `paging.html` / `updateQueryParameter` |
| `th:each` не прикажува ништо | Се итерира `${teams}` наместо `${page.content}` |
| Филтерот се ресетира по Submit | Филтрите не се вратени во моделот (`th:value="${name}"`) |
| `No property 'ticket_price'` | Во спецификацијата се користат **Java** имиња на полиња |
| Ист ред на две страни | Нема `Sort` |

---

## 10. Soft delete (наместо бришење)

```java
@ColumnDefault("true")          // за prod: постоечките редови добиваат true при ALTER TABLE
private boolean active = true;  // за нови објекти во Java
```

- Сервис `toggleStatus(id)`: `setActive(!isActive())` + `save`.
- Контролер: `@PostMapping("/toggle-status/{id}")`.
- Шаблон: `th:text="${t.active} ? 'ACTIVE' : 'INACTIVE'"`.
- Каде се забранува акција за неактивен ред: копчето е `th:disabled` **и** сервисот фрла исклучок. Копчето само не е доволно, бидејќи POST може да се прати и без страницата.
- Само активни во филтерот: `filterEquals(Team.class, "active", true)`.

---

## 11. Симптом → причина

| Симптом | Најчеста причина |
|---|---|
| 404 на сите патеки за сервлети | Недостига `@ServletComponentScan` |
| 400 Bad Request при Submit | Задолжителен `@RequestParam` не е пратен (радио не е избрано, празно бројно поле). Користи `required = false` + wrapper |
| 500 `URLEncoder` / NPE | Исклучок без порака |
| 500 при бришење (`constraint`, `foreign key`) | Други редови покажуваат кон редот, види дел 5 |
| `StackOverflowError` | `@OneToMany` без `@ToString.Exclude` / `@EqualsAndHashCode.Exclude` |
| `No default constructor for entity` | Нема `@NoArgsConstructor` |
| Грешка `user` во SQL | `@Table(name = "users")` |
| Податоците се дуплираат при секој старт | Нема `if (count() == 0)` во DataHolder |
| Промена во `@OneToMany` листата не се зачувува | Се зачувува преку `@ManyToOne` страната (`setTeam` + `save(player)`) |
| `th:selected` или вредност во формата не работи | Нешто не е ставено во `Model` |
| Edit прави нов ред наместо да го смени постоечкиот | `save` со `id = null`. Прво `findById`, па смени го тој објект |
| Prod не стартува | Docker базата не е стартувана (`docker compose up -d`) или портата/базата е погрешна |
| Старите податоци остануваат по промена на DataHolder | `docker compose down -v` (или `dev` профил) |
| `@Transactional` не врти назад | Користен е `jakarta.transaction.Transactional` наместо Spring, или методот се вика од истата класа |

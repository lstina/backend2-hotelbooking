# Backend 2 – Hotellbokning

Projektet bygger vidare på gruppens hotellbokningssystem från Backend 1. I Backend 2 är systemet uppdelat i två tjänster med varsin MySQL-databas. Utgångsversionen exporterades från commit `4279803333fa5099b77faefb88912c2c7d9f6a60` den 28 maj 2026 utan att ta med tidigare Git-historik.

## Tjänsterna

- **Bokningstjänsten** ansvarar för webbgränssnittet, rumssökning och bokningar. Den sparar rum och bokningar i `backend2_booking`. En bokning sparar kundens id.
- **Kundtjänsten** ansvarar för registrering, inloggning, profiländring och kontoradering. Den sparar kunduppgifter i `backend2_customer` och hashar lösenord med BCrypt.

Bokningstjänsten använder kundtjänstens REST-API för kundärenden och kontrollerar att kunden finns innan en bokning sparas. Innan ett konto raderas frågar kundtjänsten bokningstjänsten via REST om kunden har aktiva bokningar. Varje tjänst ansluter bara till sin egen databas.

Projektet använder Java 25, Spring Boot, Spring Data JPA, Thymeleaf, MySQL 8.4, Maven och Docker Compose. Testerna använder JUnit och Mockito.

## Starta lokalt

1. Starta Docker Desktop eller en annan Docker-motor med Docker Compose.
2. Kopiera `.env.example` till `.env` från projektroten med följande PowerShell-kommando.

   ```powershell
   Copy-Item .env.example .env
   ```

3. Öppna `.env` och ersätt de fyra exempelvärdena med egna, unika lösenord. `.env` är Git-ignorerad.
4. Starta båda tjänsterna och deras databaser från projektroten.

   ```sh
   docker compose up
   ```

5. Öppna [http://localhost:8080](http://localhost:8080) i webbläsaren när tjänsterna har startat. Kund-API:t nås lokalt på port `8082`. Databaserna använder egna Docker-volymer och har inga publicerade värdportar.

Stoppa systemet med `Ctrl+C` i terminalen där det körs, eller kör `docker compose stop` från projektroten i en annan terminal. Databasinnehållet finns kvar i Docker-volymerna.

## Drift på Railway

Bokningstjänsten (`booking-service`) och dess MySQL-databas är driftsatta på Railway. Startsidan och rumssökningen kan testas via [bokningstjänstens publika adress](https://booking-service-production-9fb96f74.up.railway.app).

Kundtjänsten (`customer-service`) är inte driftsatt på Railway. Hela systemet, inklusive registrering, inloggning och bokning, körs lokalt med Docker Compose enligt instruktionerna ovan.

## Tester

För att köra testerna behövs JDK 25 och en separat MySQL-databas på `localhost:3306`.

Databasen ska heta `backend2_booking_test` och användaren `backend2_booking_test_app` ska ha behörighet enbart till den databasen. Testdatabasen skapas inte av Docker Compose.

Ange `BACKEND2_BOOKING_TEST_DB_PASSWORD` som miljövariabel och kör följande kommando från katalogen `booking-service`.

Windows (PowerShell):

```powershell
.\mvnw.cmd test
```

Linux och macOS:

```sh
sh ./mvnw test
```

Integrationstesterna startar en egen HTTP-server och använder en mock för kundtjänsten.

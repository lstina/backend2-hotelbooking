# Backend 2 – Hotellbokning

Projektet bygger vidare på gruppens befintliga hotellbokningssystem från Backend 1. Utgångsversionen exporterades från commit `4279803333fa5099b77faefb88912c2c7d9f6a60` den 28 maj 2026 utan att ta med tidigare Git-historik.

Databaskonfigurationen har säkrats genom att användarnamn och lösenord läses från miljövariablerna `SPRING_DATASOURCE_USERNAME` och `SPRING_DATASOURCE_PASSWORD`. Databasens adress kan anges med `SPRING_DATASOURCE_URL`.

Använd en separat utvecklingsdatabas. Applikationen får inte startas mot den befintliga lokala databasen. Hantera demokundernas lösenord före publik driftsättning.

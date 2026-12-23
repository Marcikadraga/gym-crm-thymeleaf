# Gym CRM – Thymeleaf tesztfelület

A gym-crm feature/rest ágához készült, külön futó Java 21-es alkalmazás. A felület kizárólag a REST API-t használja.

## Indítás

1. Indítsd el a gym-crm backend Main osztályát a szokásos adatbázis-beállításokkal a 8080-as porton.
2. A frontend pom.xml fájljának könyvtárában futtasd a `mvn clean compile exec:java` parancsot. IntelliJ-ben a com.gym.frontend.Main is indítható.
3. Nyisd meg a http://127.0.0.1:8081/ címet. Codespaces-ben a két projekt ugyanabban a környezetben fusson, a 8081-es portot privát módon nyisd meg.

A gym.api rendszerparaméter alapértéke http://127.0.0.1:8080/api, a ui.port értéke 8081.

## Kipróbálás

Regisztrálj egy edzőt létező edzéstípus-azonosítóval, majd egy vendéget. Mindkét generált jelszót jegyezd fel, mert csak egyszer jelennek meg. A típuslista csak belépés után érhető el. Vendégként jelöld ki és mentsd el az edzőt, majd rögzíts egy edzést. Nézd meg mindkét fiókkal az edzéslistát és az oldal alján az API-naplót.

Csak saját tesztadatokkal használd. A módosítások valóban bekerülnek a backend adatbázisába. A vendég törlése az edzéseit is törli. A Basic Auth miatt a frontend a jelszót a szerveroldali munkamenetben tárolja kilépésig vagy 15 perc inaktivitásig. A helyi HTTP-kapcsolat titkosítatlan.

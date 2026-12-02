# AutoRynek (BK-Rynek + funkcje z Rynku)

Nowe rzeczy:
1. Kupowanie X% taniej od ceny rynkowej (pole "Kupuj X% taniej od rynku" w edycji przedmiotu; gdy > 0, "Maks. cena kupna" jest ignorowana).
2. Auto-skan rynku co X minut (Ustawienia -> "Auto-skan rynku co", 0 = wyłączony).
3. Tryb szybki (Ustawienia): delaye ograniczone do 30 / 60 / 300 ms (odświeżanie / potwierdzenie / restart).
4. Zakładka "Kupione" (lista zapisywana w config/autorynek-kupione.json).

## Budowanie na GitHubie
1. Nowe repo na GitHubie, wgraj CAŁĄ zawartość tego folderu (razem z ukrytym folderem .github).
2. Zakładka Actions -> workflow "build" -> poczekaj aż się skończy (zielony ptaszek).
3. Wejdź w ukończone uruchomienie -> Artifacts -> pobierz "autorynek".
4. W środku weź plik autorynek-1.0.0.jar (NIE ten z "-sources"), wrzuć do mods. Usuń stary BK-Rynek i Rynek z mods.

Gdy build się wysypie na czerwono: wejdź w uruchomienie, skopiuj błędy i wyślij.

Bazuje na BK-Rynek 3.0.3 (MIT, bkubiakdev) i Rynek 1.0.0.

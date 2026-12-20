# AutoRynek (BK-Rynek + funkcje z Rynku)

Nowe rzeczy:
1. Kupowanie X% taniej od ceny rynkowej (pole "Kupuj X% taniej od rynku" w edycji przedmiotu; "Maks. cena kupna" nadal działa jako twardy limit).
2. Auto-skan rynku co X minut (Ustawienia -> "Auto-skan rynku co", 0 = wyłączony).
3. Tryb szybki (Ustawienia): delaye ograniczone do 30 / 60 / 300 ms (odświeżanie / potwierdzenie / restart).
4. Sprzedaż dynamiczna: "Sprzedaż % taniej od rynku" i/lub "Sprzedaż $ taniej od rynku", z "Min. cena sprzedaży". Cena nigdy nie spadnie poniżej ceny, za którą kupiono przedmiot (config/autorynek-koszty.json).
5. Po drogim zakupie (próg w Ustawieniach, domyślnie 10 000 $) bot w oknie Rynku ustawia kategorię + sortowanie "Najniższej ceny", sprawdza cenę przedmiotu i wystawia według zasad sprzedaży (działa dla narzędzi i zbroi, tylko dla przedmiotów z włączonym "Sprzedaż % / $ taniej"). Gdy nie znajdzie, bierze cenę ze skanu.
6. Wygasłe: co X minut bot zagląda do "Przedmioty, które wygasły" (slot 46), odbiera je i wystawia ponownie z dodatkową zniżką.
7. Zakładka "Kupione" pokazuje też sprzedaż i zysk netto (po prowizji). Cena nie spada poniżej zakupu + prowizja (min. 3% na anarchia.gg).
8. Zakładka "Kupione" (lista zapisywana w config/autorynek-kupione.json).

## Budowanie na GitHubie
1. Nowe repo na GitHubie, wgraj CAŁĄ zawartość tego folderu (razem z ukrytym folderem .github).
2. Zakładka Actions -> workflow "build" -> poczekaj aż się skończy (zielony ptaszek).
3. Wejdź w ukończone uruchomienie -> Artifacts -> pobierz "autorynek".
4. W środku weź plik autorynek-1.0.0.jar (NIE ten z "-sources"), wrzuć do mods. Usuń stary BK-Rynek i Rynek z mods.

Gdy build się wysypie na czerwono: wejdź w uruchomienie, skopiuj błędy i wyślij.

Bazuje na BK-Rynek 3.0.3 (MIT, bkubiakdev) i Rynek 1.0.0.


## Odświeżanie stronami (anarchia.gg)
Zamiast spamować prawym w siekierkę, bot klika na zmianę "następna strona" (slot 50) i "poprzednia strona" (slot 48). Numer strony czyta z tytułu okna i klika następny dopiero, gdy poprzedni się załadował (albo po 300 ms). Odstęp ustawiasz suwakiem (domyślnie 50 ms). Przełącznik w Ustawieniach rynku: "Odświeżanie stronami".

## Zmiany v13
- Kupowanie: przed każdym kliknięciem w slot bot sprawdza, czy w nim nadal jest ta sama oferta (ta sama cena), a nie inna o tej samej nazwie (to powodowało kupno drożej).
- Sprawdzanie ceny po drogim zakupie: wpisuje /ah <id_przedmiotu> (np. /ah diamond_chestplate, spacje jako _), sortuje po najniższej cenie, szuka oferty, wystawia według zasad sprzedaży.
- Zakładka Kupione: ikony przedmiotów.

## Zmiany v14 - autoceny
- Profil z autocenami (przełącznik przy tworzeniu profilu albo w Ustawieniach rynku).
- Przedmiot: wpisujesz o ile taniej kupować i sprzedawać ($, k albo %), a bind J (zmienisz w Sterowaniu, kategoria BK-Rynek) robi skan cen i wpisuje ceny do listy.
- Kupno zawsze kończy się na 1, sprzedaż na 0. Przy wielu ofertach kupuje najdroższą.
- Zablokuj cenę = skan jej nie zmienia. Ceny starsze niż X minut nie są używane do kupowania. Duży skok ceny przy skanie wymaga potwierdzenia drugim skanem.
- Zaznacz: zaznaczanie wielu przedmiotów i ustawianie im naraz % / $ taniej, blokady oraz usuwanie.

## Zmiany v15
- Nazwa w grze: AK Rynek (zamiast BK Rynek) w GUI, powiadomieniach, wiadomościach na czacie, bindach i webhookach. Folder configu zostaje taki sam (config/BK-Mods/BK-Rynek), żeby nie zgubić profili.
- Szybkie dodawanie (bind nad przedmiotem): okienko ma teraz wszystkie pola (ceny, % / $ taniej, min. cena sprzedaży, ilości; w profilu z autocenami offsety kupna i sprzedaży).

## Zmiany v16
- Autoceny biorą ceny ze zwykłego auto-skanu rynku (bez wyszukiwania po nazwach). Ceny przeliczane co "Aktualizuj ceny co" (domyślnie 30 min, czyli co 6. skan przy skanie co 5 min). Pierwszy skan po włączeniu ustawia ceny od razu.
- Cena sprzedaży = cena rynkowa − 10 (albo Twój offset), zaokrąglona w dół do pełnych 10 (9000 → 8990, 300 → 290). Cena kupna dalej kończy się na 1.
- Bind J wymusza aktualizację cen przy najbliższym pełnym skanie (bot musi być włączony).

## Zmiany v17
- Skan autocen pod osobnym bindem (J): nie włącza autorynku (jak działa, zatrzymuje go), otwiera rynek, przechodzi wszystkie strony (slot 50), czyta ceny i wpisuje je do listy. Ceny nie są już aktualizowane z auto-skanu bota.
- Domyślnie ceny są ważne 30 min ("Ceny ważne przez"); po tym czasie bot nie kupuje po autocenach, aż zrobisz skan.

## Zmiany v18
- Skan cen (bind J): szybszy odczyt stron (stabilny odczyt zamiast stałego czekania, pomija oferty innych przedmiotów), sortowanie "Najnowsze", na HUD strony na sekundę i ile cen już znaleziono, ponowne wciśnięcie binda anuluje skan.
- Po skanie: podsumowanie na czacie (z jakiej ceny na jaką) i raport w config/autorynek/raporty/skan-cen-*.txt.
- Blokada dużego skoku ceny nie działa, jeśli poprzednia cena jest starsza niż 600 min (suwak "Pilnuj skoku ceny przez").
- Statystyki sesji (zysk, sprzedane itd.) zerują się po wejściu na serwer.
- Auto-skan bota podaje po zakończeniu: strony, czas, str/s i ile przedmiotów ma cenę rynkową.

## Zmiany v19
- Usunięte: linki autora (Discord, GitHub, donate, poradnik YouTube), kod z chmury i udostępnianie, logo BK. Nowe logo AK w GUI i nowa ikona moda.
- Ceny: "Cena kupna (max)" i "Cena sprzedaży (min)" zamiast osobnych pól max/min; usunięte opcje procentowe (zostaje tylko $); usunięte pole "Min. cena sprzedaży" (jej rolę pełni cena sprzedaży).
- Zakładka Rynek -> "Profile" (dawniej "Chmura").
- Raport skanu cen pokazuje, ile ofert danego przedmiotu widziano (pomaga przy przedmiotach eventowych: czy filtr nazwy/lore pasuje).

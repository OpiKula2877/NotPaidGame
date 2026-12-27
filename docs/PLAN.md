# Plán: dětská hra pro Android tablet

Stav: všech 30 aktivit, levely, odměny a rodičovský koutek jsou naprogramované (27. 12. 2026).
Zbývá vyzkoušet hru s dítětem a upravit ji podle toho, co mu půjde a co ne.

## Co stavíme

Hru pro čtyřleté dítě na tabletu. Dítě si vybere zvířátko, otevře mapu světa a hraje
krátké hry, vaří nebo posouvá věci v animovaných příbězích. Výsledek je soubor `.apk`
jen pro vás.

**Musí platit**
- 0 transakcí, 0 reklam, všech 30 aktivit odemčených. Aplikace nebude mít ani oprávnění
  k internetu, takže platby ani reklamy technicky nemůže načíst.
- Dítě nemusí číst. Co má dělat, ukáže animace a pohyblivá ruka.
- Čeština je jen jako krátký text, který jde ignorovat. Žádné mluvení.
- Nedá se prohrát: žádný časový limit, životy ani „špatně!“. Nesprávná věc se jen
  vesele vrátí na místo.
- Vlastní postavičky a scény. Z ukázek bereme náladu a typ her, ne jejich obrázky.

**Neděláme:** účty, internet, žebříčky, denní odměny, vydání na Google Play.

## Grafika

Základ je **Microsoft Fluent Emoji** (licence MIT, 1 285 barevných vektorových obrázků
v jednom stylu). Ukázka: [ukazka-grafiky.png](ukazka-grafiky.png)

- Zvířátka, jídlo, hračky, auta a příroda jsou z této sady.
- Hlavy se rozloží na vrstvy, aby mohly mrkat, smát se a žvýkat.
- Těla, oblečení, pozadí, menu a chybějící věci dokreslím jako vektory ve stejném stylu.
- Openverse jen na doplňky: bez registrace dovolí 10 hledání denně a styl obrázků nesedí
  k sobě. AI generátor není potřeba, takže odpadá token i kredit.
- Zvuky (cinknutí, křupnutí, hvězdičky) a jednoduchou hudbu vytvořím sám, případně doplním
  zvuky s licencí CC0.
- Licence použitých věcí budou v souboru a v rodičovském koutku.

## Obrazovky

```
 Výběr zvířátka            Mapa světa                      Aktivita
+-------------------+   +-------------------------+   +-------------------------+
| (liška) (panda)   |   | [Kuchyně]    [Příběhy]  |   | <-   krátký text        |
| (lev)   (opička)  |-> |                         |-> |                         |
| (králík)(medvěd)  |   | [Hrátky]     [Tvoření]  |   |   velké věci k posunutí |
| (kočka) (pejsek)  |   |  zvířátko chodí po mapě |   |   zvířátko fandí        |
+-------------------+   +-------------------------+   +-------------------------+
```

Vybrané zvířátko hraje ve všech aktivitách a příbězích. Za dokončení je konfeti a odměna.
Na mapě je i album samolepek.

## 30 aktivit

### Kuchyně
1. **Pizza**: rozválet těsto, potřít, naskládat přísady, upéct, nakrmit kamaráda
2. **Burger**: skládat vrstvy podle obrázku nebo podle sebe
3. **Krájení zeleniny**: přejet prstem, zelenina se rozpadne na kousky
4. **Dort**: poleva, ovoce, svíčky a jejich sfouknutí prstem
5. **Ovocný koktejl**: naházet ovoce do mixéru, barva se mění podle ovoce
6. **Zmrzlinový stánek**: zákazník ukáže obrázek, dítě poskládá kopečky
7. **Umývání nádobí**: drhnout houbou, dokud se talíř neleskne

### Interaktivní příběhy
Pět až sedm krátkých scén. Děj ukáže animace a v každé scéně dítě něco posune.
8. **Ztracený medvídek**: odsunout keře, položit most přes potok, najít medvídka
9. **Cesta na Měsíc**: postavit raketu, odstartovat, posbírat hvězdy, přistát
10. **Kapička vody**: z mraku na louku, do řeky, do moře a zpátky nahoru
11. **Dráček, co neuměl oheň**: dát mu papričku a pomoct zapálit táborák
12. **Zima v lese**: obléknout zvířátko, postavit sněhuláka, nakrmit ptáčky
13. **Ponorka**: odsouvat řasy, osvobodit rybku ze sítě, najít poklad
14. **Narozeniny**: nafouknout balonky, zabalit dárek, pozvat kamarády
15. **Dobrou noc**: vyčistit zuby, zhasnout, přikrýt zvířátka. Klidný konec hraní

### Hrátky
16. **Uklízení pokojíčku**: roztřídit hračky a školní věci do správných polic
17. **Pexeso**: najít dvojice zvířátek, od 3 do 8 dvojic
18. **Stíny**: přetáhnout věc na její stín
19. **Puzzle**: 4, 6 nebo 9 velkých dílků
20. **Barevné balonky**: praskat balonky ukázané barvy
21. **Počítání jablíček**: natrhat do košíku 1 až 5 jablek
22. **Malý a velký**: seřadit medvědy a dát jim správně velké misky
23. **Kdo bydlí kde**: zvířátka domů (ryba do vody, včela do úlu)
24. **Bludiště**: dovést zvířátko prstem ke kamarádovi
25. **Vláček**: doplnit vagonek podle opakujícího se vzoru

### Tvoření a hraní na něco
26. **Omalovánky**: klepnutím vybarvit plochu, uložit do galerie v aplikaci
27. **Oblékárna**: čepice, brýle a oblečení, které zvířátku zůstanou i jinde
28. **Kapela**: xylofon, buben a trubka, zvířátka tancují do rytmu
29. **Veterinář**: umýt, nalepit náplast, dát pamlsek
30. **Zahrádka**: zasadit semínko, zalít, posvítit sluníčkem, sklidit

## Levely

- Hrátky mají 5 levelů, kuchyně 3. Příběhy a tvoření levely nemají, tam jde o děj a hraní.
- Level je vidět jako řada obrázků na cestičce, ne jako číslo. Hotový level svítí.
- Další level se otevře po dokončení předchozího. Hotové levely jde kdykoli opakovat.
- Všech 30 aktivit je odemčených od začátku, postupně se otevírají jen jejich levely.
- Když to dítěti nejde, hra uvnitř levelu sama pomůže: ubere možnosti nebo dřív ukáže ruku.

| Hra | Level 1 | Level 5 |
|---|---|---|
| Pexeso | 3 dvojice | 8 dvojic |
| Uklízení pokojíčku | 2 police, 4 věci | 4 police, 12 věcí |
| Puzzle | 4 dílky | 9 dílků |
| Počítání jablíček | 1 až 2 jablka | 1 až 5 jablek |
| Bludiště | rovná cesta | několik odboček |

Kuchyně přidává s levely kroky a přísady, třeba pizza podle obrázkové objednávky.

## Odměny

- **Hvězdička** za každý dokončený level, příběh nebo výtvor. Vždy jedna, bez hodnocení
  „1 až 3 hvězdy“, aby dítě nemělo pocit, že to udělalo špatně.
- **Samolepka do alba** za první dokončení každé aktivity: 30 aktivit, 30 samolepek.
  V albu jdou samolepky volně lepit na obrázek.
- **Dárek** za každých 5 hvězdiček: dítě ho rozbalí a najde nový obleček do oblékárny.
- Oblečky zvířátko nosí ve všech hrách a příbězích.
- Odměny se neztrácejí, nic nevyprší a obsah dárku je vždy nový, nikdy prázdný ani dvojitý.
- Hvězdičky se neutrácejí a nedají se koupit.

## Ovládání pro čtyřleté

- Jen klepnutí a tažení jedním prstem, velké plochy (aspoň 2 cm) a tolerantní puštění.
- Dlaň nebo druhý prst na displeji tažení nepřeruší.
- Po chvíli bez dotyku ukáže ruka, co jde udělat.
- Aktivity jsou krátké, většinou jen pár minut.
- **Rodičovský koutek** se otevře podržením zámku na 3 sekundy: hlasitost, hudba, volitelná
  připomínka konce hraní, smazání postupu a licence.
- Aby dítě neodešlo z aplikace, použijete připnutí obrazovky v Androidu; ukážu jak.

## Technické řešení

| Možnost | Pro | Proti |
|---|---|---|
| **Kotlin + Jetpack Compose (zvoleno)** | vše potřebné už je v počítači, malé APK, dobré animace a tažení | bez vizuálního editoru scén |
| Godot | herní engine s editorem | nová instalace, větší APK |
| Webová hra v obalu | rychlý vývoj | horší plynulost na slabších tabletech |

- Android 8.0 a novější, na šířku, funguje offline, různé poměry stran.
- Společný základ: tažení a přichytávání, ruka s nápovědou, oslava, zvuky, postavička,
  ukládání postupu. Aktivity i příběhy stojí na něm, takže další přidávám rychleji.
- SVG se předem převedou na obrázky po vrstvách, aby hra běžela plynule.
- Postup a výtvory se ukládají jen v tabletu.

```
app/src/main/java/.../  core/  menu/  kitchen/  stories/  play/  create/
art/                    zdrojová SVG
tools/                  převod SVG do aplikace
```

## Postup

1. Ukázka stylu: hotovo.
2. Celá hra najednou, bez zkušebních verzí mezi tím (změna na přání rodiče): hotovo.
3. Úpravy podle toho, co dítěti šlo a nešlo.

**Kontrola každého APK:** automatické testy pravidel her, průchod aktivitami v emulátoru
na malém i velkém tabletu, ověření, že APK nemá oprávnění k internetu, a kontrola textů.
Jestli to dítě baví, ukáže jen zkouška s ním.

## Co se bude hodit od vás

- Co dítě bavilo, kde se zaseklo a co bylo moc lehké.
- Model tabletu nebo verze Androidu, kdyby něco nefungovalo.
- Název hry; do té doby pracovně **Zvířátkov**.

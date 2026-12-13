---
title: "JCast Studio vanuit mijn perspectief"
description: "Hoe JCast Studio groeide van losse scripts naar een tool voor podcastpostproductie, en waarom ik na Devoxx de mogelijkheden van Java wil onderzoeken."
summary: "Een aflevering die een dag te vroeg online kwam, een website die soms achterliep en veel stappen om te onthouden: daaruit groeide JCast Studio. Wat begon met een tekstbestand en losse scripts, werd een tool voor de postproductie. Na Devoxx denk ik na over een volgende stap met Java."
author: "Maarten"
date: 2026-10-28
lastmod: 2026-12-13
slug: "202610-jcast-studio-vanuit-mijn-perspectief"
draft: true
tags: [podcast, webontwikkeling]
cover:
  image: "cover.webp"
  alt: "Een microfoon, een document met een geluidsgolf en een leeg browservenster zijn met lijnen verbonden."
  title: "De workflow achter JCast"
  caption: "JCast Studio helpt ons om van ruwe audio naar transcript, website en announcements te gaan zonder overal opnieuw te beginnen."
images: ["cover.webp"]
---

Als je een podcast maakt, lijkt de opname op het eerste gezicht het werk.
Microfoons klaarzetten. Gesprek voeren. Audio exporteren. Klaar.

Bij [JCast](https://jcast.dev/?utm_source=casteels.dev&utm_medium=referral&utm_campaign=202610-jcast-studio-vanuit-mijn-perspectief), onze Nederlandstalige podcast over Java en softwareontwikkeling, begint na de opname de postproductie.
Audio transcriberen. De titel en beschrijving bijschaven. Een afbeelding maken. De aflevering op **Transistor.fm**, ons podcastplatform, zetten. De website aanvullen. Teksten schrijven voor LinkedIn of Bluesky. En telkens opnieuw dezelfde vragen beantwoorden.

{#note title="Transistor.fm, kort uitgelegd"}
[Transistor.fm](https://transistor.fm/?utm_source=casteels.dev&utm_medium=referral&utm_campaign=202610-jcast-studio-vanuit-mijn-perspectief) is een platform waarop je podcastafleveringen kunt beheren en publiceren. Van daaruit kunnen luisterplatformen zoals Spotify en Apple Podcasts nieuwe afleveringen oppikken. Onze eigen website werken we daarnaast apart bij.
{/note}

Bij de eerste afleveringen kreeg ik het audiobestand soms pas twee dagen voor de geplande publicatie. Ik hield daarom een klein tekstdocument bij met de stappen die ik moest volgen om alles op tijd klaar te krijgen.

Toch liep het al eens mis. Door snel te willen zijn, publiceerde ik ooit een aflevering op zondag in plaats van op maandag. Onze trouwe luisteraars kregen meteen een pushmelding dat er een nieuwe aflevering klaarstond. Omgekeerd gebeurde het ook dat de website pas enkele uren later werd bijgewerkt, omdat dat deel nog niet klaar was.

Ik doe de postproductie graag, maar naast alles wat er in mijn werk en privéleven loopt, is het niet altijd evident om al die stappen telkens goed en op tijd te doen. Daarom hebben we **JCast Studio** ontwikkeld: om dat werk vlotter te laten verlopen en minder afhankelijk te maken van wat ik op een druk moment nog moet onthouden.

Wat daar ook bij hoort, is dat JCast Studio voor een groot stuk **door en met AI** gegroeid is.
AI helpt bij het maken van inhoud, maar ook bij de ontwikkeling van de tool zelf. Daardoor werd voor mij duidelijk hoe belangrijk het is om de stappen en hun grenzen helder te houden, zeker wanneer de tool steeds meer werk op zich neemt.

Op [jcast.dev schreven we daar eerder al over](https://jcast.dev/blog/2026-06-03-jcast-studio/?utm_source=casteels.dev&utm_medium=referral&utm_campaign=202610-jcast-studio-vanuit-mijn-perspectief), maar dat verhaal vertrekt logischerwijs vanuit JCast zelf.
Deze versie wil ik bewust vanuit mijn eigen perspectief schrijven.
Omdat de tool voor mij niet alleen nuttig is voor de podcast, maar ook een verhaal is over hoe kleine frustraties soms uitgroeien tot software die echt een plaats krijgt.
Wie benieuwd is naar hoe de podcast zelf begon, kan ook [mijn eerdere verhaal over het ontstaan van JCast](/posts/202505-the-story-behind-jcast/) lezen. Je hebt dat verhaal niet nodig om deze post te volgen.

## Het begon veel kleiner dan de naam doet vermoeden

In het begin was er geen "studio".
Naast het tekstdocument kwamen er een paar kleine scripts die ik manueel na elkaar uitvoerde. Zo moest ik niet elke stap telkens opnieuw zelf doen.

Dat werkte verrassend lang.
Zoals veel pragmatische oplossingen werkte het zelfs net goed genoeg om te blijven bestaan.
Maar ook net slecht genoeg om te blijven wringen.

Want zodra je meerdere losse stappen hebt, ontstaat er ook ruis:

- welk script moest eerst weer waar draaien?
- welke output hoorde bij welke aflevering?
- wat moest nog naar **Transistor.fm**?
- wat moest nog naar de website?
- welke tekst had ik al geschreven, en welke nog niet?

Daarom is JCast Studio voor mij in de eerste plaats een manier geworden om die flow minder afhankelijk te maken van geheugen en timing.

## Wat JCast Studio vandaag doet

Vandaag is het geen verzameling losse scriptjes meer, maar een tool in Bash die ik via de commandoregel gebruik om de verschillende stappen te ondersteunen.

{#note title="Bash en de commandoregel, kort uitgelegd"}
[Bash](https://www.gnu.org/software/bash/?utm_source=casteels.dev&utm_medium=referral&utm_campaign=202610-jcast-studio-vanuit-mijn-perspectief) laat je commando's uitvoeren en samenbrengen in scripts om taken te automatiseren. Met de commandoregel bedoel ik de plek waar je zulke commando's als tekst ingeeft, in plaats van op knoppen in een app te klikken.
{/note}

In grote lijnen gaat het nu over:

- audio transcriberen
- shownotes, de beschrijving bij een aflevering, en gegevens voor de website opbouwen
- publiceren naar **Transistor.fm**
- output doorzetten naar de website van JCast
- thumbnails en artwork genereren
- een avatar maken voor nieuwe gasten
- aankondigingen schrijven voor LinkedIn, Bluesky en andere kanalen

Wat ik daar zelf mooi aan vind, is dat die features niet uit een roadmap zijn gevallen.
Ze kwamen erbij omdat er telkens een concrete frictie was.

Eerst wilde ik minder tijd verliezen aan transcriptie en basisstructuur.
Daarna wilde ik minder dubbel werk tussen audio, shownotes en publicatie.
Dan kwam de vraag hoe we visuele assets consistenter konden maken.
En daarna hoe we ook de laatste stap, de communicatie errond, minder vermoeiend konden maken.

Dat maakt de tool voor mij ook geloofwaardig.
Je voelt dat ze gegroeid is uit gebruik, niet uit theorie.

## De winst zit niet in snelheid alleen

Wat voor mij belangrijk bleef, is dat JCast Studio niet probeert het leuke deel te vervangen.
De gesprekken blijven van ons.
De inhoudelijke keuzes blijven van ons.
Wat we wel proberen te verminderen, is het repetitieve en foutgevoelige werk errond.

Een transcript genereren is nuttig, maar niemand wordt gelukkig van telkens opnieuw dezelfde upload- en verwerkingsstappen doen.
Shownotes laten voorstellen is handig, maar je wil niet elke aflevering van nul beginnen met dezelfde structuur.
Een LinkedIn-tekst laten genereren is geen doel op zich, maar het helpt wel als je niet eerst nog twintig minuten naar een lege cursor moet kijken terwijl de aflevering al klaarstaat.

Dat is voor mij de echte waarde van deze tool.
Niet: "kijk eens hoeveel AI we erin gestoken hebben."
Wel: "hoe zorgen we dat energie blijft gaan naar de inhoud, en niet naar het telkens opnieuw reconstrueren van dezelfde workflow?"

## Wat ik technisch interessant vind

Als ik naar de repository kijk, zie ik ook mooi hoe het project zelf gegroeid is.
Niet als een groot vooraf uitgetekend platform, maar als een verzameling kleine, gerichte verbeteringen.

Eerst vooral als scripts die gewoon werk uit handen namen.
Daarna kwamen er stappen bij voor publicatie, afbeeldingen en aankondigingen. Tegelijk werd de bestaande code aangepast om het geheel minder broos te maken.

Die evolutie vind ik herkenbaar.
Veel nuttige tools beginnen als iets pragmatisch. Een scriptje dat toevallig blijft hangen. Nog een script erbij. Nog een extra stap. Voor je het weet heb je iets dat eigenlijk een echt systeem geworden is, maar nog altijd behandeld wordt alsof het "maar wat Bash" is.

Precies daar begon JCast Studio voor mij interessanter te worden.
Niet omdat Bash plots een droomplatform is, maar omdat je op een bepaald moment voelt dat ook zo'n tool recht heeft op duidelijke grenzen, documentatie en betere structuur.

Dat zie je ook in de commitgeschiedenis.
Er zit niet alleen werk aan nieuwe functies in, maar ook bewust opruimwerk: de stappen beter van elkaar scheiden, controles bij het opstarten verplaatsen en de documentatie scherper maken.
Dat soort commits zegt voor mij veel.
Ze tonen dat de tool belangrijk genoeg geworden is om onderhoud serieus te nemen.

Misschien is dat ook een van de eerlijkste dingen die je over dit project kunt zeggen:
AI heeft geholpen om sneller te bouwen, maar daardoor moest de aandacht voor duidelijke grenzen en controles ook sneller volgen.
Niet ondanks AI, maar juist erdoor.

## Waarom open source logisch begon te voelen

Op een bepaald moment begon ik JCast Studio ook minder te zien als "iets dat toevallig bij ons staat" en meer als een project dat ook buiten onze eigen podcast leesbaar mocht worden.

Niet omdat iedereen exact onze flow zou moeten overnemen.
Wel omdat de onderliggende problemen herkenbaar zijn:

- postproductie kost tijd
- handmatige publicatie wordt snel broos
- kleine scripts groeien vaak uit tot echte tools
- goede documentatie maakt zo'n tool pas bruikbaar voor meer dan één persoon

Open source voelt voor mij dan ook minder als "kijk eens wat we gebouwd hebben" en meer als een logisch gevolg van het project serieus nemen.
Als je wil dat zo'n tool begrijpelijk is voor anderen, moet je ook scherper zijn voor jezelf.
Dan volstaan scripts alleen niet meer.
Dan heb je uitleg nodig, duidelijke entry points, namen die iets betekenen en een flow die niet alleen in je hoofd bestaat.

JCast Studio is op dit moment nog geen open source project, en dat zal bij de publicatie van deze post ook nog niet het geval zijn.
Het idee blijft interessant, maar er is eerst nog werk aan de winkel om de tool klaar te maken voor anderen.

Dat vind ik misschien nog het interessantste gevolg van heel dit verhaal.
Dat een intern hulpmiddel je dwingt om betere softwaregewoontes te ontwikkelen zodra je het deelbaar wil maken.

## Spoiler: ik wil JCast Studio naar Java brengen

Devoxx heeft intussen wat roet in het eten gegooid. Op de beste manier, weliswaar: ik ben anders beginnen kijken naar hoe JCast Studio gebouwd is.

De huidige versie draait op Bash en gebruikt onder meer [`curl`-commando's](https://curl.se/docs/?utm_source=casteels.dev&utm_medium=referral&utm_campaign=202610-jcast-studio-vanuit-mijn-perspectief). Die aanpak heeft ons ver gebracht, maar naarmate de tool groter wordt, wil ik voor de volgende versie naar Java overstappen. Dat is ook een taal en ecosysteem waarin ik mij thuis voel. Hoe we die overstap aanpakken, wil ik nog verder onderzoeken.

Dat roept voor mij meteen een terechte vraag op. Ik schreef eerder dat [herschrijven geen vanzelfsprekende oplossing is](/posts/202504-herschrijven-is-geen-oplossing/). Waarom zou ik dat hier dan wel overwegen? Omdat ik wil onderzoeken of Java ons kan helpen de groeiende tool beter te onderhouden. Maar de bestaande versie bevat ook werkende stappen en kennis die we niet zomaar mogen verliezen. Hoe we die meenemen, is net een van de vragen die nog openliggen.

Loïc Magnette inspireerde mij op Devoxx met zijn kijk op Java voor automatisering en commandline-tools. Daarbij wil ik ook picocli en TamboUI bekijken. Of ze uiteindelijk passen bij JCast Studio, moet nog blijken.

{#note title="picocli en TamboUI, kort uitgelegd"}
[picocli](https://picocli.info/?utm_source=casteels.dev&utm_medium=referral&utm_campaign=202610-jcast-studio-vanuit-mijn-perspectief) helpt om in Java toepassingen met commando's en opties te bouwen. [TamboUI](https://tamboui.dev/?utm_source=casteels.dev&utm_medium=referral&utm_campaign=202610-jcast-studio-vanuit-mijn-perspectief) helpt om interactieve schermen in een terminal te maken. Het zijn twee mogelijke bouwstenen, geen keuzes die al vastliggen.
{/note}

Ook de sessie van Simon Martinelli over de AI Unified Process bleef hangen. Ik wil onderzoeken hoe we die aanpak kunnen toepassen op JCast Studio: eerst de bestaande workflow en het verwachte gedrag duidelijk maken, en van daaruit bekijken hoe een Java-versie kan groeien.

{#note title="AI Unified Process, kort uitgelegd"}
De [AI Unified Process](https://unifiedprocess.ai/?utm_source=casteels.dev&utm_medium=referral&utm_campaign=202610-jcast-studio-vanuit-mijn-perspectief) is een aanpak voor softwareontwikkeling met AI. Je beschrijft eerst wat een systeem moet doen en gebruikt die beschrijvingen als basis voor onder meer de code en tests. Mensen blijven verantwoordelijk voor de keuzes en de controle van het resultaat.
{/note}

We zijn daar nog niet concreet aan begonnen. Er is dus nog geen Java-versie en ook geen definitieve keuze voor de tools of de aanpak. Het is een richting die ik graag verder onderzoek, met genoeg werk en vragen om later misschien nog eens over te schrijven.

## Wat blijft hangen

JCast Studio heeft mij niet geleerd hoe je een gigantisch platform bouwt.
Wel iets dat ik minstens even waardevol vind: hoe snel een klein intern hulpmiddel belangrijk wordt zodra mensen erop beginnen vertrouwen.

En vanaf dat moment verandert ook je verantwoordelijkheid.
Dan volstaat het niet meer dat het "ongeveer werkt".
Dan wil je dat de flow klopt, dat de tool begrijpelijk blijft en dat nieuwe stappen niet alleen handig zijn, maar ook passen in het geheel.

Misschien is dat voor mij nog de kern van dit project.
Niet dat we nu sneller kunnen publiceren.
Al helpt dat natuurlijk.

Wel dat JCast Studio toont hoe een goede tool niet alleen output produceert, maar ook rust.
Minder losse stappen in je hoofd.
Minder handwerk dat energie opslorpt.
Meer ruimte om bezig te zijn met de aflevering zelf, in plaats van met alles errond.

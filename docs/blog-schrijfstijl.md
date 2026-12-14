# Schrijfstijl van casteels.dev

Schrijf in Maartens stem: persoonlijk, helder, concreet en pragmatisch. Gebruik bestaande posts in
`site/content/posts/` en de pagina ‘Over mij’ als referentie. Neem hun toon over, niet automatisch hun formuleringen.

## Stem en inhoud

- Vertrek vanuit een echte ervaring, observatie of praktische vraag. Een technische uitleg mag direct bij het probleem beginnen.
- Verzin geen ervaringen, resultaten of meningen om de tekst persoonlijker te maken.
- Maak één kernboodschap duidelijk. Verbind keuzes met hun reden, gevolg en beperkingen.
- Onderscheid wat geprobeerd is, wat aantoonbaar werkt en wat nog een voorstel is. Maak eigen keuzes niet tot algemene regels.
- Schrijf natuurlijk Nederlands met ruimte voor Vlaamse woorden en ingeburgerde vaktermen. Maak de tekst niet onnodig formeel.
- Gebruik ‘ik’ voor eigen ervaring en verantwoordelijkheid; gebruik ‘we’ alleen als duidelijk is wie je bedoelt.
- Vermijd marketingtaal, holle beloften, overdreven superlatieven en generieke AI-formuleringen.

## Opbouw en ritme

- Laat de opbouw volgen uit de inhoud. Reflecties hebben ruimte voor ervaring en afweging; technische posts voor stappen en code.
- Wissel korte zinnen af met uitleg. Een zinsfragment of korte alinea kan nadruk geven; maak er geen vaste truc van.
- Gebruik concrete tussenkoppen. Lijsten helpen bij stappen, voorwaarden en vergelijkingen; doorlopende tekst draagt het verhaal.
- Leg een onbekend begrip waar nodig uit in een compact uitlegblok, niet in een extra uitweiding:

  In Markdown:

  ```markdown
  {#note title="Begrip, kort uitgelegd"}
  Een korte uitleg die nodig is om de rest te volgen, eventueel met een nuttige bronlink.
  {/note}
  ```

- In AsciiDoc kan hetzelfde korte uitlegblok als sidebar met de rol `[.brief]`. Zet lange codevoorbeelden in een
  benoemd `[%collapsible]`-blok en koppel de uitleg aan callouts (`<1>`, `<2>`). Laat de hoofdtekst zonder openen begrijpelijk blijven.
- Gebruik nadruk, vragen, humor en tegenstellingen bewust. Vermijd herhaling van dezelfde boodschap in andere woorden.
- Eindig bij wat de ervaring verandert: een inzicht, volgende stap of echte vraag. Een vaste ‘Conclusie’ of oproep tot reactie hoeft niet.

## Voor je de tekst klaar noemt

1. Lees op toon, samenhang en herhaling. Kan een algemene zin concreter of weg?
2. Controleer feitelijke claims en geef nuttige bronnen een beschrijvende linktekst. Volg de linkafspraken in de [README](../README.md#een-post-schrijven).
3. Controleer titel, description, summary en front matter volgens de [blogafspraken](../README.md#een-post-schrijven).
   Verander een gepubliceerde titel of slug niet zomaar: reacties en bestaande URLs hangen eraan vast.
4. Volg de [beeldstijlgids](visuals/README.md): drie lokale opties, Maarten kiest, alleen de gekozen cover committen.
   Alt-tekst beschrijft wat zichtbaar is; een caption mag context geven.
5. Draai `vale --no-global site/content/posts/<post-map>/` en beoordeel de meldingen in hun context.
   Vale geeft beperkte redactionele signalen; het vervangt geen inhoudelijke redactie of volledige spellingcontrole.
6. Voer de front matter- en publicatiechecks uit de [README](../README.md#bouwen) uit. Houd een onvoltooide post als concept.

# Beeldstijl van casteels.dev

Maak rustige redactionele illustraties die de kern van de post herkenbaar maken. Gebruik bestaande covers in
`site/content/posts/` als stijlreferentie, zonder hun scène of decoratie automatisch over te nemen.

## Stijl

- Vlakke redactionele tekeningen met eenvoudige, gelaagde vormen, subtiele papiertextuur en ondiepe zachte schaduwen.
  De vormen blijven getekend: geen ruimtelijke maquettes, diorama's, origami of driedimensionale papieren objecten.
- Eén duidelijke scène of visuele gedachte, herkenbaar op een kaart van ongeveer 350 pixels breed.
- Houd het hoofdonderwerp centraal en laat genoeg vrije ruimte voor uitsnedes.
- Geen tekst, code, leesbare scherminhoud, merken of watermerken. De titel staat al op de pagina.
- Geen fotorealisme, 3D-renders (ook geen matte 3D) of neon. Mensen mogen verschillen;
  planten, laptops en koffiekoppen zijn geen vaste set.

Gebruik de blogkleuren uit `site/web/app/main.css` als richtlijn:

| Rol | Kleur |
|---|---|
| Achtergrond | Eggshell `#F0EADC` |
| Hoofdkleur | Moss `#576238` |
| Donkere vormen en lijnen | Forest `#1F2A1A` |
| Klein accent | Mustard `#FFD95D` |

Natuurlijke huidtinten en ingetogen warme neutrale kleuren mogen erbij.

## Werkwijze per nieuwe post

1. Lees de post en bepaal welke gedachte het beeld moet ondersteunen.
2. Maak **drie verschillende concepten**, met de lokale generator hieronder of een beschikbare imagegen-tool.
   Varieer de scène of metafoor, niet alleen de kleur. De prompts zijn onafhankelijk van de gekozen AI-assistent.
3. Bewaar opties, prompts en previews lokaal onder `docs/visuals/candidates/<slug>/`. Deze map is genegeerd door Git.
4. Controleer de beelden op stijl, uitsnede, leesbaarheid op klein formaat en visuele fouten. Toon de drie opties samen aan Maarten.
5. Wacht op zijn keuze; kies alleen zelf als hij dat expliciet vraagt.
6. Exporteer alleen het gekozen beeld als `site/content/posts/<post-map>/cover.webp`, bij voorkeur op **2400×1260**.
   Opschalen voegt geen details toe.
7. Vul een concrete `cover.alt` in op basis van wat zichtbaar is. Zet `cover.image: cover.webp` en `images: ["cover.webp"]`
   in de front matter. Een caption is optioneel.
8. Controleer met `TZ=Europe/Brussels jbang scripts/validate/Frontmatter.java`. Controleer na de sitebuild ook
   `TZ=Europe/Brussels sh scripts/verify-image-output.sh`.

Commit alleen de gekozen cover en de bijbehorende postwijzigingen. Opties, previews en tijdelijke promptbestanden
blijven lokaal. Een post is pas klaar voor publicatie na de coverkeuze en de overige publicatiechecks uit de README.
Vervang een bestaande cover niet zonder Maartens keuze; behoud titel, slug en URL bij een coverwijziging.

## Lokaal genereren met Java

`scripts/visuals/GenerateCovers.java` is een Java 25/JBang-runner voor
[MFLUX](https://github.com/mflux-community/mflux). Java leest de prompts, start de drie generaties en maakt
met ImageIO een gezamenlijke preview. Alleen de modeluitvoering gebruikt Python/MLX, via `uvx`; er is geen
eigen Python-code of draaiende modelserver nodig. Iedere assistent met shelltoegang kan dezelfde runner gebruiken.

Vereist: een Apple Silicon Mac, Java 25, JBang en [uv](https://docs.astral.sh/uv/).
De runner gebruikt MFLUX 0.24.0 met Z-Image Turbo, 4-bit gewichten, negen stappen en vaste seeds 42–44.
De eerste uitvoering downloadt de Python-afhankelijkheden en ongeveer 5,9 GB vooraf gekwantiseerde
[modelgewichten](https://huggingface.co/mflux-community/z-image-turbo-mflux-q4) van Hugging Face.
Daarna worden de gewichten uit de lokale cache gebruikt; de prompts worden lokaal verwerkt.
Op de M3 Pro met 36 GB duurde de eerste test ongeveer 80 seconden per beeld na de download, met 4,6 GB
gerapporteerd piekgeheugen in MLX. Beoordeel de beelden ook inhoudelijk: een model kan onderdelen van een scène weglaten.

Bewaar een `prompts.json` onder `docs/visuals/candidates/<slug>/`:

```json
{
  "style": "De gedeelde beeldstijl, kleuren en compositie in het Engels",
  "concepts": ["Eerste scène", "Tweede scène", "Derde scène"]
}
```

Extra velden zoals `purpose` en `note` mogen blijven staan. Controleer eerst zonder installatie of generatie:

Zet de beeldverhouding niet als getal in de prompt: de runner bepaalt de afmetingen. In de eerste AIUP-test
tekende het model de numerieke verhouding als grote cijfers in het beeld, ondanks het verzoek om geen tekst.

```sh
TZ=Europe/Brussels jbang scripts/visuals/GenerateCovers.java docs/visuals/candidates/<slug>/prompts.json --dry-run
```

Genereer daarna de drie opties:

```sh
TZ=Europe/Brussels jbang scripts/visuals/GenerateCovers.java docs/visuals/candidates/<slug>/prompts.json
```

Elke uitvoering krijgt een eigen `local-<tijdstip>/` naast het promptbestand, met `option-01.png` tot
`option-03.png`, de MFLUX metadata per afbeelding, `run.yml` (prompts en commando's) en `preview.png`.
Bij een fout blijven de eerdere resultaten
bewaard. Kandidaten zijn **1216×640** om lokaal vlotter te kunnen beoordelen; dit is geen export op 2400×1260.
Toon de preview aan Maarten. De runner kiest geen cover en wijzigt geen post. Maak na de keuze de definitieve
WebP-export volgens de stappen hierboven; opschalen alleen levert geen extra detail op.

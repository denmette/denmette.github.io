# Beeldstijl van casteels.dev

Maak rustige redactionele illustraties die de kern van de post herkenbaar maken. Gebruik bestaande covers in
`site/content/posts/` als stijlreferentie, zonder hun scène of decoratie automatisch over te nemen.

## Stijl

- Eenvoudige, gelaagde vormen met subtiele papiertextuur en zachte schaduwen.
- Eén duidelijke scène of visuele gedachte, herkenbaar op een kaart van ongeveer 350 pixels breed.
- Houd het hoofdonderwerp centraal en laat genoeg vrije ruimte voor uitsnedes.
- Geen tekst, code, leesbare scherminhoud, merken of watermerken. De titel staat al op de pagina.
- Geen fotorealisme, glanzende 3D of neon. Mensen mogen verschillen; planten, laptops en koffiekoppen zijn geen vaste set.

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
2. Maak met de ingebouwde imagegen-tool **drie verschillende concepten**. Varieer de scène of metafoor, niet alleen de kleur.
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

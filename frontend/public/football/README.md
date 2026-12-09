# Football entity assets

Real, licensed crests/trophy images can be dropped into these folders later without touching
any component:

- `nations/` - real ISO flag SVGs (1x1 square variant), one file per lowercase ISO2 code, e.g.
  `ng.svg`. Sourced from the `flag-icons` npm package (`node_modules/flag-icons/flags/1x1/`) and
  copied here directly rather than imported via that package's own CSS - its stylesheet
  references every flag in both 4x3 and 1x1 variants under the same filenames, which collides
  in Angular's esbuild asset pipeline (two different `ng.svg`s). Only the ~54 CAF member
  countries this platform's data is scoped to are copied; add more the same way (copy the
  matching `<iso2>.svg` here) if non-CAF countries are ever seeded. See
  `shared/data/country-iso-map.ts` for the alpha-3 -> alpha-2 lookup.
- `clubs/`, `competitions/`, `federations/`, `trophies/`, `positions/` - empty. Until real,
  rights-cleared assets are added here, `FootballEntityIconComponent`
  (`src/app/shared/components/ui/football-entity-icon`) renders a generated placeholder badge
  (initials + a color derived from the entity's own id/code) for all of these categories - see
  that component's class doc and the frontend README's "Asset strategy" section for why no
  real club crests, trophies, or player photos are faked in this codebase.

File naming convention for when real assets are added: `<category>/<stable-code>.svg`, e.g.
`clubs/42.svg` (club id) or `positions/GK.svg` (position code) - the same identifier already
used as `BingoCellDto.entityCode`, so wiring a real asset in is a lookup-table change inside
`FootballEntityIconComponent`, not a template/caller change.

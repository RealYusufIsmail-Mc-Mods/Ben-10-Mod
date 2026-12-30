# Plumber missions (data reference)

One file per mission: `data/<namespace>/missions/<name>.json`. A data pack can add missions or replace a shipped one by
using the same path. The server reads them at start and on `/reload`, and sends the names and texts to clients, so a
player without your data pack still sees them.

A file with a mistake (an unknown field, item, entity or objective type) is skipped and named in the log. The others
still load.

## Full example

`data/mypack/missions/frog_hunt.json`:

```json
{
  "title": "Frog Hunt",
  "description": "Something has been breeding frogs in the swamp.",
  "icon": "minecraft:lily_pad",
  "order": 20,
  "repeatable": true,
  "cooldown": 24000,
  "requires": ["bentenmod:clear_the_landing"],
  "objectives": [
    { "type": "kill", "entity": "bentenmod:mutant_frog", "count": 3, "label": "Mutant frogs" },
    { "type": "collect", "item": "#minecraft:fishes", "count": 8 },
    { "type": "transform_kill", "alien": "bentenmod:fourarms", "entity": "minecraft:zombie", "count": 5 },
    { "type": "visit", "dimension": "bentenmod:null_void" }
  ],
  "rewards": {
    "items": [{ "item": "bentenmod:taydenite", "count": 4 }],
    "experience": 50
  }
}
```

## Fields

| Field | Needed | Meaning |
| --- | --- | --- |
| `title`, `description` | yes | A translation key or plain text. |
| `icon` | yes | Item id shown in the list. |
| `order` | no | Lower numbers are listed first. |
| `repeatable` | no | Can be taken again after it is turned in. |
| `cooldown` | no | Ticks before a repeatable mission opens again. |
| `requires` | no | Ids of missions that must have been turned in first. |
| `objectives` | yes | At least one. All must be met. |
| `rewards` | no | `items` (each with `item` and `count`) and `experience`. |

## Objective types

Every objective has a `type`, and can have a `count` (1 if left out) and a `label` (text for the list and the progress
line; one is made up if left out). Entity and item fields take an id, or a tag written with `#`.

| Type | Own fields | Counts |
| --- | --- | --- |
| `kill` | `entity` | Kills of that entity. |
| `banish` | `entity` | That entity sent into the Null Void with the projector. |
| `collect` | `item` | Items in your inventory. They are taken when you turn in (worn armour is not). |
| `clear_prison_block` | none | The floating prison's warden dies. |
| `visit` | exactly one of `dimension` or `near`; `radius` for `near` (16, at most 64) | Being in that dimension, or close to that entity. |
| `transform_kill` | `alien` (optional), `entity` (optional) | Kills while transformed, as any alien or the one named. Without `entity` only monsters count. |

## How progress works

- A kill counts for whoever dealt it. Other players who are within 32 blocks and hit the mob in the last 10 seconds
  get it too, each for their own active missions.
- Fake players (machines that act as players) never count.
- Progress is saved per player with the overworld. A mission removed from the data is kept in the save and hidden.
  If an objective's `type` or target changes, its count starts again.

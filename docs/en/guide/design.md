---
title: Design principles
order: 1.5
---

# Design principles

Every component follows the same rules for how it looks and moves. Follow them when you build a page, and pages made by different people will still match.

## Things you can tap have light

A tappable component is a solid block with a soft light along its top edge. When pressed, light spreads from the finger. Content that cannot be tapped has no light, only text and fill.

- Buttons, cards and chips already do this. Do not paint your own grey press state.
- To make your own drawing tappable, use `touchable` with `solidSurface` and share one `rememberTouch()`.
- Leave out `onClick` on a card that is only read. It will not react to touch.

## Round, thick, soft

- Corners are continuous. A card on the page uses 26dp, a block inside a card uses 12dp.
- Circles are people, rounded squares are things.
- No outlines and no hairlines. Rows are separated by space, groups by a title and a gap.

## Colour means state

The accent colour is for the selected item and the main button of a screen. Use `SemanticColors` for success, warning and error, and grey for categories and counts. Do not set plain text in the accent colour; it looks like a link. Key figures that need to stand out, such as a balance or a total, are the exception. Use it for at most two per screen.

By default a coloured `Tag` shows a state, such as in progress or done. Leave the colour out for an ordinary category. Use `TagStyle.Tint` for a role, or for a few categories told apart by colour. When a role and a category share a row, give the role the tinted style and the category the dot, so the two do not look alike.

## Six text sizes

12, 14, 16, 20, 28 and 40; see [Theme](/en/guide/theme). In a list the name is 16 and the note is 12. Section titles are 20, page titles 28, and 40 is for the single largest number on a screen. Nothing in a list goes above 16.

## Things return where they came from

- A menu grows out of its button and a page out of its card. Closing goes back the same way.
- During a change there is only one of each thing. When the bottom bar becomes an input field, the same block changes shape.
- Motion never starts from a line and never jumps halfway. A finger can catch it at any time, and it carries on after release.
- With reduced motion turned on, movement and blur are dropped and only fades remain.

## One main button per screen

Give `primary` to one button per screen. Other actions use the plain grey style, and lighter ones a small button or a [text link](/en/components/text-link). Use `danger` for actions that cannot be undone, and confirm them first.

## Which component to use

| Task | Component |
| --- | --- |
| Two to five parallel views | [Segmented tabs](/en/components/segmented-tabs) |
| More categories | [Chips](/en/components/chip) |
| Pick from options that read at a glance | [Option group](/en/components/option-group) |
| Pick from options that each need reading | [Choice list](/en/components/choice-list) |
| Pick one, each with a picture | `PictureChoices` |
| A few ordered steps | [Slider](/en/components/slider) |
| A rarely changed choice such as sorting | [Dropdown menu](/en/components/dropdown-menu) |
| Turn a setting on or off at once | [Switch](/en/components/switch) |
| Confirm, or fill in one or two fields | [Dialog](/en/components/round-dialog) |
| More content that scrolls | [Bottom sheet](/en/components/round-sheet) |
| Something that just happened | [Banner](/en/components/banner) |
| A condition that persists | [Notice bar](/en/components/notice-bar) |

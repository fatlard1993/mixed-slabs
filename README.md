# Mixed Slabs

<a href="https://fatlard1993.github.io/ender-index/mod/github/fatlard1993/mixed-slabs"><img src="https://fatlard1993.github.io/ender-index/badge.svg" alt="Get it on ender index"></a>

Two different slabs in one block space: place any slab onto any other slab's empty half and they share the block.

![Six blocks, each holding two different slabs: stone over oak, quartz over deepslate brick, bamboo over mud brick](screenshots/mixed-slabs.jpg)

## Placing a mixed slab

Place a slab onto the empty half of a different slab. Where vanilla would put the new slab in the next space along, this puts both in the same block. Two of the same slab still make vanilla's double slab.

Which half the new slab fills is decided the way vanilla decides it: clicking the top face fills the top of a bottom slab, the bottom face fills the bottom of a top slab, and a side click goes by whether it landed above or below the middle. Sneak to place the slab in the next space along instead.

Any vanilla slab mixes, and so do the terrain slabs from [dirt-slab](https://github.com/fatlard1993/dirt-slab), the post slabs from [fence-posts](https://github.com/fatlard1993/fence-posts), the snow path slab from [snow-path](https://github.com/fatlard1993/snow-path), and the gold and iron slabs from [conductive-copper](https://github.com/fatlard1993/conductive-copper) when those are installed. A post slab leaves room around it, and water can fill that.

## What else to know

- **Breaking one**: hardness is the harder half's, and drops are judged per half.
- **Torches, carpets, candles, pressure plates, buttons, levers and redstone torches** sit on a slab and share its block instead of taking the one above. Hitting what stands on a slab knocks just that off, and leaves the slab.

## Learn more

- [What goes on a slab](docs/on-a-slab.md): torches, carpets and floor boards resting on a slab, redstone on a step, and candles.
- [Breaking one, other mods, and what is not covered](docs/breaking-and-other-mods.md): hardness, drops and sound, what dirt-slab, conductive-copper, block-tip and Minicraft add, and what does not work on a mixed slab.

## For server owners

### Pandorical

Mixed Slabs goes on the server only, beside [Fabric API](https://modrinth.com/mod/fabric-api), and **[Pandorical](https://github.com/fatlard1993/pandorical) is required there and on every player's client**: the mixed slabs are new blocks, and a client without Pandorical has no entry for them. Pandorical also tints a grass half with the biome's grass colour.

### Development

Installing and the art pipeline are in [DEVELOPMENT.md](DEVELOPMENT.md).

### License

MIT, see [LICENSE](LICENSE).

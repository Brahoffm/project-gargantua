// Biomes We've Gone 2.7.0 has two new woods, and Bibliocraft makes furniture from them that has no looks and no recipes yet.
// They stay out of the item list until Bibliobiomes knows these woods. Then this file can go.
RecipeViewerEvents.removeEntries('item', event => {
  event.remove(/^bibliocraft:.*biomeswevegone_(frosted_fir|palisade)_.*$/)
})

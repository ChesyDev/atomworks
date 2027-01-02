import { defineConfig } from 'vitepress'

// GitHub Pages serves a project site from /<repository>/. For a custom domain or a user site, build with DOCS_BASE=/.
const base = process.env.DOCS_BASE ?? '/atomworks/'

export default defineConfig({
  title: 'Create: Atomworks',
  description: 'All 118 elements for Create. Air separation, electrolysis, chemistry, semiconductors, reactors, a particle accelerator and fusion. For Minecraft 1.21.1 on NeoForge.',
  lang: 'en-US',
  base,
  cleanUrls: true,
  lastUpdated: true,
  // DESIGN.md and JAVA.md are notes for developers of the mod, not pages of the wiki.
  srcExclude: ['README.md', 'DESIGN.md', 'JAVA.md', 'scripts/**', 'images/**'],
  // `head` entries are not rewritten for the base path, unlike links, images and the theme logo.
  head: [
    ['link', { rel: 'icon', type: 'image/png', href: `${base}logo.png` }],
    ['meta', { name: 'theme-color', content: '#c8964a' }],
  ],
  themeConfig: {
    logo: { src: '/logo.png', alt: '' },
    nav: [
      { text: 'Guide', link: '/guide/getting-started', activeMatch: '^/guide/' },
      { text: 'Machines', link: '/machines/', activeMatch: '^/machines/' },
      { text: 'Power', link: '/power/', activeMatch: '^/power/' },
      { text: 'Elements', link: '/elements/', activeMatch: '^/elements/' },
      { text: 'Recipes', link: '/recipes' },
    ],
    sidebar: [
      {
        text: 'Guide',
        items: [
          { text: 'Getting started', link: '/guide/getting-started' },
          { text: 'Progression', link: '/guide/progression' },
          { text: 'Ores and minerals', link: '/guide/ores' },
          { text: 'Gases and fluids', link: '/guide/fluids' },
          { text: 'Handbook and element wall', link: '/guide/handbook' },
          { text: 'Tools and armour', link: '/guide/equipment' },
          { text: 'Radiation', link: '/guide/radiation' },
          { text: 'Lamps and decoration', link: '/guide/decoration' },
          { text: 'Flying ships', link: '/guide/ships' },
          { text: 'Advancements', link: '/guide/advancements' },
        ],
      },
      {
        text: 'Explore',
        items: [
          { text: 'Periodic table', link: '/elements/' },
          { text: 'Recipe browser', link: '/recipes' },
        ],
      },
      {
        text: 'Machines',
        items: [
          { text: 'How machines work', link: '/machines/' },
          { text: 'Atmospheric Intake', link: '/machines/atmospheric-intake' },
          { text: 'Cryocooler', link: '/machines/cryocooler' },
          { text: 'Distillation Column', link: '/machines/distillation-column' },
          { text: 'Electrolyzer', link: '/machines/electrolyzer' },
          { text: 'Chemical Reactor', link: '/machines/chemical-reactor' },
          { text: 'Centrifuge', link: '/machines/centrifuge' },
          { text: 'Arc Furnace', link: '/machines/arc-furnace' },
          { text: 'Crystal Puller', link: '/machines/crystal-puller' },
          { text: 'Laser Etcher', link: '/machines/laser-etcher' },
          { text: 'Particle accelerator', link: '/machines/particle-accelerator' },
        ],
      },
      {
        text: 'Power',
        items: [
          { text: 'Overview', link: '/power/' },
          { text: 'Fission reactor', link: '/power/fission' },
          { text: 'Reactor vessel', link: '/power/reactor-vessel' },
          { text: 'Steam turbine', link: '/power/steam' },
          { text: 'Electricity', link: '/power/electricity' },
          { text: 'Control room', link: '/power/control-room' },
          { text: 'Nuclear waste and bombs', link: '/power/waste' },
          { text: 'Fusion reactor', link: '/power/fusion' },
        ],
      },
      {
        text: 'Reference',
        items: [
          { text: 'Compatibility and config', link: '/guide/compat' },
          { text: 'FAQ', link: '/faq' },
        ],
      },
    ],
    search: { provider: 'local' },
    outline: { level: [2, 3] },
    socialLinks: [{ icon: 'github', link: 'https://github.com/ChesyDev/atomworks' }],
    footer: { message: 'Released under the MIT License. Create is made by the Create Team.' },
  },
})

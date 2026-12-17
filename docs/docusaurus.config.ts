import {themes as prismThemes} from 'prism-react-renderer';
import type {Config} from '@docusaurus/types';
import type * as Preset from '@docusaurus/preset-classic';

const config: Config = {
  title: 'chzzk4k',
  tagline: 'CHZZK API를 위한 Kotlin 라이브러리',
  favicon: 'img/logo-icon.svg',

  url: 'https://mrjimin.github.io',
  baseUrl: '/chzzk4k/',
  organizationName: 'mrjimin',
  projectName: 'chzzk4k',
  trailingSlash: true,

  onBrokenLinks: 'throw',
  i18n: {defaultLocale: 'ko', locales: ['ko']},

  presets: [
    [
      'classic',
      {
        docs: {
          routeBasePath: '/', // 문서를 사이트 루트(/chzzk4k/)에 둬요
          sidebarPath: './sidebars.ts',
          editUrl: 'https://github.com/mrjimin/chzzk4k/tree/main/docs/',
        },
        blog: false,
        theme: {customCss: './src/css/custom.css'},
      } satisfies Preset.Options,
    ],
  ],

  themeConfig: {
    navbar: {
      title: 'chzzk4k',
      logo: {alt: 'chzzk4k', src: 'img/logo-icon.svg'},
      items: [
        {type: 'docSidebar', sidebarId: 'tutorialSidebar', position: 'left', label: '문서'},
        // Dokka는 별도 사이트라 절대 URL로 연결해요
        {href: 'https://mrjimin.github.io/chzzk4k/api/', label: 'API (KDoc)', position: 'left'},
        {href: 'https://github.com/mrjimin/chzzk4k', label: 'GitHub', position: 'right'},
      ],
    },
    footer: {style: 'dark', copyright: `© ${new Date().getFullYear()} mrjimin`},
    prism: {
      theme: prismThemes.github,
      darkTheme: prismThemes.dracula,
      additionalLanguages: ['kotlin', 'java', 'groovy'],
    },
  } satisfies Preset.ThemeConfig,
};

export default config;
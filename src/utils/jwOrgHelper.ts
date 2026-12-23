/**
 * Helper exclusif pour résoudre les versets et références sur :
 * - https://www.jw.org/fr/
 * - https://wol.jw.org/fr/wol/h/r30/lp-f
 *
 * Utilise « La Bible. Traduction du monde nouveau (édition d’étude) » (nwtsty).
 */

export const JW_ORG_FR_HOME = 'https://www.jw.org/fr/';
export const WOL_FR_HOME = 'https://wol.jw.org/fr/wol/h/r30/lp-f';
export const JW_STUDY_BIBLE_EDITION_LABEL =
  'La Bible. Traduction du monde nouveau (édition d’étude)';
export const JW_STUDY_BIBLE_HOME =
  'https://www.jw.org/fr/bibliotheque/bible/bible-d-etude/livres/';

export interface BibleBookInfo {
  number: number;
  slug: string;
  aliases: string[];
}

export interface ParsedBibleRef {
  bookNumber: number;
  bookSlug: string;
  chapter: number;
  verseStart: number;
  verseEnd: number;
}

const BIBLE_BOOKS: BibleBookInfo[] = [
  { number: 1, slug: 'genese', aliases: ['genese', 'gen', 'gn'] },
  { number: 2, slug: 'exode', aliases: ['exode', 'ex', 'exo'] },
  { number: 3, slug: 'levitique', aliases: ['levitique', 'lev', 'lv'] },
  { number: 4, slug: 'nombres', aliases: ['nombres', 'nom', 'nb'] },
  { number: 5, slug: 'deuteronome', aliases: ['deuteronome', 'deut', 'dt'] },
  { number: 6, slug: 'josue', aliases: ['josue', 'jos'] },
  { number: 7, slug: 'juges', aliases: ['juges', 'jug', 'jg'] },
  { number: 8, slug: 'ruth', aliases: ['ruth', 'ru'] },
  { number: 9, slug: '1-samuel', aliases: ['1 samuel', '1sam', '1 sam', '1s', '1 s'] },
  { number: 10, slug: '2-samuel', aliases: ['2 samuel', '2sam', '2 sam', '2s', '2 s'] },
  { number: 11, slug: '1-rois', aliases: ['1 rois', '1r', '1 r', '1roi'] },
  { number: 12, slug: '2-rois', aliases: ['2 rois', '2r', '2 r', '2roi'] },
  { number: 13, slug: '1-chroniques', aliases: ['1 chroniques', '1ch', '1 ch', '1chr', '1 chron'] },
  { number: 14, slug: '2-chroniques', aliases: ['2 chroniques', '2ch', '2 ch', '2chr', '2 chron'] },
  { number: 15, slug: 'esdras', aliases: ['esdras', 'esd'] },
  { number: 16, slug: 'nehemie', aliases: ['nehemie', 'neh', 'ne'] },
  { number: 17, slug: 'esther', aliases: ['esther', 'est'] },
  { number: 18, slug: 'job', aliases: ['job', 'jb'] },
  { number: 19, slug: 'psaumes', aliases: ['psaumes', 'psaume', 'ps', 'psa'] },
  { number: 20, slug: 'proverbes', aliases: ['proverbes', 'proverbe', 'prov', 'pr'] },
  { number: 21, slug: 'ecclesiaste', aliases: ['ecclesiaste', 'ecc', 'eccl', 'ec'] },
  { number: 22, slug: 'chant-de-salomon', aliases: ['chant de salomon', 'cantique', 'ct', 'chant'] },
  { number: 23, slug: 'isaie', aliases: ['isaie', 'esaie', 'is', 'isa'] },
  { number: 24, slug: 'jeremie', aliases: ['jeremie', 'jer', 'jr'] },
  { number: 25, slug: 'lamentations', aliases: ['lamentations', 'lam', 'la'] },
  { number: 26, slug: 'ezechiel', aliases: ['ezechiel', 'ez', 'eze', 'ezec'] },
  { number: 27, slug: 'daniel', aliases: ['daniel', 'dan', 'dn'] },
  { number: 28, slug: 'osee', aliases: ['osee', 'os'] },
  { number: 29, slug: 'joel', aliases: ['joel', 'jl'] },
  { number: 30, slug: 'amos', aliases: ['amos', 'am'] },
  { number: 31, slug: 'abdias', aliases: ['abdias', 'ab', 'abd'] },
  { number: 32, slug: 'jonas', aliases: ['jonas', 'jon'] },
  { number: 33, slug: 'michee', aliases: ['michee', 'mi', 'mic'] },
  { number: 34, slug: 'nahoum', aliases: ['nahoum', 'na', 'nah'] },
  { number: 35, slug: 'habacuc', aliases: ['habacuc', 'hab', 'habakuk'] },
  { number: 36, slug: 'sophonie', aliases: ['sophonie', 'so', 'soph'] },
  { number: 37, slug: 'aggee', aliases: ['aggee', 'ag', 'agg'] },
  { number: 38, slug: 'zacharie', aliases: ['zacharie', 'za', 'zach'] },
  { number: 39, slug: 'malachie', aliases: ['malachie', 'ml', 'mal'] },
  { number: 40, slug: 'matthieu', aliases: ['matthieu', 'mat', 'mt'] },
  { number: 41, slug: 'marc', aliases: ['marc', 'mc', 'mr'] },
  { number: 42, slug: 'luc', aliases: ['luc', 'lc'] },
  { number: 43, slug: 'jean', aliases: ['jean', 'jn'] },
  { number: 44, slug: 'actes', aliases: ['actes', 'ac', 'act'] },
  { number: 45, slug: 'romains', aliases: ['romains', 'rom', 'rm'] },
  { number: 46, slug: '1-corinthiens', aliases: ['1 corinthiens', '1cor', '1 cor', '1co', '1 co'] },
  { number: 47, slug: '2-corinthiens', aliases: ['2 corinthiens', '2cor', '2 cor', '2co', '2 co'] },
  { number: 48, slug: 'galates', aliases: ['galates', 'gal', 'ga'] },
  { number: 49, slug: 'ephesiens', aliases: ['ephesiens', 'eph', 'ep'] },
  { number: 50, slug: 'philippiens', aliases: ['philippiens', 'phil', 'php', 'ph'] },
  { number: 51, slug: 'colossiens', aliases: ['colossiens', 'col'] },
  { number: 52, slug: '1-thessaloniciens', aliases: ['1 thessaloniciens', '1th', '1 th', '1thess', '1 thess'] },
  { number: 53, slug: '2-thessaloniciens', aliases: ['2 thessaloniciens', '2th', '2 th', '2thess', '2 thess'] },
  { number: 54, slug: '1-timothee', aliases: ['1 timothee', '1tm', '1 tm', '1tim', '1 tim'] },
  { number: 55, slug: '2-timothee', aliases: ['2 timothee', '2tm', '2 tm', '2tim', '2 tim'] },
  { number: 56, slug: 'tite', aliases: ['tite', 'tt'] },
  { number: 57, slug: 'philemon', aliases: ['philemon', 'phm'] },
  { number: 58, slug: 'hebreux', aliases: ['hebreux', 'heb', 'he'] },
  { number: 59, slug: 'jacques', aliases: ['jacques', 'jc', 'jac', 'ja'] },
  { number: 60, slug: '1-pierre', aliases: ['1 pierre', '1p', '1 p', '1pi', '1 pi', '1pier'] },
  { number: 61, slug: '2-pierre', aliases: ['2 pierre', '2p', '2 p', '2pi', '2 pi', '2pier'] },
  { number: 62, slug: '1-jean', aliases: ['1 jean', '1jn', '1 jn', '1j', '1 j'] },
  { number: 63, slug: '2-jean', aliases: ['2 jean', '2jn', '2 jn', '2j', '2 j'] },
  { number: 64, slug: '3-jean', aliases: ['3 jean', '3jn', '3 jn', '3j', '3 j'] },
  { number: 65, slug: 'jude', aliases: ['jude', 'jd'] },
  { number: 66, slug: 'revelation', aliases: ['revelation', 'rev', 'apocalypse', 'apoc', 'ap'] },
];

const ALIAS_TO_BOOK = new Map<string, BibleBookInfo>();
for (const info of BIBLE_BOOKS) {
  for (const alias of info.aliases) {
    ALIAS_TO_BOOK.set(alias, info);
  }
}

const OFFLINE_NWT_VERSES: Record<string, string> = {
  '1 corinthiens 8:5, 6':
    "Car bien qu'il y ait ceux qu'on appelle « dieux », soit au ciel, soit sur la terre — et c'est vrai qu'il y a beaucoup de « dieux » et beaucoup de « seigneurs » —, il y a en réalité pour nous un seul Dieu, le Père, de qui viennent toutes choses, et nous existons pour lui ; et il y a un seul Seigneur, Jésus Christ, par l'intermédiaire de qui viennent toutes choses, et nous existons par son intermédiaire.",
  '1 timothee 6:9, 10':
    "Mais ceux qui sont bien décidés à être riches tombent dans la tentation, dans un piège, et dans de nombreux désirs insensés et nuisibles qui plongent les hommes dans la destruction et la ruine. Car l'amour de l'argent est une racine de toutes sortes de choses mauvaises, et en aspirant à cet amour, certains se sont égarés loin de la foi et se sont transpercés partout de beaucoup de douleurs.",
  'romains 2:14, 15':
    "En effet, quand des gens des nations qui n'ont pas la loi font naturellement ce que la loi demande, ces gens, bien que n'ayant pas la loi, sont une loi pour eux-mêmes. Ce sont ceux-là mêmes qui montrent que le contenu de la loi est écrit dans leur cœur, tandis que leur conscience témoigne avec eux et que, par leurs pensées, ils sont accusés ou même excusés.",
  'romains 1:20':
    "En effet, ses qualités invisibles, oui sa puissance éternelle et sa Divinité, se voient clairement depuis que le monde a été créé, parce qu'elles se remarquent dans les choses qu'il a faites. Ils n'ont donc aucune excuse.",
  'psaume 83:18':
    'Que tous sachent que toi, dont le nom est Jéhovah, tu es, toi seul, le Très-Haut sur toute la terre !',
  '1 jean 4:8':
    "Celui qui n'aime pas n'a pas appris à connaître Dieu, parce que Dieu est amour.",
  'jean 17:3':
    "Ceci signifie la vie éternelle : qu'ils apprennent à te connaître, toi, le seul vrai Dieu, et celui que tu as envoyé, Jésus Christ.",
};

const BIBLE_REF_REGEX =
  /^([1-3]?\s*[a-zA-ZÀ-ÖØ-öø-ÿ.\s]+?)\s+(\d+)\s*:\s*(\d+)(?:\s*[-–,]\s*(\d+))?/;

export function normalizeRef(ref: string): string {
  return ref
    .trim()
    .toLowerCase()
    .normalize('NFD')
    .replace(/[\u0300-\u036f]/g, '')
    .replace(/\s+/g, ' ');
}

export function findLocalNwtVerse(reference: string): string | null {
  const norm = normalizeRef(reference);
  if (!norm) return null;
  return OFFLINE_NWT_VERSES[norm] ?? null;
}

export function parseBibleReference(reference: string): ParsedBibleRef | null {
  const cleaned = normalizeRef(reference)
    .replace(/\blire\s+/g, '')
    .replace(/\./g, '')
    .trim();
  if (!cleaned) return null;

  const match = BIBLE_REF_REGEX.exec(cleaned);
  if (!match) return null;

  const rawBook = match[1].replace(/\s+/g, ' ').trim();
  const chapter = Number.parseInt(match[2], 10);
  const verseStart = Number.parseInt(match[3], 10);
  const verseEnd = match[4] ? Number.parseInt(match[4], 10) : verseStart;

  if (!Number.isFinite(chapter) || !Number.isFinite(verseStart)) return null;

  const bookInfo = ALIAS_TO_BOOK.get(rawBook) ?? ALIAS_TO_BOOK.get(rawBook.replace(/\s+/g, ''));
  if (!bookInfo) return null;

  return {
    bookNumber: bookInfo.number,
    bookSlug: bookInfo.slug,
    chapter,
    verseStart,
    verseEnd: Math.max(verseStart, verseEnd),
  };
}

export function isBibleReference(reference: string): boolean {
  return parseBibleReference(reference) !== null;
}

function pad(num: number, size: number): string {
  return String(num).padStart(size, '0');
}

export function buildJwStudyBibleUrl(reference: string): string {
  const clean = reference.trim();
  if (!clean) return JW_STUDY_BIBLE_HOME;
  const parsed = parseBibleReference(clean);
  if (parsed) {
    const anchor = `${pad(parsed.bookNumber, 2)}${pad(parsed.chapter, 3)}${pad(parsed.verseStart, 3)}`;
    return `https://www.jw.org/fr/bibliotheque/bible/bible-d-etude/livres/${parsed.bookSlug}/${parsed.chapter}/#v${anchor}`;
  }
  return `https://www.jw.org/fr/rechercher/?q=${encodeURIComponent(clean)}`;
}

export function buildWolStudyBibleUrl(reference: string): string {
  const clean = reference.trim();
  if (!clean) return WOL_FR_HOME;
  const parsed = parseBibleReference(clean);
  if (parsed) {
    const rangeAnchor =
      parsed.verseEnd > parsed.verseStart
        ? `${parsed.bookNumber}:${parsed.chapter}:${parsed.verseStart}-${parsed.bookNumber}:${parsed.chapter}:${parsed.verseEnd}`
        : `${parsed.bookNumber}:${parsed.chapter}:${parsed.verseStart}`;
    return `https://wol.jw.org/fr/wol/b/r30/lp-f/nwtsty/${parsed.bookNumber}/${parsed.chapter}#v=${rangeAnchor}`;
  }
  return `https://wol.jw.org/fr/wol/s/r30/lp-f?q=${encodeURIComponent(clean)}`;
}

export function isAllowedOfficialUrl(url: string): boolean {
  try {
    const parsed = new URL(url);
    if (parsed.protocol !== 'https:') return false;
    const host = parsed.hostname.toLowerCase();
    return (
      host === 'jw.org' ||
      host === 'www.jw.org' ||
      host === 'wol.jw.org' ||
      host.endsWith('.jw.org')
    );
  } catch {
    return false;
  }
}

export function openOfficialUrl(url: string): void {
  if (!isAllowedOfficialUrl(url)) return;
  window.open(url, '_blank', 'noopener,noreferrer');
}

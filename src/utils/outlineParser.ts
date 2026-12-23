import { SpeechBranch, SpeechTalk, SubNode, uid } from '../types/speech';
import { findLocalNwtVerse, isBibleReference } from './jwOrgHelper';

const TALK_NUMBER_PREFIX_REGEX =
  /^(?:discours\s+)?(?:n[°oº]\.?\s*|#\s*)(\d+[a-zA-Z]?)\s*[:.\-–—]?\s*(.+)$/i;
const DURATION_REGEX = /\(\s*(\d+)\s*(?:min(?:utes?)?|mn|m)\s*\)/i;
const TRAILING_BRACKET_OR_PAREN_REGEX = /^(.*?)\s*([(\[][^()[\]]+[)\]])\s*[.;:]?\s*$/;
const LEADING_LIST_MARKER_REGEX = /^(?:[-•*▪◦]+|\d+[.)]|[A-Za-z][.)]|[IVXivx]+[.)])\s+/;
const OBJECTIVE_PREFIX_REGEX = /^(?:objectif|but|th[èe]me|note)\s*[:\-–—]\s*(.+)$/i;
const READ_KEYWORD_REGEX = /\blire\b/i;
const MEDIA_KEYWORD_REGEX =
  /\b(?:image|photo|vid[ée]o|illustration|exemple|m[ée]dia|diapo|sch[ée]ma|tableau|anecdote|appel\s+final)\b/i;
const VERSE_REF_PATTERN_REGEX =
  /^(?:[1-3]\s+)?[A-Za-zÀ-ÖØ-öø-ÿ.]+\s+\d+\s*:\s*\d+(?:\s*[-–,]\s*\d+)*$/;
const PUBLICATION_REF_REGEX =
  /^(?:w\d{2}|g\d{2}|mwb\d{2}|lff|it-\d|cl|cf|jy|rr|ijw[a-z]+|bt|kr|yp\d|bhs|bh|fy|hf|la|lc|lf|g\d{4}|w\d{4}).*/i;

/**
 * Port fidèle de OutlineParser.kt.
 */
export function parseOutline(rawText: string): SpeechTalk {
  const lines = rawText
    .split(/\r?\n/)
    .map((l) => l.trim())
    .filter((l) => l.length > 0);

  if (lines.length === 0) {
    return {
      id: uid(),
      talkNumber: '',
      title: 'Nouveau discours',
      objective: '',
      targetDurationMinutes: 0,
      updatedAt: Date.now(),
      branches: [],
    };
  }

  let talkNumber = '';
  let title = 'Nouveau discours';
  let objective = '';
  const branches: SpeechBranch[] = [];

  let startIndex = 0;
  const firstLine = lines[0];
  if (!DURATION_REGEX.test(firstLine)) {
    const numMatch = TALK_NUMBER_PREFIX_REGEX.exec(firstLine);
    if (numMatch) {
      talkNumber = `N° ${numMatch[1].trim()}`;
      title = numMatch[2].trim() || firstLine;
    } else {
      title = firstLine;
    }
    startIndex = 1;
  }

  let currentBranchTitle: string | null = null;
  let currentBranchMinutes = 5;
  let currentSubNodes: SubNode[] = [];

  const flushCurrentBranch = () => {
    if (currentBranchTitle === null) return;
    branches.push({
      id: uid(),
      title: currentBranchTitle,
      durationMinutes: Math.max(1, currentBranchMinutes),
      colorIndex: branches.length % 6,
      isCollapsed: false,
      subNodes: currentSubNodes,
    });
    currentSubNodes = [];
  };

  for (let i = startIndex; i < lines.length; i++) {
    const line = lines[i];

    if (branches.length === 0 && currentBranchTitle === null) {
      const objMatch = OBJECTIVE_PREFIX_REGEX.exec(line);
      if (objMatch) {
        objective = objMatch[1].trim();
        continue;
      }
    }

    const durMatch = DURATION_REGEX.exec(line);
    if (durMatch) {
      flushCurrentBranch();
      const minutes = Number.parseInt(durMatch[1], 10) || 5;
      const cleanTitle =
        line
          .replace(DURATION_REGEX, '')
          .replace(LEADING_LIST_MARKER_REGEX, '')
          .trim()
          .replace(/[:\-–—]+$/, '')
          .trim() || `Partie ${branches.length + 1}`;
      currentBranchTitle = cleanTitle;
      currentBranchMinutes = minutes;
    } else {
      if (currentBranchTitle === null) {
        if (
          !objective &&
          !line.startsWith('-') &&
          !line.startsWith('•') &&
          branches.length === 0
        ) {
          objective = line;
          continue;
        }
        currentBranchTitle = 'Introduction';
        currentBranchMinutes = 5;
      }
      currentSubNodes.push(parseSubNode(line));
    }
  }

  flushCurrentBranch();

  return {
    id: uid(),
    talkNumber,
    title,
    objective,
    targetDurationMinutes: 0,
    updatedAt: Date.now(),
    branches,
  };
}

export function parseSubNode(rawLine: string): SubNode {
  const cleaned = rawLine.replace(LEADING_LIST_MARKER_REGEX, '').trim();
  const trailingMatch = TRAILING_BRACKET_OR_PAREN_REGEX.exec(cleaned);

  if (trailingMatch) {
    const mainText = trailingMatch[1].trim();
    const bracketRaw = trailingMatch[2].trim();
    const inner = bracketRaw.slice(1, -1).trim();

    if (READ_KEYWORD_REGEX.test(inner)) {
      const cleanRef = inner
        .replace(READ_KEYWORD_REGEX, '')
        .trim()
        .replace(/^[:\-–]+/, '')
        .trim();
      const resolvedRef = cleanRef || inner;
      return {
        id: uid(),
        type: 'VERSE_READ',
        text: mainText || 'Passage biblique à lire',
        reference: resolvedRef,
        verseFullText: findLocalNwtVerse(resolvedRef) ?? '',
        imagePath: '',
      };
    }

    if (MEDIA_KEYWORD_REGEX.test(inner) || MEDIA_KEYWORD_REGEX.test(mainText)) {
      return {
        id: uid(),
        type: 'MEDIA',
        text: mainText || inner,
        reference: inner,
        verseFullText: '',
        imagePath: '',
      };
    }

    if (
      isBibleReference(inner) ||
      VERSE_REF_PATTERN_REGEX.test(inner) ||
      inner.includes(':') ||
      PUBLICATION_REF_REGEX.test(inner)
    ) {
      return {
        id: uid(),
        type: 'VERSE_REF',
        text: mainText || inner,
        reference: inner,
        verseFullText: findLocalNwtVerse(inner) ?? '',
        imagePath: '',
      };
    }

    return {
      id: uid(),
      type: 'IDEA',
      text: cleaned,
      reference: '',
      verseFullText: '',
      imagePath: '',
    };
  }

  if (READ_KEYWORD_REGEX.test(cleaned) && cleaned.includes(':')) {
    return {
      id: uid(),
      type: 'VERSE_READ',
      text: cleaned,
      reference: '',
      verseFullText: '',
      imagePath: '',
    };
  }

  if (MEDIA_KEYWORD_REGEX.test(cleaned)) {
    return {
      id: uid(),
      type: 'MEDIA',
      text: cleaned,
      reference: '',
      verseFullText: '',
      imagePath: '',
    };
  }

  return {
    id: uid(),
    type: 'IDEA',
    text: cleaned,
    reference: '',
    verseFullText: '',
    imagePath: '',
  };
}

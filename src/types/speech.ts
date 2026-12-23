export type SubNodeType = 'IDEA' | 'VERSE_READ' | 'VERSE_REF' | 'MEDIA';

export interface SubNode {
  id: string;
  type: SubNodeType;
  text: string;
  reference: string;
  verseFullText: string;
  /** Data URL (or relative path) stored offline inside localStorage */
  imagePath: string;
}

export interface SpeechBranch {
  id: string;
  title: string;
  durationMinutes: number;
  colorIndex: number;
  isCollapsed: boolean;
  subNodes: SubNode[];
}

export interface SpeechTalk {
  id: string;
  talkNumber: string;
  title: string;
  objective: string;
  targetDurationMinutes: number;
  updatedAt: number;
  branches: SpeechBranch[];
}

export interface SpeechLibraryBackup {
  version: number;
  exportedAt: number;
  talks: SpeechTalk[];
}

export type AppTab = 'LIBRARY' | 'MINDMAP' | 'PUPITRE';

export type StudySource = 'JW_STUDY_BIBLE' | 'WOL_LIBRARY' | 'LOCAL_TEXT';

export interface StudyReaderTarget {
  reference: string;
  noteText?: string;
  localVerseText?: string;
  initialSource?: StudySource;
  nodeType?: SubNodeType;
  talkId?: string;
  branchId?: string;
  nodeId?: string;
  imagePath?: string;
}

export interface TimerState {
  isRunning: boolean;
  isCountdown: boolean;
  elapsedTotalSeconds: number;
  focusedBranchId: string | null;
  branchElapsedSeconds: Record<string, number>;
  textScale: number;
}

export function getBranchesTotalMinutes(talk: SpeechTalk): number {
  return talk.branches.reduce((sum, b) => sum + Math.max(0, b.durationMinutes), 0);
}

export function getTotalDurationMinutes(talk: SpeechTalk): number {
  return talk.targetDurationMinutes > 0
    ? talk.targetDurationMinutes
    : getBranchesTotalMinutes(talk);
}

export function uid(): string {
  if (typeof crypto !== 'undefined' && typeof crypto.randomUUID === 'function') {
    return crypto.randomUUID();
  }
  return `id-${Date.now()}-${Math.random().toString(36).slice(2, 10)}`;
}

/**
 * Port exact de rescaleBranchesToTarget (SpeechModels.kt).
 */
export function rescaleBranchesToTarget(
  branches: SpeechBranch[],
  targetMinutes: number
): SpeechBranch[] {
  if (branches.length === 0 || targetMinutes <= 0) return branches;
  const currentSum = Math.max(
    1,
    branches.reduce((acc, b) => acc + b.durationMinutes, 0)
  );
  const minPerBranch = targetMinutes >= branches.length ? 1 : 0;

  const scaled = branches.map((b) =>
    Math.max(minPerBranch, Math.round((b.durationMinutes * targetMinutes) / currentSum))
  );

  let diff = targetMinutes - scaled.reduce((a, b) => a + b, 0);
  if (diff !== 0) {
    let anchorIndex = 0;
    scaled.forEach((v, idx) => {
      if (v > scaled[anchorIndex]) anchorIndex = idx;
    });
    scaled[anchorIndex] = Math.max(1, scaled[anchorIndex] + diff);
    diff = targetMinutes - scaled.reduce((a, b) => a + b, 0);

    let i = 0;
    while (diff !== 0 && i < scaled.length * 2) {
      const idx = i % scaled.length;
      if (diff > 0) {
        scaled[idx] += 1;
        diff--;
      } else if (scaled[idx] > 1) {
        scaled[idx] -= 1;
        diff++;
      }
      i++;
    }
  }

  return branches.map((b, idx) => ({
    ...b,
    durationMinutes: Math.max(1, scaled[idx]),
  }));
}

export const BRANCH_PALETTE_LIGHT = [
  '#0F5F6D', // Petrol Teal
  '#B45309', // Warm Ochre
  '#047857', // Forest Emerald
  '#4338CA', // Deep Indigo
  '#BE123C', // Berry Rose
  '#0369A1', // Ocean Blue
] as const;

export const BRANCH_PALETTE_DARK = [
  '#4CC3D9', // Luminous Teal
  '#FBBF24', // Warm Amber
  '#34D399', // Soft Emerald
  '#A5B4FC', // Soft Indigo
  '#FB7185', // Rose Coral
  '#38BDF8', // Sky Blue
] as const;

export function getBranchColor(colorIndex: number, isDark: boolean): string {
  const palette = isDark ? BRANCH_PALETTE_DARK : BRANCH_PALETTE_LIGHT;
  return palette[((colorIndex % palette.length) + palette.length) % palette.length];
}

export const SUBNODE_LABELS: Record<SubNodeType, string> = {
  IDEA: 'Idée clé',
  VERSE_READ: 'Verset à LIRE',
  VERSE_REF: 'Référence',
  MEDIA: 'Illustration / Média',
};

export const SAMPLE_OUTLINE = `N° 1 — Qui est votre Dieu ?
Objectif : Aider l'auditoire à examiner ses priorités et à bâtir une amitié avec Jéhovah.

Ce que révèle notre choix de priorités (4 min)
- Tout le monde place quelque chose au sommet de ses priorités.
- Un seul Dieu véritable mérite notre attachement exclusif [lire 1 Corinthiens 8:5, 6]
- Contraste entre idoles modernes et sérénité [Image 1]

Les faux dieux de notre époque (7 min)
- La réussite matérielle promet la sécurité mais laisse un vide.
- L'amour de l'argent est un piège (1 Timothée 6:9, 10)
- Un père a retrouvé du temps pour sa famille [Illustration]
- Notre conscience reflète des principes moraux inscrits dans le cœur [lire Romains 2:14, 15]

Identifier le vrai Dieu par ses œuvres (7 min)
- L'ordre du cosmos témoigne d'une intelligence bienveillante.
- Les qualités invisibles de Dieu se remarquent dans la création [lire Romains 1:20]
- Observer l'harmonie d'une galaxie ou la photosynthèse [Image 2]

Le nom personnel et les qualités de Dieu (7 min)
- Dieu porte un nom propre unique [lire Psaume 83:18]
- Quatre qualités en équilibre : Amour, Justice, Sagesse et Puissance.
- L'amour est son attribut dominant (1 Jean 4:8)

Comment lui donner la première place (5 min)
- Apprendre à connaître le seul vrai Dieu mène à la vie éternelle [lire Jean 17:3]
- Trois gestes concrets : lecture quotidienne, prière, choix guidés par ses principes.
- Faire de Jéhovah son conseiller quotidien [Appel final]`;

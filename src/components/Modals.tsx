import React, { useRef, useState } from 'react';
import {
  BookOpen,
  ExternalLink,
  Eye,
  EyeOff,
  ImagePlus,
  KeyRound,
  Minus,
  Plus,
  Settings,
  ShieldCheck,
  Sparkles,
  Trash2,
  Upload,
  X,
  Info,
  Check,
  RefreshCw,
} from 'lucide-react';
import {
  BRANCH_PALETTE_DARK,
  BRANCH_PALETTE_LIGHT,
  SAMPLE_OUTLINE,
  SUBNODE_LABELS,
  SpeechBranch,
  SpeechTalk,
  SubNode,
  SubNodeType,
  uid,
} from '../types/speech';
import { parseOutline } from '../utils/outlineParser';
import {
  JW_STUDY_BIBLE_EDITION_LABEL,
  findLocalNwtVerse,
} from '../utils/jwOrgHelper';
import {
  clearGeminiApiKey,
  compressImageFileToDataUrl,
  loadGeminiApiKey,
  loadGeminiImageModel,
  saveGeminiApiKey,
  saveGeminiImageModel,
} from '../utils/storage';
import {
  GEMINI_IMAGE_MODELS,
  ILLUSTRATION_STYLES,
  IllustrationStyle,
  generateIllustrationWithGemini,
  getGeminiModelLabel,
} from '../utils/geminiImage';

/* ---------- Create / Edit Talk Modal ---------- */
interface TalkMetaModalProps {
  initialTalk: SpeechTalk | null;
  onClose: () => void;
  onSave: (data: {
    talkNumber: string;
    title: string;
    objective: string;
    targetDurationMinutes: number;
    rescaleBranches: boolean;
    initialBranches?: SpeechBranch[];
  }) => void;
}

const TALK_PRESETS = [5, 10, 15, 20, 30, 45];

export const TalkMetaModal: React.FC<TalkMetaModalProps> = ({
  initialTalk,
  onClose,
  onSave,
}) => {
  const [mode, setMode] = useState<'GUIDED' | 'FROM_SCRATCH' | 'BLANK'>('GUIDED');
  const [talkNumber, setTalkNumber] = useState(initialTalk?.talkNumber ?? '');
  const [title, setTitle] = useState(initialTalk?.title ?? '');
  const [objective, setObjective] = useState(initialTalk?.objective ?? '');
  const [duration, setDuration] = useState(
    initialTalk ? initialTalk.targetDurationMinutes || initialTalk.branches.reduce((s, b) => s + b.durationMinutes, 0) || 15 : 15
  );
  const [rescaleBranches, setRescaleBranches] = useState(true);
  const [draftBranches, setDraftBranches] = useState<Array<{ id: string; title: string; durationMinutes: number }>>([
    { id: uid(), title: 'Introduction', durationMinutes: 3 },
    { id: uid(), title: 'Développement', durationMinutes: 9 },
    { id: uid(), title: 'Conclusion', durationMinutes: 3 },
  ]);
  const [newBranchTitle, setNewBranchTitle] = useState('');
  const [newBranchDur, setNewBranchDur] = useState(4);

  const customTotal = draftBranches.reduce((s, b) => s + b.durationMinutes, 0);

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    if (!title.trim()) return;
    let initialBranches: SpeechBranch[] | undefined;
    if (!initialTalk) {
      if (mode === 'BLANK') {
        initialBranches = [];
      } else if (mode === 'FROM_SCRATCH') {
        initialBranches = draftBranches.map((db, idx) => ({
          id: uid(),
          title: db.title,
          durationMinutes: Math.max(1, db.durationMinutes),
          colorIndex: idx % 6,
          isCollapsed: false,
          subNodes: [],
        }));
      } else {
        const intro = Math.max(1, Math.round(duration * 0.2));
        const concl = Math.max(1, Math.round(duration * 0.2));
        const body = Math.max(1, duration - intro - concl);
        initialBranches = [
          { id: uid(), title: 'Introduction', durationMinutes: intro, colorIndex: 0, isCollapsed: false, subNodes: [] },
          { id: uid(), title: 'Points principaux', durationMinutes: body, colorIndex: 1, isCollapsed: false, subNodes: [] },
          { id: uid(), title: 'Conclusion', durationMinutes: concl, colorIndex: 2, isCollapsed: false, subNodes: [] },
        ];
      }
    }
    onSave({
      talkNumber: talkNumber.trim(),
      title: title.trim(),
      objective: objective.trim(),
      targetDurationMinutes: !initialTalk && mode === 'FROM_SCRATCH' && customTotal > 0 ? customTotal : Math.max(1, duration),
      rescaleBranches,
      initialBranches,
    });
  };

  return (
    <div className="modal-backdrop" onClick={onClose}>
      <form className="modal-card" onClick={(e) => e.stopPropagation()} onSubmit={handleSubmit}>
        <div className="modal-header">
          <h3>{initialTalk ? 'Modifier le sujet et sa durée' : 'Créer un plan de A à Z'}</h3>
          <button type="button" className="icon-btn" onClick={onClose} aria-label="Fermer">
            <X size={18} />
          </button>
        </div>

        {!initialTalk && (
          <div className="field">
            <label>Structure de départ</label>
            <div className="chip-row">
              {(
                [
                  ['GUIDED', 'Plan guidé (3 parties)'],
                  ['FROM_SCRATCH', 'De A à Z (personnalisé)'],
                  ['BLANK', 'Feuille blanche'],
                ] as const
              ).map(([id, label]) => (
                <button
                  key={id}
                  type="button"
                  className={`chip ${mode === id ? 'selected' : ''}`}
                  onClick={() => setMode(id)}
                >
                  {label}
                </button>
              ))}
            </div>
          </div>
        )}

        <div className="field">
          <label>Numéro (optionnel, ex: N° 12)</label>
          <input className="input" value={talkNumber} onChange={(e) => setTalkNumber(e.target.value)} />
        </div>

        <div className="field">
          <label>Titre du sujet / discours</label>
          <input
            className="input"
            value={title}
            onChange={(e) => setTitle(e.target.value)}
            placeholder="Ex: L'hospitalité chrétienne"
            required
          />
        </div>

        <div className="field">
          <label>Sous-titre / Objectif pour l'orateur</label>
          <textarea
            className="textarea"
            rows={2}
            value={objective}
            onChange={(e) => setObjective(e.target.value)}
          />
        </div>

        {!initialTalk && mode === 'FROM_SCRATCH' ? (
          <div
            style={{
              background: 'var(--surface-variant)',
              borderRadius: 14,
              padding: 12,
              display: 'flex',
              flexDirection: 'column',
              gap: 8,
            }}
          >
            <div style={{ display: 'flex', justifyContent: 'space-between', fontSize: '0.84rem' }}>
              <strong>Parties du plan ({draftBranches.length})</strong>
              <strong style={{ color: 'var(--primary)' }}>Total : {customTotal} min</strong>
            </div>

            {draftBranches.map((b, idx) => (
              <div key={b.id} style={{ display: 'flex', alignItems: 'center', gap: 6 }}>
                <span style={{ flex: 1, fontSize: '0.86rem' }}>
                  {idx + 1}. {b.title}
                </span>
                <button
                  type="button"
                  className="icon-btn"
                  onClick={() =>
                    setDraftBranches((prev) =>
                      prev.map((x) =>
                        x.id === b.id ? { ...x, durationMinutes: Math.max(1, x.durationMinutes - 1) } : x
                      )
                    )
                  }
                >
                  <Minus size={14} />
                </button>
                <strong style={{ minWidth: 28, textAlign: 'center', fontSize: '0.82rem' }}>
                  {b.durationMinutes}m
                </strong>
                <button
                  type="button"
                  className="icon-btn"
                  onClick={() =>
                    setDraftBranches((prev) =>
                      prev.map((x) =>
                        x.id === b.id ? { ...x, durationMinutes: Math.min(180, x.durationMinutes + 1) } : x
                      )
                    )
                  }
                >
                  <Plus size={14} />
                </button>
                <button
                  type="button"
                  className="icon-btn"
                  onClick={() => setDraftBranches((prev) => prev.filter((x) => x.id !== b.id))}
                >
                  <Trash2 size={14} style={{ color: 'var(--danger)' }} />
                </button>
              </div>
            ))}

            <div style={{ display: 'flex', gap: 6, marginTop: 4 }}>
              <input
                className="input"
                placeholder="Nouvelle partie"
                value={newBranchTitle}
                onChange={(e) => setNewBranchTitle(e.target.value)}
                style={{ flex: 1 }}
              />
              <input
                className="input"
                type="number"
                min={1}
                max={180}
                value={newBranchDur}
                onChange={(e) => setNewBranchDur(Math.max(1, Number(e.target.value) || 1))}
                style={{ width: 68 }}
              />
              <button
                type="button"
                className="btn btn-outline"
                disabled={!newBranchTitle.trim()}
                onClick={() => {
                  setDraftBranches((prev) => [
                    ...prev,
                    { id: uid(), title: newBranchTitle.trim(), durationMinutes: newBranchDur },
                  ]);
                  setNewBranchTitle('');
                  setNewBranchDur(4);
                }}
              >
                <Plus size={16} />
              </button>
            </div>
          </div>
        ) : (
          <div className="field">
            <label>Durée du sujet (minutes)</label>
            <div className="chip-row">
              {TALK_PRESETS.map((p) => (
                <button
                  key={p}
                  type="button"
                  className={`chip ${duration === p ? 'selected' : ''}`}
                  onClick={() => setDuration(p)}
                >
                  {p} min
                </button>
              ))}
            </div>
            <div style={{ display: 'flex', gap: 8, alignItems: 'center', marginTop: 6 }}>
              <button
                type="button"
                className="btn btn-outline btn-sm"
                onClick={() => setDuration((d) => Math.max(1, d - 1))}
              >
                <Minus size={14} />
              </button>
              <input
                className="input"
                type="number"
                min={1}
                max={240}
                value={duration}
                onChange={(e) => setDuration(Math.max(1, Math.min(240, Number(e.target.value) || 1)))}
                style={{ width: 92, textAlign: 'center' }}
              />
              <button
                type="button"
                className="btn btn-outline btn-sm"
                onClick={() => setDuration((d) => Math.min(240, d + 1))}
              >
                <Plus size={14} />
              </button>
            </div>

            {initialTalk && initialTalk.branches.length > 0 && (
              <label
                style={{
                  display: 'flex',
                  alignItems: 'center',
                  gap: 8,
                  marginTop: 8,
                  fontSize: '0.82rem',
                  color: 'var(--text)',
                  cursor: 'pointer',
                }}
              >
                <input
                  type="checkbox"
                  checked={rescaleBranches}
                  onChange={(e) => setRescaleBranches(e.target.checked)}
                />
                Adapter proportionnellement le temps des {initialTalk.branches.length} parties
              </label>
            )}
          </div>
        )}

        <div className="modal-footer">
          <button type="button" className="btn btn-ghost" onClick={onClose}>
            Annuler
          </button>
          <button type="submit" className="btn btn-primary" disabled={!title.trim()}>
            {initialTalk ? 'Enregistrer' : 'Créer le plan'}
          </button>
        </div>
      </form>
    </div>
  );
};

/* ---------- Import Outline Modal ---------- */
interface ImportOutlineModalProps {
  onClose: () => void;
  onImport: (talk: SpeechTalk) => void;
}

export const ImportOutlineModal: React.FC<ImportOutlineModalProps> = ({
  onClose,
  onImport,
}) => {
  const [raw, setRaw] = useState('');
  const fileInputRef = useRef<HTMLInputElement>(null);

  const preview = raw.trim() ? parseOutline(raw) : null;

  const handleFile = async (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;
    const text = await file.text();
    setRaw(text);
    e.target.value = '';
  };

  return (
    <div className="modal-backdrop" onClick={onClose}>
      <div className="modal-card" style={{ maxWidth: 680 }} onClick={(e) => e.stopPropagation()}>
        <div className="modal-header">
          <h3>Importer un plan (Texte brut → Carte mentale)</h3>
          <button className="icon-btn" onClick={onClose} aria-label="Fermer">
            <X size={18} />
          </button>
        </div>

        <div className="chip-row">
          <button className="btn btn-outline btn-sm" onClick={() => setRaw(SAMPLE_OUTLINE)}>
            Charger l'exemple (30 min)
          </button>
          <button className="btn btn-outline btn-sm" onClick={() => fileInputRef.current?.click()}>
            <Upload size={14} /> Importer un fichier (.txt / .md)
          </button>
          <input
            ref={fileInputRef}
            type="file"
            accept=".txt,.md,text/plain,text/markdown"
            hidden
            onChange={handleFile}
          />
        </div>

        <div className="field">
          <label>Collez votre plan structuré</label>
          <textarea
            className="textarea"
            rows={10}
            value={raw}
            onChange={(e) => setRaw(e.target.value)}
            placeholder={`N° 1 — Titre du discours\nObjectif : ...\n\nIntroduction (4 min)\n- Idée clé\n- Texte biblique [lire Jean 17:3]\n- Anecdote [Image 1]`}
          />
        </div>

        {preview && (
          <div
            style={{
              background: 'var(--surface-variant)',
              borderRadius: 12,
              padding: 12,
              fontSize: '0.82rem',
            }}
          >
            <strong>
              Aperçu détecté : {preview.talkNumber ? `${preview.talkNumber} — ` : ''}
              {preview.title}
            </strong>
            <div style={{ color: 'var(--text-muted)', marginTop: 4 }}>
              {preview.branches.length} branches ·{' '}
              {preview.branches.reduce((s, b) => s + b.durationMinutes, 0)} min ·{' '}
              {preview.branches.reduce((s, b) => s + b.subNodes.length, 0)} sous-nœuds
            </div>
          </div>
        )}

        <div className="modal-footer">
          <button className="btn btn-ghost" onClick={onClose}>
            Annuler
          </button>
          <button
            className="btn btn-primary"
            disabled={!preview || preview.branches.length === 0}
            onClick={() => preview && onImport(preview)}
          >
            Importer la carte mentale
          </button>
        </div>
      </div>
    </div>
  );
};

/* ---------- Branch Edit Modal ---------- */
interface BranchModalProps {
  initialBranch: SpeechBranch | null;
  defaultColorIndex: number;
  isDark: boolean;
  onClose: () => void;
  onSave: (title: string, durationMinutes: number, colorIndex: number) => void;
  onDelete?: () => void;
}

const BRANCH_PRESETS = [2, 4, 5, 7, 10, 15];

export const BranchModal: React.FC<BranchModalProps> = ({
  initialBranch,
  defaultColorIndex,
  isDark,
  onClose,
  onSave,
  onDelete,
}) => {
  const [title, setTitle] = useState(initialBranch?.title ?? '');
  const [minutes, setMinutes] = useState(initialBranch?.durationMinutes ?? 5);
  const [colorIndex, setColorIndex] = useState(initialBranch?.colorIndex ?? defaultColorIndex);
  const palette = isDark ? BRANCH_PALETTE_DARK : BRANCH_PALETTE_LIGHT;

  return (
    <div className="modal-backdrop" onClick={onClose}>
      <form
        className="modal-card"
        onClick={(e) => e.stopPropagation()}
        onSubmit={(e) => {
          e.preventDefault();
          if (!title.trim()) return;
          onSave(title.trim(), Math.max(1, minutes), colorIndex);
        }}
      >
        <div className="modal-header">
          <h3>{initialBranch ? 'Modifier la branche' : 'Nouvelle branche principale'}</h3>
          <button type="button" className="icon-btn" onClick={onClose}>
            <X size={18} />
          </button>
        </div>

        <div className="field">
          <label>Titre de la partie</label>
          <input className="input" value={title} onChange={(e) => setTitle(e.target.value)} required />
        </div>

        <div className="field">
          <label>Durée allouée (minutes)</label>
          <div className="chip-row">
            {BRANCH_PRESETS.map((p) => (
              <button
                key={p}
                type="button"
                className={`chip ${minutes === p ? 'selected' : ''}`}
                onClick={() => setMinutes(p)}
              >
                {p} min
              </button>
            ))}
          </div>
          <div style={{ display: 'flex', gap: 8, marginTop: 6, alignItems: 'center' }}>
            <button
              type="button"
              className="btn btn-outline btn-sm"
              onClick={() => setMinutes((m) => Math.max(1, m - 1))}
            >
              <Minus size={14} />
            </button>
            <input
              className="input"
              type="number"
              min={1}
              max={180}
              value={minutes}
              onChange={(e) => setMinutes(Math.max(1, Math.min(180, Number(e.target.value) || 1)))}
              style={{ width: 90, textAlign: 'center' }}
            />
            <button
              type="button"
              className="btn btn-outline btn-sm"
              onClick={() => setMinutes((m) => Math.min(180, m + 1))}
            >
              <Plus size={14} />
            </button>
          </div>
        </div>

        <div className="field">
          <label>Couleur</label>
          <div style={{ display: 'flex', gap: 10 }}>
            {palette.map((color, idx) => (
              <button
                key={color}
                type="button"
                aria-label={`Couleur ${idx + 1}`}
                onClick={() => setColorIndex(idx)}
                style={{
                  width: 36,
                  height: 36,
                  borderRadius: '50%',
                  background: color,
                  border: colorIndex === idx ? '3px solid var(--text)' : '2px solid transparent',
                  display: 'flex',
                  alignItems: 'center',
                  justifyContent: 'center',
                  color: isDark ? '#0F1419' : '#FFFFFF',
                }}
              >
                {colorIndex === idx && <Check size={16} />}
              </button>
            ))}
          </div>
        </div>

        <div className="modal-footer" style={{ justifyContent: 'space-between' }}>
          {onDelete ? (
            <button type="button" className="btn btn-danger" onClick={onDelete}>
              <Trash2 size={15} /> Supprimer
            </button>
          ) : (
            <span />
          )}
          <div style={{ display: 'flex', gap: 8 }}>
            <button type="button" className="btn btn-ghost" onClick={onClose}>
              Annuler
            </button>
            <button type="submit" className="btn btn-primary" disabled={!title.trim()}>
              Enregistrer
            </button>
          </div>
        </div>
      </form>
    </div>
  );
};

/* ---------- SubNode Edit Modal (with Official JW links, Gallery Upload & Gemini AI) ---------- */
interface SubNodeModalProps {
  initialNode: SubNode | null;
  onClose: () => void;
  onOpenStudyReader: (reference: string, noteText: string, localVerseText: string) => void;
  onOpenSettings?: () => void;
  settingsVersion?: number;
  onSave: (node: Omit<SubNode, 'id'>) => void;
  onDelete?: () => void;
}

const PROMPT_SUGGESTIONS = [
  'Une boussole lumineuse posée sur un chemin calme',
  'Un livre ouvert éclairé par une lumière douce du matin',
  "Une famille qui écoute attentivement autour d'une table",
  "Un grand arbre aux racines profondes près d'une rivière",
];

export const SubNodeModal: React.FC<SubNodeModalProps> = ({
  initialNode,
  onClose,
  onOpenStudyReader,
  onOpenSettings,
  settingsVersion = 0,
  onSave,
  onDelete,
}) => {
  const [type, setType] = useState<SubNodeType>(initialNode?.type ?? 'IDEA');
  const [text, setText] = useState(initialNode?.text ?? '');
  const [reference, setReference] = useState(initialNode?.reference ?? '');
  const [verseFullText, setVerseFullText] = useState(initialNode?.verseFullText ?? '');
  const [imagePath, setImagePath] = useState(initialNode?.imagePath ?? '');
  const [showAiDialog, setShowAiDialog] = useState(false);

  const [aiPrompt, setAiPrompt] = useState('');
  const [aiStyle, setAiStyle] = useState<IllustrationStyle>(ILLUSTRATION_STYLES[0]);
  const [aiLoading, setAiLoading] = useState(false);
  const [aiError, setAiError] = useState<string | null>(null);
  const [aiPreview, setAiPreview] = useState<string | null>(null);
  const [aiModelUsed, setAiModelUsed] = useState<string | null>(null);

  const imgInputRef = useRef<HTMLInputElement>(null);
  const matchedLocalVerse = reference.trim() ? findLocalNwtVerse(reference) : null;

  // Read live key/model from localStorage whenever settingsVersion updates
  void settingsVersion;
  const savedGeminiKey = loadGeminiApiKey();
  const savedGeminiModel = loadGeminiImageModel();
  const hasGeminiKey = savedGeminiKey.length > 0;

  const handleImagePick = async (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;
    try {
      const dataUrl = await compressImageFileToDataUrl(file);
      setImagePath(dataUrl);
    } catch {
      // Ignore invalid file
    }
    e.target.value = '';
  };

  const runGeminiGeneration = async () => {
    const apiKey = loadGeminiApiKey();
    const model = loadGeminiImageModel();
    if (!apiKey) {
      setAiError(
        "Aucune clé API Gemini n'est enregistrée. Ajoutez-la dans les Paramètres avant de générer."
      );
      return;
    }

    setAiLoading(true);
    setAiError(null);
    const res = await generateIllustrationWithGemini({
      apiKey,
      model,
      prompt: aiPrompt,
      style: aiStyle,
      contextTitle: reference,
    });
    if (res.ok && res.dataUrl) {
      setAiPreview(res.dataUrl);
      setAiModelUsed(res.modelUsed ?? model);
    } else {
      setAiError(res.error ?? 'Échec de génération via Gemini.');
    }
    setAiLoading(false);
  };

  return (
    <>
      <div className="modal-backdrop" onClick={onClose}>
        <form
          className="modal-card"
          onClick={(e) => e.stopPropagation()}
          onSubmit={(e) => {
            e.preventDefault();
            if (!text.trim() && !reference.trim() && !imagePath) return;
            onSave({
              type,
              text: text.trim(),
              reference: reference.trim(),
              verseFullText: verseFullText.trim(),
              imagePath,
            });
          }}
        >
          <div className="modal-header">
            <h3>{initialNode ? 'Modifier le sous-nœud' : 'Nouveau sous-nœud'}</h3>
            <button type="button" className="icon-btn" onClick={onClose}>
              <X size={18} />
            </button>
          </div>

          <div className="field">
            <label>Type de contenu</label>
            <div className="chip-row">
              {(['IDEA', 'VERSE_READ', 'VERSE_REF', 'MEDIA'] as SubNodeType[]).map((t) => (
                <button
                  key={t}
                  type="button"
                  className={`chip ${type === t ? 'selected' : ''}`}
                  onClick={() => setType(t)}
                >
                  {SUBNODE_LABELS[t]}
                </button>
              ))}
            </div>
          </div>

          <div className="field">
            <label>Texte / Idée principale</label>
            <textarea
              className="textarea"
              rows={2}
              value={text}
              onChange={(e) => setText(e.target.value)}
            />
          </div>

          {type !== 'IDEA' && (
            <div className="field">
              <label>
                {type === 'MEDIA'
                  ? 'Étiquette média (ex: Image 1, Illustration)'
                  : 'Référence biblique ou documentaire (ex: Jean 17:3)'}
              </label>
              <input
                className="input"
                value={reference}
                onChange={(e) => setReference(e.target.value)}
              />
            </div>
          )}

          {(type === 'VERSE_READ' || type === 'VERSE_REF') && (
            <>
              <div
                style={{
                  background: 'var(--tertiary-container)',
                  color: 'var(--on-tertiary-container)',
                  borderRadius: 12,
                  padding: 10,
                  display: 'flex',
                  flexDirection: 'column',
                  gap: 8,
                  fontSize: '0.8rem',
                }}
              >
                <div style={{ display: 'flex', alignItems: 'center', gap: 6, fontWeight: 700 }}>
                  <BookOpen size={15} /> {JW_STUDY_BIBLE_EDITION_LABEL}
                </div>
                <div className="chip-row">
                  {matchedLocalVerse && (
                    <button
                      type="button"
                      className="btn btn-outline btn-sm"
                      onClick={() => setVerseFullText(matchedLocalVerse)}
                    >
                      Remplir texte officiel
                    </button>
                  )}
                  <button
                    type="button"
                    className="btn btn-outline btn-sm"
                    onClick={() => onOpenStudyReader(reference, text, verseFullText)}
                  >
                    Ouvrir sur jw.org / wol.jw.org
                  </button>
                </div>
              </div>

              <div className="field">
                <label>Texte du verset ({JW_STUDY_BIBLE_EDITION_LABEL})</label>
                <textarea
                  className="textarea"
                  rows={3}
                  value={verseFullText}
                  onChange={(e) => setVerseFullText(e.target.value)}
                />
              </div>
            </>
          )}

          <div
            style={{
              background: 'var(--surface-variant)',
              borderRadius: 14,
              padding: 12,
              display: 'flex',
              flexDirection: 'column',
              gap: 10,
            }}
          >
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
              <strong style={{ fontSize: '0.84rem' }}>Image d'illustration (hors-ligne)</strong>
              {imagePath && (
                <button
                  type="button"
                  className="icon-btn"
                  onClick={() => setImagePath('')}
                  aria-label="Retirer l'image"
                >
                  <X size={15} />
                </button>
              )}
            </div>

            {imagePath && (
              <img src={imagePath} alt="Aperçu" className="subnode-img" style={{ maxHeight: 170 }} />
            )}

            <div className="chip-row">
              <button
                type="button"
                className="btn btn-outline btn-sm"
                style={{ flex: 1 }}
                onClick={() => {
                  const seed = [text.trim(), reference.trim()].filter(Boolean).join(' — ');
                  setAiPrompt(seed);
                  setAiPreview(null);
                  setAiModelUsed(null);
                  setAiError(null);
                  setShowAiDialog(true);
                }}
              >
                <Sparkles size={15} /> Générer avec Gemini (IA)
              </button>
              <button
                type="button"
                className="btn btn-outline btn-sm"
                style={{ flex: 1 }}
                onClick={() => imgInputRef.current?.click()}
              >
                <ImagePlus size={15} /> Choisir une image
              </button>
              <input
                ref={imgInputRef}
                type="file"
                accept="image/*"
                hidden
                onChange={handleImagePick}
              />
            </div>
          </div>

          <div className="modal-footer" style={{ justifyContent: 'space-between' }}>
            {onDelete ? (
              <button type="button" className="btn btn-danger" onClick={onDelete}>
                <Trash2 size={15} /> Supprimer
              </button>
            ) : (
              <span />
            )}
            <div style={{ display: 'flex', gap: 8 }}>
              <button type="button" className="btn btn-ghost" onClick={onClose}>
                Annuler
              </button>
              <button
                type="submit"
                className="btn btn-primary"
                disabled={!text.trim() && !reference.trim() && !imagePath}
              >
                Enregistrer
              </button>
            </div>
          </div>
        </form>
      </div>

      {showAiDialog && (
        <div className="modal-backdrop" style={{ zIndex: 70 }} onClick={() => setShowAiDialog(false)}>
          <div className="modal-card" onClick={(e) => e.stopPropagation()}>
            <div className="modal-header">
              <h3 style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
                <Sparkles size={18} style={{ color: 'var(--primary)' }} /> Illustration par IA (Gemini)
              </h3>
              <button
                type="button"
                className="icon-btn"
                onClick={() => setShowAiDialog(false)}
                aria-label="Fermer"
              >
                <X size={18} />
              </button>
            </div>

            {hasGeminiKey ? (
              <div className="status-ok-box">
                <div style={{ display: 'flex', alignItems: 'center', gap: 8, minWidth: 0 }}>
                  <ShieldCheck size={17} style={{ color: 'var(--ok)', flexShrink: 0 }} />
                  <div style={{ minWidth: 0 }}>
                    <strong style={{ display: 'block', fontSize: '0.8rem' }}>
                      Clé API Gemini configurée (localStorage)
                    </strong>
                    <span style={{ fontSize: '0.73rem', color: 'var(--text-muted)' }}>
                      Modèle : {getGeminiModelLabel(savedGeminiModel)}
                    </span>
                  </div>
                </div>
                {onOpenSettings && (
                  <button
                    type="button"
                    className="btn btn-outline btn-sm"
                    onClick={onOpenSettings}
                  >
                    <Settings size={14} /> Paramètres
                  </button>
                )}
              </div>
            ) : (
              <div className="notice-box" style={{ flexDirection: 'column', gap: 8 }}>
                <div style={{ display: 'flex', gap: 8 }}>
                  <KeyRound size={18} style={{ flexShrink: 0, marginTop: 2 }} />
                  <span>
                    Aucune clé API Gemini n'est encore enregistrée. Saisissez votre clé personnelle
                    dans les Paramètres : elle restera stockée uniquement dans le{' '}
                    <code>localStorage</code> de votre navigateur.
                  </span>
                </div>
                {onOpenSettings && (
                  <div>
                    <button
                      type="button"
                      className="btn btn-primary btn-sm"
                      onClick={onOpenSettings}
                    >
                      <Settings size={14} /> Configurer ma clé API
                    </button>
                  </div>
                )}
              </div>
            )}

            <div className="field">
              <label>Décrivez l'illustration souhaitée</label>
              <textarea
                className="textarea"
                rows={2}
                disabled={aiLoading}
                placeholder="Ex. : Une boussole lumineuse posée sur un chemin calme au lever du soleil"
                value={aiPrompt}
                onChange={(e) => {
                  setAiPrompt(e.target.value);
                  setAiError(null);
                }}
              />
            </div>

            <div className="chip-row">
              {PROMPT_SUGGESTIONS.map((s) => (
                <button
                  key={s}
                  type="button"
                  disabled={aiLoading}
                  className={`chip ${aiPrompt.trim() === s ? 'selected' : ''}`}
                  onClick={() => setAiPrompt(s)}
                >
                  {s.slice(0, 26)}…
                </button>
              ))}
            </div>

            <div className="field">
              <label>Style visuel</label>
              <div className="chip-row">
                {ILLUSTRATION_STYLES.map((st) => (
                  <button
                    key={st.id}
                    type="button"
                    disabled={aiLoading}
                    className={`chip ${aiStyle.id === st.id ? 'selected' : ''}`}
                    onClick={() => setAiStyle(st)}
                  >
                    {st.label}
                  </button>
                ))}
              </div>
            </div>

            {aiError && <div className="error-box">{aiError}</div>}

            <button
              type="button"
              className="btn btn-primary"
              disabled={aiLoading || !aiPrompt.trim() || !hasGeminiKey}
              onClick={runGeminiGeneration}
            >
              {aiPreview ? <RefreshCw size={16} /> : <Sparkles size={16} />}
              {aiLoading
                ? 'Génération via Gemini en cours… (10 à 30 s)'
                : aiPreview
                  ? 'Régénérer avec Gemini'
                  : 'Générer avec Gemini'}
            </button>

            {aiPreview && (
              <div style={{ display: 'flex', flexDirection: 'column', gap: 6 }}>
                <img
                  src={aiPreview}
                  alt="Illustration générée par Gemini"
                  style={{ width: '100%', borderRadius: 12, border: '1px solid var(--outline-soft)' }}
                />
                <span style={{ fontSize: '0.73rem', color: 'var(--text-muted)' }}>
                  Image générée par Gemini ({aiModelUsed ?? savedGeminiModel}) • enregistrée hors
                  ligne dans votre navigateur dès validation.
                </span>
              </div>
            )}

            <div className="modal-footer">
              <button
                type="button"
                className="btn btn-ghost"
                onClick={() => setShowAiDialog(false)}
              >
                Annuler
              </button>
              <button
                type="button"
                className="btn btn-primary"
                disabled={!aiPreview || aiLoading}
                onClick={() => {
                  if (aiPreview) {
                    setImagePath(aiPreview);
                    setShowAiDialog(false);
                  }
                }}
              >
                <Check size={16} /> Utiliser cette illustration
              </button>
            </div>
          </div>
        </div>
      )}
    </>
  );
};

/* ---------- Settings Modal (Gemini API Key stored strictly in localStorage) ---------- */
interface SettingsModalProps {
  onClose: () => void;
  onSaved?: (hasKey: boolean) => void;
}

export const SettingsModal: React.FC<SettingsModalProps> = ({ onClose, onSaved }) => {
  const [apiKey, setApiKey] = useState<string>(() => loadGeminiApiKey());
  const [model, setModel] = useState<string>(() => loadGeminiImageModel());
  const [showKey, setShowKey] = useState(false);
  const [hadSavedKey, setHadSavedKey] = useState<boolean>(() => loadGeminiApiKey().length > 0);

  const handleSave = (e: React.FormEvent) => {
    e.preventDefault();
    const cleaned = apiKey.trim();
    saveGeminiApiKey(cleaned);
    saveGeminiImageModel(model);
    setHadSavedKey(cleaned.length > 0);
    onSaved?.(cleaned.length > 0);
    onClose();
  };

  const handleClear = () => {
    clearGeminiApiKey();
    setApiKey('');
    setHadSavedKey(false);
    onSaved?.(false);
  };

  return (
    <div className="modal-backdrop" style={{ zIndex: 85 }} onClick={onClose}>
      <form
        className="modal-card"
        onClick={(e) => e.stopPropagation()}
        onSubmit={handleSave}
      >
        <div className="modal-header">
          <h3 style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
            <Settings size={19} style={{ color: 'var(--primary)' }} /> Paramètres — IA Gemini
          </h3>
          <button type="button" className="icon-btn" onClick={onClose} aria-label="Fermer">
            <X size={18} />
          </button>
        </div>

        <div className="notice-box">
          <Info size={18} style={{ flexShrink: 0, marginTop: 2 }} />
          <span>
            Votre clé API Gemini est enregistrée <strong>uniquement dans le localStorage</strong> de
            ce navigateur. Elle n'est envoyée à aucun serveur intermédiaire — les requêtes partent
            directement vers l'API officielle Google Gemini (<code>generativelanguage.googleapis.com</code>).
          </span>
        </div>

        {hadSavedKey && (
          <div className="status-ok-box">
            <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
              <ShieldCheck size={16} style={{ color: 'var(--ok)', flexShrink: 0 }} />
              <span>Une clé API Gemini est actuellement enregistrée sur cet appareil.</span>
            </div>
          </div>
        )}

        <div className="field">
          <label htmlFor="gemini-api-key-input">Clé API Gemini</label>
          <div className="input-with-action">
            <input
              id="gemini-api-key-input"
              className="input"
              type={showKey ? 'text' : 'password'}
              autoComplete="off"
              spellCheck={false}
              placeholder="Collez votre clé API (ex: AIza...)"
              value={apiKey}
              onChange={(e) => setApiKey(e.target.value)}
            />
            <button
              type="button"
              className="icon-btn"
              onClick={() => setShowKey((s) => !s)}
              aria-label={showKey ? 'Masquer la clé API' : 'Afficher la clé API'}
              title={showKey ? 'Masquer' : 'Afficher'}
            >
              {showKey ? <EyeOff size={17} /> : <Eye size={17} />}
            </button>
          </div>
          <a
            href="https://aistudio.google.com/apikey"
            target="_blank"
            rel="noopener noreferrer"
            style={{
              fontSize: '0.78rem',
              color: 'var(--primary)',
              display: 'inline-flex',
              alignItems: 'center',
              gap: 4,
              width: 'fit-content',
              marginTop: 2,
              textDecoration: 'none',
            }}
          >
            Obtenir une clé API sur Google AI Studio <ExternalLink size={12} />
          </a>
        </div>

        <div className="field">
          <label htmlFor="gemini-image-model-select">Modèle de génération d'image</label>
          <select
            id="gemini-image-model-select"
            className="input"
            value={model}
            onChange={(e) => setModel(e.target.value)}
          >
            {GEMINI_IMAGE_MODELS.map((opt) => (
              <option key={opt.id} value={opt.id}>
                {opt.label}
              </option>
            ))}
          </select>
        </div>

        <div className="modal-footer" style={{ justifyContent: 'space-between', flexWrap: 'wrap' }}>
          {hadSavedKey ? (
            <button type="button" className="btn btn-danger" onClick={handleClear}>
              <Trash2 size={15} /> Supprimer la clé
            </button>
          ) : (
            <span />
          )}
          <div style={{ display: 'flex', gap: 8 }}>
            <button type="button" className="btn btn-ghost" onClick={onClose}>
              Annuler
            </button>
            <button type="submit" className="btn btn-primary">
              <Check size={16} /> Enregistrer
            </button>
          </div>
        </div>
      </form>
    </div>
  );
};

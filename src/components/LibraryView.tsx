import React, { useRef, useState } from 'react';
import {
  BookOpen,
  Copy,
  Download,
  FilePlus2,
  FileText,
  GitFork,
  Moon,
  Play,
  Printer,
  Search,
  Settings,
  Sun,
  Trash2,
  Upload,
  X,
  Clock,
  Pencil,
} from 'lucide-react';
import {
  SpeechTalk,
  StudyReaderTarget,
  getBranchColor,
  getBranchesTotalMinutes,
  getTotalDurationMinutes,
} from '../types/speech';
import { formatRelativeDate } from '../utils/storage';
import { StudyReaderPanel } from './StudyReaderPanel';

interface LibraryViewProps {
  talks: SpeechTalk[];
  searchQuery: string;
  activeTalkId: string | null;
  isDark: boolean;
  onToggleDark: () => void;
  onOpenSettings: () => void;
  onSearchChange: (q: string) => void;
  onOpenMindMap: (talk: SpeechTalk) => void;
  onOpenPupitre: (talk: SpeechTalk) => void;
  onCreateClick: () => void;
  onEditMeta: (talk: SpeechTalk) => void;
  onImportOutlineClick: () => void;
  onDuplicate: (talkId: string) => void;
  onDelete: (talkId: string) => void;
  onExportJson: () => void;
  onImportJsonFile: (file: File) => void;
  onPrintPdf: (talk: SpeechTalk) => void;
}

export const LibraryView: React.FC<LibraryViewProps> = ({
  talks,
  searchQuery,
  activeTalkId,
  isDark,
  onToggleDark,
  onOpenSettings,
  onSearchChange,
  onOpenMindMap,
  onOpenPupitre,
  onCreateClick,
  onEditMeta,
  onImportOutlineClick,
  onDuplicate,
  onDelete,
  onExportJson,
  onImportJsonFile,
  onPrintPdf,
}) => {
  const [selectedId, setSelectedId] = useState<string | null>(activeTalkId ?? talks[0]?.id ?? null);
  const [readerTarget, setReaderTarget] = useState<StudyReaderTarget | null>(null);
  const jsonInputRef = useRef<HTMLInputElement>(null);

  const selectedTalk =
    talks.find((t) => t.id === selectedId) ?? talks.find((t) => t.id === activeTalkId) ?? talks[0] ?? null;

  return (
    <div className="split-view">
      <div className="split-primary">
        <div className="library-container">
          <div className="library-header">
            <div>
              <h2>Bibliothèque</h2>
              <p>Vos discours structurés et plans minutés, 100 % hors-ligne</p>
            </div>
            <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
              <button
                className="btn btn-outline btn-sm"
                onClick={onOpenSettings}
                aria-label="Ouvrir les paramètres Gemini"
              >
                <Settings size={16} /> Paramètres
              </button>
              <button
                className="btn btn-outline btn-sm"
                onClick={onToggleDark}
                aria-label="Basculer entre thème clair et sombre"
              >
                {isDark ? <Sun size={16} /> : <Moon size={16} />}
                {isDark ? 'Clair' : 'Sombre'}
              </button>
            </div>
          </div>

          <div className="hero-banner">
            <img src={`${import.meta.env.BASE_URL}banner.jpg`} alt="Fil d'Orateur" />
            <div className="hero-banner-overlay">
              <h3>OrateurMind — Fil d'Orateur</h3>
              <p>
                Créez vos cartes mentales, vérifiez chaque référence sur jw.org/fr & wol.jw.org/fr,
                et présentez sereinement au pupitre.
              </p>
            </div>
          </div>

          <div className="action-strip">
            <button className="btn btn-primary" onClick={onCreateClick}>
              <FilePlus2 size={16} /> Créer de A à Z
            </button>
            <button className="btn btn-outline" onClick={onImportOutlineClick}>
              <FileText size={16} /> Importer un plan
            </button>
            <button className="btn btn-outline" onClick={onExportJson}>
              <Download size={16} /> Exporter JSON
            </button>
            <button className="btn btn-outline" onClick={() => jsonInputRef.current?.click()}>
              <Upload size={16} /> Importer JSON
            </button>
            <input
              ref={jsonInputRef}
              type="file"
              accept="application/json,.json"
              hidden
              onChange={(e) => {
                const file = e.target.files?.[0];
                if (file) onImportJsonFile(file);
                e.target.value = '';
              }}
            />
          </div>

          <div className="search-box">
            <Search size={17} />
            <input
              className="input"
              placeholder="Rechercher par titre ou numéro…"
              value={searchQuery}
              onChange={(e) => onSearchChange(e.target.value)}
            />
            {searchQuery && (
              <button
                className="icon-btn"
                onClick={() => onSearchChange('')}
                style={{ position: 'absolute', right: 2, top: '50%', transform: 'translateY(-50%)' }}
                aria-label="Effacer la recherche"
              >
                <X size={16} />
              </button>
            )}
          </div>

          {talks.length === 0 ? (
            <div
              style={{
                textAlign: 'center',
                padding: '44px 20px',
                background: 'var(--surface)',
                borderRadius: 18,
                border: '1px dashed var(--outline)',
                color: 'var(--text-muted)',
                display: 'flex',
                flexDirection: 'column',
                alignItems: 'center',
                gap: 12,
              }}
            >
              <div style={{ fontWeight: 700, fontSize: '1.05rem', color: 'var(--text)' }}>
                {searchQuery.trim()
                  ? 'Aucun discours trouvé'
                  : 'Votre bibliothèque est vide'}
              </div>
              <p style={{ margin: 0, maxWidth: 420, fontSize: '0.88rem', lineHeight: 1.45 }}>
                {searchQuery.trim()
                  ? 'Essayez un autre mot-clé ou effacez la recherche.'
                  : 'Créez un plan de A à Z ou importez un plan texte brut pour démarrer votre première carte mentale.'}
              </p>
              {!searchQuery.trim() && (
                <div style={{ display: 'flex', gap: 10, flexWrap: 'wrap', justifyContent: 'center' }}>
                  <button className="btn btn-primary" onClick={onCreateClick}>
                    <FilePlus2 size={16} /> Créer de A à Z
                  </button>
                  <button className="btn btn-outline" onClick={onImportOutlineClick}>
                    <FileText size={16} /> Importer un plan
                  </button>
                </div>
              )}
            </div>
          ) : (
            talks.map((talk) => {
              const total = getTotalDurationMinutes(talk);
              const branchesSum = getBranchesTotalMinutes(talk);
              const isSelected = selectedTalk?.id === talk.id;
              return (
                <article
                  key={talk.id}
                  className={`talk-card ${isSelected ? 'selected' : ''}`}
                  onClick={() => setSelectedId(talk.id)}
                >
                  <div className="talk-card-top">
                    <div style={{ minWidth: 0 }}>
                      <div style={{ display: 'flex', gap: 8, alignItems: 'center', flexWrap: 'wrap' }}>
                        {talk.talkNumber && (
                          <span
                            className="badge"
                            style={{
                              background: 'var(--primary-container)',
                              color: 'var(--on-primary-container)',
                            }}
                          >
                            {talk.talkNumber}
                          </span>
                        )}
                        <h3>{talk.title}</h3>
                      </div>
                      {talk.objective && (
                        <p
                          style={{
                            margin: '6px 0 0',
                            fontSize: '0.84rem',
                            color: 'var(--text-muted)',
                            lineHeight: 1.4,
                          }}
                        >
                          {talk.objective}
                        </p>
                      )}
                    </div>
                    <span
                      className="badge"
                      style={{
                        background: 'var(--secondary-container)',
                        color: 'var(--on-secondary-container)',
                        flexShrink: 0,
                      }}
                    >
                      <Clock size={12} /> {total} min
                    </span>
                  </div>

                  <div className="talk-card-meta">
                    <span>{talk.branches.length} branches</span>
                    {talk.targetDurationMinutes > 0 && branchesSum !== talk.targetDurationMinutes && (
                      <span style={{ color: 'var(--warning)' }}>
                        (somme des parties : {branchesSum} min)
                      </span>
                    )}
                    <span>· Modifié le {formatRelativeDate(talk.updatedAt)}</span>
                  </div>

                  <div className="talk-card-actions" onClick={(e) => e.stopPropagation()}>
                    <button
                      className="btn btn-primary btn-sm"
                      onClick={() => onOpenMindMap(talk)}
                    >
                      <GitFork size={14} /> Carte Mentale
                    </button>
                    <button
                      className="btn btn-outline btn-sm"
                      onClick={() => onOpenPupitre(talk)}
                    >
                      <Play size={14} /> Pupitre
                    </button>
                    <button
                      className="icon-btn"
                      title="Modifier le sujet et la durée"
                      onClick={() => onEditMeta(talk)}
                    >
                      <Pencil size={15} />
                    </button>
                    <button
                      className="icon-btn"
                      title="Exporter / Imprimer PDF"
                      onClick={() => onPrintPdf(talk)}
                    >
                      <Printer size={15} />
                    </button>
                    <button
                      className="icon-btn"
                      title="Dupliquer"
                      onClick={() => onDuplicate(talk.id)}
                    >
                      <Copy size={15} />
                    </button>
                    <button
                      className="icon-btn"
                      title="Supprimer"
                      onClick={() => onDelete(talk.id)}
                      style={{ color: 'var(--danger)' }}
                    >
                      <Trash2 size={15} />
                    </button>
                  </div>
                </article>
              );
            })
          )}
        </div>
      </div>

      {/* PC Canonical Detail / Study Reader Side Pane (>= 960px) */}
      <aside className="split-aside">
        {readerTarget ? (
          <StudyReaderPanel
            target={readerTarget}
            onClose={() => setReaderTarget(null)}
          />
        ) : selectedTalk ? (
          <div style={{ padding: 20, display: 'flex', flexDirection: 'column', gap: 14 }}>
            <div>
              {selectedTalk.talkNumber && (
                <span
                  className="badge"
                  style={{
                    background: 'var(--primary-container)',
                    color: 'var(--on-primary-container)',
                    marginBottom: 8,
                  }}
                >
                  {selectedTalk.talkNumber}
                </span>
              )}
              <h3 style={{ margin: 0, fontSize: '1.22rem', fontWeight: 800 }}>
                {selectedTalk.title}
              </h3>
              {selectedTalk.objective && (
                <p style={{ margin: '6px 0 0', fontSize: '0.84rem', color: 'var(--text-muted)', lineHeight: 1.45 }}>
                  {selectedTalk.objective}
                </p>
              )}
            </div>

            <div className="chip-row">
              <button className="btn btn-primary btn-sm" onClick={() => onOpenMindMap(selectedTalk)}>
                <GitFork size={14} /> Ouvrir la carte
              </button>
              <button className="btn btn-outline btn-sm" onClick={() => onOpenPupitre(selectedTalk)}>
                <Play size={14} /> Mode Pupitre
              </button>
            </div>

            <div className="divider" />

            <div className="section-label" style={{ padding: 0 }}>
              Aperçu du plan ({getTotalDurationMinutes(selectedTalk)} min)
            </div>

            {selectedTalk.branches.map((branch, idx) => {
              const color = getBranchColor(branch.colorIndex, isDark);
              const refs = branch.subNodes.filter((n) => n.reference.trim() && (n.type === 'VERSE_READ' || n.type === 'VERSE_REF'));
              return (
                <div
                  key={branch.id}
                  style={{
                    borderLeft: `4px solid ${color}`,
                    padding: '8px 10px',
                    background: 'var(--surface-variant)',
                    borderRadius: 10,
                    display: 'flex',
                    flexDirection: 'column',
                    gap: 6,
                  }}
                >
                  <div style={{ display: 'flex', justifyContent: 'space-between', gap: 8, fontSize: '0.86rem' }}>
                    <strong>
                      {idx + 1}. {branch.title}
                    </strong>
                    <span style={{ color, fontWeight: 800, flexShrink: 0 }}>
                      {branch.durationMinutes} min
                    </span>
                  </div>
                  {refs.length > 0 && (
                    <div className="chip-row">
                      {refs.map((node) => (
                        <button
                          key={node.id}
                          className="chip"
                          style={{ minHeight: 28, fontSize: '0.72rem' }}
                          onClick={() =>
                            setReaderTarget({
                              reference: node.reference,
                              noteText: node.text,
                              localVerseText: node.verseFullText,
                              initialSource: 'JW_STUDY_BIBLE',
                            })
                          }
                        >
                          <BookOpen size={12} /> {node.reference}
                        </button>
                      ))}
                    </div>
                  )}
                </div>
              );
            })}
          </div>
        ) : (
          <div
            style={{
              flex: 1,
              display: 'flex',
              alignItems: 'center',
              justifyContent: 'center',
              padding: 28,
              textAlign: 'center',
              color: 'var(--text-muted)',
              fontSize: '0.9rem',
              lineHeight: 1.5,
            }}
          >
            Aucun plan disponible pour le moment. Créez un discours ou importez un plan depuis la
            bibliothèque.
          </div>
        )}
      </aside>

      {/* Mobile / Narrow Modal Study Reader */}
      {readerTarget && (
        <div className="mobile-reader-only">
          <StudyReaderPanel
            target={readerTarget}
            asModal
            onClose={() => setReaderTarget(null)}
          />
        </div>
      )}
    </div>
  );
};

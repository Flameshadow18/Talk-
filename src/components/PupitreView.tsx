import React, { useEffect, useState } from 'react';
import {
  ArrowLeft,
  BookOpen,
  Moon,
  Pause,
  Play,
  RotateCcw,
  Sun,
  Timer,
  Image as ImageIcon,
  Lightbulb,
  Bookmark,
} from 'lucide-react';
import {
  SpeechTalk,
  StudyReaderTarget,
  TimerState,
  getBranchColor,
  getTotalDurationMinutes,
} from '../types/speech';
import { formatSeconds } from '../utils/storage';
import { JW_ORG_FR_HOME, WOL_FR_HOME } from '../utils/jwOrgHelper';
import { StudyReaderPanel } from './StudyReaderPanel';

interface PupitreViewProps {
  talk: SpeechTalk | null;
  timer: TimerState;
  isDark: boolean;
  onToggleDark: () => void;
  onExit: () => void;
  onToggleRun: () => void;
  onReset: () => void;
  onToggleCountdown: () => void;
  onFocusBranch: (branchId: string) => void;
  onAdjustScale: (delta: number) => void;
  onUpdateNodeImage: (branchId: string, nodeId: string, dataUrl: string) => Promise<void> | void;
}

export const PupitreView: React.FC<PupitreViewProps> = ({
  talk,
  timer,
  isDark,
  onToggleDark,
  onExit,
  onToggleRun,
  onReset,
  onToggleCountdown,
  onFocusBranch,
  onAdjustScale,
  onUpdateNodeImage,
}) => {
  const [readerTarget, setReaderTarget] = useState<StudyReaderTarget | null>(null);
  const [wakeLockActive, setWakeLockActive] = useState(false);
  const [isWideDesktop, setIsWideDesktop] = useState(() =>
    typeof window !== 'undefined' ? window.innerWidth >= 960 : true
  );

  useEffect(() => {
    const onResize = () => setIsWideDesktop(window.innerWidth >= 960);
    window.addEventListener('resize', onResize);
    return () => window.removeEventListener('resize', onResize);
  }, []);

  // Screen Wake Lock API while timer is running
  useEffect(() => {
    let sentinel: { release: () => Promise<void> } | null = null;
    const requestLock = async () => {
      try {
        const nav = navigator as Navigator & {
          wakeLock?: { request: (type: 'screen') => Promise<{ release: () => Promise<void> }> };
        };
        if (timer.isRunning && nav.wakeLock) {
          sentinel = await nav.wakeLock.request('screen');
          setWakeLockActive(true);
        } else {
          setWakeLockActive(false);
        }
      } catch {
        setWakeLockActive(false);
      }
    };
    void requestLock();
    return () => {
      if (sentinel) void sentinel.release().catch(() => undefined);
    };
  }, [timer.isRunning]);

  // PC keyboard shortcuts
  useEffect(() => {
    if (!talk) return;
    const onKeyDown = (e: KeyboardEvent) => {
      const target = e.target as HTMLElement | null;
      if (target && ['INPUT', 'TEXTAREA', 'SELECT'].includes(target.tagName)) return;
      if (e.code === 'Space') {
        e.preventDefault();
        onToggleRun();
      } else if (e.key === 'r' || e.key === 'R') {
        onReset();
      } else if (e.key === '+' || e.key === '=') {
        onAdjustScale(0.1);
      } else if (e.key === '-') {
        onAdjustScale(-0.1);
      } else if (e.key === 'Escape' && readerTarget) {
        setReaderTarget(null);
      } else if (e.key === 'ArrowDown' || e.key === 'ArrowUp') {
        if (talk.branches.length === 0) return;
        e.preventDefault();
        const curIdx = talk.branches.findIndex((b) => b.id === timer.focusedBranchId);
        const nextIdx =
          e.key === 'ArrowDown'
            ? Math.min(talk.branches.length - 1, curIdx + 1)
            : Math.max(0, curIdx <= 0 ? 0 : curIdx - 1);
        onFocusBranch(talk.branches[nextIdx].id);
      }
    };
    window.addEventListener('keydown', onKeyDown);
    return () => window.removeEventListener('keydown', onKeyDown);
  }, [talk, timer.focusedBranchId, readerTarget, onToggleRun, onReset, onAdjustScale, onFocusBranch]);

  if (!talk) {
    return (
      <div className="pupitre-screen" style={{ alignItems: 'center', justifyContent: 'center', gap: 14 }}>
        <p>Aucun discours sélectionné.</p>
        <button className="btn btn-primary" onClick={onExit}>
          Retour
        </button>
      </div>
    );
  }

  const totalSeconds = getTotalDurationMinutes(talk) * 60;
  const globalDisplay = timer.isCountdown
    ? formatSeconds(totalSeconds - timer.elapsedTotalSeconds)
    : formatSeconds(timer.elapsedTotalSeconds);
  const isOverGlobal = timer.elapsedTotalSeconds > totalSeconds;

  const focusedBranch = talk.branches.find((b) => b.id === timer.focusedBranchId) ?? talk.branches[0] ?? null;
  const focusedElapsed = focusedBranch ? (timer.branchElapsedSeconds[focusedBranch.id] ?? 0) : 0;
  const focusedAllocated = focusedBranch ? focusedBranch.durationMinutes * 60 : 0;
  const focusedRatio = focusedAllocated > 0 ? focusedElapsed / focusedAllocated : 0;
  const branchStatusColor =
    focusedRatio >= 1
      ? 'var(--danger)'
      : focusedRatio >= 0.8
        ? 'var(--warning)'
        : 'var(--ok)';

  const liveReaderTarget: StudyReaderTarget | null = readerTarget
    ? (() => {
        if (!readerTarget.branchId || !readerTarget.nodeId) return readerTarget;
        const b = talk.branches.find((br) => br.id === readerTarget.branchId);
        const n = b?.subNodes.find((sn) => sn.id === readerTarget.nodeId);
        if (!n) return readerTarget;
        return { ...readerTarget, imagePath: n.imagePath };
      })()
    : null;

  return (
    <div className="pupitre-screen">
      <div className="pupitre-topbar">
        <div style={{ display: 'flex', alignItems: 'center', gap: 10, minWidth: 0 }}>
          <button className="btn btn-outline btn-sm" onClick={onExit}>
            <ArrowLeft size={16} /> Carte
          </button>
          <div style={{ minWidth: 0 }}>
            <div style={{ fontWeight: 800, fontSize: '0.98rem', overflow: 'hidden', textOverflow: 'ellipsis', whiteSpace: 'nowrap' }}>
              {talk.talkNumber ? `${talk.talkNumber} — ` : ''}
              {talk.title}
            </div>
            <div style={{ fontSize: '0.72rem', color: 'var(--text-muted)' }}>
              Mode Pupitre {wakeLockActive ? '· Écran maintenu actif' : ''}
            </div>
          </div>
        </div>

        <div style={{ display: 'flex', alignItems: 'center', gap: 6 }}>
          <button className="btn btn-outline btn-sm" onClick={() => onAdjustScale(-0.1)} aria-label="Texte plus petit">
            A-
          </button>
          <span style={{ fontSize: '0.76rem', fontWeight: 700, minWidth: 38, textAlign: 'center' }}>
            {Math.round(timer.textScale * 100)}%
          </span>
          <button className="btn btn-outline btn-sm" onClick={() => onAdjustScale(0.1)} aria-label="Texte plus grand">
            A+
          </button>
          <button className="icon-btn" onClick={onToggleDark} aria-label="Basculer thème clair/sombre">
            {isDark ? <Sun size={17} /> : <Moon size={17} />}
          </button>
        </div>
      </div>

      <div className="timer-banner">
        <div style={{ display: 'flex', alignItems: 'center', gap: 14, flexWrap: 'wrap' }}>
          <div>
            <div style={{ fontSize: '0.7rem', color: 'var(--text-muted)', fontWeight: 700, textTransform: 'uppercase' }}>
              {timer.isCountdown ? 'Compte à rebours' : 'Chrono global'} ({getTotalDurationMinutes(talk)} min)
            </div>
            <div
              className="timer-digits"
              style={{ color: isOverGlobal ? 'var(--danger)' : 'var(--text)' }}
            >
              {globalDisplay}
            </div>
          </div>

          <div style={{ display: 'flex', gap: 8, alignItems: 'center' }}>
            <button className="btn btn-primary" onClick={onToggleRun}>
              {timer.isRunning ? <Pause size={17} /> : <Play size={17} />}
              {timer.isRunning ? 'Pause' : 'Démarrer'}
            </button>
            <button className="btn btn-outline" onClick={onReset} aria-label="Réinitialiser">
              <RotateCcw size={16} />
            </button>
            <button className="btn btn-outline btn-sm" onClick={onToggleCountdown}>
              <Timer size={14} /> {timer.isCountdown ? 'Ascendant' : 'Rebours'}
            </button>
          </div>
        </div>

        {focusedBranch && (
          <div style={{ minWidth: 230, flex: '1 1 240px', maxWidth: 360 }}>
            <div style={{ display: 'flex', justifyContent: 'space-between', fontSize: '0.78rem', marginBottom: 4 }}>
              <span style={{ fontWeight: 700, overflow: 'hidden', textOverflow: 'ellipsis', whiteSpace: 'nowrap', maxWidth: 190 }}>
                Partie : {focusedBranch.title}
              </span>
              <strong style={{ color: branchStatusColor, fontVariantNumeric: 'tabular-nums' }}>
                {formatSeconds(focusedElapsed)} / {focusedBranch.durationMinutes}:00
              </strong>
            </div>
            <div className="progress-track">
              <div
                className="progress-fill"
                style={{
                  width: `${Math.min(100, focusedRatio * 100)}%`,
                  backgroundColor: branchStatusColor,
                }}
              />
            </div>
          </div>
        )}
      </div>

      <div className="pupitre-body">
        <div className="pupitre-stage">
          <div className="pupitre-stage-inner">
            {talk.branches.map((branch, idx) => {
              const color = getBranchColor(branch.colorIndex, isDark);
              const isFocused = (timer.focusedBranchId ?? talk.branches[0]?.id) === branch.id;
              const elapsed = timer.branchElapsedSeconds[branch.id] ?? 0;
              const allocated = branch.durationMinutes * 60;
              const ratio = allocated > 0 ? elapsed / allocated : 0;
              const badgeColor =
                ratio >= 1 ? 'var(--danger)' : ratio >= 0.8 ? 'var(--warning)' : color;

              return (
                <section
                  key={branch.id}
                  className={`pupitre-branch ${isFocused ? 'focused' : 'dimmed'}`}
                  style={{ borderLeftColor: color }}
                  onClick={() => onFocusBranch(branch.id)}
                >
                  <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 10 }}>
                    <div style={{ display: 'flex', alignItems: 'center', gap: 10 }}>
                      <span className="branch-order" style={{ background: color }}>
                        {idx + 1}
                      </span>
                      <h3
                        style={{
                          margin: 0,
                          fontSize: `${Math.round(18 * timer.textScale)}px`,
                          fontWeight: 800,
                        }}
                      >
                        {branch.title}
                      </h3>
                    </div>
                    <span
                      className="badge"
                      style={{
                        background: `color-mix(in srgb, ${badgeColor} 16%, transparent)`,
                        color: badgeColor,
                        fontSize: '0.8rem',
                        fontVariantNumeric: 'tabular-nums',
                      }}
                    >
                      {formatSeconds(elapsed)} / {branch.durationMinutes}m
                    </span>
                  </div>

                  <div style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
                    {branch.subNodes.map((node) => (
                      <div
                        key={node.id}
                        style={{
                          background: 'var(--surface-variant)',
                          borderRadius: 12,
                          padding: '10px 12px',
                          display: 'flex',
                          flexDirection: 'column',
                          gap: 8,
                        }}
                      >
                        <div style={{ display: 'flex', gap: 8, alignItems: 'flex-start', flexWrap: 'wrap' }}>
                          {node.type === 'VERSE_READ' && (
                            <span className="badge" style={{ background: 'var(--node-read)', color: '#fff' }}>
                              <BookOpen size={12} /> LIRE
                            </span>
                          )}
                          {node.type === 'IDEA' && (
                            <Lightbulb size={16} style={{ color: 'var(--node-idea)', marginTop: 2 }} />
                          )}
                          {node.type === 'VERSE_REF' && (
                            <Bookmark size={16} style={{ color: 'var(--node-ref)', marginTop: 2 }} />
                          )}
                          {node.type === 'MEDIA' && (
                            <ImageIcon size={16} style={{ color: 'var(--node-media)', marginTop: 2 }} />
                          )}

                          <span
                            style={{
                              flex: 1,
                              fontSize: `${Math.round(16 * timer.textScale)}px`,
                              lineHeight: 1.48,
                            }}
                          >
                            {node.text}
                          </span>
                        </div>

                        {(node.reference || node.type === 'MEDIA') && (
                          <div className="chip-row" onClick={(e) => e.stopPropagation()}>
                            <button
                              className="btn btn-outline btn-sm"
                              onClick={() =>
                                setReaderTarget({
                                  reference: node.reference || 'Illustration',
                                  noteText: node.text,
                                  localVerseText: node.verseFullText,
                                  initialSource: 'JW_STUDY_BIBLE',
                                  nodeType: node.type,
                                  talkId: talk.id,
                                  branchId: branch.id,
                                  nodeId: node.id,
                                  imagePath: node.imagePath,
                                })
                              }
                            >
                              {node.type === 'MEDIA' ? (
                                <ImageIcon size={14} />
                              ) : (
                                <BookOpen size={14} />
                              )}{' '}
                              {node.reference || 'Illustration'}
                              {node.type === 'MEDIA'
                                ? node.imagePath
                                  ? ' — Voir / modifier'
                                  : ' — Ajouter une image'
                                : node.verseFullText
                                  ? ' — Lire le verset'
                                  : " — Édition d'étude"}
                            </button>
                          </div>
                        )}

                        {node.imagePath && (
                          <img
                            src={node.imagePath}
                            alt={node.reference || 'Illustration'}
                            className="subnode-img"
                            style={{ maxHeight: 220 }}
                          />
                        )}
                      </div>
                    ))}
                  </div>
                </section>
              );
            })}
          </div>
        </div>

        {/* PC Side Navigator or Study Reader */}
        {isWideDesktop && (
          <aside className="split-aside" style={{ width: 380 }}>
            {liveReaderTarget ? (
              <StudyReaderPanel
                target={liveReaderTarget}
                textScale={timer.textScale}
                onClose={() => setReaderTarget(null)}
                onSaveLocalImage={
                  liveReaderTarget.branchId && liveReaderTarget.nodeId
                    ? async (dataUrl) => {
                        await onUpdateNodeImage(
                          liveReaderTarget.branchId!,
                          liveReaderTarget.nodeId!,
                          dataUrl
                        );
                      }
                    : undefined
                }
                onRemoveLocalImage={
                  liveReaderTarget.branchId && liveReaderTarget.nodeId
                    ? async () => {
                        await onUpdateNodeImage(
                          liveReaderTarget.branchId!,
                          liveReaderTarget.nodeId!,
                          ''
                        );
                      }
                    : undefined
                }
              />
            ) : (
              <div style={{ padding: 18, display: 'flex', flexDirection: 'column', gap: 12 }}>
                <div className="section-label" style={{ padding: 0 }}>Navigation rapide</div>
                {talk.branches.map((branch, idx) => {
                  const color = getBranchColor(branch.colorIndex, isDark);
                  const active = (timer.focusedBranchId ?? talk.branches[0]?.id) === branch.id;
                  return (
                    <button
                      key={branch.id}
                      className={`nav-item ${active ? 'active' : ''}`}
                      onClick={() => onFocusBranch(branch.id)}
                      style={{ justifyContent: 'space-between', textAlign: 'left' }}
                    >
                      <span style={{ overflow: 'hidden', textOverflow: 'ellipsis', whiteSpace: 'nowrap' }}>
                        {idx + 1}. {branch.title}
                      </span>
                      <span style={{ color, fontWeight: 800, fontSize: '0.78rem' }}>
                        {branch.durationMinutes}m
                      </span>
                    </button>
                  );
                })}

                <div className="divider" />

                <div className="section-label" style={{ padding: 0 }}>Sources officielles</div>
                <button
                  className="btn btn-outline btn-sm"
                  onClick={() =>
                    setReaderTarget({
                      reference: '',
                      initialSource: 'JW_STUDY_BIBLE',
                    })
                  }
                >
                  <BookOpen size={14} /> Bible d'étude (jw.org/fr)
                </button>
                <a
                  className="btn btn-outline btn-sm"
                  href={WOL_FR_HOME}
                  target="_blank"
                  rel="noopener noreferrer"
                  style={{ textDecoration: 'none' }}
                >
                  Ouvrir wol.jw.org/fr
                </a>
                <a
                  className="btn btn-outline btn-sm"
                  href={JW_ORG_FR_HOME}
                  target="_blank"
                  rel="noopener noreferrer"
                  style={{ textDecoration: 'none' }}
                >
                  Ouvrir jw.org/fr
                </a>

                <div className="shortcut-box" style={{ marginTop: 'auto' }}>
                  <strong>Raccourcis clavier Pupitre</strong>
                  Espace : Démarrer / Pause<br />
                  R : Réinitialiser le chrono<br />
                  ↑ / ↓ : Changer de partie<br />
                  + / − : Taille du texte
                </div>
              </div>
            )}
          </aside>
        )}
      </div>

      {liveReaderTarget && !isWideDesktop && (
        <StudyReaderPanel
          target={liveReaderTarget}
          textScale={timer.textScale}
          asModal
          onClose={() => setReaderTarget(null)}
          onSaveLocalImage={
            liveReaderTarget.branchId && liveReaderTarget.nodeId
              ? async (dataUrl) => {
                  await onUpdateNodeImage(
                    liveReaderTarget.branchId!,
                    liveReaderTarget.nodeId!,
                    dataUrl
                  );
                }
              : undefined
          }
          onRemoveLocalImage={
            liveReaderTarget.branchId && liveReaderTarget.nodeId
              ? async () => {
                  await onUpdateNodeImage(
                    liveReaderTarget.branchId!,
                    liveReaderTarget.nodeId!,
                    ''
                  );
                }
              : undefined
          }
        />
      )}
    </div>
  );
};
